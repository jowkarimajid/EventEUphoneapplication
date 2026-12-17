# EventEU — Complete Field Mapping Document (Deliverable F)

Every user-facing data field mapped to its database/API source, current implementation status, visibility, and requirement level. Internal operational tables (`user_identities`, `sessions`, `refresh_tokens`, `admin_users`, `audit_logs`, `security_events`, `daily_metrics`, `job_runs`, etc.) are never exposed in ordinary UI.

| UI Screen | UI Field / Element | Database / API Field | Current Status | Public or Private | Required or Optional |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **01 Discover** | Geographic Scope Pill | `countries.code`, `cities.id` | Implemented | Public | Optional |
| **01 Discover** | Event Card Image (0 or 1) | `listings.image_id` -> `images` | Implemented | Public | Optional |
| **01 Discover** | Listing Type & Category | `listings.listing_type`, `category_id` | Implemented | Public | Required |
| **01 Discover** | Event Title | `listings.title` | Implemented | Public | Required |
| **01 Discover** | Date/Time or Expiry | `start_at`, `end_at`, `expires_at` | Implemented | Public | Required (one mode) |
| **01 Discover** | City & Country | `listings.city_id`, `country_code` | Implemented | Public | Required |
| **01 Discover** | Admission Type | `listings.admission_type` | Implemented | Public | Required |
| **01 Discover** | Publisher Display Name | `publisher_profiles.display_name` | Implemented | Public | Optional |
| **02 Scope Picker** | Country & City Lists | `countries.*`, `cities.*` | Implemented | Public | Optional |
| **03 Search & Filters** | Keyword, Date, Attendance, Admission, Category, Subcategory, Organizer, Language | `listings.*`, `categories.*`, `subcategories.*` | Implemented | Public | Optional |
| **04 Map Discovery** | Map Marker & Summary | `listings.latitude`, `longitude`, `title`, `start_at`, `admission_type` | Implemented | Public | Optional (marker shown only when coords exist) |
| **05 Event Details** | Full Description & Venue | `description`, `location_name`, `address`, `timezone` | Implemented | Public | Description Required; Venue/Address Optional |
| **05 Event Details** | External Links | `website_url`, `registration_url`, `ticket_url` | Implemented | Public | Optional |
| **05 Event Details** | Translated Content & Original Toggle | `language_code`, `translation_cache` | Implemented | Public | Optional |
| **05 Event Details** | Future Metadata (Age, Indoor/Outdoor, Accessibility, Parking, Transport, Facilities, Door Time, Sales Status, Refund) | `listings.*` (Migration 00008) | Database only | Public | Optional (shown only if non-empty) |
| **06 Listing Report** | Reason & Optional Explanation | `listing_reports.*` | Implemented | Private (Admin only) | Reason Required; Explanation Optional |
| **07 Update Report** | Change Type, Explanation, Proposed Date/Venue/Address | `event_update_reports.change_type`, `description`, `proposed_data` | Implemented | Private (Admin only) | Change Type & Description Required |
| **07 Update Report** | Reporter Email & Phone | `event_update_reports.reporter_email`, `reporter_phone` | Implemented | Private (Admin only) | Required |
| **08 Publisher Profile** | Display Name, Bio, Website, Active Listings | `publisher_profiles.display_name`, `bio`, `website_url`, `listings.*` | Implemented | Public | Display Name Required; Bio/Website Optional |
| **09–15 Publish** | Type, Category, Subcategory, Custom Subcategory | `listing_type`, `category_id`, `subcategory_id`, `custom_subcategory_name` | Implemented | Public | Type/Category Required; Custom max 80 chars |
| **09–15 Publish** | Title, Description, Language, Tags | `title` (3–160), `description` (10–10000), `language_code`, `tags` | Implemented | Public | Title/Desc/Lang Required; Tags Optional |
| **09–15 Publish** | Schedule or Expiry Days | `start_at`, `end_at`, `timezone`, `expiry_days` | Implemented | Public | One mode Required |
| **09–15 Publish** | Location, Attendance, Admission, Map Pin | `country_code`, `city_id`, `location_name`, `address`, `attendance_type`, `admission_type`, `latitude`, `longitude` | Implemented | Public | Country/Attendance/Admission Required; Pin Optional |
| **09–15 Publish** | Single Primary Image | `listings.image_id`, `images.*` | Implemented | Public | Optional (Max 1) |
| **16 Publish Additional** | Format, Min Age, Accessibility, Contact Email/Phone/WhatsApp, etc. | `listings.*` (Migration 00008) | Database only | Public (explicitly approved) | Optional |
| **20 Account** | Signed-In Email | `users.email` | Implemented | Private (Owner only) | Read-only (Google) |
| **20 Account** | Public Profile Fields | `publisher_profiles.display_name`, `bio`, `website_url` | Implemented | Public | Optional |
| **20 Account** | Theme, Mode, Language, Auto-Translate | Local `DataStore` preferences | Implemented | Private (Device) | Optional |
| **20 Account** | Proposed Personal Contact | `users.first_name`, `last_name`, `phone_e164`, `phone_verified` | Draft migration | Private | Optional |
| **25 Future Address** | Structured Venue Address (22 fields) | `region_name` .. `what3words_address` (PR #20) | Draft migration | Public | Optional |
