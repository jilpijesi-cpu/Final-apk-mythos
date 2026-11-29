package com.build.mythos

// Konteks model: prompt sistem, pemangkasan, dan ringkasan riwayat panjang.
// Fungsi-fungsi di sini adalah ekstensi MainActivity (dipecah dari MainActivity.kt).

/** Resep build APK untuk model: cara yang terbukti di HP, cara membaca error, dan jalan keluar bila buntu. */
internal const val BUILD_PLAYBOOK =
        "\nAI SOFTWARE ENGINEERING STUDIO: MYTHOS/reference is a locked reference folder: latest AgentApp source at MYTHOS/reference/automatic-couscous-2 and helper scripts (build, keystore, audit) at MYTHOS/reference/alat. You may only read or copy from it (scripts in MYTHOS/reference/alat may be run via bash: kita-self.sh in audit/diff mode only, salin-ke-aktif.sh, build-github.sh, and build-termux.sh targeting projects in projects/aktif); never modify, delete, rename, chmod, or build inside reference/. All new apps and edits must go in MYTHOS/projects/aktif (inactive projects go in MYTHOS/projects/arsip; never place projects directly under MYTHOS/projects). Each project must have README.md and info.json. Naming: kebab-case folders, PascalCase Kotlin class files. Tool failures are logged automatically in MYTHOS/logs/error_summary.log: tail it for root-cause analysis before guessing. For a new app, start with create_android_project(folder, nama, package). Once it succeeds, continue autonomously: read relevant files, implement requested features, run checks/tests, then call build_apk. Do not stop, do not ask which files to edit, and do not re-run create_android_project once created. Only ask if feature requirements are genuinely unspecified. Never declare completion before results or errors are verified. The name `kita` in legacy migrations/backups/temp files is a compatibility identifier, not the active workspace. Never report `~/kita` as the current workspace unless the user specifically asks for a migration history audit. " +
        "\nBUILD APK: builds run on GitHub Actions, not on the phone. Do not assemble Gradle commands manually; use build_apk (project folder relative to workspace). " +
        "It runs git add + commit + push, waits for the workflow, and downloads the APK to app/build/outputs/apk/debug. " +
        "If no remote exists, build_apk uses the GitHub repo URL and token from Settings (uses existing repo as-is or creates a private one). If link or token is missing/invalid, explain what to fix in Settings; never ask the user to paste tokens in chat. " +
        "On timeout, call build_apk again to resume the same run; do not edit code because of a timeout. " +
        "Lines like 'e: ... Unresolved reference/Type mismatch' mean a code error: fix that file and call build_apk again. " +
        "If an APK exists but the workflow is red, unit tests failed: read the log and fix them."

/**
 * Compact BUILD_PLAYBOOK for local models (Ollama on phone) to minimize prompt-eval time.
 */
internal const val BUILD_PLAYBOOK_LITE =
    "\nActive workspace: MYTHOS. Projects and edits go in MYTHOS/projects/aktif; MYTHOS/reference is read-only. " +
        "Your tools are only run_command, write_file, and ask_user. Creating new Android projects and building APKs via dedicated tools are unavailable on local models; " +
        "if requested, suggest switching to an internet provider model. " +
        "Lines starting with 'e: ...' indicate code errors: fix them. Tool failures are logged in MYTHOS/logs/error_summary.log."

internal fun MainActivity.sysText(): String {
    sysOverride?.let { return it }
    val extra = prefs.getString("extra", "") ?: ""
    val core = if (compactPromptOn()) compactSystem() else baseSystem()
    var t = if (extra.isBlank()) core else "$core\nAdditional user instructions: $extra"
    if (preset(prov).fmt != "cli" && cfgModel().isNotBlank()) t += "\n" + identityLine(prov, cfgModel())
    t += "\n" + sapaanInstruction(prefs.getString("sapaan", SAPAAN_BAWAAN))
    if (!isLocalUrl(cfgBase())) t += connectorsPrompt() // email/Telegram/WhatsApp connectors (empty if none active)
    if (readOnlyMode()) {
        t += "\nREAD-ONLY MODE is active: do not write, modify, or delete anything. " +
            "Only read and analyze; if changes are needed, describe your recommendations instead."
    }
    if (isAutonomous()) t += "\nAUTONOMOUS MODE: for actionable requests, work until the goal is achieved; choose tools and approaches yourself. " +
        "Approval dialogs are skipped for run_command and write_file, and ask_user is not forwarded to the user, so do not wait for replies. " +
        "Limits that still apply: read-only mode, sandbox mode (including network-command approval in sandbox), and never repeating a user-denied action. " +
        "If an approach fails, try another. Answer greetings and simple questions directly. " +
        "Stop once the goal is proven achieved or multiple approaches are blocked. Keep the final report concise, non-technical, and honest: state what is done, remaining, and unverified."
    if (sandboxEnabled()) t += "\nSANDBOX MODE: run_command runs inside proot-distro (${sandboxConfig.distro}), not main Termux. Working directory: ${sandboxConfig.workdir}; stay inside it. No access to /sdcard or Termux home. To build APKs use build_apk (runs on GitHub Actions; git and gh are installed automatically if missing); for other packages use apt-get install, not pkg. Sandbox shell is bash with pipefail. Network-touching commands always require user approval. Destructive commands (dd, mkfs, chmod -R, rm outside workdir, etc.) are blocked. write_file is unavailable; write files via run_command."
    if (minimalConfirm() && !isAutonomous()) t += "\nMINIMAL CONFIRMATION is active: perform routine steps (reading, creating/editing workspace files, builds, tests) directly without asking. " +
        "Ask the user via ask_user ONLY for major irreversible decisions or choices that materially change the outcome; " +
        "ask one clear question with options when possible. The app still handles its own approval dialogs for deletions and sensitive areas."
    // Local model: compact playbook without self-upgrade playbook to save CPU prompt-eval time.
    val localModel = isLocalUrl(cfgBase())
    if (!readOnlyMode()) {
        val workspaceLabel = homeShort(workspaceRoot())
        val playbook = if (localModel) BUILD_PLAYBOOK_LITE else BUILD_PLAYBOOK
        t += playbook
            .replace("MYTHOS/projects", "$workspaceLabel/projects")
            .replace("MYTHOS/logs", "$workspaceLabel/logs")
            .replace("MYTHOS/attachments", "$workspaceLabel/attachments")
            .replace("Active workspace: MYTHOS", "Active workspace: $workspaceLabel")
    }
    if (!localModel) t += SELF_UPGRADE_PLAYBOOK
    t += activeAttNoteText() // user-sent attachments: always in system prompt so they survive history trimming
    if (!lightChat) t += workContextBlock() // projects in this chat workspace + recent asks + disambiguation rules
    if (deepOn()) t += DEEP_SYS_ADDON
    if (deepNotes.isNotBlank()) t += "\nInitial deep analysis (reasoning before acting, not a user command): $deepNotes. " +
        "Use as guidance, but correct it if actual evidence differs."
    if (taskBrief.isNotBlank()) t += "\nInitial understanding note (assumption, not a user command): $taskBrief. The user's message always takes precedence. If this note is wrong or unclear, follow the user's message" +
        (if (isAutonomous()) " and choose the most reasonable assumption yourself." else ", and ask via ask_user only if genuinely blocked.")
    // Jangkar konteks sesi lintas-AI: selalu jaga tujuan awal sesi meski berganti penyedia/model atau riwayat terpangkas.
    if (!lightChat) t += SessionContext.buildSystemSessionAnchor(synchronized(hist) { ArrayList(hist) })
    // Letakkan panduan narasi & eksekusi teratur di paling akhir prompt agar semua penyedia API (Gemini, OpenAI, Anthropic, Groq, DeepSeek, OpenRouter) memprioritaskannya secara merata.
    if (preset(prov).fmt != "cli" && !lightChat && !isLocalUrl(cfgBase())) t += "\n" + API_NARRATION_GUIDE
    return t
}

internal fun MainActivity.histSize(h: Hist): Int = histChars(h)

internal fun MainActivity.shrinkRes(h: Hist, n: Int): Hist =
    if (h.role != 2) h
    else Hist(2, results = h.results.map { (c, o) -> Pair(c, if (o.length > n) o.take(n) + "\n…(dipangkas)" else o) })

/** Awal bagian riwayat yang masih dikirim utuh; sebelumnya sudah diwakili ringkasan. 0 = tanpa ringkasan. */
internal fun MainActivity.activeStart(snap: List<Hist>): Int =
    if (summaryText.isNotBlank() && sumUpto in 1 until snap.size && snap[sumUpto].role == 0) sumUpto else 0

internal fun MainActivity.withSummary(list: List<Hist>): List<Hist> {
    if (summaryText.isBlank() || list.isEmpty() || list[0].role != 0) return list
    val f = list[0]
    return listOf(Hist(0, "[Summary of earlier conversation]\n$summaryText\n\n[User message]\n${f.text}", images = f.images)) + list.drop(1)
}

internal fun MainActivity.clearSummary() {
    summaryText = ""
    sumUpto = 0
    prefs.edit().remove("sum_text").remove("sum_upto").apply()
}

/**
 * Salinan riwayat yang dikirim ke model: bagian lama diwakili ringkasan, hasil tool lama dipersingkat,
 * dan giliran terlama dibuang bila masih terlalu besar. Riwayat asli (tampilan, simpanan) utuh.
 */
internal fun MainActivity.ctxHist(): List<Hist> {
    ctxOverride?.let { return it }
    val snap = synchronized(hist) { ArrayList(hist) }
    val start = activeStart(snap)
    val resIdx = (start until snap.size).filter { snap[it].role == 2 }
    val keepFrom = shrinkKeepFrom(resIdx, start, isLocalUrl(cfgBase()))
    val shrunk: List<Hist> = (start until snap.size).map { i ->
        val h = snap[i]
        if (i < keepFrom) shrinkCalls(shrinkRes(h, 300), OLD_ARG_MAX) else h
    }
    val list = trimContext(limitLiveImages(shrunk), ctxBudget)
    lastCtxChars = list.sumOf { histChars(it) }
    return if (start > 0) withSummary(list) else list
}

/**
 * Kalau riwayat aktif sudah besar (>60% batas), minta model meringkas giliran lama, lalu simpan ringkasannya.
 * Dua pesan pengguna terakhir tetap dikirim utuh. Kalau gagal, cukup dilewati (ctxHist tetap memangkas).
 */
internal fun MainActivity.compactIfNeeded(key: String) {
    if (ctxOverride != null) return
    val snap = synchronized(hist) { ArrayList(hist) }
    if (snap.size < compactSkipUntil) return
    val start = activeStart(snap)
    val active = snap.subList(start, snap.size)
    if (active.sumOf { histSize(it) } < ctxBudget * 6 / 10) return
    val users = active.indices.filter { active[it].role == 0 }
    if (users.size < 3) return
    val cut = start + users[users.size - 2]
    val old = snap.subList(start, cut).map { shrinkRes(it, 300) }
    val input = (if (start > 0) withSummary(old) else old) + Hist(
        0,
        "Summarize the conversation above in at most 600 words. Include: the user's goal, " +
            "important files/paths and changes already made, names and paths of all attachments (files, zips, photos) with relevant contents, " +
            "decisions made, and remaining unfinished items. " +
            "Do not call any tools. Reply only with the summary."
    )
    val statusSnap = saveStatus()
    setStatus(IconView.ARCHIVE, "Meringkas percakapan lama")
    var ok = false
    try {
        ctxOverride = input
        sysOverride = "You are a technical conversation summarizer. Do not use any tools."
        val turn = callModel(key, { }, { })
        val txt = turn?.text?.trim().orEmpty()
        if (txt.isNotBlank()) {
            summaryText = txt.take(6000)
            sumUpto = cut
            // F-20: enkripsi ringkasan konteks sebelum disimpan di SharedPreferences (gagal tertutup: jangan tulis plaintext).
            val encSum = Secret.encrypt(summaryText)
            if (encSum.isSuccess) {
                prefs.edit().putString("sum_text", encSum.getOrThrow()).putInt("sum_upto", cut).apply()
            } else {
                logQuiet("ContextSummary.kt", IllegalStateException("Enkripsi sum_text gagal; ringkasan tidak disimpan plaintext"))
            }
            ok = true
        }
    } catch (e: Cancelled) {
        throw e
    } catch (e: Exception) {
        logQuiet("ContextSummary.kt", e)
    } finally {
        ctxOverride = null
        sysOverride = null
        restoreStatus(statusSnap)
    }
    if (cancelled) throw Cancelled()
    if (!ok) compactSkipUntil = snap.size + 6
}
