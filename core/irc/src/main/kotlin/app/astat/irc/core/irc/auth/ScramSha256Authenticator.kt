package app.astat.irc.core.irc.auth

import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * RFC 5802 / RFC 7677 SCRAM-SHA-256 SASL state machine for IRCv3.
 */
class ScramSha256Authenticator(
    private val username: String,
    private val password: String,
    private val clientNonce: String = generateNonce(),
) {
    private var clientFirstBare: String = ""
    private var expectedServerSignatureBase64: String? = null

    fun buildClientFirstMessage(): String {
        val cleanUser = username.replace("=", "=3D").replace(",", "=2C")
        clientFirstBare = "n=$cleanUser,r=$clientNonce"
        return "n,,$clientFirstBare"
    }

    fun processServerFirstAndBuildClientFinal(serverFirstMessage: String): String {
        val attrs = parseAttributes(serverFirstMessage)
        val serverNonce = attrs["r"] ?: error("SCRAM server-first missing nonce")
        val saltBase64 = attrs["s"] ?: error("SCRAM server-first missing salt")
        val iterations = attrs["i"]?.toIntOrNull() ?: error("SCRAM server-first missing iterations")

        require(serverNonce.startsWith(clientNonce)) {
            "SCRAM server nonce does not echo client nonce"
        }
        require(iterations in 4096..1_000_000) {
            "SCRAM iteration count out of safe bounds: $iterations"
        }

        val saltBytes = Base64.getDecoder().decode(saltBase64)
        val saltedPassword = hi(password.toByteArray(StandardCharsets.UTF_8), saltBytes, iterations)
        val clientKey = hmacSha256(saltedPassword, "Client Key".toByteArray(StandardCharsets.UTF_8))
        val storedKey = sha256(clientKey)

        val clientFinalWithoutProof = "c=biws,r=$serverNonce"
        val authMessage = "$clientFirstBare,$serverFirstMessage,$clientFinalWithoutProof"
        val authBytes = authMessage.toByteArray(StandardCharsets.UTF_8)

        val clientSignature = hmacSha256(storedKey, authBytes)
        val clientProof = ByteArray(clientKey.size) { i ->
            (clientKey[i].toInt() xor clientSignature[i].toInt()).toByte()
        }

        val serverKey = hmacSha256(saltedPassword, "Server Key".toByteArray(StandardCharsets.UTF_8))
        val serverSignature = hmacSha256(serverKey, authBytes)
        expectedServerSignatureBase64 = Base64.getEncoder().encodeToString(serverSignature)

        val proofBase64 = Base64.getEncoder().encodeToString(clientProof)
        return "$clientFinalWithoutProof,p=$proofBase64"
    }

    fun verifyServerFinal(serverFinalMessage: String): Boolean {
        val attrs = parseAttributes(serverFinalMessage)
        if (attrs.containsKey("e")) return false
        val actual = attrs["v"] ?: return false
        val expected = expectedServerSignatureBase64 ?: return false
        return MessageDigest.isEqual(
            actual.toByteArray(StandardCharsets.UTF_8),
            expected.toByteArray(StandardCharsets.UTF_8),
        )
    }

    private fun parseAttributes(message: String): Map<String, String> =
        message.split(',')
            .mapNotNull { token ->
                val eq = token.indexOf('=')
                if (eq <= 0) null else token.substring(0, eq) to token.substring(eq + 1)
            }
            .toMap()

    companion object {
        private fun generateNonce(): String {
            val bytes = ByteArray(18)
            SecureRandom().nextBytes(bytes)
            return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
        }

        private fun sha256(input: ByteArray): ByteArray =
            MessageDigest.getInstance("SHA-256").digest(input)

        private fun hmacSha256(key: ByteArray, data: ByteArray): ByteArray {
            val mac = Mac.getInstance("HmacSHA256")
            mac.init(SecretKeySpec(key, "HmacSHA256"))
            return mac.doFinal(data)
        }

        private fun hi(password: ByteArray, salt: ByteArray, iterations: Int): ByteArray {
            val saltWithOne = ByteArray(salt.size + 4).apply {
                System.arraycopy(salt, 0, this, 0, salt.size)
                this[salt.size + 3] = 1
            }
            var u = hmacSha256(password, saltWithOne)
            val result = u.copyOf()
            for (i in 2..iterations) {
                u = hmacSha256(password, u)
                for (j in result.indices) {
                    result[j] = (result[j].toInt() xor u[j].toInt()).toByte()
                }
            }
            return result
        }
    }
}
