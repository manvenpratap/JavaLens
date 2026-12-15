# Design System & Theme Foundations

## Visual Principles
- **Precision Drafting Workbench**: Horizontal studio navigation bar, hairline compilation and archetype ledgers, and crisp monospace telemetry without decorative clutter.
- **Foundry Obsidian & Drafting Vellum**: Warm obsidian dark default balanced against warm vellum light mode (`data-mode="dark"` / `data-mode="light"`), paired with Burnished Copper accents.
- **Brand Identity**: 3A Airy Framed Tile (`J >` geometric monogram in ink/copper) sized for `28px` header chrome and `16px` SVG favicon.

## Typography
- **Display**: `Geologica`
- **Body**: `IBM Plex Sans`
- **Monospace / Code**: `JetBrains Mono`

## Color Tokens (OKLCH + Hex Equivalents)

### Obsidian Dark (Default)
- **Paper / Surface**: `oklch(14% 0.008 48)` (`#191716` hex ground) / `oklch(17.5% 0.008 48)` / `oklch(21.5% 0.009 48)`
- **Ink Primary / Secondary / Muted**: `oklch(93.5% 0.008 60)` (`#f2ece4`) / `oklch(78% 0.010 56)` / `oklch(65% 0.010 54)`
- **Border / Rule**: `oklch(28% 0.009 48)` / `oklch(36% 0.010 48)`
- **Accent (Burnished Copper)**: `oklch(73% 0.165 46)` (`#e08a4f`)

### Vellum Light
- **Paper / Surface**: Warm drafting vellum (`#f6f2eb` hex ground)
- **Ink Primary**: Warm espresso ink (`#26211e`)
- **Accent (Burnished Copper)**: `#be5b21`

## Z-Index Layers (`index.html`)
- `--z-base`: `1`
- `--z-raised`: `10`
- `--z-dropdown`: `100`
- `--z-sticky`: `200`
- `--z-sticky-nav`: `300`
- `--z-modal`: `400`
- `--z-toast`: `500`
- `--z-tooltip`: `600`
