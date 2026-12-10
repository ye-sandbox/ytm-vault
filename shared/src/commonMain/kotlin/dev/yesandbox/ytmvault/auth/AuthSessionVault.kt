package dev.yesandbox.ytmvault.auth

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlin.time.Clock

/**
 * Captured YouTube Music browser session cookies and account routing headers.
 */
@Serializable
data class YouTubeAuthSession(
    val sapisid: String,
    val secure3pApisid: String? = null,
    val hsid: String? = null,
    val ssid: String? = null,
    val apisid: String? = null,
    val sid: String? = null,
    val authUser: String = "0",
    val pageId: String? = null,
    val updatedAtIso: String,
) {
    /**
     * Formats non-blank cookies into a single HTTP `Cookie` header value.
     */
    fun cookieHeader(): String =
        buildList {
            if (sapisid.isNotBlank()) add("SAPISID=$sapisid")
            if (!secure3pApisid.isNullOrBlank()) add("__Secure-3PAPISID=$secure3pApisid")
            if (!hsid.isNullOrBlank()) add("HSID=$hsid")
            if (!ssid.isNullOrBlank()) add("SSID=$ssid")
            if (!apisid.isNullOrBlank()) add("APISID=$apisid")
            if (!sid.isNullOrBlank()) add("SID=$sid")
        }.joinToString(separator = "; ")

    /**
     * Returns the primary secret used for `SAPISIDHASH` computation.
     */
    fun signingSecret(): String? = sapisid.ifBlank { secure3pApisid.orEmpty() }.ifBlank { null }

    /**
     * True when at least one `SAPISID` signing cookie is present.
     */
    fun hasRequiredCookies(): Boolean = signingSecret() != null

    companion object {
        /**
         * Parses a raw HTTP `Cookie` header string into a [YouTubeAuthSession], or returns
         * `null` if neither `SAPISID` nor `__Secure-3PAPISID` is present.
         */
        fun parseFromCookieHeader(
            cookieHeader: String,
            authUser: String = "0",
            pageId: String? = null,
            updatedAtIso: String = Clock.System.now().toString(),
        ): YouTubeAuthSession? {
            val cookies =
                cookieHeader
                    .split(';')
                    .mapNotNull { entry ->
                        val idx = entry.indexOf('=')
                        if (idx <= 0) {
                            null
                        } else {
                            val key = entry.substring(0, idx).trim()
                            val value = entry.substring(idx + 1).trim()
                            if (key.isEmpty() || value.isEmpty()) null else key to value
                        }
                    }.toMap()

            val sapisid = cookies["SAPISID"].orEmpty()
            val secure3p = cookies["__Secure-3PAPISID"]
            if (sapisid.isBlank() && secure3p.isNullOrBlank()) {
                return null
            }

            return YouTubeAuthSession(
                sapisid = sapisid.ifBlank { secure3p.orEmpty() },
                secure3pApisid = secure3p,
                hsid = cookies["HSID"],
                ssid = cookies["SSID"],
                apisid = cookies["APISID"],
                sid = cookies["SID"],
                authUser = authUser.ifBlank { "0" },
                pageId = pageId?.takeIf { it.isNotBlank() },
                updatedAtIso = updatedAtIso,
            )
        }
    }
}

/**
 * Pure-Kotlin `SAPISIDHASH` header signer for authenticated YouTube InnerTube requests.
 */
object SapisidHashSigner {
    const val DEFAULT_YTM_ORIGIN: String = "https://music.youtube.com"

    /**
     * Computes `SAPISIDHASH <epochSeconds>_<sha1(epochSeconds + " " + sapisid + " " + origin)>`.
     */
    fun sign(
        sapisid: String,
        origin: String = DEFAULT_YTM_ORIGIN,
        epochSeconds: Long,
    ): String = "SAPISIDHASH ${computeToken(sapisid, origin, epochSeconds)}"

    /**
     * Builds the full `Authorization` header value for [session], including `SAPISID3PHASH`
     * when `__Secure-3PAPISID` is also present.
     */
    fun buildAuthorizationHeader(
        session: YouTubeAuthSession,
        origin: String = DEFAULT_YTM_ORIGIN,
        epochSeconds: Long,
    ): String? {
        val primary = session.signingSecret() ?: return null
        val parts =
            buildList {
                add("SAPISIDHASH ${computeToken(primary, origin, epochSeconds)}")
                val secure3p = session.secure3pApisid?.takeIf { it.isNotBlank() }
                if (secure3p != null) {
                    add("SAPISID3PHASH ${computeToken(secure3p, origin, epochSeconds)}")
                }
            }
        return parts.joinToString(separator = " ")
    }

    private fun computeToken(
        secret: String,
        origin: String,
        epochSeconds: Long,
    ): String {
        val payload = "$epochSeconds $secret $origin".encodeToByteArray()
        return "${epochSeconds}_${sha1Hex(payload)}"
    }

    /**
     * Pure-Kotlin FIPS 180-4 SHA-1 digest returning lowercase 40-char hex.
     */
    @Suppress("MagicNumber")
    internal fun sha1Hex(input: ByteArray): String {
        val bitLen = input.size.toLong() * 8L
        val paddedLen = ((input.size + 9 + 63) / 64) * 64
        val padded = ByteArray(paddedLen)
        input.copyInto(padded)
        padded[input.size] = 0x80.toByte()
        for (i in 0 until 8) {
            padded[paddedLen - 1 - i] = ((bitLen ushr (i * 8)) and 0xFF).toByte()
        }

        var h0 = 0x67452301
        var h1 = 0xEFCDAB89.toInt()
        var h2 = 0x98BADCFE.toInt()
        var h3 = 0x10325476
        var h4 = 0xC3D2E1F0.toInt()

        val w = IntArray(80)
        var offset = 0
        while (offset < paddedLen) {
            for (i in 0 until 16) {
                val base = offset + i * 4
                w[i] =
                    ((padded[base].toInt() and 0xFF) shl 24) or
                    ((padded[base + 1].toInt() and 0xFF) shl 16) or
                    ((padded[base + 2].toInt() and 0xFF) shl 8) or
                    (padded[base + 3].toInt() and 0xFF)
            }
            for (i in 16 until 80) {
                w[i] = (w[i - 3] xor w[i - 8] xor w[i - 14] xor w[i - 16]).rotateLeft(1)
            }

            var a = h0
            var b = h1
            var c = h2
            var d = h3
            var e = h4

            for (i in 0 until 80) {
                val (f, k) =
                    when (i) {
                        in 0..19 -> ((b and c) or (b.inv() and d)) to 0x5A827999
                        in 20..39 -> (b xor c xor d) to 0x6ED9EBA1
                        in 40..59 -> ((b and c) or (b and d) or (c and d)) to 0x8F1BBCDC.toInt()
                        else -> (b xor c xor d) to 0xCA62C1D6.toInt()
                    }
                val temp = a.rotateLeft(5) + f + e + k + w[i]
                e = d
                d = c
                c = b.rotateLeft(30)
                b = a
                a = temp
            }

            h0 += a
            h1 += b
            h2 += c
            h3 += d
            h4 += e
            offset += 64
        }

        return listOf(h0, h1, h2, h3, h4).joinToString(separator = "") { word ->
            word.toUInt().toString(16).padStart(8, '0')
        }
    }
}

/**
 * Persistence contract for [YouTubeAuthSession] backed by OS secure storage.
 */
interface AuthSessionStore {
    suspend fun load(): YouTubeAuthSession?

    suspend fun save(session: YouTubeAuthSession)

    suspend fun clear()
}

/**
 * In-memory [AuthSessionStore] for hermetic unit tests.
 */
class InMemoryAuthSessionStore(
    initialSession: YouTubeAuthSession? = null,
) : AuthSessionStore {
    private val mutex = Mutex()
    private var session: YouTubeAuthSession? = initialSession

    override suspend fun load(): YouTubeAuthSession? = mutex.withLock { session }

    override suspend fun save(session: YouTubeAuthSession) {
        mutex.withLock {
            this.session = session
        }
    }

    override suspend fun clear() {
        mutex.withLock {
            session = null
        }
    }
}

/**
 * Platform-specific secure [AuthSessionStore] (Android KeyStore / Desktop Keychain).
 */
expect class PlatformAuthSessionStore : AuthSessionStore {
    override suspend fun load(): YouTubeAuthSession?

    override suspend fun save(session: YouTubeAuthSession)

    override suspend fun clear()
}

/**
 * Manages the user's YouTube Music auth session and builds `SAPISIDHASH` request headers.
 */
class AuthSessionVault(
    private val store: AuthSessionStore,
    private val epochSecondsProvider: () -> Long = { Clock.System.now().epochSeconds },
    private val isoNowProvider: () -> String = { Clock.System.now().toString() },
) {
    /**
     * Returns the stored session, if any.
     */
    suspend fun currentSession(): YouTubeAuthSession? = store.load()

    /**
     * Returns `true` when a valid session with signing cookies is stored.
     */
    suspend fun isAuthenticated(): Boolean = store.load()?.hasRequiredCookies() == true

    /**
     * Persists [session] into secure storage.
     */
    suspend fun saveSession(session: YouTubeAuthSession) {
        require(session.hasRequiredCookies()) {
            "YouTubeAuthSession requires SAPISID or __Secure-3PAPISID"
        }
        store.save(session)
    }

    /**
     * Parses [cookieHeader] and persists the resulting session if valid; returns `null` otherwise.
     */
    suspend fun saveFromCookieHeader(
        cookieHeader: String,
        authUser: String = "0",
        pageId: String? = null,
    ): YouTubeAuthSession? {
        val parsed =
            YouTubeAuthSession.parseFromCookieHeader(
                cookieHeader = cookieHeader,
                authUser = authUser,
                pageId = pageId,
                updatedAtIso = isoNowProvider(),
            ) ?: return null
        store.save(parsed)
        return parsed
    }

    /**
     * Clears any stored session from secure storage.
     */
    suspend fun clearSession() {
        store.clear()
    }

    /**
     * Builds authenticated HTTP headers (`Cookie`, `Authorization`, `X-Origin`, `X-Goog-AuthUser`,
     * and optional `X-Goog-PageId`) for [origin], or an empty map when unauthenticated.
     */
    suspend fun buildAuthHeaders(origin: String = SapisidHashSigner.DEFAULT_YTM_ORIGIN): Map<String, String> {
        val session = store.load()
        val authHeader =
            session?.let {
                SapisidHashSigner.buildAuthorizationHeader(
                    session = it,
                    origin = origin,
                    epochSeconds = epochSecondsProvider(),
                )
            }

        return if (session == null || authHeader == null) {
            emptyMap()
        } else {
            buildMap {
                put("Cookie", session.cookieHeader())
                put("Authorization", authHeader)
                put("X-Origin", origin)
                put("Origin", origin)
                put("X-Goog-AuthUser", session.authUser.ifBlank { "0" })
                session.pageId?.takeIf { it.isNotBlank() }?.let { put("X-Goog-PageId", it) }
            }
        }
    }
}
