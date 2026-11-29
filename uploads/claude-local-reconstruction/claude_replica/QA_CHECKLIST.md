# QA checklist — local reconstruction

Environment: Chromium headless, DOM/CSS/JS loaded from the generated project; mobile viewport `402 × 874`, desktop viewport `1440 × 900`.

| Test | Result | Evidence / note |
|---|---|---|
| JavaScript syntax (`node --check app.js`) | PASS | No syntax errors |
| PWA manifest JSON parse | PASS | Valid JSON |
| HTML document parsing | PASS | Shell and required root elements present |
| CSS delimiter sanity | PASS | Opening and closing brace counts match |
| Initial chat view | PASS | Welcome screen and composer rendered |
| Chat send interaction | PASS | User message and local simulated assistant response rendered |
| Primary navigation | PASS | Chat, Search, Projects, Artifacts, Code, Cowork, Settings |
| Project creation | PASS | New project visible in project list |
| Project detail / instructions | PASS | Detail screen and save instructions interaction exercised |
| Artifact creation | PASS | New local artifact card appeared after create action |
| Code session | PASS (UI only) | Form opens; unavailable-backend message shown on continue |
| Cowork task | PASS (UI only) | Description captured; explicit local-only / no worker message shown |
| Model selector | PASS (UI only) | Model label updates after selection |
| Appearance screen | PASS | Light/dark choices and appearance controls rendered |
| Mobile drawer closed state | PASS | Sidebar bounding box was outside the `402px` viewport (`x = -312px`) |
| Browser page errors in tested flows | PASS | No uncaught JavaScript page errors detected |

## Interpretation

A PASS means the local UI interaction executed in the test browser. It does not mean the corresponding Anthropic server capability is available. In particular, model selection only changes the displayed label, Code/Cowork are not connected to remote services, and generated assistant text is a local simulation.
