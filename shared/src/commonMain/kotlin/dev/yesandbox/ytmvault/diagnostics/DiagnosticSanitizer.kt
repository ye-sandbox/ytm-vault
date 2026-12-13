package dev.yesandbox.ytmvault.diagnostics

import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Sanitizes URLs, headers, and error messages and serializes JSONL diagnostic entries.
 */
object DiagnosticSanitizer {
    const val MAX_URL_CHARS = 512
    const val MAX_MESSAGE_CHARS = 2048
    const val MAX_MESSAGE_LINES = 16
    const val MAX_META_ENTRIES = 12
    const val MAX_META_KEY_CHARS = 48
    const val MAX_META_VALUE_CHARS = 256
    private const val MAX_ERROR_TYPE_CHARS = 96
    private const val MAX_CAUSE_DEPTH = 8
    private const val REDACTED_STREAM_URL = "<redacted-stream-url>"
    private const val REDACTED_VALUE = "REDACTED"
    private const val REDACTED_HEADER = "[redacted-header]"

    private val SENSITIVE_QUERY_KEYS =
        setOf(
            "token",
            "sig",
            "signature",
            "lsig",
            "po_token",
            "pot",
            "auth",
            "access_token",
            "refresh_token",
            "api_key",
            "apikey",
            "api_sig",
            "key",
            "secret",
            "password",
            "passwd",
            "cookie",
            "session",
            "sessionid",
            "sid",
            "sapisid",
            "hsid",
            "ssid",
            "apisid",
            "sk",
            "policy",
            "key-pair-id",
            "hmac",
        )

    private val SENSITIVE_META_FRAGMENTS =
        listOf("token", "cookie", "auth", "secret", "password", "header", "sig", "sapisid", "session")

    private val HEADER_LINE_REGEX =
        Regex(
            "^\\s*(?:authorization|proxy-authorization|cookie|set-cookie|x-csrf-token|x-auth-token|" +
                "x-goog-authuser|x-goog-visitor-id)\\s*:.*$",
            RegexOption.IGNORE_CASE,
        )

    private val BEARER_REGEX =
        Regex("\\bBearer\\s+[A-Za-z0-9._~+/=-]+", RegexOption.IGNORE_CASE)

    private val SAPISIDHASH_REGEX =
        Regex("\\bSAPISIDHASH\\s+[A-Za-z0-9_.:-]+", RegexOption.IGNORE_CASE)

    private val INLINE_URL_REGEX =
        Regex("https?://[^\\s\"'<>]+", RegexOption.IGNORE_CASE)

    private val URL_SPLIT_REGEX =
        Regex("^(https?)://([^/?#]+)([^?#]*)(?:\\?([^#]*))?(?:#.*)?$", RegexOption.IGNORE_CASE)

    private val TS_FIELD_REGEX =
        Regex("\"ts\"\\s*:\\s*\"([^\"]+)\"")

    fun sanitizeSourceUrl(rawUrl: String?): String? {
        val trimmed = rawUrl?.trim()?.takeIf { it.isNotEmpty() }
        val match = trimmed?.let { URL_SPLIT_REGEX.matchEntire(it) }
        val authorityRaw = match?.groupValues?.get(2)
        val host = authorityRaw?.let(::extractHost)?.lowercase()?.takeIf { it.isNotBlank() }
        return if (host == null) {
            null
        } else if (isStreamCdnHost(host)) {
            REDACTED_STREAM_URL
        } else {
            val scheme = match.groupValues[1].lowercase()
            val portSuffix = extractPortSuffix(authorityRaw)
            val path = match.groupValues[3]
            val sanitizedQuery = sanitizeQuery(match.groupValues[4].takeIf { it.isNotEmpty() })
            buildString {
                append(scheme)
                append("://")
                append(host)
                append(portSuffix)
                append(path)
                if (!sanitizedQuery.isNullOrEmpty()) {
                    append('?')
                    append(sanitizedQuery)
                }
            }.take(MAX_URL_CHARS)
        }
    }

    fun sanitizeMessage(
        rawMessage: String?,
        cause: Throwable? = null,
    ): String {
        val raw =
            buildString {
                val primary = rawMessage?.trim().orEmpty()
                if (primary.isNotEmpty()) append(primary)
                val causeText = deepestCauseSummary(cause)
                if (!causeText.isNullOrBlank() && !primary.contains(causeText, ignoreCase = true)) {
                    if (isNotEmpty()) append(" | ")
                    append(causeText)
                }
            }.ifBlank { "Unknown error" }

        val scrubbedLines =
            raw
                .replace("\r\n", "\n")
                .replace('\r', '\n')
                .lineSequence()
                .map { line ->
                    if (HEADER_LINE_REGEX.containsMatchIn(line)) {
                        REDACTED_HEADER
                    } else {
                        val noBearer = BEARER_REGEX.replace(line, "Bearer $REDACTED_VALUE")
                        val noSapisid = SAPISIDHASH_REGEX.replace(noBearer, "SAPISIDHASH $REDACTED_VALUE")
                        INLINE_URL_REGEX.replace(noSapisid) { match ->
                            sanitizeSourceUrl(match.value) ?: "<redacted-url>"
                        }
                    }
                }.filter { it.isNotBlank() }
                .take(MAX_MESSAGE_LINES)
                .joinToString("\n")

        return scrubbedLines.ifBlank { "Unknown error" }.take(MAX_MESSAGE_CHARS)
    }

    fun sanitizeMeta(meta: Map<String, String>): Map<String, String> {
        if (meta.isEmpty()) return emptyMap()
        val clean = linkedMapOf<String, String>()
        meta.entries
            .asSequence()
            .mapNotNull { (rawKey, rawValue) ->
                val key = rawKey.trim().take(MAX_META_KEY_CHARS)
                if (key.isEmpty()) {
                    null
                } else {
                    val lowerKey = key.lowercase()
                    val value =
                        if (SENSITIVE_META_FRAGMENTS.any { it in lowerKey }) {
                            REDACTED_VALUE
                        } else {
                            sanitizeMessage(rawValue).replace('\n', ' ').take(MAX_META_VALUE_CHARS)
                        }
                    value.takeIf { it.isNotEmpty() }?.let { key to it }
                }
            }.take(MAX_META_ENTRIES)
            .forEach { (key, value) -> clean[key] = value }
        return clean
    }

    fun toEntry(
        input: DiagnosticEventInput,
        environment: DiagnosticEnvironment,
        timestamp: Instant = Clock.System.now(),
    ): DiagnosticLogEntry {
        val resolvedType =
            input.errorType?.trim()?.takeIf { it.isNotEmpty() }
                ?: input.cause
                    ?.let { it::class.simpleName }
                    ?.takeIf { it.isNotEmpty() }
        return DiagnosticLogEntry(
            ts = timestamp.toString(),
            stage = input.stage,
            target = environment.target,
            versionName = environment.versionName,
            osInfo = environment.osInfo,
            arch = environment.arch,
            sourceUrl = sanitizeSourceUrl(input.sourceUrl),
            errorType = resolvedType?.take(MAX_ERROR_TYPE_CHARS),
            message = sanitizeMessage(input.message, input.cause),
            meta = sanitizeMeta(input.meta),
        )
    }

    fun encodeJsonLine(entry: DiagnosticLogEntry): String =
        buildString {
            append('{')
            appendStringField("ts", entry.ts, first = true)
            appendStringField("level", entry.level)
            appendStringField("stage", entry.stage.wireName)
            appendStringField("target", entry.target)
            appendStringField("versionName", entry.versionName)
            appendStringField("osInfo", entry.osInfo)
            appendStringField("arch", entry.arch)
            entry.sourceUrl?.let { appendStringField("sourceUrl", it) }
            entry.errorType?.let { appendStringField("errorType", it) }
            appendStringField("message", entry.message)
            if (entry.meta.isNotEmpty()) {
                append(",\"meta\":{")
                entry.meta.entries.forEachIndexed { index, (key, value) ->
                    if (index > 0) append(',')
                    appendEscapedJsonString(key)
                    append(':')
                    appendEscapedJsonString(value)
                }
                append('}')
            }
            append('}')
        }

    fun parseTimestampMillis(jsonLine: String): Long? {
        val match = TS_FIELD_REGEX.find(jsonLine) ?: return null
        return runCatching { Instant.parse(match.groupValues[1]).toEpochMilliseconds() }.getOrNull()
    }

    private fun sanitizeQuery(rawQuery: String?): String? {
        val query = rawQuery?.takeIf { it.isNotEmpty() } ?: return null
        return query
            .split('&')
            .filter { it.isNotEmpty() }
            .joinToString("&") { part ->
                val eqIndex = part.indexOf('=')
                val name = if (eqIndex >= 0) part.substring(0, eqIndex) else part
                val lowerName = name.lowercase()
                val isSensitive =
                    lowerName in SENSITIVE_QUERY_KEYS ||
                        lowerName.startsWith("x-amz-")
                if (isSensitive && eqIndex >= 0) {
                    "$name=$REDACTED_VALUE"
                } else {
                    part
                }
            }
    }

    private fun deepestCauseSummary(cause: Throwable?): String? {
        if (cause == null) return null
        val visited = mutableSetOf<Throwable>()
        var current: Throwable? = cause
        var lastMessage: String? = null
        while (current != null && visited.size < MAX_CAUSE_DEPTH && visited.add(current)) {
            val name = current::class.simpleName ?: "Throwable"
            val msg = current.message?.trim()
            if (!msg.isNullOrEmpty()) {
                lastMessage = "$name: $msg"
            } else if (lastMessage == null) {
                lastMessage = name
            }
            current = current.cause
        }
        return lastMessage
    }
}

private fun extractHost(authority: String): String? {
    val withoutUserInfo = authority.substringAfterLast('@')
    if (withoutUserInfo.isEmpty()) return null
    return if (withoutUserInfo.startsWith('[')) {
        val endBracket = withoutUserInfo.indexOf(']')
        if (endBracket > 0) withoutUserInfo.substring(0, endBracket + 1) else null
    } else {
        withoutUserInfo.substringBefore(':').takeIf { it.isNotBlank() }
    }
}

private fun extractPortSuffix(authority: String): String {
    val withoutUserInfo = authority.substringAfterLast('@')
    val colonIndex =
        if (withoutUserInfo.startsWith('[')) {
            val close = withoutUserInfo.indexOf(']')
            if (close >= 0 && close + 1 < withoutUserInfo.length && withoutUserInfo[close + 1] == ':') {
                close + 1
            } else {
                -1
            }
        } else {
            withoutUserInfo.indexOf(':')
        }
    if (colonIndex < 0) return ""
    val port = withoutUserInfo.substring(colonIndex + 1)
    return if (port.isNotEmpty() && port.all { it.isDigit() }) ":$port" else ""
}

private fun isStreamCdnHost(host: String): Boolean = host == "googlevideo.com" || host.endsWith(".googlevideo.com")

private fun StringBuilder.appendStringField(
    key: String,
    value: String,
    first: Boolean = false,
) {
    if (!first) append(',')
    appendEscapedJsonString(key)
    append(':')
    appendEscapedJsonString(value)
}

private fun StringBuilder.appendEscapedJsonString(value: String) {
    append('"')
    for (ch in value) {
        when (ch) {
            '"' -> append("\\\"")
            '\\' -> append("\\\\")
            '\b' -> append("\\b")
            '\u000C' -> append("\\f")
            '\n' -> append("\\n")
            '\r' -> append("\\r")
            '\t' -> append("\\t")
            else ->
                if (ch.code < 0x20) {
                    append("\\u")
                    append(ch.code.toString(16).padStart(4, '0'))
                } else {
                    append(ch)
                }
        }
    }
    append('"')
}
