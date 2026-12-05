package cl.invernadero.smart

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject

internal class HistoryStore(private val context: Context, email: String) {
    data class Row(val key: String, val time: Long, val h: Double, val t: Double)
    private val prefs = context.getSharedPreferences("history_v3", Context.MODE_PRIVATE)
    private val scope = SecureStore.index(email)
    private val rowsKey = "$scope:rows"
    private val uriKey = "$scope:uri"
    @Synchronized fun load(): List<Row> {
        val a = JSONArray(prefs.getString(rowsKey, "[]"))
        return (0 until a.length()).map { i -> a.getJSONObject(i).let { Row(it.getString("id"), it.getLong("time"), it.getDouble("h"), it.getDouble("t")) } }
    }
    @Synchronized fun merge(device: String, batch: Protocol.Batch): List<Row> {
        val rows = load().associateBy { it.key }.toMutableMap(); val now = System.currentTimeMillis()
        batch.samples.forEach { s -> val id = "$device:${s.boot}:${s.id}"; rows.putIfAbsent(id, Row(id, now - s.age, s.h, s.t)) }
        val retained = rows.values.sortedBy { it.time }.takeLast(500)
        val a = JSONArray(); retained.forEach { a.put(JSONObject().put("id", it.key).put("time", it.time).put("h", it.h).put("t", it.t)) }
        if (a.toString() != prefs.getString(rowsKey, "[]")) check(prefs.edit().putString(rowsKey, a.toString()).commit())
        return retained
    }
    fun setDestination(uri: Uri) { prefs.edit().putString(uriKey, uri.toString()).apply() }
    fun clearDestination() { prefs.edit().remove(uriKey).apply() }
    fun destination(): Uri? = prefs.getString(uriKey, null)?.let(Uri::parse)
    @Synchronized fun sync(): Boolean {
        val uri = destination() ?: return false
        val csv = buildString { append("id,fecha_epoch_ms,humedad_pct,temperatura_c\n"); load().forEach { append("${it.key},${it.time},${it.h},${it.t}\n") } }
        val stream = context.contentResolver.openOutputStream(uri, "wt") ?: error("Destino no disponible")
        stream.bufferedWriter(Charsets.UTF_8).use { it.write(csv) }; return true
    }
}
