package dev.yesandbox.ytmvault.util

import kotlin.random.Random

/**
 * Generates RFC 9562 UUIDv7 identifiers and UTC RFC 3339 timestamps.
 */
object VaultIds {
    private const val HEX_CHARS = "0123456789abcdef"
    private val HYPHEN_INDICES = setOf(4, 6, 8, 10)

    /**
     * Generates a time-ordered UUIDv7 string using [timestampMillis] and random entropy.
     */
    fun newUuidV7(
        timestampMillis: Long,
        random: Random = Random.Default,
    ): String {
        val bytes = ByteArray(16)
        random.nextBytes(bytes)

        // 48-bit big-endian Unix epoch millisecond timestamp
        bytes[0] = ((timestampMillis ushr 40) and 0xFF).toByte()
        bytes[1] = ((timestampMillis ushr 32) and 0xFF).toByte()
        bytes[2] = ((timestampMillis ushr 24) and 0xFF).toByte()
        bytes[3] = ((timestampMillis ushr 16) and 0xFF).toByte()
        bytes[4] = ((timestampMillis ushr 8) and 0xFF).toByte()
        bytes[5] = (timestampMillis and 0xFF).toByte()

        // Version 7 (0111) and RFC 9562 variant (10xx)
        bytes[6] = ((bytes[6].toInt() and 0x0F) or 0x70).toByte()
        bytes[8] = ((bytes[8].toInt() and 0x3F) or 0x80).toByte()

        return buildString(36) {
            bytes.forEachIndexed { index, byte ->
                if (index in HYPHEN_INDICES) {
                    append('-')
                }
                val unsigned = byte.toInt() and 0xFF
                append(HEX_CHARS[unsigned ushr 4])
                append(HEX_CHARS[unsigned and 0x0F])
            }
        }
    }
}
