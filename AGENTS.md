# AGENTS.md

## Repo state
Docs-only workspace for the AJP201 Java course project (Vietnamese). There is no `src/`, no build tool, no tests, and no git repo yet (`git init` is still pending). Do not assume code exists — check before running builds.

## Sources of truth
- `tai_lieu/main.pdf` — assignment spec: 45 topics numbered 01–45 in groups A–E. Its "Chương 2–6" are topic groups, not textbook chapters; "đề <số>" means a topic, not a chapter.
- `tai_lieu/chuong-01..06-slide.pdf` — lecture slides. Only techniques taught in chapters 1–6 may be used.
- `tai_lieu/2.plan-trien-khai-project.md` — the authoritative step-by-step workflow (written for Claude Code; same steps apply here). Read it before scaffolding, diagramming, or coding.
- `tai_lieu/1.cach-code-java-tren-antigravity-or-vscode.md` — JDK/IDE setup. If `java` works but `javac` does not, only a JRE is installed.
- Plan outputs go to a new root-level `docs/` (`danh-sach-chuc-nang.md`, `so-do/`, `ket-qua-kiem-thu.txt`), not into `tai_lieu/`.

## Reading the PDFs
- This model cannot ingest PDFs via `read`. Use `pdftotext "tai_lieu/main.pdf" -` (available in the bash environment).
- Extraction garbles Vietnamese diacritics (`Trng i hc...`), so exact-diacritic searches fail. Read surrounding context instead of grepping Vietnamese phrases.

## Environment
- JDK 21 (Temurin), `javac`/`java` on PATH; the spec requires 17+.
- Windows + bash. The plan builds with plain `javac`/`java` into `bin/` — do not add Maven/Gradle. Expected layout after scaffolding: `src/`, `test/`, `lib/`, `bin/`, `data/`, `docs/`.
- JUnit 5 only, via the console-standalone jar in `lib/`.

## Hard project rules (from main.pdf + plan)
- Standard library only (`java.util`, `java.util.concurrent`, `java.net`, `java.io`, `java.nio`, `java.time`) + JUnit 5. No Spring, no extra dependencies.
- Must include ≥1 record, ≥1 enum, ≥1 custom exception, and try-with-resources for every file/socket/stream; persist data as text/CSV/serialization. A missing mandatory technique caps the technique criterion at 50%.
- Organize by package/layer (`model`, `nghiepvu`, `luutru`, `giaodien`, `mang`; only what the topic needs). `nghiepvu` must not depend on UI or network.
- Choose one failure representation once (boolean / exception / `Optional` / `sealed interface KetQua`) and use it for every business operation.
- One function per work loop; write tests for every edge case in the function table first; never edit a test to make it pass — debug the code instead.
- Work each function in its own git worktree/branch; merge into `main` only after the full test run passes (group mode: push the branch and open a PR).
- Reply in Vietnamese.

## Delivery requirements
- `README.md` with compile/run/test commands that work from a fresh clone; the project must package as a jar.
- `kiemthu.bat` single-command test runner: final line ĐẠT/HỎNG, non-zero exit on failure, writes `docs/ket-qua-kiem-thu.txt`.
- `.gitignore` for Java (`bin/`, `*.class`). Version history is graded (no history ⇒ process score 0) and the GitHub repo must stay private.
- AI use must be declared; every team member must be able to explain every line.

## Open items
- The chosen topic number (đề) and team roster are not recorded in the repo — confirm before naming packages, the jar, or the README.
- If the plan's "Tạo CLAUDE.md" step is executed, keep it in sync with this file instead of letting two instruction files diverge.
