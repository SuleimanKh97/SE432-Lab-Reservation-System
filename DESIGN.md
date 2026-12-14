---
version: alpha
name: UniLab Swiss Institutional Registry
description: Swiss International Typographic university facility reservation design system pairing ETH Zürich architectural precision with pure-CSS Uiverse.io mechanical controls, WCAG AA contrast, and fluid 320px-to-1440px+ responsiveness.
---

# UniLab Reserve — Visual Identity & Responsive Design System

## Overview

UniLab Reserve is the **University Laboratory, Equipment & Specialized Facilities Reservation System** (SE432). Its visual identity is modeled on an **ETH Zürich / Basel architectural facilities registry**—an institutional printed technical schedule brought onto the web. Every screen prioritizes legibility, scheduling clarity, and zero-ambiguity state communication for four distinct university roles: **Students**, **Faculty**, **Lab Administrators**, and **System Administrators**.

The interface pairs austere **Swiss International Typographic Style** (pure white surfaces, cool architectural alabaster grounds, visible `1px` hairline structural grids, sharp `0px` corners, strict left-aligned composition, oversized tabular numerals, and a single deliberate **Yves Klein Blue** `#002FA7` primary accent) with six **Uiverse.io pure-CSS mechanical micro-interactions** (curtain slide-fill buttons, expanding focus-rule inputs, mechanical sliding toggle switches, hairline top-bar sweep cards, sliding underline navigation/tabs, and live square pulse beacons).

The system is engineered **mobile-first and all-device responsive** from `320px` small phones through `640px` tablets, `1024px` laptops, and `1440px+` widescreen displays, guaranteeing zero horizontal page overflow, minimum `44px` touch targets on touch screens, and automatic stacked card-row rendering for dense administrative data tables.

---

## Colors

The palette is anchored in high-contrast monochrome ink and paper surfaces driven by one institutional blue accent, supplemented by disciplined, high-contrast semantic status ink/surface pairs that exceed WCAG 2.1 AA (`>= 4.5:1`) in every combination.

```yaml
colors:
  primary: "#002FA7"
  on-primary: "#FFFFFF"
  primary-hover: "#002178"
  ink: "#0F0F12"
  ink-secondary: "#3A3A42"
  ink-muted: "#575760"
  surface: "#FFFFFF"
  surface-neutral: "#F7F7F8"
  border: "#D8D8DF"
  border-strong: "#0F0F12"
  danger: "#991B1B"
  on-danger: "#FFFFFF"
  danger-surface: "#FEF2F2"
  success: "#166534"
  on-success: "#FFFFFF"
  success-surface: "#F0FDF4"
  warning: "#92400E"
  warning-surface: "#FFFBEB"
```

- **Yves Klein Blue (`{colors.primary}` / `{colors.primary-hover}` with `{colors.on-primary}`)**: Reserved exclusively for primary actions, active navigation/tab indicators, focus rules, brand monogram, and key composition numerals (`10.69:1` and `14.11:1` contrast against white).
- **Architectural Ink Scale (`{colors.ink}`, `{colors.ink-secondary}`, `{colors.ink-muted}`)**: Deep graphite-black `{colors.ink}` carries headings, body copy, and primary borders (`19.14:1` on `{colors.surface}`). `{colors.ink-secondary}` drives form labels and table headers (`10.52:1` on `{colors.surface-neutral}`). `{colors.ink-muted}` carries secondary metadata, hints, and inactive tags while maintaining `7.16:1` on `{colors.surface}` and `6.68:1` on `{colors.surface-neutral}`—never pale low-contrast gray.
- **Paper & Ground (`{colors.surface}`, `{colors.surface-neutral}`)**: Pure white cards, forms, and mastheads sit on cool alabaster `{colors.surface-neutral}` page backgrounds, separated by `1px` `{colors.border}` and `1px–2px` `{colors.border-strong}` rules.
- **Semantic Status Pairs**:
  - **Success / Available (`{colors.success}`, `{colors.on-success}`, `{colors.success-surface}`)**: Confirmed availability and approved/success alerts (`7.13:1` white on `{colors.success}`; `6.81:1` `{colors.success}` on `{colors.success-surface}`).
  - **Warning / Pending / Maintenance (`{colors.warning}`, `{colors.warning-surface}`)**: Pending approvals, scheduled maintenance, and cautionary notices (`6.84:1` `{colors.warning}` on `{colors.warning-surface}`).
  - **Danger / Destructive / Error (`{colors.danger}`, `{colors.on-danger}`, `{colors.danger-surface}`)**: Rejections, destructive deletions, blocked accounts, and validation alerts (`8.31:1` white on `{colors.danger}`; `7.60:1` `{colors.danger}` on `{colors.danger-surface}`).

---

## Typography

A single grotesque sans-serif family (`Helvetica Neue, Helvetica, Arial, sans-serif`) governs every element across the application—from display mastheads to tabular schedules—reinforcing Swiss typographic unity. Dates (`YYYY-MM-DD`), 24-hour times (`HH:mm`), university IDs, serial numbers, and KPI counters always enable tabular numerals (`font-variant-numeric: tabular-nums`) so columns align vertically.

```yaml
typography:
  body-md:
    fontFamily: Helvetica Neue, Helvetica, Arial, sans-serif
    fontSize: 16px
    fontWeight: 400
    lineHeight: 1.5
    letterSpacing: 0em
  body-sm:
    fontFamily: Helvetica Neue, Helvetica, Arial, sans-serif
    fontSize: 14px
    fontWeight: 400
    lineHeight: 1.45
    letterSpacing: 0em
  label-caps:
    fontFamily: Helvetica Neue, Helvetica, Arial, sans-serif
    fontSize: 12px
    fontWeight: 700
    lineHeight: 1.2
    letterSpacing: 0.08em
  stat-numeral:
    fontFamily: Helvetica Neue, Helvetica, Arial, sans-serif
    fontSize: 40px
    fontWeight: 700
    lineHeight: 1.02
    letterSpacing: -0.04em
    fontFeature: '"tnum"'
  sm:
    display:
      fontFamily: Helvetica Neue, Helvetica, Arial, sans-serif
      fontSize: 28px
      fontWeight: 700
      lineHeight: 1.1
      letterSpacing: -0.03em
    headline-lg:
      fontFamily: Helvetica Neue, Helvetica, Arial, sans-serif
      fontSize: 22px
      fontWeight: 700
      lineHeight: 1.15
      letterSpacing: -0.025em
    headline-md:
      fontFamily: Helvetica Neue, Helvetica, Arial, sans-serif
      fontSize: 18px
      fontWeight: 700
      lineHeight: 1.2
      letterSpacing: -0.02em
  md:
    display:
      fontFamily: Helvetica Neue, Helvetica, Arial, sans-serif
      fontSize: 34px
      fontWeight: 700
      lineHeight: 1.08
      letterSpacing: -0.032em
    headline-lg:
      fontFamily: Helvetica Neue, Helvetica, Arial, sans-serif
      fontSize: 26px
      fontWeight: 700
      lineHeight: 1.12
      letterSpacing: -0.025em
    headline-md:
      fontFamily: Helvetica Neue, Helvetica, Arial, sans-serif
      fontSize: 20px
      fontWeight: 700
      lineHeight: 1.2
      letterSpacing: -0.02em
  lg:
    display:
      fontFamily: Helvetica Neue, Helvetica, Arial, sans-serif
      fontSize: 40px
      fontWeight: 700
      lineHeight: 1.06
      letterSpacing: -0.035em
    headline-lg:
      fontFamily: Helvetica Neue, Helvetica, Arial, sans-serif
      fontSize: 30px
      fontWeight: 700
      lineHeight: 1.1
      letterSpacing: -0.03em
    headline-md:
      fontFamily: Helvetica Neue, Helvetica, Arial, sans-serif
      fontSize: 21px
      fontWeight: 700
      lineHeight: 1.2
      letterSpacing: -0.02em
  xl:
    display:
      fontFamily: Helvetica Neue, Helvetica, Arial, sans-serif
      fontSize: 48px
      fontWeight: 700
      lineHeight: 1.04
      letterSpacing: -0.04em
    headline-lg:
      fontFamily: Helvetica Neue, Helvetica, Arial, sans-serif
      fontSize: 36px
      fontWeight: 700
      lineHeight: 1.08
      letterSpacing: -0.032em
    headline-md:
      fontFamily: Helvetica Neue, Helvetica, Arial, sans-serif
      fontSize: 22px
      fontWeight: 700
      lineHeight: 1.18
      letterSpacing: -0.02em
```

- **Strict Left Alignment**: All headings, paragraphs, card titles, empty states, and table cells are flush-left aligned (`text-align: left`) for fast scannability on both narrow phones and wide monitors.
- **Responsive Scaling**: Breakpoint groups map cleanly to `sm` (mobile `< 640px`), `md` (tablet `640px–1023px`), `lg` (laptop `1024px–1279px`), and `xl` (desktop `>= 1280px`). Mobile inputs stay at `>= 16px` or comfortable readable sizes to prevent unexpected mobile viewport zoom while preserving compact density on desktop.

---

## Layout

The layout uses a **Fluid-to-Fixed Swiss Grid** with a maximum content container width of `1320px` (`920px` for focused forms in `.container-narrow`) and `overflow-x: clip` on `html, body` so no viewport from `320px` upward ever experiences unintended horizontal page scrolling.

```yaml
spacing:
  space-xs: 4px
  space-sm: 8px
  space-md: 16px
  space-lg: 24px
  space-xl: 32px
  space-xxl: 48px
  container-max: 1320px
  touch-target: 44px
  sm:
    margin: 16px
    gutter: 16px
    columns: 4
  md:
    margin: 24px
    gutter: 20px
    columns: 8
  lg:
    margin: 32px
    gutter: 24px
    columns: 12
  xl:
    margin: 32px
    gutter: 24px
    columns: 12
```

### Multi-Device Responsive Behavior (`320px` -> `1440px+`)

| Breakpoint | Viewport Range | Grid & Component Behavior |
| :--- | :--- | :--- |
| **`sm` (Mobile)** | `< 640px` (`320px`–`639px`) | `16px` page margins; single-column forms (`.form-grid-2/3/4` -> `1fr`), single-column resource cards (`minmax(min(100%, 300px), 1fr)`), 1-column stats below `480px` and 2-column from `480px–639px`; collapsible navbar drawer with `44px` tap rows; stacked page header with full-width actions below `480px`; stacked mobile card-row tables via `td[data-label]`; horizontally scrollable `.tabs-nav` (`flex-wrap: nowrap`). |
| **`md` (Tablet)** | `640px`–`1023px` | `24px` page margins; 2-column forms (`.form-grid-2/3/4` -> 2 cols), 2-column stats strip and resource cards; collapsible mobile navbar drawer remains active up to `1023px` to avoid crowded multi-role links; stacked `.detail-layout` and compact top-banner `.auth-wrapper` below `960px`; data tables transition from stacked mobile cards (`< 768px`) to full tabular grids (`>= 768px`) inside `.table-scroll`. |
| **`lg` (Laptop)** | `1024px`–`1279px` | `32px` margins; full horizontal sticky navbar; `.form-grid-3` -> 3 cols and `.form-grid-4` -> 4 cols; 2-column `.detail-layout` with `position: sticky; top: 88px;` `.detail-sidebar` booking panel; asymmetric 2-column `.auth-wrapper` split screen (`>= 960px`) and full asymmetric `.landing-hero`. |
| **`xl` (Desktop)** | `>= 1280px` | Fixed `1320px` centered Swiss grid (`32px` margins, `24px` gutters); multi-column resource catalog (3–4 cards per row), full shared-border KPI `.stats-grid`, full-width administrative tables with inline actions. |

### Responsive Data Tables & Action Utilities
- **Automatic Mobile Card-Rows (`< 768px`)**: Every `table` inside `.table-scroll` (and `table.responsive-table`) renders as clean stacked Swiss record cards below `768px`. `app.js` automatically hydrates `td[data-label]` from each table's `<thead><th>` headers on `DOMContentLoaded`, rendering left-aligned uppercase labels via `td::before { content: attr(data-label); }` while `.table-scroll` preserves smooth touch scrolling (`-webkit-overflow-scrolling: touch`) at intermediate widths.
- **Standardized Utility Classes (Replacing Inline Styles)**:
  - `.inline-form`, `.inline-form-compact` — wrapping inline row forms (role updates, status selectors, settings inputs) that expand cleanly to `100%` on mobile.
  - `.form-actions-end`, `.action-group`, `.mobile-stack-actions` — wrapping button rows that right-align on desktop and stack/fill cleanly on small phones.
  - `.status-bar` — responsive metadata & status banner bar.
  - `.reject-box` — inline rejection form (`width: 100%; min-width: 0`) that never overflows mobile table cards.
  - `.text-danger`, `.text-success`, `.text-muted` — token-backed semantic text utilities.

---

## Elevation & Depth

UniLab Reserve uses a **strictly flat `1px` hairline architecture** with zero soft drop shadows, zero blur glows, and zero glassmorphism. Visual hierarchy and containment are achieved exclusively through:

1. **Hairline Framing**: `1px solid {colors.border}` divides neighboring cards, stat cells, and table rows; `1px solid {colors.border-strong}` defines structural masts, active inputs, and primary interactive frames.
2. **Directional Accent Rules**: `2px` to `3px` solid rules distinguish container importance—`3px` `{colors.primary}` top border on the sticky `.navbar`, `2px` `{colors.border-strong}` top rule on `.card` and `.stats-grid`, `2px` `{colors.primary}` top rule on `.filter-panel`, and `4px` left semantic stripes on `.alert-*` banners.
3. **Tonal Separation**: Pure white `{colors.surface}` foreground containers rest directly over cool alabaster `{colors.surface-neutral}` grounds and subtle footer/header bands.

---

## Shapes

Architectural sharpness is non-negotiable. Every button, input, select, card, modal/panel, badge, alert, and toggle track adheres to `0px` square geometry.

```yaml
rounded:
  none: 0px
  xs: 2px
```

- **`{rounded.none}` (`0px`)**: Applied universally to all UI surfaces, controls, images, badges, toggles, and focus bars so every element snaps cleanly to the `1px` Swiss grid.
- **`{rounded.xs}` (`2px`)**: Permitted strictly on browser-native scrollbar thumbs or internal micro-artifacts where `0px` cannot be enforced. Never apply pill radii (`9999px`) or soft card rounding (`8px–16px`).

---

## Motion & Micro-interaction

Motion is **crisp, mechanical, and purposeful**—modeled on a precision laboratory switch or architectural drafting rule rather than springy consumer animations. Nothing bounces, overshoots, or loops purely for decoration, and every interactive transition finishes within `280ms`.

```yaml
motion:
  state-change:
    duration: 180ms
    delay: 0ms
    timingFunction: cubic-bezier(0.22, 1, 0.36, 1)
  surface-enter:
    duration: 280ms
    delay: 0ms
    timingFunction: cubic-bezier(0.77, 0, 0.175, 1)
  surface-exit:
    duration: 160ms
    delay: 0ms
    timingFunction: cubic-bezier(0.3, 0, 1, 1)
```

- **State Change (`{motion.state-change}`)**: Immediate border, color, and focus feedback on inputs, tabs, and checkboxes.
- **Surface Enter (`{motion.surface-enter}`)**: Mechanical curtain fills on buttons, top-bar sweeps on cards, sliding toggle thumbs, and collapsible navbar drawer expansion.
- **Surface Exit (`{motion.surface-exit}`)**: Fast retraction when closing menus, collapsing inline reject panels, or dismissing hover sweeps.
- **GPU-Safe Properties**: Animate `transform`, `opacity`, `background-color`, `border-color`, and `background-size` only—never layout-thrashing geometry properties.
- **Mandatory Reduced Motion**: `@media (prefers-reduced-motion: reduce)` MUST collapse all transition and animation durations to `0ms` (or `0.01ms` / `animation: none`) across buttons, cards, toggles, pulse beacons, and spinners.

---

## Voice & Content Strategy

- **Tone of Voice**: Institutional, concise, and utilitarian. Write like a university facilities registrar—calm, factual, and free of exclamation marks, marketing hype, or conversational filler.
- **Capitalization**: Sentence case for page headings, card headers, button labels, alerts, and empty states. Uppercase with `0.08em` tracking is reserved strictly for micro-labels (`.section-label`, `.stat-label`, `thead th`, `.badge`, and `.form-label`).
- **Canonical Terminology**: Always use **Resource** (covering **Laboratory**, **Computer Workstation**, **Scientific Equipment**, **Meeting Room**), **Reservation** (never "Booking" or "Ticket" in UI chrome), **Maintenance Schedule**, **Lab Admin**, and **System Admin**.
- **Button & Action Labels**: Always use specific verb-outcome phrases ("Submit reservation", "Save resource", "Approve request", "Reject with reason", "Cancel reservation", "Schedule maintenance"). Never use vague labels like "OK", "Submit", or "Click here".
- **Empty, Loading & Error States**:
  - Empty states state plainly what is absent and provide a direct next action (e.g., "No reservations match the current filters. Clear filters or browse available resources.").
  - Error states state what failed and how to resolve it (e.g., "Requested time slot overlaps an existing reservation. Select another window within operating hours.").
  - Submit buttons show `.is-loading` feedback during POST submissions to prevent duplicate clicks.
- **Dates, Times & Units**: Format dates as ISO `YYYY-MM-DD`, times in 24-hour `HH:mm` (ranges as `08:00–20:00`), capacities as integer counts (`32 seats`, `24 workstations`), and file limits with space-separated units (`5 MB`).

---

## Components

All core UI atoms are defined below using canonical token references. Every `backgroundColor` / `textColor` pair strictly satisfies WCAG 2.1 AA (`>= 4.5:1`).

```yaml
components:
  navbar:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.ink}"
    typography: "{typography.body-sm}"
    rounded: "{rounded.none}"
    height: 68px
    padding: "{spacing.space-md}"
  button-primary:
    backgroundColor: "{colors.primary}"
    textColor: "{colors.on-primary}"
    typography: "{typography.body-sm}"
    rounded: "{rounded.none}"
    padding: "{spacing.space-md}"
    height: "{spacing.touch-target}"
  button-primary-hover:
    backgroundColor: "{colors.primary-hover}"
    textColor: "{colors.on-primary}"
    typography: "{typography.body-sm}"
    rounded: "{rounded.none}"
    padding: "{spacing.space-md}"
    height: "{spacing.touch-target}"
  button-secondary:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.ink}"
    typography: "{typography.body-sm}"
    rounded: "{rounded.none}"
    padding: "{spacing.space-md}"
    height: "{spacing.touch-target}"
  button-danger:
    backgroundColor: "{colors.danger}"
    textColor: "{colors.on-danger}"
    typography: "{typography.body-sm}"
    rounded: "{rounded.none}"
    padding: "{spacing.space-md}"
    height: "{spacing.touch-target}"
  input-field:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.ink}"
    typography: "{typography.body-sm}"
    rounded: "{rounded.none}"
    padding: "{spacing.space-sm}"
    height: "{spacing.touch-target}"
  card:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.ink}"
    typography: "{typography.body-md}"
    rounded: "{rounded.none}"
    padding: "{spacing.space-lg}"
  card-subtle:
    backgroundColor: "{colors.surface-neutral}"
    textColor: "{colors.ink-secondary}"
    typography: "{typography.body-sm}"
    rounded: "{rounded.none}"
    padding: "{spacing.space-md}"
  stat-card:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.ink}"
    typography: "{typography.stat-numeral}"
    rounded: "{rounded.none}"
    padding: "{spacing.space-lg}"
  badge-available:
    backgroundColor: "{colors.success}"
    textColor: "{colors.on-success}"
    typography: "{typography.label-caps}"
    rounded: "{rounded.none}"
    padding: "{spacing.space-xs}"
  badge-pending:
    backgroundColor: "{colors.warning-surface}"
    textColor: "{colors.warning}"
    typography: "{typography.label-caps}"
    rounded: "{rounded.none}"
    padding: "{spacing.space-xs}"
  badge-unavailable:
    backgroundColor: "{colors.ink}"
    textColor: "{colors.surface}"
    typography: "{typography.label-caps}"
    rounded: "{rounded.none}"
    padding: "{spacing.space-xs}"
  badge-maintenance:
    backgroundColor: "{colors.warning-surface}"
    textColor: "{colors.warning}"
    typography: "{typography.label-caps}"
    rounded: "{rounded.none}"
    padding: "{spacing.space-xs}"
  badge-inactive:
    backgroundColor: "{colors.surface-neutral}"
    textColor: "{colors.ink-muted}"
    typography: "{typography.label-caps}"
    rounded: "{rounded.none}"
    padding: "{spacing.space-xs}"
  alert-success:
    backgroundColor: "{colors.success-surface}"
    textColor: "{colors.success}"
    typography: "{typography.body-sm}"
    rounded: "{rounded.none}"
    padding: "{spacing.space-md}"
  alert-error:
    backgroundColor: "{colors.danger-surface}"
    textColor: "{colors.danger}"
    typography: "{typography.body-sm}"
    rounded: "{rounded.none}"
    padding: "{spacing.space-md}"
  alert-warning:
    backgroundColor: "{colors.warning-surface}"
    textColor: "{colors.warning}"
    typography: "{typography.body-sm}"
    rounded: "{rounded.none}"
    padding: "{spacing.space-md}"
  toggle-switch-off:
    backgroundColor: "{colors.surface-neutral}"
    textColor: "{colors.ink}"
    rounded: "{rounded.none}"
    width: 44px
    height: 22px
  toggle-switch-on:
    backgroundColor: "{colors.primary}"
    textColor: "{colors.on-primary}"
    rounded: "{rounded.none}"
    width: 44px
    height: 22px
  tab-active:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.primary}"
    typography: "{typography.body-sm}"
    rounded: "{rounded.none}"
    padding: "{spacing.space-md}"
    height: "{spacing.touch-target}"
  table-header:
    backgroundColor: "{colors.surface-neutral}"
    textColor: "{colors.ink-secondary}"
    typography: "{typography.label-caps}"
    rounded: "{rounded.none}"
    padding: "{spacing.space-sm}"
  table-row:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.ink}"
    typography: "{typography.body-sm}"
    rounded: "{rounded.none}"
    padding: "{spacing.space-sm}"
  divider-hairline:
    backgroundColor: "{colors.border}"
    rounded: "{rounded.none}"
    height: 1px
  divider-strong:
    backgroundColor: "{colors.border-strong}"
    rounded: "{rounded.none}"
    height: 2px
```

### Six Pure-CSS Uiverse.io Interactive Patterns

1. **Slide-Fill Curtain Buttons (`.btn`, `button`, `.nav-logout`, `.demo-btn`)**: Rectangular `0px` buttons using an upward-translating `::before` curtain (`translateY(102%)` -> `translateY(0)`) on hover over `{motion.surface-enter}`, with semantic hover fills (`{colors.primary-hover}` / `{colors.ink}` / `{colors.danger}`).
2. **Expanding Focus-Rule Inputs (`input`, `select`, `textarea`)**: Crisp `1px` `{colors.border}` fields with a `2px` `{colors.primary}` bottom rule rendered via `linear-gradient` that expands smoothly from `0%` to `100%` width on `:focus` without shifting layout.
3. **Mechanical Sliding Toggle Switches (`.uiverse-switch` / `.uiverse-slider`)**: `44px x 22px` sharp-edged binary toggle used for `studentAccessible` and `blocked` flags, sliding a `14px x 14px` square thumb `22px` into `{colors.primary}` with keyboard `:focus-visible` outline.
4. **Hairline Top-Bar Sweep Cards (`.resource-card`, `.dash-card`, `.landing-feature`, `.stat-card`)**: Interactive containers featuring a `3px` `{colors.primary}` top accent rule (`scaleX(0)` -> `scaleX(1)` from `left center`) on hover while borders tighten to `{colors.border-strong}`.
5. **Sliding Underline Navigation & Tabs (`.navbar-links a`, `.tab-btn`)**: Sticky top navigation links and settings tab buttons featuring a `2px` `{colors.primary}` underline expanding left-to-right on hover and resting solid on `.active`.
6. **Live Square Status Pulse Beacon & Submit Spinner (`.uiverse-pulse`, `.is-loading`)**: A `6px x 6px` square status indicator with a crisp expanding `1px` ring on `AVAILABLE` resource badges, paired with a `12px` square-bordered CSS loading spinner injected by `app.js` on form submission.

---

## Do's and Don'ts

- **Do** map every `:root` CSS custom property in `src/main/webapp/css/style.css` directly to the tokens defined in this `DESIGN.md` (`{colors.primary}`, `{colors.ink-muted}`, `{colors.success}`, `{colors.warning}`, `{colors.danger}`, etc.).
- **Do** enforce WCAG 2.1 AA contrast (`>= 4.5:1`) on every text, muted label, badge, alert, link, and button state across all 20 JSP views.
- **Do** guarantee zero horizontal page overflow from `320px` to `1440px+` using `overflow-x: clip`, `minmax(min(100%, ...), 1fr)` grids, `overflow-wrap: anywhere` on long emails/serials, and automatic mobile card-row rendering (`td[data-label]`) for all tables below `768px`.
- **Do** enforce minimum `44px` tap targets on mobile/tablet (`<= 1023px`) for navbar drawer items, buttons, inputs, selects, tabs, and toggle rows.
- **Do** honor `@media (prefers-reduced-motion: reduce)` by collapsing all Uiverse transitions, pulse beacons, and spinners to static states (`0ms` / `none`).
- **Do** escape all dynamic server values in JSP views using `ValidationUtil.escapeHtml(...)` and keep form/servlet contracts untouched.
- **Don't** introduce drop shadows, gradients, glassmorphism, rounded corners (`border-radius > 0`), or off-palette decorative colors anywhere in the UI.
- **Don't** add rigid inline styles (`min-width: 240px`, fixed-width non-wrapping flex rows, or hardcoded hex colors) inside JSP files—use the standardized responsive utility classes in `style.css`.
- **Don't** center-align headings, card titles, or multi-line body text—maintain strict Swiss flush-left alignment across every breakpoint.
- **Don't** use generic button text ("OK", "Submit") or inconsistent date/time formatting—always use outcome verbs, ISO `YYYY-MM-DD` dates, and 24-hour `HH:mm` times.
