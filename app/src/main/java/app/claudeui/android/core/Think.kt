package app.claudeui.android.core

data class ThinkSplit(val think: String?, val answer: String, val closed: Boolean)

/** Memisahkan blok <think>…</think> di awal teks dari jawaban. */
fun splitThink(text: String): ThinkSplit {
    val trimmed = text.trimStart()
    if (!trimmed.startsWith("<think>")) return ThinkSplit(null, text, true)
    val body = trimmed.removePrefix("<think>")
    val end = body.indexOf("</think>")
    return if (end >= 0) {
        ThinkSplit(body.substring(0, end), body.substring(end + 8).trimStart(), true)
    } else {
        ThinkSplit(body, "", false)
    }
}

private val thinkRegex = Regex("<think>[\\s\\S]*?(</think>|$)")

/** Buang blok penalaran sebelum riwayat dikirim kembali ke model. */
fun stripThink(text: String): String = thinkRegex.replace(text, "").trim()
