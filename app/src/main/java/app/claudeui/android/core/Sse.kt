package app.claudeui.android.core

/** Pembaca Server-Sent Events baris demi baris. */
class SseParser(private val onEvent: (event: String, data: String) -> Unit) {
    private var event = ""

    fun line(line: String) {
        if (line.startsWith("event:")) {
            event = line.substring(6).trim()
        } else if (line.startsWith("data:")) {
            onEvent(event, line.substring(5).trim())
        } else if (line.isEmpty()) {
            event = ""
        }
    }
}
