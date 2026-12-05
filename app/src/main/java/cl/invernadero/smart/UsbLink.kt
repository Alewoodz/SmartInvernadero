package cl.invernadero.smart
import android.hardware.usb.UsbManager
import com.hoho.android.usbserial.driver.UsbSerialProber
import com.hoho.android.usbserial.driver.UsbSerialPort

internal class UsbLink(private val manager: UsbManager) {
    fun driver() = UsbSerialProber.getDefaultProber().findAllDrivers(manager).firstOrNull { it.device.vendorId == 0x2341 || it.device.vendorId == 0x2A03 }
        ?: UsbSerialProber.getDefaultProber().findAllDrivers(manager).singleOrNull()
    fun read(key: String, nonce: String): Protocol.Batch {
        val driver = driver() ?: error("Conecta el Arduino mediante USB OTG")
        require(manager.hasPermission(driver.device)) { "Autoriza el acceso USB" }
        val conn = manager.openDevice(driver.device) ?: error("USB no disponible")
        val port = driver.ports.first()
        try {
            port.open(conn); port.setParameters(9600, 8, UsbSerialPort.STOPBITS_1, UsbSerialPort.PARITY_NONE)
            port.setDTR(true); port.setRTS(true)
            // No se usa 1200 baud: evita activar el bootloader del UNO R4.
            val command = "GET $nonce ${Protocol.request(key, nonce)}\n".toByteArray()
            port.write(command, 1500)
            val end = System.nanoTime() + 15_000_000_000L
            val buffer = ByteArray(1024); val line = StringBuilder()
            while (System.nanoTime() < end) {
                val count = port.read(buffer, 350)
                for (i in 0 until count) {
                    val c = (buffer[i].toInt() and 255).toChar()
                    if (c == '\n') {
                        val text = line.toString().trim(); line.setLength(0)
                        if (text.startsWith("DATA ")) return ArduinoHttp.decode(key, nonce, text)
                        if (text.startsWith("DENIED")) error("Clave de enlace incorrecta")
                    } else if (line.length < 10000) line.append(c) else line.setLength(0)
                }
            }
            error("Sin respuesta serial: comprueba el sketch y USB OTG")
        } finally { try { port.close() } catch (_: Exception) {}; conn.close() }
    }
}
