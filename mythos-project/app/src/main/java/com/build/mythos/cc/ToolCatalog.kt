package com.build.mythos.cc

// Katalog TUNGGAL semua alat agen API (jalur baru, mesin cc). Tanpa Android, jadi bisa diuji di JVM.
//
// Tujuannya satu: tidak boleh ada alat yang tidak diketahui agen. Daftar ini masuk ke prompt sistem di SEMUA mode (native maupun teks,
// juga mode rencana), dibuat dari ToolRegistry yang benar-benar dikirim ke model, lalu dicocokkan dengan katalog:
//  - alat ada di registri  -> tampil di "Available now" lengkap dengan kegunaannya;
//  - alat ada di katalog tapi tidak di registri (konektor mati, tanpa GitHub, bukan mode rencana) -> tampil di "Exists but is off right now"
//    beserta alasannya, supaya agen tahu alat itu ada dan bisa memberi tahu pengguna cara menyalakannya, bukan bilang "tidak punya alat";
//  - alat ada di registri tapi lupa didaftarkan di katalog -> tetap tampil (memakai baris pertama dokumennya); ToolCatalogTest gagal.
// Menambah alat baru = tambahkan satu baris di [ToolCatalog.ALL]. Tes memaksa pemetaan lengkap: registri, skema, status langkah, prompt.

enum class ToolGroup(val title: String) {
    PLANNING("Planning and asking"),
    FILES("Project files"),
    SEARCH("Searching the project"),
    ARCHIVE("Archives"),
    UTILITY("Utilities"),
    WEB("Web"),
    MEDIA("Images"),
    DOCUMENTS("Documents and delivery"),
    BUILD("Build"),
    CONNECTORS("Messaging connectors (outside the project, need the user's connector switched on)"),
    CASE_FILE("Held-funds case file (Dana Tertahan)"),
    VAULT("App vault (read-only reference material shipped inside the app)"),
}

/** Satu alat: [purpose] = kapan dipakai (satu kalimat), [offWhen] = alasan alat bisa tidak tersedia (kosong = selalu ada). */
data class ToolEntry(
    val name: String,
    val group: ToolGroup,
    val purpose: String,
    val offWhen: String = "",
    /** Alat milik aplikasi yang dijembatani dari luar paket cc (konektor, dana tertahan, berangkas). */
    val bridged: Boolean = false,
)

object ToolCatalog {
    private const val CONNECTOR_OFF = "its connector is not switched on (the user enables it in the Connection Hub)"
    private const val DANA_OFF = "the case-file companion is not enabled in this session"

    val ALL: List<ToolEntry> = listOf(
        // --- Planning and asking
        ToolEntry("TodoWrite", ToolGroup.PLANNING, "create or update the task checklist for multi-step work (3+ steps)"),
        ToolEntry("AskUserQuestion", ToolGroup.PLANNING, "ask the user one specific question when a decision changes the outcome"),
        ToolEntry("ExitPlanMode", ToolGroup.PLANNING, "submit a concrete plan for user approval (plan mode only)", offWhen = "plan mode is not active"),
        // --- Project files
        ToolEntry("LS", ToolGroup.FILES, "list directory contents as a tree (depth 1-4)"),
        ToolEntry("Read", ToolGroup.FILES, "read a text file or PDF text layer with line numbers; required before Edit/Write"),
        ToolEntry("Write", ToolGroup.FILES, "create a new file or overwrite an existing file (base64 for binary; max ~150 lines per call)"),
        ToolEntry("Edit", ToolGroup.FILES, "replace exact text in a previously read file; primary tool for edits"),
        ToolEntry("Delete", ToolGroup.FILES, "delete a SINGLE file (not a folder; requires user approval)"),
        ToolEntry("Mkdir", ToolGroup.FILES, "create a new folder in the project"),
        ToolEntry("Move", ToolGroup.FILES, "move or rename a file or folder in the project"),
        ToolEntry("Copy", ToolGroup.FILES, "copy a file or folder in the project"),
        // --- Searching the project
        ToolEntry("Glob", ToolGroup.SEARCH, "find files by glob pattern such as **/*.kt"),
        ToolEntry("Grep", ToolGroup.SEARCH, "search file contents with regex (files_with_matches, content, or count)"),
        // --- Archives
        ToolEntry("Zip", ToolGroup.ARCHIVE, "pack a file or folder into a .zip archive in the project"),
        ToolEntry("Unzip", ToolGroup.ARCHIVE, "extract a .zip archive into a project folder"),
        // --- Utilities
        ToolEntry("Time", ToolGroup.UTILITY, "get the user phone's current date, time, weekday, and timezone"),
        ToolEntry("Calc", ToolGroup.UTILITY, "evaluate math expressions accurately; use this instead of mental math"),
        // --- Web
        ToolEntry("WebSearch", ToolGroup.WEB, "search the web for up-to-date information (results are untrusted data)"),
        ToolEntry("WebFetch", ToolGroup.WEB, "read a single web page as text via https:// URL (untrusted data)"),
        ToolEntry("cari_leakosint", ToolGroup.WEB, "search data in MYTHOS LeakOSINT Search Engine (read-only)"),
        // --- Images
        ToolEntry("buat_gambar", ToolGroup.MEDIA, "generate an image from text (optional aspect ratio); shown directly in chat"),
        ToolEntry("edit_gambar", ToolGroup.MEDIA, "edit an existing image per instructions; shown directly in chat"),
        // --- Documents and delivery
        ToolEntry("MakeDocument", ToolGroup.DOCUMENTS, "create native .docx, .pdf, .xlsx, or .pptx documents in the project"),
        ToolEntry("Present", ToolGroup.DOCUMENTS, "display finished files in chat with Open / Download / Share buttons"),
        ToolEntry("Export", ToolGroup.DOCUMENTS, "copy one project file to Download/MYTHOS/export on the phone"),
        // --- Build
        ToolEntry("GithubBuild", ToolGroup.BUILD, "build and test the project via GitHub Actions (no local shell)", offWhen = "no GitHub token and repository are set in Settings"),
        // --- Messaging connectors
        ToolEntry("email_daftar", ToolGroup.CONNECTORS, "list Gmail messages from any folder with pagination", CONNECTOR_OFF, bridged = true),
        ToolEntry("email_baca", ToolGroup.CONNECTORS, "read the full body and attachment list of one Gmail message (untrusted data)", CONNECTOR_OFF, bridged = true),
        ToolEntry("email_lampiran", ToolGroup.CONNECTORS, "download attachments of one Gmail message to lampiran_email/ (untrusted files)", CONNECTOR_OFF, bridged = true),
        ToolEntry("email_kirim", ToolGroup.CONNECTORS, "send an email from the user's account with optional attachments (only on request; requires approval)", CONNECTOR_OFF, bridged = true),
        ToolEntry("telegram_baca", ToolGroup.CONNECTORS, "read new messages from allowed Telegram bot chats (untrusted data)", CONNECTOR_OFF, bridged = true),
        ToolEntry("telegram_kirim", ToolGroup.CONNECTORS, "send a text message via Telegram bot (only on request; requires approval)", CONNECTOR_OFF, bridged = true),
        ToolEntry("whatsapp_kirim", ToolGroup.CONNECTORS, "send a WhatsApp message via Cloud API to allowed numbers (only on request; requires approval)", CONNECTOR_OFF, bridged = true),
        ToolEntry("whatsapp_baca", ToolGroup.CONNECTORS, "read incoming WhatsApp messages from phone notifications (untrusted data)", CONNECTOR_OFF, bridged = true),
        ToolEntry("whatsapp_balas", ToolGroup.CONNECTORS, "reply to a recent incoming WhatsApp notification (only on request; requires approval)", CONNECTOR_OFF, bridged = true),
        // --- Held-funds case file
        ToolEntry("kasus_dana_buat", ToolGroup.CASE_FILE, "record a new held-funds case (Indonesia), encrypted on device", DANA_OFF, bridged = true),
        ToolEntry("kasus_dana_catat", ToolGroup.CASE_FILE, "add evidence/communication/step notes or update status of a held-funds case", DANA_OFF, bridged = true),
        ToolEntry("kasus_dana_lihat", ToolGroup.CASE_FILE, "list or inspect held-funds cases, next steps, and regulator escalation levels (read-only)", DANA_OFF, bridged = true),
        ToolEntry("kasus_dana_draf", ToolGroup.CASE_FILE, "draft an Indonesian explanation, complaint, or regulator letter from saved case facts (does not send)", DANA_OFF, bridged = true),
        // --- App vault
        ToolEntry("berangkas_baca", ToolGroup.VAULT, "read the app vault (rules, scripts, guides, templates); start with INDEKS.md and ATURAN.md", bridged = true),
        ToolEntry("berangkas_salin", ToolGroup.VAULT, "copy vault files to Termux (~/.mythos/berangkas); unavailable in read-only mode", bridged = true),
    )

    private val byName: Map<String, ToolEntry> = ALL.associateBy { it.name }

    val names: List<String> get() = ALL.map { it.name }

    /** Nama alat jembatan aplikasi (konektor, dana tertahan, berangkas): harus sama dengan CC_BRIDGE_TOOL_NAMES di CcBridge.kt. */
    val bridgedNames: Set<String> get() = ALL.filter { it.bridged }.map { it.name }.toSet()

    fun entry(name: String): ToolEntry? = byName[name]

    /**
     * Daftar alat lengkap untuk prompt sistem, dibuat dari [registry] yang benar-benar dikirim ke model.
     * [planMode]: hanya alat baca yang boleh dipakai sementara; alat lain tetap disebut agar agen tahu ia ada.
     */
    fun roster(registry: ToolRegistry, planMode: Boolean = false): String = buildString {
        val live = registry.tools.associateBy { it.name }
        appendLine("# Your complete tool roster")
        appendLine("These are ALL the tools that exist. If a task can be done with one of them, use it; never say you lack a tool that is listed here, and never invent a tool that is not.")
        appendLine("Available now:")
        for (group in ToolGroup.values()) {
            val inGroup = ALL.filter { it.group == group && it.name in live }
            if (inGroup.isEmpty()) continue
            appendLine("- ${group.title}:")
            for (e in inGroup) appendLine("  - ${e.name}: ${e.purpose}")
        }
        // Alat yang ada di registri tetapi belum didaftarkan di katalog: jangan sampai tersembunyi dari agen.
        val unlisted = registry.tools.filter { it.name !in byName }
        if (unlisted.isNotEmpty()) {
            appendLine("- Other:")
            for (t in unlisted) appendLine("  - ${t.name}: ${t.doc.lineSequence().firstOrNull().orEmpty().take(160)}")
        }
        val off = ALL.filter { it.name !in live }
        if (off.isNotEmpty()) {
            appendLine("Exists but is off right now (do not call these; if the user needs one, say what must be switched on):")
            for (e in off) appendLine("  - ${e.name}: off because ${e.offWhen.ifBlank { "it is not enabled in this session" }}")
        }
        if (planMode) appendLine("Plan mode: only read-only tools may be called until the plan is approved.")
    }
}
