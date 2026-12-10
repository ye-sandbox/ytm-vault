package dev.yesandbox.ytmvault

import dev.yesandbox.ytmvault.scrobbler.LastFmSignature
import kotlin.test.Test
import kotlin.test.assertEquals

class LastFmSignatureTest {
    @Test
    fun md5HexMatchesRfc1321Vectors() {
        assertEquals("d41d8cd98f00b204e9800998ecf8427e", LastFmSignature.md5Hex(""))
        assertEquals("900150983cd24fb0d6963f7d28e17f72", LastFmSignature.md5Hex("abc"))
        assertEquals("f96b697d7cb7938d525a2f31aaf161d0", LastFmSignature.md5Hex("message digest"))
    }

    @Test
    fun signParamsSortsKeysExcludesFormatAndCallbackAndAppendsSecret() {
        val params =
            mapOf(
                "method" to "auth.getSession",
                "api_key" to "myapikey",
                "token" to "mytoken",
                "format" to "json",
                "callback" to "https://example.com/cb",
            )
        val expectedCanonical = "api_keymyapikeymethodauth.getSessiontokenmytokenmysecret"
        assertEquals(
            LastFmSignature.md5Hex(expectedCanonical),
            LastFmSignature.signParams(params, "mysecret"),
        )
    }
}
