package dev.yesandbox.ytmvault.ui

import dev.yesandbox.ytmvault.diagnostics.DiagnosticEnvironment
import dev.yesandbox.ytmvault.diagnostics.DiagnosticEventInput
import dev.yesandbox.ytmvault.diagnostics.DiagnosticLogger
import dev.yesandbox.ytmvault.diagnostics.DiagnosticStage
import dev.yesandbox.ytmvault.diagnostics.buildDiagnosticsClipboardPayload
import dev.yesandbox.ytmvault.diagnostics.diagnosticsExportFilename
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/**
 * Coordinates local diagnostics capture, export, and clearing for [VaultViewModel].
 */
internal class VaultDiagnosticsCoordinator(
    private val uiState: MutableStateFlow<VaultUiState>,
    private val diagnosticLogger: DiagnosticLogger,
    private val diagnosticEnvironment: DiagnosticEnvironment?,
) {
    fun refreshCount() {
        uiState.update { it.copy(diagnosticEntryCount = diagnosticLogger.entryCount()) }
    }

    fun buildClipboardText(): String =
        buildDiagnosticsClipboardPayload(
            environment = diagnosticEnvironment,
            recentJsonlLines = diagnosticLogger.readRecentLines(),
        )

    fun exportJsonl() {
        val fileName = diagnosticsExportFilename()
        diagnosticLogger
            .exportJsonl(fileName)
            .onSuccess { path ->
                uiState.update {
                    it.copy(
                        diagnosticEntryCount = diagnosticLogger.entryCount(),
                        diagnosticsStatusMessage = "Exported diagnostics to $path",
                    )
                }
            }.onFailure { error ->
                uiState.update {
                    it.copy(diagnosticsStatusMessage = error.message ?: "Diagnostics export failed.")
                }
            }
    }

    fun clear() {
        diagnosticLogger.clear()
        uiState.update {
            it.copy(
                diagnosticEntryCount = 0,
                diagnosticsStatusMessage = "Local diagnostic logs cleared.",
            )
        }
    }

    fun recordError(
        stage: DiagnosticStage,
        sourceUrl: String? = null,
        error: Throwable,
        meta: Map<String, String> = emptyMap(),
    ) {
        diagnosticLogger.recordError(
            DiagnosticEventInput(
                stage = stage,
                sourceUrl = sourceUrl,
                errorType = error::class.simpleName,
                message = error.message,
                cause = error,
                meta = meta,
            ),
        )
        uiState.update { it.copy(diagnosticEntryCount = diagnosticLogger.entryCount()) }
    }
}
