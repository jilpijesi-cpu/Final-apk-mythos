package com.build.mythos

import java.io.File
import java.io.IOException
import java.time.LocalDate
import org.json.JSONObject

// Sisi Android dari pendamping dana tertahan (ekstensi MainActivity). Logika murni ada di DanaTertahan.kt (teruji).
// Data kasus disimpan terenkripsi (Keystore lewat readChatText/writeChatText), atomik, dan hanya di perangkat ini.
// Tidak ada alat yang mengirim pesan sendiri: pengiriman surat tetap lewat email_kirim dengan gerbang persetujuannya.

internal val DANA_TOOL_NAMES = listOf("kasus_dana_buat", "kasus_dana_catat", "kasus_dana_lihat", "kasus_dana_draf")

internal fun danaToolDecls(desk: String): List<JSONObject> = listOf(
    declOpt(
        "kasus_dana_buat",
        "Purpose: record a new held-funds case on an Indonesian platform (stored encrypted on device). Usage: provide platform, jenis (kyc|fraud|sengketa|bekukan|tunda|lainnya), nominal, tanggal_tahan, and optional referensi and alasan. Notes: guidance and tracking only—CANNOT unlock/release funds or move money; never request or accept PIN, OTP, verification codes, passwords, or card numbers; act only on the user's own account/data, never third parties; never fabricate facts or assist false claims; warn about fund-release scams or upfront-fee fraud if indicators appear.",
        setOf("referensi", "alasan"),
        "deskripsi" to desk,
        "platform" to "Name of the app or company holding the funds (e.g. e-wallet, bank, marketplace)",
        "jenis" to "kyc | fraud | sengketa | bekukan | tunda | lainnya",
        "nominal" to "Amount in IDR, e.g. 1500000, Rp1.500.000, or 1,5jt",
        "tanggal_tahan" to "Date funds were held: yyyy-MM-dd or dd/MM/yyyy",
        "referensi" to "Optional. Ticket or reference number from the platform",
        "alasan" to "Optional. Reason given by the platform to the user"
    ),
    declOpt(
        "kasus_dana_catat",
        "Purpose: add a note (evidence, communication, step) or update the status of a held-funds case. Usage: provide case id (e.g. D001) and optional jenis_catatan, isi, or status. Notes: PIN/OTP/passwords/card numbers are auto-redacted (remind user not to share them); scam indicators trigger a warning; findings outside official platforms are leads only, not proof until verified via official channels.",
        setOf("jenis_catatan", "isi", "status"),
        "deskripsi" to desk,
        "id" to "Case ID, e.g. D001",
        "jenis_catatan" to "Optional if only updating status. bukti | komunikasi | langkah",
        "isi" to "Optional if only updating status. Note content: what happened, who replied, ticket number",
        "status" to "Optional. baru | cs | tiket | regulator | selesai | tutup"
    ),
    declOpt(
        "kasus_dana_lihat",
        "Purpose: list held-funds cases or inspect one case with timeline, next steps, and regulator escalation levels (read-only). Usage: leave id empty for all cases, or provide id for one case. Notes: official channels, numbers, links, and regulator deadlines can change—verify on official agency websites via cari_web before citing them, never from memory.",
        setOf("id"),
        "deskripsi" to desk,
        "id" to "Optional. Case ID; empty = list all cases"
    ),
    declOpt(
        "kasus_dana_draf",
        "Purpose: draft an Indonesian letter from saved case facts (does not send anything). Usage: provide id, tahap (penjelasan|komplain|regulator), and optional nama and kontak. Notes: missing facts are marked with [ISI: ...] for the user to complete; never insert unverified data as fact; show to the user and send via email_kirim only after the user approves the content.",
        setOf("nama", "kontak"),
        "deskripsi" to desk,
        "id" to "Case ID, e.g. D001",
        "tahap" to "penjelasan | komplain | regulator",
        "nama" to "Optional. User's full name matching the account",
        "kontak" to "Optional. Email or phone number registered on the account"
    )
)

/** Folder ruang kerja khusus kasus dana tertahan untuk sesi chat aktif (terisolasi per chat, sama seperti ruang kerja coding). */
private fun MainActivity.danaDir(create: Boolean = true): File {
    val d = File(ccProjectDir(), "dana_tertahan")
    if (create) d.mkdirs()
    return d
}

private fun MainActivity.danaFile(createDir: Boolean = false): File = File(danaDir(createDir), "kasus.json")

/** Susun ringkasan rapi data kasus yang diekstrak ke berkas Markdown di dalam ruang kerja chat ini agar bisa dilihat di menu Ruang kerja. */
private fun MainActivity.syncDanaWorkspaceSummary(list: List<KasusDana>) {
    try {
        val dir = danaDir(true)
        val out = File(dir, "RINGKASAN_KASUS.md")
        val hari = LocalDate.now()
        val body = buildString {
            appendLine("# Ringkasan Kasus Dana Tertahan (Sesi Chat Ini)")
            appendLine()
            if (list.isEmpty()) {
                appendLine("_Belum ada kasus tercatat pada sesi ini._")
            } else {
                for (k in list) {
                    appendLine("## ${k.id} — ${k.platform} (${DanaTertahan.formatRupiah(k.nominal)})")
                    appendLine()
                    appendLine(DanaTertahan.linimasa(k))
                    appendLine()
                    DanaTertahan.tenggat(k)?.let { t ->
                        val late = if (t.isBefore(hari)) " (TERLAMBAT)" else ""
                        appendLine("- **Tindak lanjut disarankan**: $t$late")
                    }
                    appendLine("- **Langkah berikutnya**: ${DanaTertahan.langkahBerikut(k)}")
                    appendLine()
                }
            }
        }
        atomicWriteText(out, body)
    } catch (e: Exception) {
        logQuiet("DanaTertahanIntegration.kt", e)
    }
}

/** Daftar kasus; kosong bila belum ada berkas; null bila berkas ada tetapi tidak terbaca (jangan ditimpa). */
private fun MainActivity.loadDana(): List<KasusDana>? {
    val f = danaFile()
    if (!f.exists()) return emptyList()
    return try {
        DanaTertahan.parse(readChatText(f))
    } catch (e: IOException) {
        null
    }
}

private fun MainActivity.danaFail(card: MainActivity.StepCard, note: String, msg: String): String {
    sawFail = true
    card.finish(false, note, msg, StepState.FAIL)
    return "exit=1 $msg"
}

private fun MainActivity.danaOk(card: MainActivity.StepCard, note: String, text: String): String {
    card.finish(true, note, text.take(1500))
    return "exit=0\n$text"
}

private const val DANA_RUSAK =
    "Berkas kasus tidak bisa dibuka (rusak atau kunci perangkat berubah). Tidak ada yang ditimpa. Jangan menebak isinya; beri tahu pengguna."

private fun MainActivity.simpanDana(list: List<KasusDana>, card: MainActivity.StepCard): String? = try {
    writeChatText(danaFile(createDir = true), DanaTertahan.toJson(list))
    syncDanaWorkspaceSummary(list)
    null
} catch (e: IOException) {
    danaFail(card, "gagal simpan", "Kasus gagal disimpan (enkripsi atau penyimpanan gagal). Tidak ada data yang ditulis tanpa enkripsi.")
}

private fun MainActivity.danaWriteGate(card: MainActivity.StepCard): String? {
    if (!readOnlyMode()) return null
    card.finish(false, "mode hanya baca", state = StepState.DENIED)
    return "Ditolak: mode hanya baca aktif, kasus tidak boleh diubah."
}

internal fun MainActivity.runDanaTool(name: String, args: JSONObject, card: MainActivity.StepCard): String? = when (name) {
    "kasus_dana_buat" -> toolKasusDanaBuat(args, card)
    "kasus_dana_catat" -> toolKasusDanaCatat(args, card)
    "kasus_dana_lihat" -> toolKasusDanaLihat(args, card)
    "kasus_dana_draf" -> toolKasusDanaDraf(args, card)
    else -> null
}

internal fun MainActivity.toolKasusDanaBuat(args: JSONObject, card: MainActivity.StepCard): String {
    danaWriteGate(card)?.let { return it }
    val ada = loadDana() ?: return danaFail(card, "berkas rusak", DANA_RUSAK)
    val k = try {
        DanaTertahan.buat(
            args.optString("platform"), args.optString("jenis"), args.optString("nominal"), args.optString("tanggal_tahan"),
            args.optString("referensi"), args.optString("alasan"), ada, LocalDate.now()
        )
    } catch (e: IllegalArgumentException) {
        return danaFail(card, "ditolak", e.message ?: "Masukan tidak valid.")
    }
    simpanDana(ada + k, card)?.let { return it }
    logApproved("perintah", "kasus_dana_buat ${k.id}", args.optString("deskripsi"), Risk.WRITE, ApprovalMode.AUTO_MINIMAL, true, "kasus dicatat", decision = "otomatis")
    val sens = DanaTertahan.samarkan(args.optString("alasan") + " " + args.optString("referensi")).adaSensitif
    val text = "Kasus ${k.id} dicatat: ${k.platform}, ${DanaTertahan.formatRupiah(k.nominal)}, ${k.jenis.label}.\n" +
        "Langkah berikutnya: ${DanaTertahan.langkahBerikut(k)}\n" +
        (if (sens) "${DanaTertahan.PERINGATAN_SENSITIF}\n" else "") +
        DanaTertahan.PERINGATAN_PENIPUAN
    return danaOk(card, k.id, text)
}

internal fun MainActivity.toolKasusDanaCatat(args: JSONObject, card: MainActivity.StepCard): String {
    danaWriteGate(card)?.let { return it }
    val ada = loadDana() ?: return danaFail(card, "berkas rusak", DANA_RUSAK)
    val id = args.optString("id").trim().uppercase()
    val k = ada.firstOrNull { it.id == id } ?: return danaFail(card, "id tidak ada", "Tidak ada kasus $id. Panggil kasus_dana_lihat untuk daftar.")
    val (baru, warn) = try {
        DanaTertahan.catat(k, args.optString("jenis_catatan"), args.optString("isi"), args.optString("status"), LocalDate.now())
    } catch (e: IllegalArgumentException) {
        return danaFail(card, "ditolak", e.message ?: "Masukan tidak valid.")
    }
    simpanDana(ada.map { if (it.id == id) baru else it }, card)?.let { return it }
    logApproved("perintah", "kasus_dana_catat $id", args.optString("deskripsi"), Risk.WRITE, ApprovalMode.AUTO_MINIMAL, true, "kasus diperbarui", decision = "otomatis")
    val text = "Kasus $id diperbarui. Status: ${baru.status.label}. Catatan: ${baru.catatan.size}.\n" +
        "Langkah berikutnya: ${DanaTertahan.langkahBerikut(baru)}" +
        if (warn.isEmpty()) "" else "\n" + warn.joinToString("\n")
    return danaOk(card, id, text)
}

internal fun MainActivity.toolKasusDanaLihat(args: JSONObject, card: MainActivity.StepCard): String {
    val ada = loadDana() ?: return danaFail(card, "berkas rusak", DANA_RUSAK)
    val hari = LocalDate.now()
    val id = args.optString("id").trim().uppercase()
    if (id.isEmpty()) {
        if (ada.isEmpty()) return danaOk(card, "kosong", "Belum ada kasus. Buat dengan kasus_dana_buat.")
        val telat = ada.count { DanaTertahan.terlambat(it, hari) }
        val text = ada.joinToString("\n") { DanaTertahan.ringkas(it, hari) } +
            if (telat > 0) "\n\n$telat kasus melewati tanggal tindak lanjut yang disarankan (${DanaTertahan.HARI_TINDAK_LANJUT} hari sejak status terakhir; saran aplikasi, bukan ketentuan hukum)." else ""
        return danaOk(card, "${ada.size} kasus", text)
    }
    val k = ada.firstOrNull { it.id == id } ?: return danaFail(card, "id tidak ada", "Tidak ada kasus $id. Panggil kasus_dana_lihat tanpa id untuk daftar.")
    val text = DanaTertahan.linimasa(k) + "\n\n" +
        (DanaTertahan.tenggat(k)?.let { "Tindak lanjut disarankan: $it" + (if (it.isBefore(hari)) " (TERLAMBAT)" else "") + " (saran aplikasi, bukan ketentuan hukum)\n" } ?: "") +
        "Langkah berikutnya: ${DanaTertahan.langkahBerikut(k)}\n\n" +
        "Jenjang regulator (nama lembaga saja; verifikasi kanal resmi lewat cari_web):\n" +
        DanaTertahan.jenjangRegulator().joinToString("\n") { "- $it" } + "\n\n" + DanaTertahan.PERINGATAN_PENIPUAN
    return danaOk(card, id, text)
}

internal fun MainActivity.toolKasusDanaDraf(args: JSONObject, card: MainActivity.StepCard): String {
    val ada = loadDana() ?: return danaFail(card, "berkas rusak", DANA_RUSAK)
    val id = args.optString("id").trim().uppercase()
    val k = ada.firstOrNull { it.id == id } ?: return danaFail(card, "id tidak ada", "Tidak ada kasus $id. Panggil kasus_dana_lihat untuk daftar.")
    val tahap = TahapDraf.parse(args.optString("tahap")) ?: return danaFail(card, "tahap tidak valid", "Tahap harus penjelasan | komplain | regulator.")
    val nama = DanaTertahan.samarkan(args.optString("nama")).teks.take(80)
    val kontak = DanaTertahan.samarkan(args.optString("kontak")).teks.take(80)
    val draf = DanaTertahan.draf(k, tahap, nama, kontak, LocalDate.now())
    try {
        atomicWriteText(File(danaDir(true), "draf_${k.id}_${tahap.kode}.txt"), draf)
    } catch (e: Exception) {
        logQuiet("DanaTertahanIntegration.kt", e)
    }
    val catatan = "Ini DRAF dari fakta yang tersimpan. Tampilkan ke pengguna, minta ia melengkapi semua penanda [ISI: ...] dan memeriksa kebenarannya. " +
        "Jangan kirim sebelum pengguna menyetujui isinya (kirim lewat email_kirim, yang punya gerbang persetujuan sendiri)." +
        if (tahap == TahapDraf.REGULATOR) " Tentukan lembaga yang sesuai dan verifikasi kanal pengaduannya di situs resmi lembaga lewat cari_web." else ""
    return danaOk(card, "draf $tahap", "$draf\n\n---\n$catatan")
}

/** Judul status satu baris untuk langkah agen. */
internal fun danaStatus(name: String): String = when (name) {
    "kasus_dana_buat" -> "Mencatat kasus dana tertahan"
    "kasus_dana_catat" -> "Memperbarui catatan kasus dana"
    "kasus_dana_lihat" -> "Membuka catatan kasus dana"
    "kasus_dana_draf" -> "Menyusun draf surat kasus dana"
    else -> "Mengurus kasus dana tertahan"
}

