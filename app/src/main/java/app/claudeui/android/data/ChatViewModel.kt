package app.claudeui.android.data

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.claudeui.android.core.stripThink
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class ChatViewModel(app: Application) : AndroidViewModel(app) {
    private val keyStore = KeyStore(app)
    private val chatStore = ChatStore(app)

    private val _keys = MutableStateFlow(keyStore.load())
    val keys: StateFlow<KeyState> = _keys.asStateFlow()

    private val _conversations = MutableStateFlow(chatStore.load())
    val conversations: StateFlow<List<Conversation>> = _conversations.asStateFlow()

    private val _activeId = MutableStateFlow<String?>(null)
    val activeId: StateFlow<String?> = _activeId.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    /** Id pesan asisten yang sedang menerima streaming (null saat masih menunggu token pertama). */
    private val _streamingId = MutableStateFlow<String?>(null)
    val streamingId: StateFlow<String?> = _streamingId.asStateFlow()

    private var job: Job? = null

    // ---- Kunci API ----
    fun addKey(entry: SavedKey) = updateKeys { it.copy(active = entry.providerId, keys = it.keys + (entry.providerId to entry)) }

    fun removeKey(providerId: String) = updateKeys { s ->
        val remaining = s.keys - providerId
        s.copy(active = if (s.active == providerId) remaining.keys.firstOrNull() else s.active, keys = remaining)
    }

    fun setActiveProvider(providerId: String) = updateKeys { if (it.keys.containsKey(providerId)) it.copy(active = providerId) else it }

    fun setModel(providerId: String, model: String) = updateKeys { s ->
        val e = s.keys[providerId]
        if (e == null) s else s.copy(keys = s.keys + (providerId to e.copy(model = model)))
    }

    private fun updateKeys(block: (KeyState) -> KeyState) {
        _keys.update(block)
        keyStore.save(_keys.value)
    }

    // ---- Obrolan ----
    fun newChat() {
        stop()
        _activeId.value = null
    }

    fun select(id: String) {
        stop()
        _activeId.value = id
    }

    fun delete(id: String) {
        if (_activeId.value == id) newChat()
        _conversations.update { list -> list.filter { it.id != id } }
        persist()
    }

    fun stop() {
        job?.cancel()
    }

    private fun persist() {
        val snapshot = _conversations.value
        viewModelScope.launch(Dispatchers.IO) { chatStore.save(snapshot) }
    }

    private fun newId() = UUID.randomUUID().toString()

    private fun titleOf(text: String): String = text.lines().first().trim().take(40).ifEmpty { "Obrolan baru" }

    private fun putAssistant(convId: String, id: String, text: String, create: Boolean) {
        _conversations.update { list ->
            list.map { c ->
                if (c.id != convId) {
                    c
                } else if (c.messages.any { it.id == id }) {
                    c.copy(messages = c.messages.map { if (it.id == id) it.copy(text = text) else it })
                } else if (create) {
                    val now = System.currentTimeMillis()
                    c.copy(updatedAt = now, messages = c.messages + Message(id, "assistant", text, now))
                } else {
                    c
                }
            }
        }
    }

    fun send(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || _busy.value) return
        val now = System.currentTimeMillis()
        val convId = _activeId.value ?: newId()
        val userMsg = Message(newId(), "user", trimmed, now)
        val existing = _conversations.value.firstOrNull { it.id == convId }
        val history = (existing?.messages ?: emptyList()) + userMsg

        _conversations.update { list ->
            if (existing != null) {
                list.map { c ->
                    if (c.id == convId) {
                        c.copy(
                            title = if (c.messages.isEmpty()) titleOf(trimmed) else c.title,
                            updatedAt = now,
                            messages = c.messages + userMsg,
                        )
                    } else {
                        c
                    }
                }
            } else {
                listOf(Conversation(convId, titleOf(trimmed), now, listOf(userMsg))) + list
            }
        }
        _activeId.value = convId
        _busy.value = true

        val assistantId = newId()
        val saved = _keys.value.activeEntry
        if (saved == null) {
            putAssistant(convId, assistantId, NO_KEY_MESSAGE, true)
            _busy.value = false
            persist()
            return
        }

        job = viewModelScope.launch {
            val think = StringBuilder()
            val answer = StringBuilder()
            var started = false
            var last = 0L

            fun compose(done: Boolean): String =
                if (think.isNotEmpty()) {
                    "<think>" + think + (if (answer.isNotEmpty() || done) "</think>" else "") + answer
                } else {
                    answer.toString()
                }

            try {
                AiClient.stream(
                    providerId = saved.providerId,
                    key = saved.key,
                    model = saved.model,
                    messages = history
                        .filter { !it.text.startsWith("⚠️") && it.text != NO_KEY_MESSAGE }
                        .map { Turn(it.role, stripThink(it.text)) },
                    system = null,
                ) { chunk, isThink ->
                    if (isThink) think.append(chunk) else answer.append(chunk)
                    val t = System.currentTimeMillis()
                    if (!started) {
                        started = true
                        _streamingId.value = assistantId
                        putAssistant(convId, assistantId, compose(false), true)
                        last = t
                    } else if (t - last >= 45) {
                        last = t
                        putAssistant(convId, assistantId, compose(false), false)
                    }
                }
                if (started) putAssistant(convId, assistantId, compose(true), false)
                else putAssistant(convId, assistantId, "(Balasan kosong)", true)
            } catch (e: CancellationException) {
                if (started) putAssistant(convId, assistantId, compose(true), false)
                throw e
            } catch (e: Exception) {
                val note = "⚠️ " + (e.message ?: "Gagal menghubungi penyedia AI")
                if (started) putAssistant(convId, assistantId, compose(true) + "\n\n" + note, false)
                else putAssistant(convId, assistantId, note, true)
            } finally {
                _streamingId.value = null
                _busy.value = false
                persist()
            }
        }
    }

    companion object {
        const val NO_KEY_MESSAGE =
            "Belum ada key API. Buka menu → Setelan, lalu tempel key dari penyedia AI mana pun. Penyedianya akan terdeteksi otomatis."
    }
}
