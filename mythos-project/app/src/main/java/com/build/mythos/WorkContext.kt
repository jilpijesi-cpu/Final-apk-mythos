package com.build.mythos

// "Konteks kerja": blok yang SELALU ada di prompt sistem agar agen tidak kehilangan arah pada pesan pendek, ambigu, atau salah ketik.
// Isinya fakta yang diperiksa tiap giliran, bukan ingatan model: folder kerja chat ini, proyek yang benar-benar ada di sana, dan
// beberapa permintaan pengguna terakhir (tetap ada walau riwayat lama terpangkas oleh anggaran konteks).
// Logika murni ada di WorkContextRules (teruji JVM).

internal object WorkContextRules {
    /** Subfolder operasional workspace; bukan proyek. */
    private val KNOWN = setOf("projects", "artifacts", "attachments", "backups", "logs", "memory")
    const val MAX_PROJECTS = 8

    /**
     * Daftar proyek dari keluaran `ls -1dt` (terbaru dulu): folder di projects/aktif dan folder tingkat atas folder kerja
     * (mis. hasil ekstrak manual oleh agen) selain subfolder operasional. Hasil relatif terhadap [root].
     */
    fun projectsFrom(lsLines: List<String>, root: String): List<String> {
        val r = root.trimEnd('/')
        val out = LinkedHashSet<String>()
        for (raw in lsLines) {
            val line = raw.trim()
            if (!line.endsWith("/") || !line.startsWith("$r/")) continue
            val rel = line.removePrefix("$r/").trimEnd('/')
            if (rel.isEmpty() || rel.contains("..")) continue
            val ok = when {
                rel.startsWith("projects/aktif/") -> rel.removePrefix("projects/aktif/").let { it.isNotEmpty() && !it.contains('/') }
                else -> !rel.contains('/') && rel !in KNOWN && !rel.startsWith(".")
            }
            if (ok) out.add(rel)
            if (out.size >= MAX_PROJECTS) break
        }
        return out.toList()
    }

    private val SAFE_NAME = Regex("^[A-Za-z0-9._-]{1,64}$")

    /**
     * Folder chat kosong tetapi ada salinan source di reference/: beri agen path ABSOLUT dan cara menyalinnya,
     * agar tidak menyimpulkan "tidak ada proyek" atau menebak path relatif yang salah. Null bila tidak ada yang bisa ditunjuk.
     * reference/ boleh DIBACA langsung; hanya perubahan yang harus dilakukan pada salinan di projects/aktif.
     */
    fun emptyWorkspaceHint(root: String, refRoot: String?, refNames: Collection<String>, claimEmpty: Boolean = true): String? {
        val ref = refRoot?.trimEnd('/')?.takeIf { it.isNotEmpty() } ?: return null
        val names = refNames.filter { SAFE_NAME.matches(it) && !it.startsWith(".") }.take(MAX_PROJECTS)
        if (names.isEmpty()) return null
        val first = names.first()
        return (if (claimEmpty) "This chat workspace is EMPTY" else "This chat workspace has no projects yet") + ", but read-only source copies exist in $ref: " + names.joinToString(", ") + ". " +
            "Other chats must not be touched, so relative paths like \"$first\" will not be found here; use absolute path \"$ref/$first\". " +
            "Reading/auditing directly from reference/ is allowed. To edit, copy first: " +
            "mkdir -p '$root/projects/aktif' && cp -r '$ref/$first' '$root/projects/aktif/$first', then work on the copy. " +
            "Do not conclude there is no project, and never call tools with an empty or null path."
    }

    /** Beberapa permintaan pengguna terakhir (lama -> baru): satu baris, dipotong, tanpa yang kosong. */
    fun recentAsks(userTexts: List<String>, n: Int = 4, maxChars: Int = 140): List<String> =
        userTexts.map { it.trim().replace(Regex("\\s+"), " ") }
            .filter { it.isNotEmpty() }
            .takeLast(n)
            .map { if (it.length > maxChars) it.take(maxChars - 1) + "…" else it }

    /**
     * [installed] = versi aplikasi yang TERPASANG di HP; [versions] = versi proyek di ruang kerja (kunci: path relatif);
     * [refVersions] = versi salinan source di reference/ (kunci: nama subfolder). Ketiganya opsional agar pemanggil lama tetap jalan.
     */
    fun block(
        root: String,
        projects: List<String>,
        asks: List<String>,
        installed: AppVersion? = null,
        versions: Map<String, FolderVersion> = emptyMap(),
        refVersions: Map<String, FolderVersion> = emptyMap(),
        syncNote: String? = null,
        refRoot: String? = null,
        attachments: List<String> = emptyList(),
        projectsKnown: Boolean = true
    ): String {
        val sb = StringBuilder()
        sb.append("WORK CONTEXT (app-verified facts for this turn; check this before guessing):\n")
        sb.append("- Dedicated workspace for this chat: ").append(root).append(". Files uploaded in this chat are in ").append(root).append("/attachments/.\n")
        if (installed != null) {
            sb.append("- MYTHOS app INSTALLED on this phone: version ").append(VersionCheck.label(installed.name, installed.code)).append(". ")
            sb.append("That is the sole meaning of \"app\" / \"aplikasi\" or \"MYTHOS\" in requests. Workspace contents are NOT automatically that app: ")
            sb.append("folders may be another version, and source copies in reference/ were created once at migration and are not updated on app upgrades.\n")
            val shown = projects.mapNotNull { p -> versions[p]?.let { v -> p to v } }
            if (shown.isNotEmpty()) {
                sb.append("- Project versions in workspace: ")
                sb.append(shown.joinToString("; ") { (p, v) ->
                    val t = VersionCheck.tag(installed, v)
                    p + " = " + VersionCheck.label(v.name, v.code) + (if (t != null) " [" + t + "]" else " [matches installed]")
                })
                sb.append(".\n")
            } else if (projects.isNotEmpty()) {
                sb.append("- Workspace project version is unreadable (not an Android project or not inspected); do not assume it matches the installed app.\n")
            }
            if (refVersions.isNotEmpty()) {
                sb.append("- Source copies in reference/: ")
                sb.append(refVersions.entries.joinToString("; ") { (n, v) ->
                    val t = VersionCheck.tag(installed, v)
                    n + " = " + VersionCheck.label(v.name, v.code) + (if (t != null) " [" + t + "]" else " [matches installed]")
                })
                sb.append(".\n")
            }
            val sameAsInstalled = shown.filter { (_, v) -> VersionCheck.compare(installed, v) == VersionRel.SAME }.map { it.first }
            if (sameAsInstalled.isNotEmpty()) {
                sb.append("- INSTALLED APP SOURCE (same version): ").append(sameAsInstalled.joinToString(", "))
                sb.append(". Requests to audit or modify the \"app\"/\"MYTHOS\" must target this folder, NOT another folder, unless the user specifies otherwise.\n")
            }
            if (syncNote != null) sb.append("- ").append(syncNote).append("\n")
            SourceSync.sourceGapNote(installed, versions.values + refVersions.values)?.let { sb.append("- ").append(it).append("\n") }
        }
        if (projects.isEmpty()) {
            if (projectsKnown) sb.append("- No projects in this workspace yet.\n")
            else sb.append("- Project list was not scanned on this turn (does NOT mean empty). Check folder contents with ls before concluding anything.\n")
            if (attachments.isNotEmpty()) {
                sb.append("- This workspace is NOT empty: there are ").append(attachments.size).append(" user attachment(s) in ").append(root)
                    .append("/attachments/ (").append(attachments.takeLast(5).joinToString(", ") { it.take(60) })
                    .append("). Work on those files from there; never claim a file is missing before checking its path with ls.\n")
            }
            emptyWorkspaceHint(root, refRoot, refVersions.keys, claimEmpty = projectsKnown && attachments.isEmpty())
                ?.let { sb.append("- ").append(it).append("\n") }
        } else {
            sb.append("- Projects in this workspace (newest first): ").append(projects.joinToString(", ")).append(".\n")
            sb.append("- When the user says \"project\", \"proyek\", \"this\", or \"it\" without a name, they mean: ").append(projects.first()).append(".\n")
        }
        if (asks.isNotEmpty()) {
            sb.append("- Recent user requests (oldest to newest): ")
            sb.append(asks.mapIndexed { i, a -> "${i + 1}) \"$a\"" }.joinToString(" "))
            sb.append("\n")
        }
        sb.append("INTERPRETATION RULE: short, ambiguous, or typo-like messages (e.g. \"Adit\" for \"Audit\", \"Proyek nya\") continue ")
        sb.append("the requests above and refer to projects in this workspace. Interpret via this context FIRST: do not search the web for them ")
        sb.append("and do not ask back \"what would you like to do\" when the intent is already clear from prior requests. ")
        sb.append("This rule does not apply if the message mentions \"app\"/\"aplikasi\", \"MYTHOS\", or \"upgrade\", or if folder versions differ from installed: ")
        sb.append("in those cases workspace contents are not the automatic answer. ")
        sb.append("Ask only if two interpretations with different outcomes remain after using this context; otherwise state your best interpretation and proceed.\n")
        sb.append("INSTALLED APP RULE: before auditing, editing, or upgrading the \"app\", confirm which folder is intended and match its version ")
        sb.append("against the installed version (validate_project and self_audit show both). If versions differ or are unreadable, state the difference and ask ")
        sb.append("which folder is intended via ask_user; never silently proceed with the newest folder. Every audit report must name the exact folder and version ")
        sb.append("inspected, and the installed app's state must never be inferred from a folder of a different version.")
        return sb.toString()
    }
}

/** Cache proyek per folder kerja; diisi di awal setiap tugas (thread latar), dibaca saat menyusun prompt. */
@Volatile private var cachedProjects: Pair<String, List<String>>? = null

/** Versi proyek di folder kerja dan di reference/ (hasil probe yang sama dengan daftar proyek). */
@Volatile private var cachedVersions: Triple<String, Map<String, FolderVersion>, Map<String, FolderVersion>>? = null

/** Catatan satu kali: berangkas baru disalin ulang karena aplikasi naik versi (hilang bila proses aplikasi mati). */
@Volatile private var cachedSyncNote: String? = null

internal fun MainActivity.refreshWorkContext() {
    val root = workspaceRoot().trimEnd('/')
    try {
        val notes = ArrayList<String>()
        try { syncBerangkasIfNeeded()?.let { notes.add(it) } } catch (e: Exception) { logQuiet("WorkContext.kt", e) }
        try { syncOwnSourceIfNeeded()?.let { notes.add(it) } } catch (e: Exception) { logQuiet("WorkContext.kt", e) }
        if (notes.isNotEmpty()) cachedSyncNote = notes.joinToString(" ")
    } catch (e: Exception) {
        logQuiet("WorkContext.kt", e)
    }
    try {
        val ref = referenceRoot().trimEnd('/')
        val targets = "${sh("$root/projects/aktif")}/*/ ${sh(root)}/*/ ${sh(ref)}/*/"
        val r = termux(VersionCheck.dirProbe(targets), limit = 8000, timeoutSec = 15, useWorkdir = false, killable = false)
        if (r.startsWith("exit=0")) {
            val lines = r.lines()
            cachedProjects = root to WorkContextRules.projectsFrom(lines, root)
            cachedVersions = Triple(root, VersionCheck.parseDirs(lines, root), VersionCheck.parseDirs(lines, ref))
        }
    } catch (e: Exception) {
        logQuiet("WorkContext.kt", e)
    }
}

/** Versi aplikasi yang terpasang (null bila PackageManager gagal); dipakai blok konteks dan validate_project. */
internal fun MainActivity.installedVersion(): AppVersion? = try {
    val info = packageManager.getPackageInfo(packageName, 0)
    AppVersion(info.versionName ?: "?", versionOf(info))
} catch (e: Exception) {
    null
}

internal fun MainActivity.workContextBlock(): String {
    val root = workspaceRoot().trimEnd('/')
    val projectsKnown = cachedProjects?.first == root
    val projects = cachedProjects?.takeIf { it.first == root }?.second.orEmpty()
    val cv = cachedVersions?.takeIf { it.first == root }
    val asks = synchronized(hist) { hist.filter { it.role == 0 }.map { it.text } }
    return "\n" + WorkContextRules.block(
        homeShort(root), projects, WorkContextRules.recentAsks(asks),
        installedVersion(), cv?.second.orEmpty(), cv?.third.orEmpty(), cachedSyncNote,
        homeShort(referenceRoot()),
        activeAtts().map { it.name }, projectsKnown
    )
}
