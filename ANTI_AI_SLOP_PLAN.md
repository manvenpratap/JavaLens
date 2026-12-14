# Anti-AI-Slop Plan: JavaLens

> Audit Date: 2026-12-14 | Status: Ready | Viewports: 1440px & 375px
> Scores: 13/30 Slop Patterns Triggered (7 Present, 6 Partial) | 1/10 Vital States Complete (6 Partial, 2 Vulnerable/Absent, 1 N/A) | 5/20 Vibe Security + 10/67 Pre-Launch Hardened (rest Vulnerable/Partial or N/A)
> Design Philosophy: Crisp, high-contrast **Precision Compiler Workbench** — dark obsidian & light paper parity, zero decorative orbs or glass blur, truthful AST/JVM telemetry, and localhost-contained zero-traversal security.

---

## 1. Design Direction & Tokens

- **Voice & Palette (60:30:10 semantic tokens)**:
  - **Dark (`html.dark`)**: `60%` canvas `#09090b`, `30%` surface steps (`#111115` panel → `#16161b` card → `#1e1e24` elevated), `10%` semantic accent (`#10b981` Emerald primary action / merged / live, `#38bdf8` Sky AST inspect, `#f59e0b` Amber modified/warning, `#f43f5e` Rose removed/error — eliminating arbitrary indigo/purple tab rainbows).
  - **Light (`html.light`, CSS variable toggle)**: `60%` canvas `#f8fafc`, `30%` surface steps (`#ffffff` card → `#f1f5f9` panel → `#e2e8f0` hover), `10%` darkened AA-compliant accents (`#047857`, `#0369a1`, `#b45309`, `#be123c`).
- **Type Scale**: `Geist` (UI headings/prose `45–75ch`) + `Geist Mono` with `font-variant-numeric: tabular-nums` for metrics, line numbers, signatures, and tables.
- **Concentric Radii & Surface Elevation**: Outer panels `12px` → inner cards `8px` → nested controls/badges `4px` (`inner = max(0, outer - padding)`), `4px` spacing grid (`4, 8, 12, 16, 24, 32px`), flat tonal elevation steps + `inset 0 1px 0 rgba(255,255,255,0.04)` (no `backdrop-filter` blur on cards, no generic `shadow-2xl`, `6–8%` hairline dividers, `>=3:1` input perimeter borders, always-visible `:focus-visible`).

---

## 2. Sequenced Execution Batches

### Batch 1 — Tokens, Typography, Theme Parity & Asset Hygiene
- [ ] **Task 1.1: Remove radial gradient orbs, card blur, card drop-shadows, and rainbow tab borders** (`Pattern #2, #12, #20, #24, #30`, `Geometry 1–5`) — `index.html:60-173, 407-477`
  - **Issue / Fix:** Remove `body` 3-blob `radial-gradient` (`index.html:86-90`), `.surface-card` `backdrop-filter: blur(12px)` and fuzzy drop shadows (`index.html:105-117`), and 6-hue `.tab-active-*` left borders (`index.html:126-165`). Replace with CSS custom properties supporting `dark` + `light` theme toggle, stepped solid surfaces, and single semantic active treatment.
  - **Verify:** Inspect `Overview` & `Settings` in `1440px` Dark and Light modes; verify `>=4.5:1` contrast and zero `backdrop-filter` on permanent cards.
- [ ] **Task 1.2: Add inline SVG favicon & eliminate CDN Tailwind warning / unpinned script risk** (`Console 404`, `Sec 9.3`) — `index.html:6-17`
  - **Issue / Fix:** `GET /favicon.ico` returns `404` on every load and `cdn.tailwindcss.com` warns in console. Add inline `<link rel="icon" type="image/svg+xml" href="data:image/svg+xml,...">` (plus `/favicon.ico` 204/SVG handler in `WebServer.java`), and either pre-compile CSS into `styles.css` or gate/remove runtime CDN compiler.
  - **Verify:** Reload `http://localhost:8080` and confirm `0` console errors and `0` console warnings.
- [ ] **Task 1.3: Replace hardcoded fake telemetry with real AST/JVM metrics** (`Pattern #9`) — `index.html:578-641, 1854-1868` & `ParserUtil.java:227-244`
  - **Issue / Fix:** `index.html:1859-1868` hardcodes `4,850/s`, `512 MB`, `82%` bar width, and `+1` delta even at `0` methods. Emit real `fileCount`, `durationMs`, `throughputPerSec`, and `usedHeapMb` from Java into `java_report_data.js`, and hide delta/progress until a real comparison or scan finishes.
  - **Verify:** Fresh workspace shows `0` / `—` (no fake `+1` or `82%`); after scanning `samples/v1`, cards match actual scan duration and JVM heap.

### Batch 2 — Copy, Terminal Authenticity & Form Label Alignment
- [ ] **Task 2.1: Replace decorative fake CLI prompt and strip raw ANSI codes** (`Pattern #8, #11`) — `index.html:1591-1607, 2956-2966`
  - **Issue / Fix:** Static `javalens@host:~/workspace$ ./run.sh --interactive` + blinking `.terminal-cursor` mimics a fake interactive shell, while real `/api/analyze` progress bars print raw `[36m... [0m` ANSI escapes. Replace header with real `Stream Log` status, remove fake cursor, strip/map ANSI color codes safely via DOM `textContent`, and align Mobile (`Console Overview`, `Diff Comparator`) vs Desktop (`Overview`, `Compare Diff`) tab names (`index.html:371-394` vs `431-477`).
  - **Verify:** Run `Parse AST` on `samples/v1`; verify zero literal `[36m` / `[0m` tokens in CLI Monitor.
- [ ] **Task 2.2: Fix form label wrapping misalignment across Compare, Merge, Report, and Settings** (`P17`) — `index.html:919-928, 1019-1041, 1145-1164, 1405-1415`
  - **Issue / Fix:** Multi-line labels (`Newly Generated Java Files Folder (With Extra Attributes & Functions)`) push sibling inputs out of horizontal alignment. Shorten labels (`Baseline Path`, `Generated Path`, `Output Directory`), add concise helper hints below inputs, and enforce `items-end` / aligned label slots.
  - **Verify:** Desktop `1440px` screenshots of `Compare`, `Merge`, `Report`, and `Settings` show aligned input baselines.

### Batch 3 — Responsive Layout, Mobile Tables & Drawer Overflow Fixes
- [ ] **Task 3.1: Fix 375px Mobile KPI collapse, Scan bar overflow, and Compare empty-state clipping** (`U01`, `P17`) — `index.html:542-643, 774-789, 967-989`
  - **Issue / Fix:** On `375x812`: (a) add `flex-shrink-0` to `#tab-dashboard` sections so the 4 KPI cards never collapse to `2px`; (b) wrap `SCAN PATH:` input + `Browse` + `Parse AST` cleanly (`min-w-0 flex-wrap`) so `Browse` isn't clipped; (c) give `Compare` diff panes `min-h-[220px]` on mobile so empty-state messages are visible.
  - **Verify:** Capture `375x812` screenshots of `Overview`, `AST Analysis`, and `Compare Diff` with zero clipped controls.
- [ ] **Task 3.2: Fix 375px Mobile CLI Drawer width and Desktop CLI-open KPI/Table squeezing** (`M12`, `P17`) — `index.html:569, 599, 792-889, 1566, 2158-2232, 2907`
  - **Issue / Fix:** `toggleTerminalPanel` hardcodes `w-[380px]` (`>375px` mobile width!), clipping close (`>`) and `UTF-8`. Use `w-full max-w-[380px] sm:w-[360px] xl:w-[420px]`. On desktop with CLI open, allow KPI strip to use `grid-cols-2 xl:grid-cols-4` inside `#main-content` container queries (`@container`) and convert `AST Analysis` table into readable rows with visible Copy button (`opacity-70 focus:opacity-100`) and stacked mobile `data-label` cards (`<=640px`).
  - **Verify:** Desktop (`1440px` with CLI open) shows full unclipped `AST/s` & method names (`getPositionId`); Mobile (`375px`) CLI drawer fits inside viewport and Methods table renders cleanly without `MODIFIERSPARAMS` collision.
- [ ] **Task 3.3: Restore horizontal scrollbars on long code/diff lines & fix `Workspace Path` modal output preview** (`U12`, `P11`) — `index.html:885, 974, 985, 3974-3979`
  - **Issue / Fix:** `.hide-scrollbar` on diff panes hides horizontal scrollbars while long Java lines clip (`steps/102/media_0.png`), and `updateDefaultOutputPreview` ignores configured `outputDir`. Remove `hide-scrollbar` + enable `overflow-x-auto`, and initialize output preview from fetched `config.outputDir`.
  - **Verify:** Long lines in `CacheManager.java` scroll horizontally; `Workspace Path` modal matches `Settings > Base Output Directory`.

### Batch 4 — Surface Hierarchy & Border Restraint
- [ ] **Task 4.1: Flatten nested boxes (max 2 levels) and enforce 6–8% inset dividers + >=3:1 input borders** (`P14`, `Border Restraint 1–8`) — `index.html:569-741, 1466-1544, 2857-2882`
  - **Issue / Fix:** Replace outer+inner stacked borders in `Overview` cards and `Settings > Archetypes` with tonal surface shifts (`bg-zinc-925` vs `bg-zinc-950`), `6–8%` inset dividers (`border-white/[0.07]` dark / `border-slate-900/[0.08]` light), zero vertical table gridlines, and explicit `>=3:1` input perimeter contrast (`border-zinc-700` dark / `border-slate-300` light).
  - **Verify:** Audit DOM nesting depth (`<=2` card levels) and input border contrast ratio (`>=3:1`).

### Batch 5 — The 10 Vital States & Cross-Mode State Isolation
- [ ] **Task 5.1: Preserve multi-mode state in `java_report_data.js` without cross-mode wiping** (`Vital State #8`, `P09`) — `src/com/javalens/parser/ParserUtil.java:188-251`, `index.html:1843-1936`
  - **Issue / Fix:** Running `Compare Diff` overwrites `java_report_data.js` and resets `Overview` / `AST Analysis` to `0` methods & `0` attributes. Merge/preserve existing `methods` & `attributes` sections when `Compare` or `Merge` updates `java_report_data.js` (or expose `/api/state` per-mode sections), and persist unsaved `Settings`/`Compare`/`Merge` draft paths in `localStorage`.
  - **Verify:** Run `Parse AST` (`samples/v1`), then `Run Comparison` (`samples/v1` vs `samples/v2`), then revisit `AST Analysis` — all 37 methods remain populated.
- [ ] **Task 5.2: Implement Loading skeletons, Abort/Cancel, Offline/Slow-network detection, and real Error + Retry banners** (`Vital States #2, #3, #4, #5, #10`) — `index.html:3172-3271, 3553-3629, 3900-3934`
  - **Issue / Fix:** Detect `[ERROR]` / HTTP non-2xx in `runRealApiStream` so failures never show a green success toast or hijack navigation back to `Overview`; render inline Plain-English error alert + `Retry` button + collapsible diagnostic log; add `300ms`-delayed loading skeletons, `AbortController` Cancel button + `>2s` latency pill, and `navigator.onLine` offline banner.
  - **Verify:** Trigger `Parse AST` on `nonexistent_dir_xyz` — stays on `AST Analysis`, shows inline error banner + `Retry`, and displays zero false `"completed"` toast.
- [ ] **Task 5.3: Enforce Empty-state CTAs, Search reset buttons, and on-blur Form Validation** (`Vital States #1, #6, #9`, `U13`) — `index.html:778, 922-926, 1425-1430, 1952, 2153, 3298, 3846`
  - **Issue / Fix:** Add quick-start sample buttons (`Load samples/v1`) on empty `AST Analysis` / `Compare Diff`, 1-click `Clear Search` buttons on empty search results, and upfront `aria-describedby` + `onblur` validation with reserved error slots on path/port/thread inputs (preventing silent no-ops on empty `SCAN PATH:`).
  - **Verify:** Submit empty `SCAN PATH:` or port `99999` — inline validation message appears without wiping input and clears immediately on fix.

### Batch 6 — Security Hardening (Vibe-Coded 01–20 & Pre-Launch 67 Checks)
- [ ] **Task 6.1: Fix Arbitrary File Read / Path Traversal in `/api/file` & `/api/config/load` and Arbitrary Config Write in `/api/config`** (`Sec 3.2, 5.1, 10.4`, `Check 20`) — `src/com/javalens/web/WebServer.java:202-206, 237, 294-338, 755-812`
  - **Issue / Fix:** `/api/file?path=...` reads arbitrary files anywhere on disk (and walks `.`), and `/api/config` + `/api/config/load` accept arbitrary `configFilePath`. Restrict `/api/file` strictly to canonical `.java` files inside the active workspace/project root (`canonical.startsWith(allowedRoot)`), restrict config load/save to canonical `.conf`/`.properties` inside the working directory, strip control chars / `..`, and return generic `403`/`404` without echoing filesystem paths.
  - **Verify:** Request `GET /api/file?path=/etc/passwd` and `POST /api/config/load` with `../../etc/hosts` -> returns `403 Forbidden`.
- [ ] **Task 6.2: Bind server to `127.0.0.1` loopback by default, validate `Origin`/`Host`, and add security headers** (`Sec 2.1, 6.2, 6.5, 10.1`, `Check 10`) — `src/com/javalens/web/WebServer.java:39, 71-147, 655, 742, 883-890`
  - **Issue / Fix:** `InetSocketAddress(port)` binds `0.0.0.0` (LAN-exposed), CSV/download endpoints send `Access-Control-Allow-Origin: *`, and handlers omit security headers and CSRF checks. Bind `InetAddress.getLoopbackAddress()`, validate `Host`/`Origin` on state-mutating `POST` routes (`403` on cross-origin), sanitize `Content-Disposition` filenames, remove wildcard CORS, and emit `X-Content-Type-Options: nosniff`, `X-Frame-Options: SAMEORIGIN`, `Referrer-Policy: no-referrer`, `Cache-Control: no-store`.
  - **Verify:** Check `curl -i http://localhost:8080/` headers and verify cross-origin `POST /api/config` (`Origin: https://evil.test`) returns `403`.
- [ ] **Task 6.3: Eliminate DOM XSS, JS attribute breakout, JSON injection, and unbounded POST / stdout race** (`Check 01, 07, 17`, `Sec 5.1, 5.6`) — `index.html:1970, 1985, 2165, 2178, 2222, 2962, 3519, 3759, 3767`, `WebServer.java:63, 394-540, 847-895`, `ParserUtil.java:229-233`, `ArchetypeClassifier.java:310-337`
  - **Issue / Fix:** Replace `logToTerminal` `innerHTML` with `textContent`, escape all interpolated strings (`dir`, `fileObj.file`, `r.*` in HTML/XML export), replace inline `onclick="copyToClipboard('...')"` with `data-copy` + `addEventListener`, validate `archetypeColor` against `#hex` allowlist, escape control chars in `WebServer.escapeJson` & `ParserUtil.writeReportDataJs`, cap `parseBodyParams` at `2 MiB` with proper JSON parsing, synchronize/isolate execution streams (no raw `e.printStackTrace` to HTTP response), and bound archetype regex length (`<= 2000`).
  - **Verify:** Test filename/method containing `');alert(1)//` and `<img src=x onerror=alert(1)>`, plus `>2 MiB` POST -> `413 Payload Too Large` and zero XSS execution.

### Batch 7 — Motion Physics, Keyboard Ergonomics & Toast/Modal Polish
- [ ] **Task 7.1: Fix compositor-only transitions, toast stack cap (`<=3`), modal focus traps, and shortcut discoverability** (`M05, M08, M11, M17, M18, M20`, `U10, U19`) — `index.html:168-173, 1644-1718, 1735-1766, 3953-3972`
  - **Issue / Fix:** Replace `transition: all` with `transition-property: color, background-color, border-color, transform, opacity`; cap `#toast-container` at 3 stacked toasts (`4s` duration, `-14px` / `-5%` scale step); trap focus inside modals, return focus to trigger on close, close on clean backdrop click, and ensure `prefers-reduced-motion` disables transitions cleanly.
  - **Verify:** Trigger 5 rapid toasts (`<=3` rendered), keyboard-tab inside `Workspace Path` modal (focus stays trapped), and test `Escape` focus restoration.

---

## 3. Pre-Ship Acceptance Gates

- [ ] 10 Vital States verified across live flows (`Empty`, `Loading`, `Error`, `Offline`, `Slow`, `No Results`, `Draft Restore`, `Validation`, `Success`; `Permission` `N/A` documented)
- [ ] Motion & UX Pre-Ship Checks (`<100ms` feedback, fast exits `100–150ms`, compositor-only transitions, toast cap `<=3`, `prefers-reduced-motion` static fallback)
- [ ] Border & Contrast Gates (`<=1–2` nesting levels, no vertical table lines, `>=3:1` input borders, `:focus-visible` everywhere, WCAG AA `>=4.5:1` in Dark & Light modes)
- [ ] Responsive (`1440px` CLI open/closed & `375px` mobile cards), Dark/Light parity, `./build.sh` + `./test.sh` passing, zero AST/compare/merge regression
- [ ] All applicable Security Checks (`20 + 67`) verified & `H1–H18` operational gates surfaced (`H1/H3` clean git history, `H6` local-only data minimization)
