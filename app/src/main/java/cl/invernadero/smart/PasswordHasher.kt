package cl.invernadero.smart

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

internal object PasswordHasher {
    const val MODERN = "PBKDF2WithHmacSHA256"
    const val LEGACY = "PBKDF2WithHmacSHA1"
    fun salt(): ByteArray = ByteArray(16).also { SecureRandom().nextBytes(it) }
    private fun iterations(algorithm: String): Int = when (algorithm) {
        MODERN -> 600_000
        LEGACY -> 1_300_000
        else -> throw IllegalArgumentException("Algoritmo desconocido")
    }
    fun derive(password: CharArray, salt: ByteArray, algorithm: String): ByteArray {
        val spec = PBEKeySpec(password, salt, iterations(algorithm), 256)
        return try { SecretKeyFactory.getInstance(algorithm).generateSecret(spec).encoded }
        finally { spec.clearPassword() }
    }
    fun matches(password: CharArray, salt: ByteArray, algorithm: String, expected: ByteArray): Boolean {
        val actual = derive(password, salt, algorithm)
        return try { MessageDigest.isEqual(actual, expected) } finally { actual.fill(0) }
    }
}
