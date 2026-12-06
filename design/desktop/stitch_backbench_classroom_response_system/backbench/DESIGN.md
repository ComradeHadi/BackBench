---
name: Backbench
colors:
  surface: '#f9f9ff'
  surface-dim: '#d8d9e3'
  surface-bright: '#f9f9ff'
  surface-container-lowest: '#ffffff'
  surface-container-low: '#f2f3fd'
  surface-container: '#ecedf7'
  surface-container-high: '#e6e8f1'
  surface-container-highest: '#e0e2ec'
  on-surface: '#191c22'
  on-surface-variant: '#3f4945'
  inverse-surface: '#2d3038'
  inverse-on-surface: '#eff0fa'
  outline: '#6f7975'
  outline-variant: '#bec9c4'
  surface-tint: '#186a57'
  primary: '#005645'
  on-primary: '#ffffff'
  primary-container: '#1f6f5c'
  on-primary-container: '#a3efd7'
  inverse-primary: '#8ad5be'
  secondary: '#585e6d'
  on-secondary: '#ffffff'
  secondary-container: '#dadff1'
  on-secondary-container: '#5d6272'
  tertiary: '#4933b3'
  on-tertiary: '#ffffff'
  tertiary-container: '#624ecc'
  on-tertiary-container: '#e2dbff'
  error: '#ba1a1a'
  on-error: '#ffffff'
  error-container: '#ffdad6'
  on-error-container: '#93000a'
  primary-fixed: '#a5f2d9'
  primary-fixed-dim: '#8ad5be'
  on-primary-fixed: '#002019'
  on-primary-fixed-variant: '#005141'
  secondary-fixed: '#dde2f4'
  secondary-fixed-dim: '#c1c6d8'
  on-secondary-fixed: '#151c28'
  on-secondary-fixed-variant: '#414755'
  tertiary-fixed: '#e5deff'
  tertiary-fixed-dim: '#c8bfff'
  on-tertiary-fixed: '#190064'
  on-tertiary-fixed-variant: '#452dae'
  background: '#f9f9ff'
  on-background: '#191c22'
  surface-variant: '#e0e2ec'
typography:
  display-lg:
    fontFamily: Newsreader
    fontSize: 3.5rem
    fontWeight: '400'
    lineHeight: 4rem
    letterSpacing: -0.02em
  headline-lg:
    fontFamily: Newsreader
    fontSize: 2rem
    fontWeight: '400'
    lineHeight: 2.5rem
    letterSpacing: -0.015em
  headline-md:
    fontFamily: Newsreader
    fontSize: 1.5rem
    fontWeight: '500'
    lineHeight: 2rem
  headline-sm:
    fontFamily: Newsreader
    fontSize: 1.25rem
    fontWeight: '500'
    lineHeight: 1.75rem
  body-lg:
    fontFamily: Inter
    fontSize: 1.125rem
    fontWeight: '400'
    lineHeight: 1.75rem
  body-md:
    fontFamily: Inter
    fontSize: 0.9375rem
    fontWeight: '400'
    lineHeight: 1.5rem
  body-sm:
    fontFamily: Inter
    fontSize: 0.8125rem
    fontWeight: '400'
    lineHeight: 1.25rem
  label-lg:
    fontFamily: Inter
    fontSize: 0.875rem
    fontWeight: '600'
    lineHeight: 1.25rem
    letterSpacing: 0.01em
  label-md:
    fontFamily: Inter
    fontSize: 0.75rem
    fontWeight: '600'
    lineHeight: 1rem
    letterSpacing: 0.03em
  stat-metric:
    fontFamily: Inter
    fontSize: 2.5rem
    fontWeight: '600'
    lineHeight: 3rem
    letterSpacing: -0.02em
rounded:
  sm: 0.25rem
  DEFAULT: 0.5rem
  md: 0.75rem
  lg: 1rem
  xl: 1.5rem
  full: 9999px
spacing:
  gutter: 1.25rem
  gutter-compact: 0.75rem
  margin: 1.5rem
  margin-wide: 2rem
  space-xs: 0.25rem
  space-sm: 0.5rem
  space-md: 1rem
  space-lg: 1.5rem
  space-xl: 2.5rem
---

## Brand & Style

The design system establishes a quiet, authoritative companion for university educators in live lecture halls. The experience mirrors a finely bound academic monograph or bespoke archival notebook: tactile, composed, deliberate, and free of the hyperactive gamification common to classroom interaction tools.

### Design Principles
- **Scholarly Composure:** The interface projects unhurried confidence. Interactions prioritize serene focus, avoiding jarring animations, fluorescent alerts, or frantic telemetry.
- **Glanceable Telemetry:** Information hierarchy is immediate and low-strain. Key indices—such as comprehension dips or incoming inquiries—are readable from two paces away in varied ambient auditorium lighting.
- **Paper & Ink Hierarchy:** Structure emerges organically through warm spatial fields, subtle borders, and delicate tonal layering rather than aggressive drop shadows or dense divider lines.

## Colors

The palette derives its tonal values from traditional archival paper, dark carbon inks, and physical academic artifacts.

### Core Roles
- **Canvas & Surface:** Base canvas renders in warm paper (`#F7F5F0`). Raised cards, interactive modules, and modal overlays sit on pure white (`#FFFFFF`) with precise 1px outlines (`#E8E5DD`).
- **Typography:** Primary text adopts rich ink (`#1C1F26`), secondary annotations use muted slate (`#5B6170`), and metadata/placeholders reside in neutral grey (`#8C92A0`).
- **Primary / Brand Action:** Chalk-green (`#1F6F5C`) signifies foundational navigation, active focal points, and core controls. Hover transitions shift to deep pine (`#175849`), with quiet resting containers leveraging subtle tint (`#E8F2EF`).
- **Comprehension & Status:**
  - *Standard Confusion:* Amber (`#F2A93B`) resting over light ivory amber (`#FDF3E5`).
  - *Elevated Friction:* Transitions to coral (`#E5604D`) exclusively when lecture comprehension signals cross critical density thresholds.
  - *Resolution & Positive States:* Forest emerald (`#2E8B57`) supported by soft leaf tint (`#EBF7F0`).
- **Synthetic & AI Augmentation:** Soft violet (`#6E5BD9`), paired with a container tint (`#F0EEFC`) and border outline (`#D4CEF7`), delineates real-time machine summaries and synthetic question clusters.

## Typography

The typographic balance relies on a dual-engine architecture:
- **Newsreader** delivers the literary, humanistic weight of classic academic publishing for section headers, lecture thematic titles, and focal telemetry figures.
- **Inter** handles high-efficiency information parsing across functional UI elements, live question queues, body text, and telemetry counters.
- **Data & Numerics:** All dynamic counters, student ratios, timers, and question counts require OpenType tabular lining figures (`font-variant-numeric: tabular-nums`) to prevent layout drift during real-time score shifts.

## Layout & Spacing

The interface implements a fixed-adaptive lecture console model anchored by a persistent vertical navigation rail (72px wide) on the left margin.

### Spatial Rhythms
- **Grid Architecture:** 12-column variable fluid grid over the primary deck. Main display spans 8 columns for live lecture engagement (real-time stream, student queries), while the auxiliary telemetry column spans 4 columns for session pacing, cohort pulse, and reference citations.
- **Margins & Gaps:** Outer canvas margins maintain a disciplined `1.5rem` to `2rem` boundary, establishing breathable space away from raw hardware bezels. Internal card spacing scales strictly along four-point rhythms (`0.5rem`, `1rem`, `1.5rem`, `2rem.5rem`).
- **Responsive Adaptations:** At compact widths (projector feeds or split-screen views below 1280px), the 4-column telemetry rail collapses into a slide-over drawer accessible via persistent top-level summary badges.

## Elevation & Depth

Spatial layering relies on structural paper architecture rather than deep drop shadows.

### Elevation Hierarchy
- **Level 0 (Desk Canvas):** The base `#F7F5F0` background. Entirely non-elevated.
- **Level 1 (Card & Module Layer):** Pure `#FFFFFF` surfaces bounded by a crisp `1px solid #E8E5DD` border. No drop shadow is cast at rest, maintaining a clean planar relationship.
- **Level 2 (Floating Overlays & Popovers):** Temporary focus surfaces (session settings, student detail cards, filter menus) maintain the `1px solid #E8E5DD` border, augmented with an ambient diffuse shadow: `0 8px 24px -4px rgba(28, 31, 38, 0.06), 0 2px 6px -1px rgba(28, 31, 38, 0.04)`.
- **Level 3 (Modal Alerts):** Reserved strictly for session termination or connectivity interruption: `0 16px 48px -8px rgba(28, 31, 38, 0.12)`.

## Shapes

The design system maintains an intentional contrast between generous architectural card containment and streamlined structural components.

### Form Enclosures
- **Cards & Primary Modules:** Uniform `16px` corner rounding creates a soft, tactile document feel without looking toy-like.
- **Buttons & Control Inputs:** Standard `12px` rounding for filled, tonal, and outline interactive components.
- **Badges, Chips & Meta Flags:** Fully rounded pill silhouette (`9999px`) to immediately isolate glanceable micro-status markers from interactive structural cards.

## Components

### Buttons & Interactive Controls
- **Primary Button:** Filled deep chalk-green (`#1F6F5C`) background with white ink (`#FFFFFF`) typography. Hover state transitions to `#175849`. Minimum touch/click target of 44px height with `12px` corner rounding.
- **Tonal Button:** Subtle chalk-green wash (`#E8F2EF`) with primary chalk-green text (`#1F6F5C`). Used for secondary deck operations and non-destructive confirmations.
- **Segmented Control:** Enclosed container (`#F7F5F0` with `1px #E8E5DD` border) containing flush pill switches. Active segment shifts to pure white (`#FFFFFF`) with a subtle `1px #E8E5DD` border and dark ink text (`#1C1F26`).

### Chips & Status Indicators
- **Metric Pill:** 24px height, fully rounded (`9999px`). Tabular figures, uppercase label variant.
  - *Standard Pulse:* Ivory amber container (`#FDF3E5`), amber text (`#F2A93B`).
  - *Critical Friction:* Coral tint container (`#FDEDEA`), coral text (`#E5604D`).
  - *Affirmative / Resolved:* Emerald container (`#EBF7F0`), forest emerald text (`#2E8B57`).
- **AI Synthesis Tag:** Soft violet container (`#F0EEFC`) with `1px` border (`#D4CEF7`), deep violet text (`#6E5BD9`), prefixed by the spark symbol `✦`.

### Cards & Queues
- **Feed Card (Questions & Inquiries):** Clean `#FFFFFF` surface with `16px` radius and `1px #E8E5DD` border. Questions show upvoter counts using tabular numerics. Hover activates a hairline shift from `#E8E5DD` to `#1F6F5C` on the left border (3px bar accent).
- **Telemetry Tile:** Minimalist white card containing an oversized Newsreader numerical readout alongside an Inter `label-md` uppercase descriptor.

### Form Fields & Inputs
- **Search & Filter Fields:** Bordered `#FFFFFF` surface with `1px #E8E5DD` outline. Focus ring renders as a quiet 2px chalk-green tint (`#1F6F5C` at 25% opacity) without aggressive glow.
- **Checkboxes & Radios:** Chalk-green active fill with clean white glyphs, inset by `0.5rem` inline padding from accompanying label text.