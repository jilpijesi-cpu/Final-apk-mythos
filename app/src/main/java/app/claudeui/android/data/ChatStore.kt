package app.claudeui.android.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class Message(val id: String, val role: String, val text: String, val createdAt: Long)

data class Conversation(
    val id: String,
    val title: String,
    val updatedAt: Long,
    val messages: List<Message>,
)

/** Riwayat chat disimpan sebagai JSON di penyimpanan internal aplikasi. */
class ChatStore(context: Context) {
    private val file = File(context.filesDir, "chats.json")

    fun load(): List<Conversation> {
        if (!file.exists()) return emptyList()
        return try {
            val arr = JSONArray(file.readText())
            (0 until arr.length()).map { i ->
                val c = arr.getJSONObject(i)
                val ms = c.getJSONArray("messages")
                Conversation(
                    c.getString("id"),
                    c.getString("title"),
                    c.getLong("updatedAt"),
                    (0 until ms.length()).map { j ->
                        val m = ms.getJSONObject(j)
                        Message(m.getString("id"), m.getString("role"), m.getString("text"), m.getLong("createdAt"))
                    },
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun save(list: List<Conversation>) {
        try {
            val arr = JSONArray()
            list.forEach { c ->
                val ms = JSONArray()
                c.messages.forEach { m ->
                    ms.put(JSONObject().put("id", m.id).put("role", m.role).put("text", m.text).put("createdAt", m.createdAt))
                }
                arr.put(JSONObject().put("id", c.id).put("title", c.title).put("updatedAt", c.updatedAt).put("messages", ms))
            }
            file.writeText(arr.toString())
        } catch (_: Exception) {
        }
    }
}
