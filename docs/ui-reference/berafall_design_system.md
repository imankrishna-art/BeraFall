---
name: "BeraFall Sky"
description: "Clean, light-first mobile AI assistant design system pairing crisp white surfaces with luminous sky blue accents and rounded 20px geometry."
---

## Overview

BeraFall is a calm, responsive AI phone assistant designed to feel effortless, trustworthy, and immediately approachable. Built by ANKAN BERA at ANKAN CORPORATION, the interface pairs pure white surfaces with luminous sky blue accents and soft grey tonal layers to keep focus on voice interaction and quick task execution.

The design style is **Minimalist Modern** — generous whitespace, 20px rounded cards and controls, subtle ambient elevation, and clear bilingual support for Bengali and English.

## Colors

The palette anchors on pure **White** (`#FFFFFF`) surfaces, **Soft Grey** tonal containers, and **Sky Blue** (`#2196F3`) brand accents. Accessible `primary` (`#0061A4`) handles high-contrast text and filled interactive states with crisp white foregrounds, while `sky-blue` (`#2196F3`) and `primary-container` drive brand gradients, active mic rings, and floating overlay highlights.

```yaml
colors:
  sky-blue: "#2196F3"
  sky-blue-deep: "#007BCC"
  sky-blue-tint: "#EAF1FF"
  light:
    primary: "#0061A4"
    on-primary: "#FFFFFF"
    primary-container: "#2196F3"
    on-primary-container: "#002C4F"
    secondary: "#416084"
    on-secondary: "#FFFFFF"
    secondary-container: "#B4D4FE"
    on-secondary-container: "#3C5C7F"
    tertiary: "#904D00"
    on-tertiary: "#FFFFFF"
    tertiary-container: "#DB7900"
    on-tertiary-container: "#452200"
    error: "#BA1A1A"
    on-error: "#FFFFFF"
    error-container: "#FFDAD6"
    on-error-container: "#93000A"
    background: "#FFFFFF"
    on-background: "#181C22"
    surface: "#FFFFFF"
    surface-dim: "#D7DAE2"
    surface-bright: "#FFFFFF"
    surface-container-lowest: "#FFFFFF"
    surface-container-low: "#F8F9FF"
    surface-container: "#F1F3FC"
    surface-container-high: "#EBEEF6"
    surface-container-highest: "#DFE2EA"
    on-surface: "#181C22"
    surface-variant: "#DBE3F0"
    on-surface-variant: "#404752"
    outline: "#707883"
    outline-variant: "#DBE3F0"
    inverse-surface: "#2D3137"
    inverse-on-surface: "#EEF1F9"
    inverse-primary: "#9ECAFF"
    shadow: "#000000"
    scrim: "#000000"
  dark:
    primary: "#9ECAFF"
    on-primary: "#003258"
    primary-container: "#2196F3"
    on-primary-container: "#002C4F"
    secondary: "#A9C9F2"
    on-secondary: "#0C3253"
    secondary-container: "#2B4B6E"
    on-secondary-container: "#9BBBE3"
    tertiary: "#FFB77B"
    on-tertiary: "#4D2700"
    tertiary-container: "#DB7900"
    on-tertiary-container: "#452200"
    error: "#FFB4AB"
    on-error: "#690005"
    error-container: "#93000A"
    on-error-container: "#FFDAD6"
    background: "#0F1419"
    on-background: "#DFE2EA"
    surface: "#0F1419"
    surface-dim: "#0F1419"
    surface-bright: "#353940"
    surface-container-lowest: "#0A0E14"
    surface-container-low: "#181C22"
    surface-container: "#1C2026"
    surface-container-high: "#262A30"
    surface-container-highest: "#31353B"
    on-surface: "#DFE2EA"
    surface-variant: "#404752"
    on-surface-variant: "#BFC7D4"
    outline: "#89919D"
    outline-variant: "#404752"
    inverse-surface: "#DFE2EA"
    inverse-on-surface: "#2D3137"
    inverse-primary: "#0061A4"
    shadow: "#000000"
    scrim: "#000000"
```

## Typography

**Alata** brings geometric clarity to headings and assistant prompts, **Instrument Sans** delivers clean legibility for language lists, mode specs, and action chips, and **Spline Sans Mono** handles file sizes and model metrics with tabular precision. For Bengali copy, screens also load `Noto Sans Bengali` in `<head>` as a companion fallback.

```yaml
typography:
  display-lg:
    fontFamily: "Alata"
    fontSize: 36px
    fontWeight: 400
    lineHeight: 44px
    letterSpacing: -0.5px
  display-lg-mobile:
    fontFamily: "Alata"
    fontSize: 28px
    fontWeight: 400
    lineHeight: 36px
    letterSpacing: -0.25px
  headline-lg:
    fontFamily: "Alata"
    fontSize: 24px
    fontWeight: 400
    lineHeight: 32px
    letterSpacing: -0.25px
  headline-md:
    fontFamily: "Alata"
    fontSize: 20px
    fontWeight: 400
    lineHeight: 28px
    letterSpacing: 0px
  title-md:
    fontFamily: "Instrument Sans"
    fontSize: 16px
    fontWeight: 600
    lineHeight: 24px
    letterSpacing: 0px
  body-lg:
    fontFamily: "Instrument Sans"
    fontSize: 16px
    fontWeight: 400
    lineHeight: 24px
    letterSpacing: 0px
  body-md:
    fontFamily: "Instrument Sans"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 20px
    letterSpacing: 0px
  label-lg:
    fontFamily: "Instrument Sans"
    fontSize: 14px
    fontWeight: 600
    lineHeight: 20px
    letterSpacing: 0.1px
  label-sm:
    fontFamily: "Instrument Sans"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 16px
    letterSpacing: 0.2px
  mono-sm:
    fontFamily: "Spline Sans Mono"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 16px
    letterSpacing: 0px
```

## Layout & Spacing

BeraFall targets a mobile-first 390px viewport using a single-column fluid layout with generous 20px–24px horizontal page margins and an 8px base spacing rhythm (with a 4px half-step for compact chip and icon gaps).

```yaml
spacing:
  gutter-xs: 4px
  gutter-sm: 8px
  gutter-md: 16px
  gutter-lg: 20px
  gutter-xl: 24px
  section: 32px
  page-margin: 20px
```

## Elevation & Depth

Hierarchy relies on tonal layering (`surface` `#FFFFFF` over `surface-container-low` `#F8F9FF` and `surface-container` `#F1F3FC`) paired with subtle `outline-variant` borders (`1px`). Floating elements such as the primary mic orb and the draggable overlay bubble use soft sky-blue-tinted ambient shadows rather than heavy dark drop shadows.

## Shapes

All primary cards, buttons, and floating containers adopt a signature **20px** corner radius (`rounded-card`), while smaller suggestion chips and badges use `full` pill geometry and nested inner controls step down to `12px`.

```yaml
rounded:
  sm: 8px
  DEFAULT: 12px
  md: 16px
  card: 20px
  xl: 28px
  full: 9999px
```

## Motion & Micro-interaction

Interactions feel light and immediate. Button presses settle in 120ms, while listening ripples around the microphone orb expand and fade gently over 1800ms to communicate active voice capture without visual noise.

```yaml
motion:
  state-change:
    duration: 120ms
    delay: 0ms
    timingFunction: ease-out
  surface-enter:
    duration: 240ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
  listening-pulse:
    duration: 1800ms
    delay: 0ms
    timingFunction: ease-in-out
```

## Voice & Content Strategy

BeraFall speaks in a warm, concise, and helpful voice across both English and Bengali. Action labels use clear verbs ("Continue in বাংলা", "Select from Folder", "WhatsApp খোলো"), brand attribution remains understated in footers and subtitles, and status indicators ("Listening...", "WhatsApp খুলছি...") stay short so they scan at a glance.

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Chip** → `@components/chip.html` — `chip-action`, `chip-input`, `chip-with-icon`
- **Typography** → `@components/typography.html` — `typography-display`, `typography-body`, `typography-label`
