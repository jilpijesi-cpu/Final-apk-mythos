# Status perbaikan audit keamanan

Diperbarui: 29 November 2026 (audit ulang + pengerjaan residual: pin CLI, coverage gate, targetSdk 35).

Penomoran mengikuti laporan audit menyeluruh `AUDIT-LAPORAN-MYTHOS.md` (AUD-01 … AUD-16).

## Ringkasan status temuan AUD-*

| ID | Severity | Status sekarang | Bukti / catatan perbaikan |
|---|---|---|---|
| AUD-01 | HIGH | **SUDAH** | Fixture test (`AgentGuardTest`, `ContextTrimTest`) selaras dengan `ActivityKind` dan `StepRecord` saat ini. |
| AUD-02 | HIGH | **SUDAH** | Workflow dipisah: build unsigned + job signing terisolasi (`release-signing`). |
| AUD-03 | HIGH | **SUDAH (sebagian)** | keystore.properties dipakai konsisten; CI `-PallowUnsigned=true` + verifikasi SHA-256 fingerprint. |
| AUD-04 | HIGH | **SUDAH** | `atomicWriteText` / `writeChatText` (temp + ATOMIC_MOVE + sync). |
| AUD-05 | HIGH | **SUDAH** | Checkpoint per-chat; legacy global dihapus. |
| AUD-06 | HIGH | **SUDAH (sebagian)** | `bgCancellable` + cancel impor pada `onDestroy`. |
| AUD-07 | MEDIUM | **SUDAH** | commandlinetools di-pin SHA-256 di `build.sh`. |
| AUD-08 | MEDIUM | **SUDAH** | JDK ≥ 17 wajib; pin Gradle/AGP/Kotlin. |
| AUD-09 | MEDIUM | **SUDAH** | Attachment: temp → atomic move + cleanup. |
| AUD-10 | MEDIUM | **SUDAH** | `AgentStepStore` memakai `MutableStateFlow.update`. |
| AUD-11 | MEDIUM | **SUDAH (sebagian)** | CommandPolicy + force + approval. |
| AUD-12 | MEDIUM | **SUDAH** | `redactSecrets` di CrashReporter/CrashActivity. |
| AUD-13 | MEDIUM | **SUDAH** | SHA256SUMS berangkas lulus (termasuk template setelah update SDK 35). |
| AUD-14 | MEDIUM | **SUDAH** | Kover 0.9.1 + `koverVerify` minBound 20% line; langkah CI + artefak laporan. |
| AUD-15 | LOW | **SUDAH** | Lint quality gate wajib. |
| AUD-16 | LOW | **SUDAH (sebagian)** | Residual brittleness substring test diterima. |

## Residual yang dikerjakan (29 Nov 2026)

| # | Temuan | Status | Perubahan |
|---|---|---|---|
| R-02 | Pin versi CLI | **SUDAH** | Claude Code dipatok `@anthropic-ai/claude-code@2.1.326` (`CLAUDE_CODE_VERSION`). Gemini sudah 0.71.1. Codex tetap dari repo Termux (tidak bisa dipatok versi di `pkg`). Tes unit diperbarui. |
| R-05 | compileSdk/targetSdk 34 | **SUDAH** | Naik ke **35**. AGP 8.5.2 → **8.6.1**. Platform/build-tools di CI, `build.sh`, `build-termux.sh`, dan template workflow ikut di-update ke 35. |
| AUD-14 | Coverage gate | **SUDAH** | Plugin Kover + verify rule 20% line coverage; CI menjalankan `koverVerify` dan mengunggah laporan. |

## Residual yang tetap terbuka (keputusan produk)

| # | Temuan | Tingkat | Catatan |
|---|---|---|---|
| R-01 | Workspace absolut tidak dibatasi ke HOME | Sedang | Disengaja; UI sudah memberi alasan gagal yang jelas. |
| R-03 | Isi pesan WA/Telegram/email ke model | Sedang | Butuh opt-in produk. |
| R-04 | Verifikasi signature APK paket lain | Rendah | Hanya paket sendiri yang diverifikasi. |
| R-06 | ProGuard | Rendah | Sudah dipersempit ke enum Mythos. |

## Perubahan file utama

- `app/src/main/java/com/build/mythos/CliLogins.kt` — pin Claude Code
- `app/src/test/java/com/build/mythos/CliLoginsTest.kt` — tes pin Claude
- `build.gradle.kts` — AGP 8.6.1 + plugin Kover
- `app/build.gradle.kts` — compileSdk/targetSdk 35 + blok `kover { verify }`
- `.github/workflows/build-apk.yml` — SDK 35, langkah Kover, artefak laporan
- `build.sh`, `build-termux.sh`, `assets/berangkas/templat/build-apk.yml` — platform 35
- `assets/berangkas/SHA256SUMS` — checksum template diperbarui

## Aturan pembaruan dokumen ini

- Setiap temuan yang selesai dipindahkan ke tabel status dengan bukti berkas/tes.
- Jangan menandai SELESAI sebelum tes unit terkait dapat dikompilasi (idealnya lulus di Gradle).
- Keputusan produk yang residual dicatat terpisah.
