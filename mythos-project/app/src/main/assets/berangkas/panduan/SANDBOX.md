# Sandbox Mode (proot-distro)

Opt-in via Settings > Advanced > "Mode sandbox". Off by default.

## Behavior
- `run_command` runs inside proot-distro (default Debian), not the main Termux shell.
- Guest workdir: `/root/sandbox/work` (created automatically). No `--bind`, `--shared-tmp`, `--termux-home`, or `termux-setup-storage`. Invoked with `--isolated`.
- Sanitized environment: `env -i` forwards only PATH, HOME, TMPDIR, PREFIX, TERM, LANG, ANDROID_ROOT, ANDROID_DATA.
- Timeouts (default 120s, build 1800s) enforced via `timeout -s KILL` on the entire process group. Output capped (default 20000 bytes) via `head -c`.
- `CommandPolicy.assessCommand()` classifies commands into SAFE (allowlist, read-only, inside workdir, no network), NEEDS_APPROVAL, or BLOCKED.
- BLOCKED (never executed): dd, mkfs*, fdisk, mount, shred, su, proot*, termux-*, am/pm, reboot, etc.; chmod/chown/chgrp -R; fork bombs; rm/unlink/truncate/find -delete or writes outside workdir; removing workdir itself; cd outside workdir.
- Network commands (curl, wget, git clone/push/pull, pip, npm, apt, gradle, ssh, URLs, /dev/tcp, etc.) ALWAYS require user approval (`force = true`), even in autonomous mode.
- `write_file` is blocked while sandbox is active; write files via `run_command`.
- Every execution, denial, and block is logged in CommandLog.

## Honest limitations
proot is not a kernel/VM security sandbox. It does not block networking at the kernel level, and workdir/network checks are heuristic text analysis. Encoded payloads (e.g. `base64 | sh`) or scripts can bypass static checks and rely on approval dialogs and proot isolation.

## One-time Termux setup
    pkg install -y proot-distro
    proot-distro install debian
