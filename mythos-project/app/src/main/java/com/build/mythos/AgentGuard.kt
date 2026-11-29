package com.build.mythos

// Pengaman keberhasilan agen (logika murni, tanpa android.*, diuji di AgentGuardTest):
// verifikasi: agen tidak boleh berhenti bila build terakhir gagal / kode baru diubah tanpa build yang berhasil sesudahnya.
// Keputusan memakai fakta nyata dari RunLog, bukan tebakan.

/** Awalan pesan sistem di riwayat: tidak ditampilkan sebagai gelembung pengguna saat riwayat dipulihkan. */
internal const val SYS_PREFIX = "[SISTEM] "

/** Berapa kali agen boleh diminta memverifikasi dalam satu tugas (cegah putaran tanpa akhir dan boros kuota). */
internal const val MAX_VERIFY_NUDGES = 3

private val CODE_EXT = setOf("kt", "java", "kts", "gradle")

internal fun isCodeFile(path: String): Boolean = path.substringAfterLast('.', "").lowercase() in CODE_EXT

/**
 * Pesan pengingat bila agen belum boleh dianggap selesai, atau null bila boleh.
 * (a) build terakhir gagal dan belum ada build berhasil sesudahnya; atau
 * (b) file kode (kt/java/kts/gradle) berhasil ditulis dan belum ada build berhasil sesudahnya.
 */
internal fun verificationNudge(
    steps: List<StepRecord>,
    lastFailOut: String? = null,
    nudgesUsed: Int = 0,
    sandbox: Boolean = false
): String? {
    val lastBuildOk = steps.indexOfLast { it.kind == ActivityKind.BUILD && it.state == StepState.OK }
    val lastBuildFail = steps.indexOfLast { it.kind == ActivityKind.BUILD && it.state == StepState.FAIL }
    if (lastBuildFail > lastBuildOk) {
        // Model kecil mudah menyerah bila diberi jalan keluar "jelaskan mengapa tidak bisa". Jalan keluar itu
        // baru dibuka di dorongan terakhir; sebelumnya agen wajib memanggil alat dengan perbaikan hasil diagnosis.
        val dx = lastFailOut?.let { diagnoseFailure("./gradlew assembleDebug", it, sandbox) }
        val finalChance = nudgesUsed >= MAX_VERIFY_NUDGES - 1
        return SYS_PREFIX + "The last build FAILED and no build has succeeded since. " +
            (if (dx != null) "Detected cause from the raw error: ${dx.cause}. Do this now: ${dx.fix} "
            else "Quote the first real error line, fix the root cause, and run the build again. ") +
            "Do not reply with text only: call a tool now. " +
            (if (finalChance) "This is the final attempt. If it still fails after trying, report the raw error, evidence, and everything you tried."
            else "Do not claim it is impossible before running the fix above and reading the output.")
    }
    val lastCodeWrite = steps.indexOfLast { it.tool == "write_file" && it.state == StepState.OK && isCodeFile(it.target) }
    if (lastCodeWrite >= 0 && lastCodeWrite > lastBuildOk) {
        return SYS_PREFIX + "You modified code files without running a successful build afterward. " +
            "Run the project build/tests to verify your changes work, then report the actual result. " +
            "If building is genuinely unavailable in this environment (e.g. sandbox mode without build tools), " +
            "state honestly that the changes are unverified."
    }
    return null
}

/** Hasil untuk perintah yang melewati batas waktu. Diawali "exit=" agar pengaman bisa mengenalinya. */
internal fun timeoutResult(timeoutSec: Long): String =
    "exit=124 Timeout: command exceeded ${timeoutSec}s limit and was forcefully terminated (process is dead).\n" +
        "Check partial output in logs or cache first. Completed downloads and build artifacts are usually cached, " +
        "so for builds call build_apk again (it resumes rather than starting over); do not edit code just because of a timeout. " +
        "For other commands, break the work into smaller steps."

/** Respons model kosong (tanpa teks dan tanpa panggilan alat): diulang sekali pada model yang sama, lalu dialihkan ke model lain. */
internal const val MAX_EMPTY_RETRIES = 1
