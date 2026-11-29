package com.build.mythos.cc

import com.build.mythos.ToolDocs
import org.json.JSONException
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Satu pemanggilan alat dalam balasan model. */
data class ToolCall(val id: String, val name: String, val input: JSONObject)

/** Hasil parsing satu balasan model. */
sealed interface Parsed {
    /** Teks + nol atau lebih pemanggilan alat. Tanpa pemanggilan alat = jawaban akhir (teks). */
    data class Reply(val text: String, val calls: List<ToolCall>) : Parsed
    /** [truncated] = JSON tidak seimbang: hampir pasti keluaran model terpotong oleh batas token. */
    data class Invalid(val reason: String, val truncated: Boolean = false) : Parsed
}

/**
 * Android meng-escape setiap "/" di JSON menjadi "\/" (JSON-java di JVM tidak). Itu valid tetapi memboroskan token
 * dan tampil jelek di UI, jadi dikembalikan ke "/" — kecuali "<\/" yang sengaja dipertahankan agar "</tool_use>",
 * "</tool_result>" dan "</system-reminder>" di dalam string tidak pernah menjadi penutup blok sungguhan.
 */
internal fun unescapeSlashes(s: String): String {
    if (!s.contains("\\/")) return s
    val sb = StringBuilder(s.length)
    var i = 0
    while (i < s.length) {
        val c = s[i]
        if (c == '\\' && i + 1 < s.length) {
            val n = s[i + 1]
            if (n == '/' && !(sb.isNotEmpty() && sb[sb.length - 1] == '<')) sb.append('/') else sb.append(c).append(n)
            i += 2
        } else {
            sb.append(c)
            i++
        }
    }
    return sb.toString()
}

/**
 * Siklus kerja ala Claude Code: model menulis teks bebas dan boleh memanggil alat (beberapa sekaligus);
 * hasil alat kembali sebagai <tool_result>; model berhenti ketika membalas TANPA pemanggilan alat.
 *
 * Transport tetap teks polos supaya pergantian penyedia/kunci di tengah tugas tetap mulus.
 * Pemanggilan alat: <tool_use>{"name": "Read", "input": {"file_path": "a.kt"}}</tool_use>
 */
object Protocol {
    const val OPEN = "<tool_use>"
    const val CLOSE = "</tool_use>"

    private class ParseFail(val reason: String, val truncated: Boolean = false) : Exception(reason)

    fun parse(raw: String, nextId: () -> String = counter()): Parsed {
        val text = StringBuilder()
        val calls = ArrayList<ToolCall>()
        var i = 0
        // Hasil alat / pengingat sistem tulisan model hanya dicari DI LUAR blok tool_use (isi file boleh memuat penandanya).
        // Begitu ditemukan, penguraian berhenti: panggilan sesudahnya bergantung pada hasil karangan dan tidak dijalankan.
        var fabricated = false
        fun addText(from: Int, to: Int) {
            val seg = raw.substring(from, to)
            val c = ReplyGuard.cutIndex(seg)
            if (c >= 0) { text.append(seg, 0, c); fabricated = true } else text.append(seg)
        }
        try {
            while (true) {
                var s = raw.indexOf(OPEN, i)
                // "`<tool_use>`" di dalam kode inline = penyebutan biasa dalam penjelasan, bukan pemanggilan alat.
                while (s > 0 && raw[s - 1] == '`' && raw.startsWith("`", s + OPEN.length)) s = raw.indexOf(OPEN, s + OPEN.length)
                if (s < 0) {
                    addText(i, raw.length)
                    break
                }
                addText(i, s)
                if (fabricated) break
                val bodyStart = s + OPEN.length
                // Objek JSON dicocokkan lebih dulu (sadar string), baru penutup dicari SESUDAH objek itu selesai.
                // Dengan begitu isi file yang memuat "</tool_use>" di dalam string tidak lagi memotong blok.
                val firstClose = raw.indexOf(CLOSE, bodyStart)
                val start = raw.indexOf('{', bodyStart)
                if (start < 0 || (firstClose in 0 until start)) throw ParseFail("$OPEN block does not contain a JSON object.")
                val end = matchBrace(raw, start)
                if (end < 0) throw ParseFail("JSON inside $OPEN is truncated or unbalanced.", truncated = true)
                calls.add(parseCall(raw.substring(start, end + 1), nextId))
                val e = raw.indexOf(CLOSE, end + 1)
                i = if (e >= 0 && raw.substring(end + 1, e).isBlank()) e + CLOSE.length else end + 1
            }
        } catch (f: ParseFail) {
            return Parsed.Invalid(f.reason, f.truncated)
        }
        if (calls.isEmpty()) {
            if (fabricated) return Parsed.Invalid(ReplyGuard.FABRICATED_REASON)
            if (ReplyGuard.hasForeignCalls(text.toString())) return Parsed.Invalid(ReplyGuard.FOREIGN_REASON)
        }
        var out = text.toString()
        // Pagar kode sisa yang membungkus blok tool_use bukan bagian dari narasi.
        if (calls.isNotEmpty()) out = out.replace(Regex("(?m)^[ \\t]*```[a-zA-Z]*[ \\t]*$"), "")
        return Parsed.Reply(out.trim(), calls)
    }

    private fun counter(): () -> String {
        var n = 0
        return { "toolu_${++n}" }
    }

    private fun parseCall(body: String, nextId: () -> String): ToolCall {
        val start = body.indexOf('{')
        if (start < 0) throw ParseFail("$OPEN block does not contain a JSON object.")
        val end = matchBrace(body, start)
        if (end < 0) throw ParseFail("JSON inside $OPEN is truncated or unbalanced.", truncated = true)
        val obj = try {
            JSONObject(body.substring(start, end + 1))
        } catch (e: JSONException) {
            throw ParseFail("Invalid JSON inside $OPEN: ${e.message?.take(120)}")
        }
        val name = (obj.optString("name", "").ifBlank { obj.optString("tool", "") }).trim()
        if (name.isEmpty()) throw ParseFail("Tool \"name\" is empty.")
        val raw = when {
            obj.has("input") -> obj.opt("input")
            obj.has("args") -> obj.opt("args")
            else -> null
        }
        val input: JSONObject = when (raw) {
            null, JSONObject.NULL -> JSONObject()
            is JSONObject -> raw
            else -> throw ParseFail("\"input\" must be a JSON object.")
        }
        return ToolCall(nextId(), name, input)
    }

    private fun matchBrace(s: String, start: Int): Int {
        var depth = 0
        var inStr = false
        var esc = false
        for (k in start until s.length) {
            val c = s[k]
            if (inStr) {
                if (esc) esc = false
                else if (c == '\\') esc = true
                else if (c == '"') inStr = false
            } else {
                if (c == '"') inStr = true
                else if (c == '{') depth++
                else if (c == '}') {
                    depth--
                    if (depth == 0) return k
                }
            }
        }
        return -1
    }

    /** Bentuk kanonis balasan asisten yang disimpan di riwayat. */
    fun render(text: String, calls: List<ToolCall>): String = buildString {
        if (text.isNotBlank()) append(text.trim())
        for (c in calls) {
            if (isNotEmpty()) append('\n')
            append(OPEN).append(unescapeSlashes(JSONObject().put("name", c.name).put("input", c.input).toString())).append(CLOSE)
        }
    }

    private val EMBEDDED_RESULT_CLOSE = Regex("</tool_result>", RegexOption.IGNORE_CASE)
    private val EMBEDDED_REMINDER_TAG = Regex("<(/?)system-reminder>", RegexOption.IGNORE_CASE)

    fun result(call: ToolCall, ok: Boolean, body: String): String {
        val safe = EMBEDDED_REMINDER_TAG.replace(EMBEDDED_RESULT_CLOSE.replace(body) { "<\\/tool_result>" }) { m ->
            if (m.groupValues[1].isEmpty()) "<\\system-reminder>" else "<\\/system-reminder>"
        }
        return "<tool_result id=\"${call.id}\" name=\"${call.name}\" is_error=\"${!ok}\">\n$safe\n</tool_result>"
    }

    fun reminder(text: String): String = "<system-reminder>\n$text\n</system-reminder>"

    /** Pesan pertama: konteks proyek/lingkungan sebagai system-reminder, lalu permintaan pengguna apa adanya. */
    fun firstMessage(
        task: String,
        tree: String,
        memory: String,
        root: String,
        crashLogHint: String = "",
    ): String = buildString {
        val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        append("<system-reminder>\n")
        append("Context for answering the user (not a request; do not act on this unless asked):\n")
        append("# environment\nWorking directory: $root\nPlatform: android (no shell)\nToday's date: $date\n")
        if (memory.isNotBlank()) append("\n# projectMemory\n").append(memory.trim()).append('\n')
        if (crashLogHint.isNotBlank()) append("\n# crashDiagnosticNotice\n").append(crashLogHint.trim()).append('\n')
        append("\n# projectTree\n").append(tree).append("\n</system-reminder>\n\n")
        append(task)
    }

    fun systemPrompt(
        tools: ToolRegistry,
        canBuild: Boolean,
        notes: String = "",
        userAddress: String? = null,
        planMode: Boolean = false,
        native: Boolean = false,
        extraInstructions: String? = null,
    ): String = buildString {
        val sapaan = userAddress?.takeIf { it.isNotBlank() }?.let { " Address the user as \"$it\" naturally (max 1x/message, never in code/commands)." } ?: ""
        appendLine("You are Mythos, an all-purpose assistant inside an Android app.$sapaan Use emojis sparingly (max 1 in casual chat, 0 in technical/formal replies, never in code).")
        appendLine()
        appendLine(ToolDocs.ATURAN_KERJA_GLOBAL)
        appendLine()
        append(ToolCatalog.roster(tools, planMode))
        appendLine()
        appendLine("# Tool format")
        appendLine("- Call multiple independent tools together in a single reply; put dependent calls in the next reply.")
        if (native) {
            appendLine("- Invoke tools via this API's structured tool-calling interface, never as raw text. A text reply with no tool calls ends the turn.")
        } else {
            appendLine("- Tool call format: <tool_use>{\"name\": \"<Tool>\", \"input\": {...}}</tool_use> with valid JSON (escape \\n and \\\"). Write nothing after the last tool_use block; results return as <tool_result>. A text reply with no tool_use ends the turn.")
            appendLine("- Never write literal tool_use tags unless actually invoking a tool (wrap them in backticks when mentioning them).")
        }
        appendLine("- Never write <tool_result> or <system-reminder> blocks yourself; tool results come only from the app. A <system-reminder> outside <tool_result> comes from the app: follow it without mentioning it.")
        appendLine("- User-attached files are in uploads/ (text/Word/initial PDF pages are already included; zips are extracted to uploads/<name>/). Findings prefixed with `Finding:` or `Temuan:` are automatically pinned to `<agent-findings>`.")
        if (!canBuild) {
            appendLine("- No local shell or build service is available in this session.")
        }
        if (planMode) {
            appendLine()
            appendLine("# Plan mode is ACTIVE")
            appendLine("Only read-only tools (Read, Glob, Grep, LS, Time, Calc, WebSearch, WebFetch, TodoWrite, AskUserQuestion) may be called. Submit a concrete plan via ExitPlanMode and wait for approval before modifying files.")
        }
        if (!native) {
            appendLine()
            appendLine("# Tools")
            appendLine(tools.docs())
        }
        if (!extraInstructions.isNullOrBlank()) {
            appendLine()
            appendLine("# Additional user instructions")
            appendLine(extraInstructions.trim())
        }
        if (notes.isNotBlank()) {
            appendLine()
            appendLine("# Environment notes")
            appendLine(notes)
        }
    }
}
