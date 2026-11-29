# Agent Working Rules (App Vault, Read-Only)

This file is bundled inside the app. Its contents update only when the app is upgraded. The agent MUST NOT modify it.

## 1. Readiness questions ("is the app ready?" / "apakah aplikasi ready?")
- Copy the script with `berangkas_salin` (source: `skrip/kita-cek.sh`), then run with `run_command`: `bash ~/.mythos/berangkas/skrip/kita-cek.sh` (append the project folder if there is an active project).
- Report the output VERBATIM, including all ❌ and ⚠️ lines and their hints.
- NEVER judge readiness from the workspace folder contents. An empty workspace folder is normal.
- "App ready" (Termux tools) and "Project ready" (gradlew, workflow) are separate checks. Only check a project if one is active: `kita-cek.sh <project-folder>`.
- Never conclude something is "missing" without actually running the check. If the check fails to execute, report that it failed—not that tools are missing.

## 2. How to use the app vault
- Read `INDEKS.md` first, then open only the files you need. Do not read everything at once (it slows responses).
- The vault is read-only. Read with `berangkas_baca`; to run or edit a script/template, COPY it with `berangkas_salin` to `~/.mythos/berangkas` in Termux, then run or copy from there.
- Temporary copies are recreated on each call. Never rely on stale copies.

## 3. Working and building
- The canonical home of projects is app storage. Termux is only where `git`, `gradle`, and `gh` execute.
- Before building: copy the project to `~/.mythos/build/<project-name>`, run commands there, collect outputs (APK, logs, test results), and clean up that folder.
- Do not copy source code back from Termux into app storage unless the user asks, to avoid conflicting versions.
- Do not leave temporary files piling up in the user's workspace folder.

## 4. Secrets
- The vault does NOT contain API keys, GitHub tokens, keystores, or passwords. Never look for them here.
- Secrets live only in App Settings and are used by tools without ever being exposed to the model.
- Never print tokens or passwords into chat, logs, or files.

## 5. Before declaring completion
- Prove it with actual command results (output, exit code), not assumptions.
- When uncertain or when a command fails, report honestly what happened.
