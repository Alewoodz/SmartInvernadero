package cl.invernadero.smart
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
fun main() {
    val key = "testkey12345678901234567890123456"
    val n = "0123456789abcdef0123456789abcdef"
    val p = "0123456789abcdef|OK|1,650,240,20;2,660,241,0"
    check(Protocol.sign("key", "The quick brown fox jumps over the lazy dog") == "f7bc83f430538424b13298e6aa6fb143ef4d59a14946175997479dbc2d1a3cd8")
    val sig = Protocol.sign(key, "DATA|$n|$p")
    check(Protocol.verify(key, n, p, sig).samples.last().h == 66.0)
    check(runCatching { Protocol.verify(key,n,p.replace("660","990"),sig) }.isFailure)
    check(runCatching { Protocol.verify(key,Protocol.nonce(),p,sig) }.isFailure)
    val empty="0123456789abcdef|ERROR|"
    check(Protocol.verify(key,n,empty,Protocol.sign(key,"DATA|$n|$empty")).samples.isEmpty())
    check(ArduinoHttp.normalizeIp("192.168.1.001") == "192.168.1.1")
    check(ArduinoHttp.normalizeIp("192.168.1.256") == null)
    val server=HttpServer.create(InetSocketAddress("127.0.0.1",0),0)
    server.createContext("/datos") { ex ->
        val query=ex.requestURI.rawQuery
        val valid=query=="n=$n&s=${Protocol.request(key,n)}"
        val body=(if(valid) "DATA $p $sig" else "DENIED").toByteArray()
        ex.sendResponseHeaders(if(valid)200 else 403,body.size.toLong()); ex.responseBody.use { it.write(body) }
    }
    server.start()
    try {
        val r=ArduinoHttp.read("127.0.0.1",n,Protocol.request(key,n),server.address.port)
        check(r.code==200 && ArduinoHttp.decode(key,n,r.body).samples.size==2)
        check(ArduinoHttp.read("127.0.0.1",n,"0".repeat(64),server.address.port).code==403)
    } finally { server.stop(0) }
    println("OK: HMAC conocido, integridad, nonce, error sensor, IPv4, HTTP autenticado y rechazo")
}
