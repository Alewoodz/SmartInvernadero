package cl.invernadero.smart

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

internal object Protocol {
    data class Sample(val boot: String, val id: Long, val h: Double, val t: Double, val age: Long)
    data class Batch(val status: String, val samples: List<Sample>)
    private fun ByteArray.hex() = joinToString("") { "%02x".format(it.toInt() and 255) }
    fun validKey(key: String) = key.length in 24..64 && key.all { it in 'a'..'z' || it in 'A'..'Z' || it in '0'..'9' }
    fun nonce() = ByteArray(16).also { SecureRandom().nextBytes(it) }.hex()
    fun sign(key: String, message: String): String = Mac.getInstance("HmacSHA256").apply {
        init(SecretKeySpec(key.toByteArray(Charsets.US_ASCII), "HmacSHA256"))
    }.doFinal(message.toByteArray(Charsets.US_ASCII)).hex()
    fun request(key: String, nonce: String) = sign(key, "GET|$nonce")
    fun verify(key: String, nonce: String, payload: String, signature: String): Batch {
        require(payload.length <= 9000 && signature.matches(Regex("[0-9a-f]{64}"))) { "Respuesta inválida" }
        require(MessageDigest.isEqual(sign(key, "DATA|$nonce|$payload").toByteArray(), signature.toByteArray())) { "Firma inválida: revisa la clave o integridad" }
        val p = payload.split('|'); require(p.size == 3 && p[0].matches(Regex("[0-9a-f]{8,24}")) && p[1] in listOf("OK", "ERROR"))
        val samples = if (p[2].isEmpty()) emptyList() else p[2].split(';').map { line ->
            val v = line.split(','); require(v.size == 4)
            val id = v[0].toLong(); val h = v[1].toInt(); val t = v[2].toInt(); val age = v[3].toLong()
            require(id > 0 && h in 0..1000 && t in -400..1000 && age in 0..4294967295L)
            Sample(p[0], id, h / 10.0, t / 10.0, age)
        }
        require(samples.size <= 120 && samples.zipWithNext().all { (a,b) -> a.id < b.id })
        return Batch(p[1], samples)
    }
}
