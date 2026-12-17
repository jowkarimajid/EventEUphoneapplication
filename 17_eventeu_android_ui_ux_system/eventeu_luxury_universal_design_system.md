---
name: "EventEU — Luxury Universal Design System"
description: "Premium European editorial and universally accessible design system for the EventEU native Android application, anchored in Obsidian Gold with five user-selectable Light/Dark themes."
---

## Overview

EventEU is a multilingual European event and public-announcement discovery directory built for a broad audience aged approximately 15–45. The approved visual direction is **Luxury Universal** (Direction D): combining **Luxury Premium** (editorial composition, restrained champagne-gold accents, refined serif-and-sans typography, high-craft photography) with **Universal Professional** (predictable Android Material 3 interaction patterns, WCAG 2.2 AA contrast, 48dp minimum touch targets, clear labels, and full RTL/LTR parity across ~59 languages).

- **Style:** Premium European Editorial, Contemporary Minimalism, Authoritative & Accessible.
- **Default Theme:** **Obsidian Gold** (Dark Mode default `#141618` charcoal canvas with `#D2B477` champagne-gold accent and `#F5F1E8` warm ivory typography; Light Mode `#F6F4EF` warm parchment canvas with `#FFFFFF` surfaces and `#765A27` bronze-gold primary action).
- **Explicit Constraints (Do's and Don'ts):**
  - **Do** use gold (`#D2B477` / `#765A27`) sparingly as an editorial accent and primary action—never as body text on light surfaces or on every border/icon.
  - **Do** pair every surface with its matching `on-` token and maintain >= 4.5:1 text contrast.
  - **Do** support both LTR and RTL layouts (`dir="rtl"`), Android font scaling, and reduced motion.
  - **Don't** use glassmorphism (`backdrop-blur`), neon glows, decorative gradients, or generic Material template styling.
  - **Don't** invent social features (likes, comments, followers), ticket checkouts, ratings, or extra navigation tabs.

## Colors

The primary brand direction is **Obsidian Gold**. Semantic status roles (`success`, `warning`, `error`) are reserved strictly for system feedback and never used decoratively.

- **Accent (`#D2B477`):** Champagne gold for dark-mode highlights, active navigation indicators, and editorial dividers.
- **Primary (`#765A27` light / `#E6C184` dark):** Primary interactive actions and focused controls.
- **Surfaces:** Deep charcoal (`#141618` → `#202326` → `#292D31`) in Dark Mode; warm alabaster (`#F6F4EF` → `#FFFFFF` → `#EEEEF0`) in Light Mode.

```yaml
colors:
  accent: "#D2B477"
  light:
    success: "#2E7D5B"
    warning: "#AC6600"
    primary: "#765A27"
    on-primary: "#FFFFFF"
    primary-container: "#FCDC9B"
    on-primary-container: "#271900"
    secondary: "#5C4311"
    on-secondary: "#FFFFFF"
    secondary-container: "#EEE1D1"
    on-secondary-container: "#211B11"
    tertiary: "#314769"
    on-tertiary: "#FFFFFF"
    error: "#BA1A1A"
    on-error: "#FFFFFF"
    error-container: "#FFDAD6"
    on-error-container: "#93000A"
    background: "#F6F4EF"
    on-background: "#1A1C1E"
    surface: "#FFFFFF"
    surface-dim: "#E8E5DE"
    surface-container-lowest: "#FFFFFF"
    surface-container-low: "#F6F4EF"
    surface-container: "#EFECE4"
    surface-container-high: "#E6E2D8"
    surface-container-highest: "#DDD8CC"
    on-surface: "#1A1C1E"
    surface-variant: "#EEE1D1"
    on-surface-variant: "#4E463A"
    outline: "#7E7568"
    outline-variant: "#D1C5B5"
    inverse-surface: "#202326"
    inverse-on-surface: "#F5F1E8"
  dark:
    success: "#55967A"
    warning: "#BB7C1E"
    primary: "#E6C184"
    on-primary: "#271900"
    primary-container: "#765A27"
    on-primary-container: "#FFDEAA"
    secondary: "#D2B477"
    on-secondary: "#261A00"
    secondary-container: "#402D00"
    on-secondary-container: "#FFDF9E"
    tertiary: "#B1C7F0"
    on-tertiary: "#193151"
    error: "#FFB4AB"
    on-error: "#690005"
    error-container: "#93000A"
    on-error-container: "#FFDAD6"
    background: "#141618"
    on-background: "#F5F1E8"
    surface: "#202326"
    surface-dim: "#121416"
    surface-container-lowest: "#0E1012"
    surface-container-low: "#1A1D20"
    surface-container: "#202326"
    surface-container-high: "#292D31"
    surface-container-highest: "#33383D"
    on-surface: "#F5F1E8"
    surface-variant: "#292D31"
    on-surface-variant: "#D1C5B5"
    outline: "#9A8F81"
    outline-variant: "#3A3E42"
    inverse-surface: "#F6F4EF"
    inverse-on-surface: "#1A1C1E"
```

### Five User-Selectable Themes (Light & Dark)

Theme selection updates surface, background, primary, and accent tokens consistently without altering layout, navigation, or permissions:

1. **Obsidian Gold (Default):** Dark `#141618` / `#202326` / `#292D31` / `#D2B477` / `#F5F1E8`; Light `#F6F4EF` / `#FFFFFF` / `#765A27`.
2. **Midnight Electric:** Dark `#0B1220` / `#151F33` / `#58B8FF`; Light `#F4F7FC` / `#FFFFFF` / `#1556A4`.
3. **Ivory & Forest:** Light `#F3F0E7` / `#FFFFFF` / `#28634D`; Dark `#101E19` / `#192B24` / `#8FC6A8`.
4. **Sunset Pop:** Light `#FFF2ED` / `#FFFFFF` / `#C44D42`; Dark `#241512` / `#35221D` / `#FF9B80`.
5. **Emerald Prestige:** Dark `#0D2924` / `#183B34` / `#C6A86B`; Light `#F4F1E8` / `#FFFFFF` / `#1F5B4C`.

## Typography

EventEU pairs **Crimson Pro** (editorial European serif for featured headlines and event titles) with **Inter** (clean, legible sans-serif for UI, forms, and body copy, seamlessly falling back to **Vazirmatn** for Persian, Arabic, and Urdu RTL scripts) and **Source Code Pro** (monospace for coordinates, IANA timezones, and Plus Codes).

```yaml
typography:
  display-lg:
    fontFamily: "Crimson Pro"
    fontSize: 36px
    fontWeight: 600
    lineHeight: 42px
    letterSpacing: -0.5px
  display-lg-mobile:
    fontFamily: "Crimson Pro"
    fontSize: 28px
    fontWeight: 600
    lineHeight: 34px
    letterSpacing: -0.25px
  headline-lg:
    fontFamily: "Crimson Pro"
    fontSize: 24px
    fontWeight: 600
    lineHeight: 30px
    letterSpacing: -0.2px
  headline-md:
    fontFamily: "Inter"
    fontSize: 20px
    fontWeight: 600
    lineHeight: 26px
    letterSpacing: -0.1px
  title-md:
    fontFamily: "Inter"
    fontSize: 16px
    fontWeight: 600
    lineHeight: 22px
    letterSpacing: 0px
  body-lg:
    fontFamily: "Inter"
    fontSize: 16px
    fontWeight: 400
    lineHeight: 24px
    letterSpacing: 0px
  body-md:
    fontFamily: "Inter"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 20px
    letterSpacing: 0.1px
  label-lg:
    fontFamily: "Inter"
    fontSize: 14px
    fontWeight: 600
    lineHeight: 20px
    letterSpacing: 0.1px
  label-md:
    fontFamily: "Inter"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 16px
    letterSpacing: 0.3px
  label-sm:
    fontFamily: "Inter"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 16px
    letterSpacing: 0.4px
  mono-sm:
    fontFamily: "Source Code Pro"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 16px
    letterSpacing: 0px
```

## Layout & Spacing

Designed for a native Android mobile frame (`390 × 844 dp` base, validated across `360 × 800`, `412 × 915`, and `430 × 932`). All spacing follows strict **4dp increments**. Interactive targets maintain a minimum `48dp` height/touch area.

```yaml
spacing:
  gutter-xs: 4px
  gutter-sm: 8px
  gutter-md: 12px
  gutter-lg: 16px
  gutter-xl: 24px
  section: 32px
  page-margin: 16px
```

## Elevation & Depth

EventEU conveys depth through **tonal surface separation** (`background` → `surface-container` → `surface-container-high`) paired with **restrained 1px hairline borders** (`outline-variant`). Drop shadows are omitted on ordinary cards; only floating bottom sheets, dialogs, and map summary overlays use subtle ambient elevation. Backdrop blur (`glassmorphism`) is strictly prohibited.

## Shapes

Refined, architectural corners that balance editorial authority with approachable mobile ergonomics.

```yaml
rounded:
  sm: 6px
  DEFAULT: 10px
  md: 12px
  lg: 16px
  xl: 20px
  full: 9999px
```

## Motion & Micro-interaction

Motion is crisp, restrained, and respects Android's reduced-motion preference. Only `transform`, `opacity`, and color properties animate.

```yaml
motion:
  state-change:
    duration: 120ms
    delay: 0ms
    timingFunction: ease-out
  surface-enter:
    duration: 220ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
  surface-exit:
    duration: 150ms
    delay: 0ms
    timingFunction: cubic-bezier(0.3, 0, 1, 1)
```

## Voice & Content Strategy

- **Tone of voice:** Authoritative, welcoming, internationally clear, and concise. Avoid slang, hype buzzwords, or overly bureaucratic language.
- **Capitalisation:** Sentence case for all buttons, navigation labels, form labels, and descriptions; title case only for proper nouns and event titles.
- **Terminology:** Use **Listing** (for events, announcements, gatherings, calls for participation), **Publisher** (never "creator" or "influencer"), **Geographic scope** (for Discover's selected country/city), and **External link** (for organiser website, registration, or ticket URLs).
- **Empty, loading, and error states:** Every empty or error state explains what happened in plain language and offers one clear recovery action (e.g., "Clear filters", "Retry sync", "Sign in with Google").
- **Numbers & dates:** Use `tabular-nums` for dates, times, and character counters; format dates and times according to the user's selected locale and display the IANA time zone where relevant.

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Badge** → `@components/badge.html` — `badge-numeric`, `badge-dot`
- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Chip** → `@components/chip.html` — `chip-action`, `chip-input`, `chip-with-icon`
- **Input Field** → `@components/input-field.html` — `input-field-text`, `input-field-icon`
