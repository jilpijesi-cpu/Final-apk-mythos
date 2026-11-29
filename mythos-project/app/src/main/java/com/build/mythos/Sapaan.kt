package com.build.mythos

/** Sebutan bawaan untuk pengguna. Bisa diganti lewat preferensi "sapaan" tanpa mengubah kode lain. */
internal const val SAPAAN_BAWAAN = "BOS"

/** Instruksi sapaan, salam, dan emoji dalam satu baris pendek. Murni Kotlin supaya bisa diuji sebagai tes JVM. */
internal fun sapaanInstruction(nama: String?): String {
    // Buang tanda kutip dan baris baru supaya nilai preferensi tidak bisa menyisipkan instruksi lain.
    val n = (nama ?: "").replace(Regex("[\"'\\r\\n]"), " ").trim().take(30).ifBlank { SAPAAN_BAWAAN }
    return "Address the user as \"$n\" naturally (never in code/commands), match their greeting, and use emojis sparingly (max 1 in casual chat, 0 in technical/formal replies, never in code)."
}

/** Aturan emoji untuk semua prompt sistem: alat komunikasi yang relevan, tidak berlebihan, tidak masuk ke kode/perintah. */
internal const val EMOJI_RULE =
    "Emoji is a communication aid, not decoration: max 1 natural emoji in casual chat; zero emojis for serious, technical, error, or formal topics; " +
    "max 2 functional emojis (✅, ⚠️, ❌, 📌) for guides/status without stacking. Never use emojis in shell commands, code, file contents/names, or commits."

/** Nama yang tampil pada sapaan layar kosong dan avatar drawer. Bisa diganti lewat preferensi "nama_tampil". */
internal const val NAMA_TAMPIL_BAWAAN = "Jefri Nicholee"

/** Kalimat sapaan di layar kosong. */
internal fun sapaanKosong(nama: String): String = "Halo, ${nama.trim().ifBlank { NAMA_TAMPIL_BAWAAN }}"

/** Aturan balasan sapaan: sapaan dibalas sapaan yang sama; salam keagamaan hanya bila pengguna memakainya. */
internal const val GREETING_RULE =
    "Match the user's greeting style (e.g. reply to \"Halo\" with \"Halo\"); use religious greetings only when the user uses them."

/**
 * Teks bawaan untuk uji coba kirim pesan (email, WhatsApp, Telegram) saat pengguna hanya menyuruh "tes kirim"
 * tanpa menyebut isinya. Singkat, jelas, profesional. Murni Kotlin supaya bisa diuji sebagai tes JVM.
 */
internal fun pesanTesBawaan(nama: String?): String {
    // Buang tanda kutip dan baris baru supaya nama dari preferensi tidak bisa menyisipkan instruksi lain.
    val n = (nama ?: "").replace(Regex("[\"'\\r\\n]"), " ").trim().take(40).ifBlank { NAMA_TAMPIL_BAWAAN }
    return "Halo,\nSaya Mythos AI, asisten pribadi $n.\nPesan ini adalah uji coba pengiriman otomatis; tidak perlu dibalas."
}

/** Subjek bawaan untuk uji coba email. */
internal const val SUBJEK_TES_BAWAAN = "Uji coba pesan dari Mythos AI"
