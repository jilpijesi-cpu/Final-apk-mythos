# Agent Tool Guide (Always Available)

Core tool documentation is also injected into every system prompt (`ToolDocs.REFERENCE` in ToolGuidance.kt),
so the agent never needs to guess tool APIs.

## Single tool interface
Invoke tools via the model's native function-calling interface. There is no Python module, package, or API named `tool_api`.
`run_command` is strictly for shell commands; calling tools inside it is rejected.

| Tool | Parameters | Notes |
|---|---|---|
| run_command | deskripsi, command | single bash command |
| write_file | deskripsi, path, content | write full file |
| create_android_project | deskripsi, folder, nama, package | create new Android project |
| validate_project | deskripsi, folder | read-only; run BEFORE build_apk |
| build_apk | deskripsi, folder | build on GitHub Actions |
| self_audit | deskripsi, folder | folder = root source DIRECTORY, not a file; static audit |
| self_upgrade | deskripsi, folder, tahap | mulai, periksa, pasang, pulihkan |
| ask_user | pertanyaan, pilihan | ask the user |

Passing a file path (e.g. `app/build.gradle.kts`) to `folder` is rejected before execution.

## Path map (relative to ~/MYTHOS)
- `projects/aktif/<kebab-case-name>`: active projects
- `projects/arsip`: archived projects
- `reference/`: official source and helper scripts, read or copy only
- `attachments/`: user attachments
- `logs/error_summary.log`: tool error summary

When unsure of your location: run `pwd && ls`.

## self_audit: scope and limits
STATIC audit: secrets in code, manifest, permissions, dependencies, test gaps, security guards, installed app status.
Does not build, does not execute tests, is not dynamic security scanning, and does not verify APK checksums/signatures.
Timeout: 900s. Progress streams live to the step card (`KITA_PROGRESS|time|n/8 stage`).
