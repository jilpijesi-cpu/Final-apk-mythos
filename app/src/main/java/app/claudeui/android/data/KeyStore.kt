package app.claudeui.android.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import org.json.JSONArray
import org.json.JSONObject

data class SavedKey(val providerId: String, val key: String, val model: String)

data class KeyState(
    val active: String? = null,
    val keys: Map<String, SavedKey> = emptyMap(),
) {
    val activeEntry: SavedKey? get() = active?.let { keys[it] }
}

/** Menyimpan key API terenkripsi di perangkat (Android Keystore). */
class KeyStore(context: Context) {
    private val prefs: SharedPreferences = try {
        val master = MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build()
        EncryptedSharedPreferences.create(
            context,
            "ai_keys",
            master,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    } catch (_: Exception) {
        context.getSharedPreferences("ai_keys_plain", Context.MODE_PRIVATE)
    }

    fun load(): KeyState {
        val raw = prefs.getString("state", null) ?: return KeyState()
        return try {
            val json = JSONObject(raw)
            val arr = json.optJSONArray("keys") ?: JSONArray()
            val map = LinkedHashMap<String, SavedKey>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val k = SavedKey(o.getString("providerId"), o.getString("key"), o.getString("model"))
                map[k.providerId] = k
            }
            val active = if (json.isNull("active")) null else json.optString("active")
            KeyState(active?.takeIf { map.containsKey(it) } ?: map.keys.firstOrNull(), map)
        } catch (_: Exception) {
            KeyState()
        }
    }

    fun save(state: KeyState) {
        val arr = JSONArray()
        state.keys.values.forEach {
            arr.put(JSONObject().put("providerId", it.providerId).put("key", it.key).put("model", it.model))
        }
        val json = JSONObject().put("keys", arr)
        if (state.active != null) json.put("active", state.active)
        prefs.edit().putString("state", json.toString()).apply()
    }
}
