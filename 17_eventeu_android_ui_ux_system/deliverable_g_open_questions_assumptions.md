# EventEU — Open Questions & Assumptions (Deliverable G)

## 1. Missing Backend / API Support
- **Migration 00008 Fields (Screen 05 & Screen 16):** Columns (`event_format`, `minimum_age`, `age_restriction_note`, `indoor_outdoor`, `parking_available`, `wheelchair_accessible`, `public_transport_info`, `venue_facilities`, `door_time`, `sales_status`, `refund_policy`, `contact_email`, `contact_phone`, `contact_whatsapp`, `source_url`, `remote_image_url`, `remote_image_alt_text`, `remote_image_caption`) exist in SQLite/Postgres migrations but are not yet exposed by the Go listing API or Android publishing payload.
- **PR #20 Structured Address & Personal Contact (Screen 20 & Screen 25):** Draft migration only; not yet merged or deployed. No SMS/OTP verification service exists for `phone_e164`.

## 2. Decisions Requiring Product-Owner Approval
1. **Theme Identifier Migration:** Internal DataStore keys are currently `Teal`, `Ocean`, `Violet`, `Sunset`, `Berry`. Confirm whether a DataStore migration maps them 1:1 to `Obsidian Gold`, `Midnight Electric`, `Ivory & Forest`, `Sunset Pop`, and `Emerald Prestige`.
2. **Minimum Age Display & Youth Safety:** Confirm legal/safety copy requirements for minors (ages 15–17) when viewing events with `minimum_age >= 18` or submitting reports.
3. **Rewarded Ad Duration:** Confirm exact ad-free window duration granted after watching a rewarded AdMob video in Account.
4. **Custom Subcategory Moderation:** Confirm whether `custom_subcategory_name` (when "Other" is selected) is published immediately or queued for review.

## 3. Unclear Business Rules & Unspecified Details
- **Address Autocomplete / Geocoding:** Not assumed to exist; users enter written addresses and optionally drop a MapLibre pin independently.
- **Offline Sync Conflict Resolution:** Assumed last-write-wins on server for personal listings; offline browse is read-only for previously synchronized listings.
- **Country-Specific Address Order (PR #20):** Form layout is grouped progressively so backend locale rules can reorder `postal_code`, `city`, and `street_number` per country without UI redesign.

## 4. Explicit Out-of-Scope Recommendations (Not Added to Prototype)
- **Saved / Bookmarked Events:** Not in current database/API; documented here only as a potential future enhancement if product scope expands.
- **Multi-Image Gallery:** Excluded per MVP rule (maximum 1 optional image per listing).
