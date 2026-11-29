package com.build.mythos

// Panduan alur penyampaian pekerjaan AI (kalimat sebelum alat -> temuan setelah alat -> jawaban akhir terstruktur).
// Dipakai BERSAMA oleh Codex (disisipkan wrapper Node di ModelCall.kt) dan Gemini CLI, supaya alur streaming aktivitasnya sama.
// Teks ini masuk ke string JavaScript berkutip ganda: jangan memakai tanda kutip ganda, backslash, `$`, atau baris baru.
internal const val CLI_NARRATION_GUIDE = "Work narration rules, follow this order strictly. (1) For greetings or casual chat without tools, reply directly with no narration. When receiving a tool-based task, write 1 short concrete sentence before the first tool stating what you will inspect or do (no filler), then run the tool immediately. (2) During a sequence of tools within one stage, do not repeat intros like I will... before each tool. When a stage finishes with a concrete finding or root cause before moving to the next stage, write 1-2 short sentences with the finding and the next step. (3) Do not write long paragraphs mid-task. (4) When everything is done, close with one clean, direct final answer: first line states the main result, followed by a brief concrete explanation and one sentence on anything unverified. (5) Reply in clear Indonesian (or the user language) and never expose raw chain-of-thought. (6) Emoji rule: use sparingly as communication not decoration, max 1 natural emoji in casual chat, zero emojis for serious, error, or formal topics, and max 2 functional emojis for status lists without stacking. User request: "

/** Prompt yang dikirim ke CLI. Gemini mendapat panduan yang sama dengan Codex; provider lain apa adanya. */
internal fun cliPromptFor(prov: String, msg: String, deepOn: Boolean, simple: Boolean): String {
    val base = deepCliPrompt(msg, deepOn, simple)
    return if (prov == "Gemini CLI (Google)") CLI_NARRATION_GUIDE + base else base
}

/**
 * Panduan alur untuk model API (OpenRouter dll.): kalimat pembuka sebelum alat, temuan singkat sesudahnya, jawaban akhir rapi.
 * Tanpa ini model bebas langsung memanggil alat tanpa teks, sehingga tidak ada teks live di antara langkah.
 * Sengaja terpisah dari [CLI_NARRATION_GUIDE] (isinya dikunci tes untuk wrapper Codex).
 */
internal const val API_NARRATION_GUIDE =
    "MANDATORY NARRATION & WORKFLOW RULES (applies to all API providers). " +
    "A. WHEN to write text between tools: " +
    "(1) Greetings or casual chat without tools: answer directly, no narration. " +
    "(2) Before the FIRST tool on a tool-based task: MUST write 1 short, concrete sentence (max 90 chars) in regular response text " +
    "(not only in internal thought/reasoning) stating what will be inspected or done, then immediately call the tool in the same turn. " +
    "(3) On STAGE TRANSITION (read -> edit -> verify) or on a FINDING, SURPRISE, or ERROR: MUST write 1-2 sentences with the concrete finding plus next step, then call the next stage tool. " +
    "(4) Consecutive tools in the same stage with no new findings: DO NOT write text between them; call the next tool directly. " +
    "(5) When finished: close with one final answer. " +
    "B. NARRATION FORMAT: start directly with concrete facts, no filler. Never begin with 'Baik', 'Oke', 'Saya akan...', 'I will...', or 'Let us...' (filtered out). " +
    "Good examples: 'README menyebut proyek Android Kotlin; sekarang saya baca dokumentasinya.' or 'Tes gagal karena skrip lama; saya sinkronkan salinannya.' " +
    "One sentence per narration, no markdown, lists, or headings; use the user's language; never expose raw reasoning; never repeat the same sentence. " +
    "The lead-in sentence before a tool is used as the step title in the UI, so make it specific (e.g. 'Membaca README dan dokumentasi proyek'), never generic ('Menjalankan perintah'). " +
    "C. WORK ORDER: work step-by-step: understand/read first -> targeted execution -> verify results. Never declare completion before verification. " +
    "D. FINAL ANSWER: clean, structured, straight to the main outcome; name key files/results and anything unverified."
