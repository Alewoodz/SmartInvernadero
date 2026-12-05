package cl.invernadero.smart
import java.net.HttpURLConnection
import java.net.URI
import java.net.Proxy

internal object ArduinoHttp {
    data class Response(val code: Int, val body: String)
    fun normalizeIp(raw: String): String? {
        val parts = raw.trim().split('.')
        if (parts.size != 4 || parts.any { p -> p.isEmpty() || p.any { it !in '0'..'9' } || (p.toIntOrNull() ?: -1) !in 0..255 }) return null
        return parts.joinToString(".") { it.toInt().toString() }
    }
    fun read(host: String, nonce: String, signature: String, port: Int = 8080): Response {
        val ip = requireNotNull(normalizeIp(host))
        require(nonce.matches(Regex("[0-9a-f]{32}")) && signature.matches(Regex("[0-9a-f]{64}")))
        val c = URI("http://$ip:$port/datos?n=$nonce&s=$signature").toURL().openConnection(Proxy.NO_PROXY) as HttpURLConnection
        try {
            c.connectTimeout = 3500; c.readTimeout = 4000; c.instanceFollowRedirects = false; c.useCaches = false
            c.setRequestProperty("Accept", "text/plain")
            val code = c.responseCode
            val stream = if (code in 200..299) c.inputStream else c.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { reader ->
                val out = StringBuilder(); val chars = CharArray(1024)
                while (true) { val n = reader.read(chars); if (n < 0) break; out.append(chars, 0, n); require(out.length <= 10000) }
                out.toString()
            } ?: ""
            return Response(code, body)
        } finally { c.disconnect() }
    }
    fun decode(key: String, nonce: String, body: String): Protocol.Batch {
        val parts = body.trim().split(' '); require(parts.size == 3 && parts[0] == "DATA") {z}
        return Protocol.verify(key, nonce, parts[1], parts[2])
    }
}
