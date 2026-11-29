package com.build.mythos

// Diagnosis otomatis: mengenali penyebab umum dari keluaran perintah yang gagal, lalu memberi AI hipotesis akar
// masalah dan langkah pemeriksaan/perbaikan yang berbeda dari sekadar mengulang perintah. Logika murni, bisa diuji unit.

internal class Diagnosis(val cause: String, val fix: String)

private class Rule(val pattern: Regex, val cause: String, val fix: String, val sandboxFix: String? = null)

private fun rule(p: String, cause: String, fix: String, sandboxFix: String? = null) =
    Rule(Regex(p, setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE)), cause, fix, sandboxFix)

private val rules = listOf(
    rule(
        """Illegal option -o pipefail|\[\[: not found|Bad substitution""",
        "script uses bash features but was executed by sh/dash",
        "Run with bash: `bash script.sh` or `bash -c '...'`. Do not use [[ ]], arrays, or pipefail under sh."
    ),
    rule(
        """aapt2.*(daemon|startup failed|exec format|cannot execute|syntax error)|exec format error.*aapt2|AAPT2 .*Daemon startup failed""",
        "Gradle's bundled aapt2 is x86_64 and cannot run on an aarch64 phone",
        "Easiest fix: build via build_apk (runs on GitHub Actions, no local aapt2). Manually in Termux: pkg install aapt2, then pass -Pandroid.aapt2FromMavenOverride=\$(command -v aapt2) to gradle. Do not re-run the build before doing that.",
        "Easiest fix: build via build_apk (runs on GitHub Actions, no local aapt2). Manually in Debian sandbox: apt-get install -y aapt, then pass -Pandroid.aapt2FromMavenOverride=\$(command -v aapt2) to gradle. pkg and \$PREFIX do not exist in sandbox."
    ),
    rule(
        """java\.lang\.OutOfMemoryError|Java heap space|GC overhead limit|Metaspace|Daemon .*(disappeared|was killed)|^Killed${'$'}""",
        "out of memory (JVM or process killed by Android)",
        "Check free memory (free -m). Build via build_apk (GitHub Actions, uses no phone RAM); if staying local, close other apps and run one task at a time. " +
            "If the log only ends with 'Killed' (signal 9) without OutOfMemoryError, Android likely killed Termux's background process (Android 12+): ask the user to keep the screen on and close other apps."
    ),
    rule(
        """Could not resolve|Could not GET|Could not download|UnknownHostException|Connection (timed out|reset|refused)|SSLHandshake|Read timed out|Network is unreachable|Temporary failure in name resolution""",
        "dependency/Gradle download failed due to network, not code",
        "Check connectivity (ping/curl -I https://repo.maven.apache.org). Re-run with --offline if dependencies are cached; otherwise wait for a stable connection and retry once. Do not edit code for this error."
    ),
    rule(
        """HTTP 40[13]\b|Bad credentials|Resource not accessible|Token GitHub .*(tidak valid|belum diisi)|SAML enforcement|GitHub menolak""",
        "GitHub rejected credentials (HTTP 401 = wrong/expired token; 403 = insufficient scopes, rate limit, or SSO authorization needed), not a code bug",
        "Do not edit code or workflow for this error. The Settings token must be a classic token with repo+workflow scopes, or a fine-grained token with Contents, Actions, Workflows (read/write), and Metadata (read) on that repo. For SSO orgs, authorize the token for the org. Check without printing the token: gh auth status or gh api -i user | head -n 20. Then ask the user to update the token in Settings and call build_apk again."
    ),
    rule(
        """SDK location not found|ANDROID_HOME|sdk\.dir|Failed to install the following Android SDK packages|licen[cs]es? .*not accepted|platforms;android""",
        "Android SDK not found or licenses not accepted",
        "Fix in place: check ls ~/android-sdk; if present, run echo \"sdk.dir=\$HOME/android-sdk\" > local.properties and export ANDROID_HOME=\$HOME/android-sdk. Otherwise follow build-termux.sh: install cmdline-tools, then yes | sdkmanager --licenses and sdkmanager \"platforms;android-34\" \"build-tools;34.0.0\". Alternative: use build_apk (SDK is on GitHub Actions)."
    ),
    rule(
        """Timeout waiting to lock|already in use|lock .*held by|Gradle .*is busy""",
        "another Gradle process holds the lock",
        "Run ./gradlew --stop and pkill -f gradle, wait a few seconds, then retry once."
    ),
    rule(
        """No space left on device|ENOSPC""",
        "disk space full",
        "Check df -h and clean unnecessary caches/artifacts (rm -rf app/build .gradle/caches, ~/.gradle/caches/transforms-*) before retrying."
    ),
    rule(
        """command not found|: not found${'$'}|No such file or directory.*(gradlew|bin/)""",
        "command or target file not found",
        "Check with which/ls whether the package is installed (pkg install ...) and path is correct; for ./gradlew run chmod +x gradlew inside the project folder.",
        "Check with which/ls inside the sandbox. Install missing packages with apt-get install -y <pkg> (requires network approval); pkg does not exist in sandbox. For ./gradlew run chmod +x gradlew inside the project folder, or use build_apk."
    ),
    rule(
        """No such file or directory|cannot access '[^']*'|can't cd to|cd: .*(not found|no such)|folder (proyek )?tidak ditemukan""",
        "wrong path: file or folder does not exist at target location (relative paths resolve from workspace root, not previous cwd)",
        "Do not guess paths. Run pwd && ls to inspect active workspace, then ls projects/aktif (active projects) and check the path map in the prompt. Use the exact path returned by create_android_project."
    ),
    rule(
        """Permission denied|EACCES|Operation not permitted""",
        "permission denied",
        "Inspect permissions with ls -l; do not write to /sdcard or other app directories. Run termux-setup-storage if storage access is needed, or work inside Termux home.",
        "No /sdcard or termux-* access in sandbox. Work strictly inside workdir; check permissions with ls -l and chmod +x on executable files (never -R)."
    ),
    rule(
        """Unresolved reference|Type mismatch|Overload resolution ambiguity|e: file:|error: (cannot find symbol|incompatible types)|Expecting (a )?top level declaration""",
        "code compilation error (not an environment issue)",
        "Read the first 'e: file:...' line (file and line number), open that file, fix the root cause (import, name, type), then rebuild. Fix the first error first; later errors are often cascading."
    ),
    rule(
        """Execution failed for task ':app:test|There were failing tests|tests completed, \d+ failed|AssertionError|ComparisonFailure""",
        "unit test failure",
        "Read the report in app/build/reports/tests or 'FAILED' output for test name and message; determine whether code or test is wrong, fix it, then re-run ONLY that test (--tests name)."
    ),
    rule(
        """Unsupported (class file major version|Java version)|requires Java \d+|JAVA_HOME is not set|invalid source release""",
        "Java version mismatch",
        "Check java -version and JAVA_HOME; project requires JDK 17 (pkg install openjdk-17). Or build via build_apk (GitHub Actions, no local JDK).",
        "Check java -version; project requires JDK 17 (apt-get install -y openjdk-17-jdk-headless). Or build via build_apk (GitHub Actions, no local JDK)."
    )
)

/** [sandbox] true bila perintah berjalan di sandbox Debian: saran memakai apt dan path tamu, bukan pkg dan Termux. */
internal fun diagnoseFailure(command: String, output: String, sandbox: Boolean = false): Diagnosis? {
    val text = output.takeLast(6000)
    for (r in rules) {
        if (r.pattern.containsMatchIn(text)) return Diagnosis(r.cause, if (sandbox) r.sandboxFix ?: r.fix else r.fix)
    }
    if (Regex("""exit=124|timeout|dihentikan karena waktu""", RegexOption.IGNORE_CASE).containsMatchIn(text) &&
        Regex("""gradle|build""", RegexOption.IGNORE_CASE).containsMatchIn(command)
    ) {
        return Diagnosis(
            "build timed out (likely dependency download, low memory, or cold build without daemon)",
            "The process was terminated on timeout, but completed downloads and caches remain. Call build_apk again (resumes the same run); do not edit code because of a timeout. If repeated with no progress, check free -m, connectivity, and GitHub Actions."
        )
    }
    return null
}

/** Ditambahkan ke hasil alat setelah beberapa kegagalan beruntun: paksa berhenti menebak dan diagnosis dulu. */
internal const val DEBUG_PROTOCOL =
    "\n\n[Troubleshooting protocol: multiple consecutive failures occurred. DO NOT repeat the same command or guess fixes. " +
        "1) Quote the first actual error line (not a summary). 2) State one root-cause hypothesis. " +
        "3) Verify it with a DIFFERENT diagnostic command (read logs, check versions/memory/network/files). 4) Apply a targeted fix for that cause. " +
        "5) Setting up a phone build environment may hit several failures: keep going as long as each attempt targets a different cause and makes progress. " +
        "6) If three distinct fixes fail with no progress, stop and explain the cause, evidence, and options to the user (including building via GitHub Actions) via final reply or ask_user.]"

internal const val FAIL_STREAK_PROTOCOL_AT = 3
