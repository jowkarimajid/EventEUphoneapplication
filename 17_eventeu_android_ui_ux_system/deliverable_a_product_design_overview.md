# EventEU — Product Design Overview (Deliverable A)

## 1. Brand Identity & Product Positioning
**EventEU** is a free, multilingual European event and public-announcement discovery directory covering Europe broadly (not limited to EU member states). It is explicitly **not** a ticket marketplace, payment processor, social network, chat app, or paid publishing service. Visitors browse freely without an account; Google Sign-In is required only to publish/manage personal listings and submit Event Update Reports.

## 2. Design Rationale & Visual Direction (Direction D: Luxury Universal)
- **Luxury Premium:** Deep charcoal canvas (`#141618`), layered tonal surfaces (`#202326`, `#292D31`), restrained champagne-gold accents (`#D2B477`), editorial **Crimson Pro** display/headline typography paired with **Inter** (and **Vazirmatn** for RTL scripts), and curated European cultural photography.
- **Universal Professional:** Predictable native Android Material 3 interaction patterns, WCAG 2.2 AA contrast (>= 4.5:1 text, >= 3:1 UI), 48dp minimum touch targets, visible field labels (never placeholder-only), and full RTL/LTR parity across ~59 languages.
- **Restraint:** No glassmorphism (`backdrop-blur`), no neon glows, no decorative gradients, no fabricated ratings, attendee counts, or trending badges.

## 3. Target Audience Considerations (Ages ~15–45)
All age groups share one unified application architecture:
- **15–17:** Plain-spoken copy, clear privacy cues (private account email/phone never exposed), predictable navigation.
- **18–25:** Image-led featured discovery cards, fast keyword search, horizontal category chips.
- **26–35:** Detailed progressive filters, clear venue/schedule/time-zone hierarchy, streamlined 9-step publishing wizard.
- **36–45:** High legibility, consistent form controls, minimal cognitive load, reliable offline synchronization.

## 4. Navigation Architecture (5 Approved Primary Destinations)
1. **Discover** — Editorial home feed, geographic scope selector, keyword search, quick & category filters, native AdMob slot when configured.
2. **Map** — MapLibre + OpenStreetMap discovery with shared filters, clustering, and bottom summary sheet (omits listings without coordinates).
3. **Publish** — 9-step progressive listing wizard (Type/Category → Content → Schedule → Location/Classification → Map Pin → Organiser/Links → Single Optional Image → Additional Info [Future] → Preview & Confirm).
4. **My Listings** — Authenticated publisher's personal listings with Open, Edit, and Delete confirmation.
5. **Account** — Google Sign-In (signed out) or structured dashboard (signed in): public profile, geographic scope, offline sync, language (~59), automatic translation, 5-theme Appearance, rewarded-ad/UMP consent, legal links, sign out, and account deletion.

## 5. Five User-Selectable Themes (Light & Dark)
1. **Obsidian Gold (Default):** `#141618` / `#202326` / `#D2B477` (Dark) · `#F6F4EF` / `#FFFFFF` / `#765A27` (Light)
2. **Midnight Electric:** `#0B1220` / `#151F33` / `#58B8FF` (Dark) · `#F4F7FC` / `#FFFFFF` / `#1556A4` (Light)
3. **Ivory & Forest:** `#F3F0E7` / `#FFFFFF` / `#28634D` (Light) · `#101E19` / `#192B24` / `#8FC6A8` (Dark)
4. **Sunset Pop:** `#FFF2ED` / `#FFFFFF` / `#C44D42` (Light) · `#241512` / `#35221D` / `#FF9B80` (Dark)
5. **Emerald Prestige:** `#0D2924` / `#183B34` / `#C6A86B` (Dark) · `#F4F1E8` / `#FFFFFF` / `#1F5B4C` (Light)
