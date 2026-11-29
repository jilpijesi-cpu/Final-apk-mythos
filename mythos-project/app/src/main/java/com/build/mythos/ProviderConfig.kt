package com.build.mythos

// Konfigurasi penyedia model, penyimpanan kunci API, dan prompt sistem.
// Dipecah dari MainActivity.kt: murni pemindahan, tanpa perubahan perilaku. Fungsi-fungsi di sini adalah
// ekstensi MainActivity; pemanggilnya (di dalam MainActivity maupun berkas lain) tidak perlu diubah.
// Properti yang diubah-ubah (prov, presets, keyWarning, prefs) tetap di MainActivity.

internal fun MainActivity.preset(n: String) = presets.firstOrNull { it.name == n } ?: presets[0]

internal fun MainActivity.readStoredKey(storageName: String): String {
    val raw = prefs.getString(storageName, "") ?: ""
    return when (val result = Secret.decrypt(raw)) {
        is SecretDecryptResult.Success -> result.value
        SecretDecryptResult.Missing -> {
            prefs.edit().remove(storageName).apply()
            keyWarning = "API key lama tidak dapat dibuka karena kunci Keystore hilang. Masukkan ulang API key."
            ""
        }
        SecretDecryptResult.Corrupt -> {
            prefs.edit().remove(storageName).apply()
            keyWarning = "API key tersimpan rusak dan sudah dihapus. Masukkan ulang API key."
            ""
        }
        SecretDecryptResult.KeystoreUnavailable -> {
            keyWarning = "Android Keystore tidak tersedia. API key tidak dibaca; coba lagi atau masukkan ulang nanti."
            ""
        }
    }
}

internal fun MainActivity.pvOf(n: String, k: String): String {
    // Model terkunci (ModelLock.kt): nilai tersimpan diabaikan, jadi semua pembaca model ikut terkunci.
    if (k == "model") lockedModelFor(n)?.let { return it }
    val storageName = "p_${n}_$k"
    return if (k == "key") readStoredKey(storageName) else prefs.getString(storageName, "") ?: ""
}

/** Enkripsi kunci API lama yang masih tersimpan sebagai teks biasa. */
internal fun MainActivity.migrateKeys() {
    val ed = prefs.edit()
    var changed = false
    val warn = "API key lama tidak dapat diamankan dan sudah dihapus. Masukkan ulang API key."
    val names = presets.map { "p_${it.name}_key" } + "key"
    for (k in names) {
        when (val r = migrateStoredKey(prefs.getString(k, "") ?: "", Secret.provider)) {
            KeyMigrationResult.Unchanged -> {}
            is KeyMigrationResult.Encrypted -> { ed.putString(k, r.value); changed = true }
            KeyMigrationResult.Remove -> { ed.remove(k); changed = true; keyWarning = warn }
        }
    }
    if (changed) ed.apply()
}

internal fun MainActivity.effectiveProv(): String = activeProviderOverride.get()?.first ?: prov

internal fun MainActivity.effectiveModelOverride(): String? =
    activeProviderOverride.get()?.let { it.second } ?: modelOverride

/** Daftar seluruh API key yang tersimpan untuk penyedia aktif (mendukung multi-key dari akun berbeda). */
internal fun MainActivity.cfgKeys(): List<String> {
    val p = effectiveProv()
    val raw = pvOf(p, "key").ifEmpty { if (p == "Gemini") readStoredKey("key") else "" }
    return parseApiKeys(raw)
}

internal fun MainActivity.cfgKey(): String = cfgKeys().firstOrNull() ?: ""

internal fun MainActivity.cfgModel(): String {
    val p = effectiveProv()
    return lockedModelFor(p) ?: effectiveModelOverride() ?: pvOf(p, "model").ifEmpty { preset(p).model }
}

internal fun MainActivity.cfgBase(): String {
    val p = effectiveProv()
    return pvOf(p, "base").ifEmpty { preset(p).base }
}

internal fun MainActivity.needsKey(): Boolean {
    val p = effectiveProv()
    return preset(p).fmt != "cli" && !isLocalUrl(cfgBase().trim())
}

internal fun MainActivity.workdir(): String =
    WorkspacePaths.normalizeSetting(prefs.getString("workdir", "MYTHOS") ?: "MYTHOS") ?: "MYTHOS"

internal fun MainActivity.baseSystem(): String {
    val activeProject = activeStudioProjectFolder
    val where = "this chat's dedicated workspace ${homeShort(workspaceRoot())}"
    val projectRule = if (activeProject.isNotBlank())
        "ACTIVE PROJECT: use exact folder '$activeProject' for all subsequent steps."
    else
        "If a new project is created, use the exact folder returned by the tool in subsequent steps."
    return GeneralAssist.IDENTITY + "\n\n" +
        ToolDocs.referenceFor(homeShort(workspaceRoot()), homeShort(referenceRoot())) + "\n\n" +
        "ENVIRONMENT\n" +
        "Commands run in Termux (Android), working directory = $where. $projectRule " +
        "Work strictly inside this chat folder (never touch other chats/...). User attachments are in ${workspaceRoot()}/attachments/. " +
        "Call tools via native function-calling; never output raw tool JSON or shell commands as chat text. " +
        "Permissions are handled by the app's approval dialog, not ask_user; never repeat a denied action."
}

/** Compact system prompt for small-context models. Enabled automatically via [compactPromptOn]. */
internal fun MainActivity.compactSystem(): String {
    val activeProject = activeStudioProjectFolder
    val where = "this chat's dedicated workspace ${homeShort(workspaceRoot())}"
    return GeneralAssist.IDENTITY_COMPACT + "\n\n" +
        ToolDocs.ATURAN_KERJA_GLOBAL + "\n\n" +
        "Commands run in Termux (Android), working directory = $where. " +
        (if (activeProject.isNotBlank()) "ACTIVE PROJECT: use exact folder '$activeProject'. " else "") +
        "Work strictly inside this chat folder; attachments are in ${workspaceRoot()}/attachments/. " +
        "Call all tools via native function-calling (run_command is for shell commands only). Permissions are handled by the app's approval dialog."
}

/** True bila anggaran konteks model ini sudah diperkecil (batas token kecil): pakai prompt dan definisi alat yang ringkas. */
internal fun MainActivity.compactPromptOn(): Boolean = ctxBudget < COMPACT_PROMPT_BELOW
