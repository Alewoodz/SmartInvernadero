package cl.invernadero.smart

import android.content.Context
import android.os.Build
import android.util.Base64
import org.json.JSONObject
import java.util.Locale

// Local prototype: accounts stay in the app's private storage, never sent over HTTP.
internal class LocalAccounts(context: Context) {
    data class User(val name: String, val email: String)
    private val prefs = context.getSharedPreferences("local_accounts_v3", Context.MODE_PRIVATE)
    private fun normalize(email: String) = email.trim().lowercase(Locale.ROOT)
    private fun key(email: String) = "account:" + SecureStore.index(normalize(email))
    private fun encode(value: ByteArray) = Base64.encodeToString(value, Base64.NO_WRAP)
    private fun decode(value: String) = Base64.decode(value, Base64.NO_WRAP)
    private fun record(email: String): JSONObject? = prefs.getString(key(email), null)?.let { JSONObject(SecureStore.decrypt(it, key(email))) }

    @Synchronized fun register(name: String, email: String, password: CharArray): Boolean {
        if (record(email) != null) return false
        val algorithm = if (Build.VERSION.SDK_INT >= 26) PasswordHasher.MODERN else PasswordHasher.LEGACY
        val salt = PasswordHasher.salt()
        val hash = PasswordHasher.derive(password, salt, algorithm)
        try {
            val value = JSONObject().put("name", name.trim()).put("email", normalize(email))
                .put("algorithm", algorithm).put("salt", encode(salt)).put("hash", encode(hash))
            check(prefs.edit().putString(key(email), SecureStore.encrypt(value.toString(), key(email))).commit())
            return true
        } finally { hash.fill(0) }
    }
    @Synchronized fun login(email: String, password: CharArray): User? {
        val r = record(email) ?: return null
        val hash = decode(r.getString("hash"))
        val valid = try { PasswordHasher.matches(password, decode(r.getString("salt")), r.getString("algorithm"), hash) }
            finally { hash.fill(0) }
        if (!valid) return null
        return User(r.getString("name"), r.getString("email"))
    }
}
