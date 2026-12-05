package cl.invernadero.smart

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.graphics.Color
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.content.Context
import android.content.Intent
import android.app.PendingIntent
import android.hardware.usb.UsbManager
import android.os.SystemClock
import android.view.View
import android.view.Gravity
import android.view.inputmethod.InputMethodManager
import android.text.InputType
import android.util.Patterns
import android.widget.*
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val green = Color.rgb(23, 104, 73)
    private val ink = Color.rgb(25, 49, 40)
    private val muted = Color.rgb(91, 111, 101)
    private val blue = Color.rgb(28, 110, 165)
    private val bg = Color.rgb(241, 246, 242)
    private val ui = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor()
    private lateinit var accounts: LocalAccounts
    private var currentUser: LocalAccounts.User? = null
    private var authGeneration = 0
    private var destroyed = false
    private lateinit var ip: EditText
    private lateinit var status: TextView
    private lateinit var humidity: TextView
    private lateinit var temperature: TextView
    private lateinit var updated: TextView
    private lateinit var connect: Button
    private lateinit var chart: SensorChart
    private lateinit var history: TextView
    private var active = false
    private var enabled = false
    private var generation = 0
    private var host = ""
    private lateinit var linkKey: EditText
    private lateinit var syncStatus: TextView
    private lateinit var storage: HistoryStore
    private lateinit var usb: UsbLink
    private lateinit var usbManager: UsbManager
    private var serialMode = false
    private var secret = ""
    private var delayMs = 5000L
    private var failures = 0
    private var lastSync = 0L
    private var syncPending = false
    private var lastKey = ""
    private val readings = mutableListOf<Float>()
    private val temperatures = mutableListOf<Float>()
    private lateinit var temperatureChart: SensorChart
    private var foreground = false
    private val entries = mutableListOf<String>()
    private val next = Runnable { request() }

    private fun dp(n: Int): Int = (n * resources.displayMetrics.density + .5f).toInt()
    private fun rounded(color: Int, radius: Int = 18): GradientDrawable = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat()
    }
    private fun label(s: String, size: Float, color: Int = ink, bold: Boolean = false): TextView = TextView(this).apply {
        text = s; textSize = size; setTextColor(color)
        if (bold) setTypeface(Typeface.DEFAULT, Typeface.BOLD)
    }
    private fun col(): LinearLayout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    private fun add(parent: LinearLayout, view: View, top: Int = 0) {
        parent.addView(view, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(top) })
    }
    private fun panel(parent: LinearLayout, top: Int = 12): LinearLayout = col().also {
        it.background = rounded(Color.WHITE); it.setPadding(dp(18), dp(16), dp(18), dp(16)); add(parent, it, top)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        accounts = LocalAccounts(this)
        usbManager = getSystemService(USB_SERVICE) as UsbManager
        usb = UsbLink(usbManager)

        showAuth(false)
    }

    private fun authInput(hintText: String, type: Int): EditText = EditText(this).apply {
        hint = hintText; textSize = 16f; setSingleLine(true); inputType = type
        setPadding(dp(12), dp(12), dp(12), dp(12)); background = rounded(bg, 10)
        if (android.os.Build.VERSION.SDK_INT >= 26) importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO
    }
    private fun actionButton(title: String, primary: Boolean = true, action: () -> Unit): Button = Button(this).apply {
        text = title; isAllCaps = false; minHeight = dp(48)
        setTextColor(if (primary) Color.WHITE else green)
        background = rounded(if (primary) green else bg, 12)
        setOnClickListener { action() }
    }
    private fun showAuth(register: Boolean, initialEmail: String = "", notice: String = "") {
        val page = ++authGeneration
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        val scroll = ScrollView(this).apply { isFillViewport = true; setBackgroundColor(bg) }
        val root = col().apply { setPadding(dp(24), dp(32), dp(24), dp(28)); isFocusableInTouchMode = true }
        scroll.addView(root); setContentView(scroll)
        add(root, label("SMART  /  IOT", 12f, green, true))
        add(root, label("Smart Invernadero", 30f, ink, true), 6)
        add(root, label("Monitoreo ambiental · Arduino UNO R4 WiFi", 14f, muted), 4)
        val form = panel(root, 28)
        add(form, label(if (register) "Crear cuenta" else "Iniciar sesión", 24f, ink, true))
        add(form, label(if (register) "Registra tu perfil en este dispositivo." else "Ingresa a tu monitor ambiental.", 14f, muted), 6)
        val name = authInput("Nombre", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PERSON_NAME)
        if (register) { add(form, label("Nombre", 13f, muted, true), 18); add(form, name, 6) }
        val email = authInput("correo@ejemplo.com", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS)
        email.setText(initialEmail)
        add(form, label("Correo electrónico", 13f, muted, true), 16); add(form, email, 6)
        val passType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        val password = authInput("Contraseña", passType)
        add(form, label("Contraseña", 13f, muted, true), 14); add(form, password, 6)
        val confirmation = authInput("Repite tu contraseña", passType)
        if (register) {
            add(form, label("Mínimo 8 caracteres", 12f, muted), 5)
            add(form, label("Confirmar contraseña", 13f, muted, true), 14); add(form, confirmation, 6)
        }
        val message = label(notice, 13f, green); add(form, message, 12)
        val submit = actionButton(if (register) "Crear cuenta" else "Iniciar sesión") {}
        val switch = actionButton(if (register) "Ya tengo cuenta" else "Crear una cuenta", false) {
            showAuth(!register, email.text.toString().trim())
        }
        add(form, submit, 8); add(form, switch, 8)
        add(root, label("Cuenta local: tus datos de acceso permanecen en este dispositivo. No se sincronizan por Internet.", 12f, muted), 18)
        fun showMessage(text: String, success: Boolean = false) {
            message.text = text; message.setTextColor(if (success) green else Color.rgb(170, 63, 37))
        }
        submit.setOnClickListener {
            val userName = name.text.toString().trim()
            val mail = email.text.toString().trim()
            val secret = password.text.toString()
            if (register && (userName.isEmpty() || userName.length > 60)) { name.error = "Ingresa un nombre de 1 a 60 caracteres"; return@setOnClickListener }
            if (mail.length > 254 || !Patterns.EMAIL_ADDRESS.matcher(mail).matches()) { email.error = "Ingresa un correo válido"; return@setOnClickListener }
            if (secret.length !in 8..128) { password.error = "Usa entre 8 y 128 caracteres"; return@setOnClickListener }
            if (register && secret != confirmation.text.toString()) { confirmation.error = "Las contraseñas no coinciden"; return@setOnClickListener }
            val chars = secret.toCharArray()
            submit.isEnabled = false; switch.isEnabled = false
            showMessage("Comprobando…", true)
            worker.execute {
                var created = false
                var user: LocalAccounts.User? = null
                var failure = false
                try {
                    if (register) created = accounts.register(userName, mail, chars)
                    else user = accounts.login(mail, chars)
                } catch (e: Exception) { failure = true }
                finally { chars.fill('\u0000') }
                ui.post {
                    if (!destroyed && page == authGeneration) {
                        submit.isEnabled = true; switch.isEnabled = true
                        when {
                            failure -> showMessage("No se pudo acceder a las cuentas locales. Intenta nuevamente.")
                            register && created -> showAuth(false, mail, "Cuenta creada. Ahora puedes iniciar sesión.")
                            register -> showMessage("Ese correo ya está registrado en este dispositivo.")
                            user != null -> {
                                currentUser = user
                                (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).hideSoftInputFromWindow(password.windowToken, 0)
                                showDashboard()
                            }
                            else -> showMessage("Correo o contraseña incorrectos.")
                        }
                    }
                }
            }
        }
        root.requestFocus()
    }

    private fun logout() {
        enabled = false; stopPolling(); secret = ""; failures = 0; readings.clear(); temperatures.clear(); entries.clear(); lastKey = ""; host = ""
        currentUser = null
        showAuth(false, notice = "Sesión cerrada.")
    }

    private fun showDashboard() {
        val user = currentUser ?: return
        window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        storage = HistoryStore(this, user.email)
        serialMode = false; failures = 0; lastSync = 0; syncPending = true
        ++authGeneration
        val scroll = ScrollView(this).apply { isFillViewport = true; setBackgroundColor(bg) }
        val root = col().apply { setPadding(dp(20), dp(20), dp(20), dp(28)); isFocusableInTouchMode = true }
        scroll.addView(root); setContentView(scroll)
        add(root, label("SMART  /  IOT", 12f, green, true))
        add(root, label("Smart Invernadero", 30f, ink, true), 6)
        add(root, label("Monitoreo ambiental · Arduino UNO R4 WiFi", 14f, muted), 4)

        val profile = panel(root, 16)
        add(profile, label("Hola, ${user.name}", 17f, green, true))
        add(profile, label(user.email, 13f, muted), 4)
        add(profile, actionButton("Cerrar sesión", false) { logout() }, 8)
        val connection = panel(root, 12)
        add(connection, label("Conexión WiFi", 18f, ink, true))
        add(connection, label("Dirección IPv4 del Arduino", 13f, muted), 8)
        ip = EditText(this).apply {
            setSingleLine(true); hint = "Ej. 192.168.1.105"; textSize = 16f
            inputType = android.text.InputType.TYPE_CLASS_PHONE
            setText(getPreferences(MODE_PRIVATE).getString("arduino_ip_" + SecureStore.index(user.email), ""))
            setPadding(dp(12), dp(10), dp(12), dp(10)); background = rounded(bg, 10)
        }
        // Text keyboard permits dots on all input methods.
        ip.inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_URI
        add(connection, ip, 8)
        add(connection, label("Clave de enlace (la misma del sketch Arduino)", 13f, muted), 8)
        linkKey = authInput("Clave de 24–64 caracteres", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD)
        try {
            val k = "link_" + SecureStore.index(user.email)
            getPreferences(MODE_PRIVATE).getString(k, null)?.let { linkKey.setText(SecureStore.decrypt(it, k)) }
        } catch (_: Exception) { }
        add(connection, linkKey, 6)
        add(connection, label("Puerto 8080 · misma red WiFi. La IP se guarda para el próximo inicio de sesión.", 12f, muted), 6)
        connect = Button(this).apply {
            text = "Conectar"; isAllCaps = false; setTextColor(Color.WHITE); background = rounded(green, 12)
            minHeight = dp(48); setOnClickListener { if (enabled) disconnect() else startConnection(false) }
        }
        add(connection, connect, 10)
        add(connection, actionButton("Modo serial USB OTG", false) { if (enabled) disconnect(); startConnection(true) }, 6)
        add(connection, label("Frecuencia de consulta (ahorro de batería)", 13f, muted), 8)
        val speed = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, listOf("2 segundos · rápida", "5 segundos · normal", "10 segundos · ahorro"))
            setSelection(1)
            onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) { delayMs = listOf(2000L, 5000L, 10000L)[position] }
                override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
            }
        }
        add(connection, speed, 4)
        status = label("Sin conexión", 14f, muted, true); add(connection, status, 12)

        // Two independent readings are visible together on the main dashboard.
        val metrics = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        add(root, metrics, 12)
        fun metricCard(): LinearLayout = col().apply {
            background = rounded(Color.WHITE)
            setPadding(dp(12), dp(14), dp(12), dp(14))
        }
        val h = metricCard()
        val t = metricCard()
        metrics.addView(h, LinearLayout.LayoutParams(0, -1, 1f).apply { marginEnd = dp(5) })
        metrics.addView(t, LinearLayout.LayoutParams(0, -1, 1f).apply { marginStart = dp(5) })
        add(h, label("HUMEDAD", 12f, blue, true))
        humidity = label("— %", 30f, blue, true); add(h, humidity, 6)
        add(h, label("Humedad relativa", 12f, muted), 4)
        add(t, label("TEMPERATURA", 12f, green, true))
        temperature = label("— °C", 30f, green, true); add(t, temperature, 6)
        add(t, label("Temperatura del aire", 12f, muted), 4)
        updated = label("Sin mediciones", 13f, muted); add(root, updated, 8)
        val hGraph = panel(root)
        add(hGraph, label("Historial de humedad", 18f, blue, true))
        add(hGraph, label("Últimas 20 mediciones guardadas", 12f, muted), 4)
        chart = SensorChart(this, readings, false)
        hGraph.addView(chart, LinearLayout.LayoutParams(-1, dp(145)).apply { topMargin = dp(8) })
        val tGraph = panel(root)
        add(tGraph, label("Historial de temperatura", 18f, green, true))
        add(tGraph, label("Últimas 20 mediciones guardadas", 12f, muted), 4)
        temperatureChart = SensorChart(this, temperatures, true)
        tGraph.addView(temperatureChart, LinearLayout.LayoutParams(-1, dp(145)).apply { topMargin = dp(8) })
        val hist = panel(root)
        add(hist, label("Registros recientes", 18f, ink, true))
        add(hist, label("Hora · humedad · temperatura (últimas 5 lecturas)", 12f, muted), 4)
        history = label("Aún no hay registros.", 13f, muted); add(hist, history, 8)
        val export = panel(root)
        add(export, label("Almacenamiento y sincronización", 18f, ink, true))
        syncStatus = label("Historial local: máximo 500 lecturas. CSV opcional.", 13f, muted); add(export, syncStatus, 5)
        add(export, actionButton("Elegir archivo CSV", false) {
            val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply { addCategory(Intent.CATEGORY_OPENABLE); type = "text/csv"; putExtra(Intent.EXTRA_TITLE, "invernadero.csv") }
            startActivityForResult(intent, 42)
        }, 8)
        add(export, actionButton("Desactivar sincronización", false) { storage.clearDestination(); syncStatus.text = "Sincronización desactivada. Historial local conservado." }, 4)
        add(root, label("DHT11 → Arduino UNO R4 WiFi → Android", 12f, muted).apply { gravity = Gravity.CENTER }, 18)
        root.removeView(metrics); root.addView(metrics, 4)
        root.removeView(updated); root.addView(updated, 5)
        root.requestFocus()
        try { renderHistory(storage.load()) } catch (_: Exception) { history.text = "No se pudo recuperar el historial" }
        if (ArduinoHttp.normalizeIp(ip.text.toString()) != null && Protocol.validKey(linkKey.text.toString())) startConnection(false)
        else status.text = "Primera conexión: escribe IP y clave de enlace."
    }

    private fun startConnection(serial: Boolean) {
        val user = currentUser ?: return
        val value = ArduinoHttp.normalizeIp(ip.text.toString())
        if (!serial && value == null) { ip.error = "Introduce una IPv4 válida"; return }
        val key = linkKey.text.toString()
        if (!Protocol.validKey(key)) { linkKey.error = "Usa 24–64 letras o números"; return }
        if (serial) {
            val device = usb.driver()?.device
            if (device == null) { showError("Conecta el Arduino con un cable USB OTG"); return }
            if (!usbManager.hasPermission(device)) {
                val intent = Intent("cl.invernadero.smart.USB_PERMISSION").setPackage(packageName)
                val pi = PendingIntent.getBroadcast(this, 1, intent, PendingIntent.FLAG_IMMUTABLE)
                usbManager.requestPermission(device, pi)
                showError("Acepta el permiso USB y pulsa Modo serial otra vez", muted); return
            }
        }
        serialMode = serial; host = value ?: ""; secret = key
        try {
            val scope = SecureStore.index(user.email); val k = "link_" + scope
            val edit = getPreferences(MODE_PRIVATE).edit().putString(k, SecureStore.encrypt(key, k))
            if (!serial) edit.putString("arduino_ip_" + scope, host)
            edit.apply()
        } catch (_: Exception) { showError("No se pudo proteger la clave de enlace"); return }
        (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).hideSoftInputFromWindow(ip.windowToken, 0)
        failures = 0; enabled = true; ip.isEnabled = false; linkKey.isEnabled = false; connect.text = "Desconectar"
        showError(if (serial) "Conectando por serial USB…" else "Conectando por WiFi…", muted)
        if (foreground) beginPolling()
    }
    private fun beginPolling() {
        if (!foreground || active || !enabled) return
        generation++; active = true; ui.removeCallbacks(next); request()
    }
    private fun stopPolling() { active = false; generation++; ui.removeCallbacks(next) }
    private fun disconnect() {
        enabled = false; stopPolling(); ip.isEnabled = true; linkKey.isEnabled = true; secret = ""; connect.text = "Conectar"
        showError("Sin conexión", muted)
    }
    private fun showError(message: String, color: Int = Color.rgb(170, 63, 37)) {
        status.text = message; status.setTextColor(color)
        humidity.text = "— %"; temperature.text = "— °C"; updated.text = "Sin medición actual"
    }
    private fun request() {
        if (!active) return
        val token = generation; val address = host; val key = secret; val serial = serialMode; val store = storage
        val syncDue = syncPending || SystemClock.elapsedRealtime() - lastSync >= 30000
        worker.execute {
            var batch: Protocol.Batch? = null
            var rows: List<HistoryStore.Row>? = null
            var error: String? = null
            var syncMessage: String? = null
            try {
                val nonce = Protocol.nonce()
                batch = if (serial) usb.read(key, nonce) else {
                    val r = ArduinoHttp.read(address, nonce, Protocol.request(key, nonce))
                    if (r.code != 200) kotlin.error(if (r.code == 403) "Clave de enlace incorrecta" else "HTTP ${r.code}: revisa el sketch")
                    ArduinoHttp.decode(key, nonce, r.body)
                }
                val received = requireNotNull(batch)
                rows = store.merge(SecureStore.index(key).take(16), received)
                if (syncDue && store.destination() != null) {
                    try { store.sync(); syncMessage = "CSV sincronizado · ${requireNotNull(rows).size} lecturas" }
                    catch (_: Exception) { syncMessage = "CSV pendiente: se reintentará. Historial local intacto." }
                }
            } catch (e: Exception) { error = e.message?.take(150) ?: "Sin respuesta. Revisa WiFi, IP o USB."; batch = null }
            ui.post {
                if (!destroyed && active && token == generation) {
                    val data = batch
                    rows?.let { renderHistory(it) }
                    if (data != null) {
                        failures = 0
                        val last = data.samples.lastOrNull()
                        if (data.status == "OK" && last != null && last.age < 10000) {
                            status.text = if (serial) "Serial USB · respuesta autenticada" else "WiFi · firma HMAC verificada"
                            status.setTextColor(green)
                            humidity.text = String.format(Locale.getDefault(), "%.1f %%", last.h)
                            temperature.text = String.format(Locale.getDefault(), "%.1f °C", last.t)
                            updated.text = "Última lectura: " + SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(System.currentTimeMillis() - last.age))
                        } else showError("Arduino conectado · sensor sin lectura actual")
                    } else { failures++; showError("Reconectando · ${error ?: "Sin datos"}") }
                    syncMessage?.let { syncStatus.text = it; lastSync = SystemClock.elapsedRealtime(); syncPending = false }
                    ui.postDelayed(next, if (failures == 0) delayMs else minOf(30000L, delayMs * (1L shl minOf(failures, 4))))
                }
            }
        }
    }
    private fun renderHistory(rows: List<HistoryStore.Row>) {
        readings.clear(); temperatures.clear(); entries.clear()
        rows.takeLast(20).forEach { readings.add(it.h.toFloat()); temperatures.add(it.t.toFloat()) }
        val formatter = SimpleDateFormat("dd/MM HH:mm:ss", Locale.getDefault())
        rows.takeLast(5).asReversed().forEach { entries.add("${formatter.format(Date(it.time))} · ${it.h}% · ${it.t} °C") }
        history.text = if (entries.isEmpty()) "Aún no hay registros." else entries.joinToString("\n")
        chart.invalidate(); temperatureChart.invalidate()
        if (storage.destination() == null) syncStatus.text = "Historial local: ${rows.size}/500 lecturas. CSV opcional."
    }
    @Deprecated("Activity result API for compatibility with API 24")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 42 && resultCode == RESULT_OK && currentUser != null) {
            val uri = data?.data ?: return
            try {
                val flags = (data?.flags ?: 0) and (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                contentResolver.takePersistableUriPermission(uri, flags)
                val store = storage; store.setDestination(uri); syncPending = true
                syncStatus.text = "Destino seleccionado. Sincronizando al recibir datos."
                val page = authGeneration
                worker.execute {
                    val msg = try { store.sync(); "CSV guardado. Actualización automática activa." } catch (_: Exception) { "CSV pendiente; se reintentará al conectar." }
                    ui.post { if (!destroyed && page == authGeneration) syncStatus.text = msg }
                }
            } catch (_: Exception) { syncStatus.text = "No se pudo conservar el permiso de escritura" }
        }
    }
    override fun onStart() { super.onStart(); foreground = true; if (enabled) beginPolling() }
    override fun onStop() { foreground = false; stopPolling(); super.onStop() }
    override fun onDestroy() { destroyed = true; authGeneration++; stopPolling(); worker.shutdownNow(); super.onDestroy() }

    private class SensorChart(context: Context, private val values: List<Float>, private val thermal: Boolean) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val density = resources.displayMetrics.density
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val left = 43 * density; val right = width - 10 * density
            val top = 10 * density; val bottom = height - 15 * density
            if (right <= left || bottom <= top) return
            paint.textSize = 10 * density; paint.strokeWidth = density
            val low = if (thermal) minOf(0f, values.minOrNull() ?: 0f) else 0f
            val high = if (thermal) maxOf(50f, values.maxOrNull() ?: 50f) else 100f
            for (i in 0..4) {
                val n = low + (high - low) * i / 4f
                val y = bottom - (bottom - top) * i / 4f
                paint.color = Color.rgb(218, 230, 222); canvas.drawLine(left, y, right, y, paint)
                paint.color = Color.rgb(91, 111, 101); canvas.drawText(String.format(Locale.getDefault(), "%.0f%s", n, if (thermal) "°C" else "%"), 0f, y + 3 * density, paint)
            }
            if (values.isEmpty()) {
                paint.color = Color.rgb(91, 111, 101); canvas.drawText("Esperando datos reales", left + 12 * density, (top + bottom) / 2, paint); return
            }
            paint.color = if (thermal) Color.rgb(23, 104, 73) else Color.rgb(28, 110, 165); paint.strokeWidth = 2.5f * density
            var px = 0f; var py = 0f
            values.forEachIndexed { i, v ->
                val x = if (values.size == 1) left else left + (right - left) * i / (values.size - 1)
                val y = bottom - (bottom - top) * (v - low) / (high - low)
                if (i > 0) canvas.drawLine(px, py, x, y, paint)
                canvas.drawCircle(x, y, 3 * density, paint); px = x; py = y
            }
        }
    }
}
