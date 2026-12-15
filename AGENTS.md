# Project Agent Governance & Pipeline Rules

## 1. Context & Architecture Routing
- Read `PROJECT_CONTEXT.md` (and `PRODUCT.md` / `DESIGN.md` if present) at session start before modifying code.
- Keep this file concise (<60 lines); store deep runbooks in `references/` or `docs/` rather than duplicating prose here.

## 2. Deterministic Verification & Minimal Tokens
- Use `./pipeline.sh vibe` for rapid inner-loop edits, `./pipeline.sh test --summary` for checkpoints, and `./pipeline.sh verify` before `./pipeline.sh ship`.
- Never exceed 10 numbered test files (`test_NN_*.py`); run `./pipeline.sh heal` to consolidate into functional suites.
- When frontend UI exists: assert `assert_no_critical_errors(page)`, keep screenshots local in `tests/screenshots/`, and ensure interactive controls keep `data-tooltip="..."` where applicable.

## 3. Packaging & Git Check-in
- Update `PROJECT_CONTEXT.md` and `tests/README.md` after completed milestones.
- For single-file web apps, keep `dist/index.html` synchronized via `./pipeline.sh package`.
- Ship completed work cleanly with `./pipeline.sh ship "<conventional commit message>"`.
