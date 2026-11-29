package com.build.mythos

/**
 * Jangkar konteks sesi lintas penyedia/kunci AI (OpenRouter, Gemini, OpenAI, Anthropic, Groq, DeepSeek, Ollama, CLI).
 * Menjaga agar setiap agen selalu mengetahui tujuan awal sesi, alur percakapan, dan tugas yang terhenti
 * di tengah jalan (mis. saat kuota/token habis lalu pengguna mengganti API key di sesi chat yang sama).
 * Murni Kotlin (tanpa android.*) supaya 100% dapat diuji di JVM.
 */
internal object SessionContext {
    const val DEFAULT_RECENT_PAIRS = 8
    const val CLI_RECENT_PAIRS = 6
    private const val INTERRUPTED_MARKER = "(interrupted mid-task before completion)"

    private fun isInterruptedReply(reply: String): Boolean {
        val r = reply.trim()
        return r == INTERRUPTED_MARKER ||
            r.startsWith(FAILED_HIST_PREFIX) ||
            r.startsWith("(respons model kosong)")
    }

    /**
     * Ekstrak pasangan (pesan pengguna, jawaban akhir AI) secara berurutan dari awal sesi.
     * Pesan pengguna yang belum sempat terjawab (karena kuota habis / terhenti) tetap dipertahankan.
     */
    fun extractPairs(history: List<Hist>): List<Pair<String, String>> {
        val out = ArrayList<Pair<String, String>>()
        var pending: String? = null
        for (h in history) {
            if (h.role == 0) {
                if (!h.text.startsWith(SYS_PREFIX) && h.text.isNotBlank()) {
                    val prev = pending
                    if (prev != null) {
                        out.add(prev to INTERRUPTED_MARKER)
                    }
                    pending = h.text.trim()
                }
            } else if (h.role == 1 && h.calls.isEmpty() && h.text.isNotBlank()) {
                val p = pending
                if (p != null) {
                    out.add(p to h.text.trim())
                    pending = null
                }
            }
        }
        val dangling = pending
        if (dangling != null) {
            out.add(dangling to INTERRUPTED_MARKER)
        }
        return out
    }

    /**
     * Bangun tugas untuk agen API (`CcBridge`) dengan jangkar tujuan awal sesi + ringkasan tengah (bila panjang)
     * + giliran terbaru + penanda tugas terhenti bila giliran sebelumnya gagal/kehabisan token.
     */
    fun buildTaskWithHistory(
        pairs: List<Pair<String, String>>,
        newMessage: String,
        maxRecent: Int = DEFAULT_RECENT_PAIRS
    ): String {
        if (pairs.isEmpty()) return newMessage
        val sb = StringBuilder()
        sb.append("Chat session context (persists across AI providers/keys; continue consistently from the start):\n")

        if (pairs.size > maxRecent) {
            val first = pairs.first()
            sb.append("[Session start — Turn #1]\n")
            sb.append("User: ").append(clip(first.first, 700)).append("\n")
            sb.append("Mythos: ").append(clip(first.second, 900)).append("\n")

            val middleEnd = pairs.size - maxRecent
            if (middleEnd > 1) {
                sb.append("\n[Summary of middle turns #2..#").append(middleEnd).append("]\n")
                for (i in 1 until middleEnd) {
                    val (u, a) = pairs[i]
                    sb.append("- #").append(i + 1).append(" User: ").append(oneLine(u, 140))
                        .append(" -> Mythos: ").append(oneLine(a, 180)).append("\n")
                }
            }
            sb.append("\n[Recent conversation]\n")
            val recentStart = pairs.size - maxRecent
            for (i in recentStart until pairs.size) {
                val (u, a) = pairs[i]
                sb.append("User: ").append(clip(u, 700))
                    .append("\nMythos: ").append(clip(a, 1500)).append("\n")
            }
        } else {
            for ((u, a) in pairs) {
                sb.append("User: ").append(clip(u, 700))
                    .append("\nMythos: ").append(clip(a, 1500)).append("\n")
            }
        }

        val lastPair = pairs.lastOrNull()
        if (lastPair != null && isInterruptedReply(lastPair.second)) {
            sb.append("\n[ATTENTION — PREVIOUS TASK INTERRUPTED MID-WAY]\n")
            sb.append("Unfinished request: ").append(clip(lastPair.first, 600)).append("\n")
            sb.append("The user may have just switched AI keys/providers due to exhausted tokens/quota. ")
            sb.append("Inspect existing files/project progress, then continue the pending work per the new message below without restarting from scratch.\n")
        }

        sb.append("\nNew message from user:\n").append(newMessage)
        return sb.toString()
    }

    /**
     * Jangkar singkat untuk disisipkan ke `sysText()` agar agen API/lokal tetap tahu tujuan awal sesi
     * dan tugas yang terhenti walaupun pengguna baru mengganti kunci/penyedia AI.
     */
    fun buildSystemSessionAnchor(history: List<Hist>): String {
        val userTurns = history.filter { it.role == 0 && !it.text.startsWith(SYS_PREFIX) && it.text.isNotBlank() }
        if (userTurns.size < 2) return ""
        val firstGoal = clip(userTurns.first().text.trim(), 500)
        val pairs = extractPairs(history)
        val sb = StringBuilder()
        sb.append("\nCROSS-AI SESSION CONTEXT: This conversation continues the same chat session (the user may switch AI keys/providers/models at any time). ")
        sb.append("Always preserve context from the beginning of the session.\n")
        sb.append("Initial session goal/message: ").append(oneLine(firstGoal, 500))
        if (pairs.size > 2) {
            val recentTopics = pairs.takeLast(3).joinToString(" | ") { oneLine(it.first, 90) }
            sb.append("\nRecent turn topics: ").append(recentTopics)
        }
        val prevInterrupted = pairs.dropLast(1).lastOrNull { isInterruptedReply(it.second) }
            ?: pairs.lastOrNull()?.takeIf { isInterruptedReply(it.second) }
        if (prevInterrupted != null) {
            sb.append("\nNote: The previous task was interrupted (e.g. token/quota exhausted) on request: ")
                .append(oneLine(prevInterrupted.first, 240))
                .append(". Inspect existing progress and continue seamlessly.")
        }
        return sb.toString()
    }

    /**
     * Bungkus pesan untuk penyedia CLI (Codex / Gemini CLI / Claude Code) agar membawa konteks
     * dari sesi chat sebelumnya saat pengguna berpindah dari AI API ke CLI di chat yang sama.
     */
    fun buildCliMessageWithHistory(
        history: List<Hist>,
        userMsg: String,
        maxRecent: Int = CLI_RECENT_PAIRS
    ): String {
        val pairs = extractPairs(history)
        if (pairs.isEmpty()) return userMsg
        return buildTaskWithHistory(pairs, userMsg, maxRecent = maxRecent)
    }

    private fun clip(s: String, max: Int): String =
        if (s.length <= max) s else s.take(max).trimEnd() + "…"

    private fun oneLine(s: String, max: Int): String =
        clip(s.replace(Regex("\\s+"), " ").trim(), max)
}
