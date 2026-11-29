# App Vault (Read-Only)

Vault version: 1 (tracks app version; replaced automatically on upgrade).
The agent may READ and COPY anything here, but must NOT modify it.
Read this index first, then open only what you need.
Tools: `berangkas_baca` (read contents) and `berangkas_salin` (copy to Termux at `~/.mythos/berangkas`, recreated from the app on every call).

## Rules
- `ATURAN.md`: agent working rules (readiness checks, vault usage, builds, secrets). Read at task start.

## Scripts (copy to Termux before running)
- `skrip/kita-cek.sh`: check Termux tool readiness (+ project readiness if folder is given). Read-only. End markers: `KITA_SIAP`, `KITA_PROYEK`.
- `skrip/build-github.sh`: build APK via GitHub Actions (push, wait for workflow, download APK). Markers: `KITA_BUILD` (ok|artifact-only|gagal), `KITA_APK`, `KITA_ARTIFACT`, `KITA_WORKFLOW`, `KITA_TESTS`.
- `skrip/buat-keystore.sh`: generate a new signing keystore on device.

## Guides
- `panduan/PANDUAN_ALAT.md`: built-in agent tools and usage guide.
- `panduan/SANDBOX.md`: sandbox mode (proot-distro): limits and testing steps.

## Templates
- `templat/build-apk.yml`: GitHub Actions workflow for building debug APKs.
- `templat/keystore.properties.example`: sample keystore properties file format (no secret values).

## Integrity
- `SHA256SUMS`: SHA-256 checksum list for all files above. The app verifies integrity before returning vault contents to the agent.
