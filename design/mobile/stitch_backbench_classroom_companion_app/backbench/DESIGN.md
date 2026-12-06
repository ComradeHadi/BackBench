---
name: Backbench
colors:
  surface: '#101418'
  surface-dim: '#101418'
  surface-bright: '#36393f'
  surface-container-lowest: '#0b0e13'
  surface-container-low: '#191c21'
  surface-container: '#1d2025'
  surface-container-high: '#272a2f'
  surface-container-highest: '#32353a'
  on-surface: '#e1e2e9'
  on-surface-variant: '#bdc9c4'
  inverse-surface: '#e1e2e9'
  inverse-on-surface: '#2e3036'
  outline: '#87938e'
  outline-variant: '#3e4945'
  surface-tint: '#76d8be'
  primary: '#76d8be'
  on-primary: '#00382d'
  primary-container: '#4fb39a'
  on-primary-container: '#004135'
  inverse-primary: '#006b58'
  secondary: '#ffb956'
  on-secondary: '#452b00'
  secondary-container: '#c58311'
  on-secondary-container: '#3d2500'
  tertiary: '#c8bfff'
  on-tertiary: '#2e148c'
  tertiary-container: '#a394ff'
  on-tertiary-container: '#372194'
  error: '#ffb4ab'
  on-error: '#690005'
  error-container: '#93000a'
  on-error-container: '#ffdad6'
  primary-fixed: '#92f5d9'
  primary-fixed-dim: '#76d8be'
  on-primary-fixed: '#002019'
  on-primary-fixed-variant: '#005142'
  secondary-fixed: '#ffddb5'
  secondary-fixed-dim: '#ffb956'
  on-secondary-fixed: '#2a1800'
  on-secondary-fixed-variant: '#633f00'
  tertiary-fixed: '#e5deff'
  tertiary-fixed-dim: '#c8bfff'
  on-tertiary-fixed: '#1a0064'
  on-tertiary-fixed-variant: '#4633a2'
  background: '#101418'
  on-background: '#e1e2e9'
  surface-variant: '#32353a'
typography:
  headline-lg:
    fontFamily: Newsreader
    fontSize: 32px
    fontWeight: '500'
    lineHeight: 40px
  headline-lg-mobile:
    fontFamily: Newsreader
    fontSize: 26px
    fontWeight: '500'
    lineHeight: 34px
  headline-md:
    fontFamily: Newsreader
    fontSize: 22px
    fontWeight: '500'
    lineHeight: 30px
  headline-sm:
    fontFamily: Newsreader
    fontSize: 19px
    fontWeight: '600'
    lineHeight: 26px
  body-lg:
    fontFamily: Inter
    fontSize: 17px
    fontWeight: '400'
    lineHeight: 26px
  body-md:
    fontFamily: Inter
    fontSize: 16px
    fontWeight: '400'
    lineHeight: 24px
  label-lg:
    fontFamily: Inter
    fontSize: 15px
    fontWeight: '600'
    lineHeight: 20px
  label-md:
    fontFamily: Inter
    fontSize: 13px
    fontWeight: '500'
    lineHeight: 18px
    letterSpacing: 0.02em
  label-sm:
    fontFamily: Inter
    fontSize: 11px
    fontWeight: '600'
    lineHeight: 14px
    letterSpacing: 0.04em
rounded:
  sm: 0.25rem
  DEFAULT: 0.5rem
  md: 0.75rem
  lg: 1rem
  xl: 1.5rem
  full: 9999px
spacing:
  gutter: 1rem
  margin: 1rem
  space-xs: 0.25rem
  space-sm: 0.5rem
  space-md: 1rem
  space-lg: 1.25rem
  space-xl: 1.75rem
---

## Brand & Style

This design system is tailored for university students operating from the back rows of low-lit, cavernous lecture halls. It prioritizes discretion, intellectual calm, and cognitive ease during intense, high-context listening sessions. 

The aesthetic blends **Editorial Warmth** with **Discreet Nocturnal Utility**. It rejects the harsh glare of generic dark modes and the cold mechanical nature of developer tools, choosing instead deep slate backdrops, paper-warm typography, and quiet, purposeful accents. Interactions must never draw unsolicited attention to the user’s screen from neighboring peers or instructors. Visual elements feel soft, tactile, and non-distracting, enabling students to signal comprehension lapses, read dense academic notes, and submit questions anonymously with complete peace of mind.

## Colors

The color palette is calibrated specifically for dim environment contrast without causing pupil fatigue or illuminating the user's face:

- **Canvas & Surfaces:**
  - Base Canvas (`#14171C`): A deep obsidian tinted with blue-slate, absorbing ambient light.
  - Surface Container / Cards (`#1E2229`): Grounded secondary plane for groupings and cards.
  - Raised Surface (`#262B33`): Elevated state for floating controls, dialogs, and active elements.
- **Typography & Content:**
  - Primary Text (`#ECEAE4`): Soft parchment white, retaining high contrast against dark surfaces while eliminating halation/glare.
  - Secondary Text (`#9AA0AB`): Muted cool slate for metadata, placeholders, and timestamps.
- **Semantic & State Accents:**
  - Brand Action / Chalk Green (`#4FB39A`): Primary interactive cues, confirmation buttons, and active tabs.
  - "I'm Lost" Signal / Warm Amber (`#F2A93B`): Dedicated comprehension distress indicator, accompanied by a low-luminosity perimeter glow.
  - Positive / Correct (`#4CC38A`): Affirmative responses and poll accuracy.
  - Negative / Warning (`#E5786A`): Muted coral for errors, critical alerts, and disconnects.
  - Intelligence / AI Assist (`#9C8CFF`): Soft lavender tint dedicated exclusively to synthetic summaries and auto-generated recaps.

## Typography

The typographic hierarchy balances the academic pedigree of an editorial serif with the functional clarity of a modern grotesque.

- **Display & Headings:** `Newsreader` (standing in for warm editorial serif characteristics) is set with optical smoothing for titles, lecture module headers, and recap topic leads. Its literary proportions soften the digital interface.
- **Body, UI & Numerics:** `Inter` handles all lecture transcripts, student questions, telemetry, and interactive labels. Body text strictly adheres to a minimum floor of 16px to guarantee rapid scanning from lap or desk distances under low lighting.
- **Accessibility Safeguards:** Avoid uppercase tracking on serif headers. Restrict letter-spacing expansion exclusively to micro-labels, state pills, and anonymous identifiers.

## Layout & Spacing

The layout is optimized for single-handed mobile navigation in compact auditorium seating:

- **Layout Structure:** A fluid, vertical single-column mobile stream constrained to a maximum width of 480px on larger viewports, with a baseline `margin` of 16px (`1rem`).
- **Thumb Zone First:** Critical comprehension levers and dynamic query bars are anchored within the lower 40% of the screen viewport.
- **Rhythm & Touch Standards:** All interactive touch footprints must maintain a strict 48x48dp minimum hit box. Gaps between adjacent interactive icons must not fall below `space-sm` (8px). Vertical rhythm between distinct modules adheres to `space-lg` (20px).

## Elevation & Depth

To preserve complete darkness in lecture spaces, this system avoids high-contrast specular dropshadows or bright lighting rings. Depth is constructed purely through luminance stacking and soft ambient occlusion:

- **Surface Tiers:**
  - `Level 0 (Canvas)`: Flat `#14171C` base.
  - `Level 1 (Card Default)`: Flat `#1E2229` with a subtle 1px border colored `rgba(236, 234, 228, 0.06)`.
  - `Level 2 (Raised Sheets & Modals)`: Surface `#262B33` with deep diffuse shadow: `0 12px 32px -4px rgba(0, 0, 0, 0.45)`.
- **Luminescent Ambient Glows:** The "I'm Lost" feedback state utilizes an amber radiance (`rgba(242, 169, 59, 0.15)`) diffusing 24px outwards with zero sharp contours. AI features use an ultra-soft violet wash (`rgba(156, 140, 255, 0.08)`) on card backgrounds with no edge harshness.

## Shapes

The design system incorporates organic, soft-cornered radii to project an informal, safe space:

- **Containers & Feed Cards:** Built using 20px radius (`rounded-2xl` / 1.25rem).
- **Bottom Drawers & Modals:** Styled with top-leading corners at 28px (`rounded-t-[28px]`).
- **Interactive Targets & Status Tags:** Pill-shaped (`rounded-full` / 9999px) for buttons, anonymity tags, connection chips, and reaction counts.
- **Form Controls:** Text entry fields adopt a balanced 16px radius to marry with card geometries.

## Components

### Buttons & Interactive Controls
- **Primary Pill Button:** Full pill shape (`rounded-full`), `#4FB39A` background, `#14171C` bold text. Minimum height 48px, horizontal padding 24px.
- **"I'm Lost" Signal:** An oversized tactile button. Default state: `#262B33` with amber icon/text. Pressed/Active: `#F2A93B` text, `rgba(242, 169, 59, 0.18)` fill, framed by a gentle amber ambient glow (`0 0 20px rgba(242, 169, 59, 0.25)`).

### Cards & Feed Items
- **Lecture Question Card:** Background `#1E2229`, radius 20px, interior padding 16px. Border: 1px solid `rgba(236, 234, 228, 0.06)`. Includes upvote pill, timestamp in `#9AA0AB`, and author badge.
- **AI Recap Card:** Background `#1E2229` with a delicate `rgba(156, 140, 255, 0.08)` surface tint, 1px border `rgba(156, 140, 255, 0.2)`. Features a leading `✦` symbol in `#9C8CFF` alongside `Newsreader` section titles.

### Indicators & Meta Chips
- **Anonymity Chip:** Persistent pill with `rgba(236, 234, 228, 0.08)` background, 1px border in `rgba(236, 234, 228, 0.15)`, text reading `🔒 Anonymous` in `#ECEAE4` (13px, weight 500).
- **Connection Indicator:** Slim header pill with `#1E2229` background and subtle green pulse: `● Connected to Dr. Ruiz's laptop`. Dot is `#4CC38A`, text in `#9AA0AB` (11px, weight 600).

### Inputs & Fields
- **Question Submission Field:** Background `#1E2229`, radius 16px, primary text `#ECEAE4`, placeholder `#9AA0AB`. Focused state: 1.5px border `#4FB39A`. Includes a dedicated toggle for anonymous identity inside the input bounds.

### Navigation & Drawers
- **Material 3 Navigation Bar:** Fixed bottom container, background `#14171C` with subtle top hairline border `rgba(236, 234, 228, 0.06)`. Contains 3 evenly distributed tabs: `Class`, `Questions`, and `Recap`. Active tab indicated by a subtle chalk-green pill indicator with 12px vertical padding.
- **Question Sheet:** Bottom sheet anchored with 28px top radii (`rounded-t-[28px]`), background `#262B33`, featuring a centered drag handle (`36x4px`, `rgba(236, 234, 228, 0.2)`).