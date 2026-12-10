package dev.yesandbox.ytmvault.scrobbler

/**
 * Pure-Kotlin Last.fm API 2.0 request signer (`api_sig = md5(sortedParams + apiSecret)`).
 */
object LastFmSignature {
    private val ignoredSignatureKeys = setOf("format", "callback")

    /**
     * Computes Last.fm `api_sig`:
     * 1. Exclude `format` and `callback`.
     * 2. Sort remaining parameter names lexicographically.
     * 3. Concatenate `key + value` pairs, append [apiSecret], and return lowercase MD5 hex.
     */
    fun signParams(
        params: Map<String, String>,
        apiSecret: String,
    ): String {
        val canonical =
            buildString {
                params
                    .filterKeys { it !in ignoredSignatureKeys }
                    .entries
                    .sortedBy { it.key }
                    .forEach { (key, value) ->
                        append(key)
                        append(value)
                    }
                append(apiSecret)
            }
        return md5Hex(canonical)
    }

    /**
     * Computes lowercase hexadecimal RFC 1321 MD5 digest of the UTF-8 representation of [input].
     */
    fun md5Hex(input: String): String = md5Hex(input.encodeToByteArray())

    /**
     * Computes lowercase hexadecimal RFC 1321 MD5 digest of [input].
     */
    @Suppress("MagicNumber")
    fun md5Hex(input: ByteArray): String {
        val padded = padMd5Input(input)
        val state = intArrayOf(0x67452301, 0xefcdab89.toInt(), 0x98badcfe.toInt(), 0x10325476)
        val block = IntArray(16)
        var offset = 0
        while (offset < padded.size) {
            for (j in 0 until 16) {
                val base = offset + j * 4
                block[j] =
                    (padded[base].toInt() and 0xFF) or
                    ((padded[base + 1].toInt() and 0xFF) shl 8) or
                    ((padded[base + 2].toInt() and 0xFF) shl 16) or
                    ((padded[base + 3].toInt() and 0xFF) shl 24)
            }
            processMd5Block(state, block)
            offset += 64
        }
        return buildString(32) {
            state.forEach { word -> appendLittleEndianHex(word) }
        }
    }

    @Suppress("MagicNumber")
    private fun padMd5Input(input: ByteArray): ByteArray {
        val bitLen = input.size.toLong() * 8L
        val padLen = ((56 - (input.size + 1) % 64) + 64) % 64
        val totalLen = input.size + 1 + padLen + 8
        val padded = ByteArray(totalLen)
        input.copyInto(padded)
        padded[input.size] = 0x80.toByte()
        for (i in 0 until 8) {
            padded[totalLen - 8 + i] = ((bitLen ushr (8 * i)) and 0xFFL).toByte()
        }
        return padded
    }

    @Suppress("MagicNumber")
    private fun processMd5Block(
        state: IntArray,
        block: IntArray,
    ) {
        var a = state[0]
        var b = state[1]
        var c = state[2]
        var d = state[3]
        for (i in 0 until 64) {
            val (f, g) = md5RoundStep(i, b, c, d)
            val temp = d
            d = c
            c = b
            b += (a + f + MD5_K[i] + block[g]).rotateLeft(MD5_S[i])
            a = temp
        }
        state[0] += a
        state[1] += b
        state[2] += c
        state[3] += d
    }

    @Suppress("MagicNumber")
    private fun md5RoundStep(
        i: Int,
        b: Int,
        c: Int,
        d: Int,
    ): Pair<Int, Int> =
        when (i) {
            in 0..15 -> ((b and c) or (b.inv() and d)) to i
            in 16..31 -> ((d and b) or (d.inv() and c)) to ((5 * i + 1) % 16)
            in 32..47 -> (b xor c xor d) to ((3 * i + 5) % 16)
            else -> (c xor (b or d.inv())) to ((7 * i) % 16)
        }

    @Suppress("MagicNumber")
    private fun StringBuilder.appendLittleEndianHex(value: Int) {
        for (byteIndex in 0 until 4) {
            val byteVal = (value ushr (byteIndex * 8)) and 0xFF
            append(HEX_CHARS[byteVal ushr 4])
            append(HEX_CHARS[byteVal and 0x0F])
        }
    }

    private const val HEX_CHARS = "0123456789abcdef"

    private val MD5_S =
        intArrayOf(
            7,
            12,
            17,
            22,
            7,
            12,
            17,
            22,
            7,
            12,
            17,
            22,
            7,
            12,
            17,
            22,
            5,
            9,
            14,
            20,
            5,
            9,
            14,
            20,
            5,
            9,
            14,
            20,
            5,
            9,
            14,
            20,
            4,
            11,
            16,
            23,
            4,
            11,
            16,
            23,
            4,
            11,
            16,
            23,
            4,
            11,
            16,
            23,
            6,
            10,
            15,
            21,
            6,
            10,
            15,
            21,
            6,
            10,
            15,
            21,
            6,
            10,
            15,
            21,
        )

    private val MD5_K =
        intArrayOf(
            0xd76aa478.toInt(),
            0xe8c7b756.toInt(),
            0x242070db,
            0xc1bdceee.toInt(),
            0xf57c0faf.toInt(),
            0x4787c62a,
            0xa8304613.toInt(),
            0xfd469501.toInt(),
            0x698098d8,
            0x8b44f7af.toInt(),
            0xffff5bb1.toInt(),
            0x895cd7be.toInt(),
            0x6b901122,
            0xfd987193.toInt(),
            0xa679438e.toInt(),
            0x49b40821,
            0xf61e2562.toInt(),
            0xc040b340.toInt(),
            0x265e5a51,
            0xe9b6c7aa.toInt(),
            0xd62f105d.toInt(),
            0x02441453,
            0xd8a1e681.toInt(),
            0xe7d3fbc8.toInt(),
            0x21e1cde6,
            0xc33707d6.toInt(),
            0xf4d50d87.toInt(),
            0x455a14ed,
            0xa9e3e905.toInt(),
            0xfcefa3f8.toInt(),
            0x676f02d9,
            0x8d2a4c8a.toInt(),
            0xfffa3942.toInt(),
            0x8771f681.toInt(),
            0x6d9d6122,
            0xfde5380c.toInt(),
            0xa4beea44.toInt(),
            0x4bdecfa9,
            0xf6bb4b60.toInt(),
            0xbebfbc70.toInt(),
            0x289b7ec6,
            0xeaa127fa.toInt(),
            0xd4ef3085.toInt(),
            0x04881d05,
            0xd9d4d039.toInt(),
            0xe6db99e5.toInt(),
            0x1fa27cf8,
            0xc4ac5665.toInt(),
            0xf4292244.toInt(),
            0x432aff97,
            0xab9423a7.toInt(),
            0xfc93a039.toInt(),
            0x655b59c3,
            0x8f0ccc92.toInt(),
            0xffeff47d.toInt(),
            0x85845dd1.toInt(),
            0x6fa87e4f,
            0xfe2ce6e0.toInt(),
            0xa3014314.toInt(),
            0x4e0811a1,
            0xf7537e82.toInt(),
            0xbd3af235.toInt(),
            0x2ad7d2bb,
            0xeb86d391.toInt(),
        )
}
