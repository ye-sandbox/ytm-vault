package dev.yesandbox.ytmvault.auth

/**
 * Outcome of an interactive YouTube Music login flow.
 */
sealed interface YouTubeLoginResult {
    data class Success(
        val session: YouTubeAuthSession,
    ) : YouTubeLoginResult

    data object Cancelled : YouTubeLoginResult

    data class Error(
        val message: String,
    ) : YouTubeLoginResult
}
