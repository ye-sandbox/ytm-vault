package dev.yesandbox.ytmvault.diagnostics

import kotlin.time.Clock

/**
 * Formats a copyable diagnostics bundle combining environment info with recent local JSONL error entries.
 */
fun buildDiagnosticsClipboardPayload(
    environment: DiagnosticEnvironment?,
    recentJsonlLines: List<String>,
): String {
    val header =
        if (environment != null) {
            listOf(
                "ytm-vault diagnostics",
                "target: ${environment.target}",
                "version: ${environment.versionName}",
                "os: ${environment.osInfo}",
                "arch: ${environment.arch}",
            ).joinToString("\n")
        } else {
            "ytm-vault diagnostics"
        }
    if (recentJsonlLines.isEmpty()) return header
    return buildString {
        append(header)
        append("\n\nerrors (jsonl, local):\n")
        append(recentJsonlLines.joinToString("\n"))
    }
}

fun diagnosticsExportFilename(
    dateIso: String =
        Clock.System
            .now()
            .toString()
            .substringBefore('T'),
): String = "ytm-vault-diagnostics-$dateIso.jsonl"
