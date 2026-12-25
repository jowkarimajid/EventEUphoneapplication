#!/usr/bin/env python3
"""Generates string resources: values (English, default), values-fa, and values-<lang> from tr/<lang>.txt.

Usage: python3 tools/i18n/strings.py app/src/main/res
"""
import sys
from xml.sax.saxutils import escape

S = {
"app_name": ("EventEU", "EventEU"),
"nav_discover": ("Discover", "کشف"),
"nav_map": ("Map", "نقشه"),
"nav_publish": ("Publish", "انتشار"),
"nav_my_listings": ("My Listings", "آگهی‌های من"),
"nav_account": ("Account", "حساب"),
"discover_search_hint": ("Search events, cities, categories", "جست‌وجوی رویداد، شهر، دسته"),
"chip_all": ("All", "همه"),
"chip_today": ("Today", "امروز"),
"chip_weekend": ("This weekend", "این آخر هفته"),
"chip_free": ("Free admission", "ورود رایگان"),
"chip_gatherings": ("Gatherings", "دورهمی‌ها"),
"chip_announcements": ("Announcements", "اطلاعیه‌ها"),
"section_upcoming": ("Upcoming", "پیش رو"),
"section_latest": ("Latest", "جدیدترین"),
"choose_location": ("Choose country and city", "انتخاب کشور و شهر"),
"choose_country": ("Choose a country", "انتخاب کشور"),
"choose_city": ("Choose a city", "انتخاب شهر"),
"all_cities": ("All cities", "همه شهرها"),
"filter_list": ("Filter", "فیلتر"),
"no_scope_title": ("Where are you exploring?", "کجا را می‌گردید؟"),
"no_scope_hint": ("Pick a country and, if you like, a city. Its events are saved on your phone so you can browse them offline.", "یک کشور و در صورت تمایل یک شهر انتخاب کنید. رویدادهای آن روی گوشی ذخیره می‌شوند تا بدون اینترنت هم ببینید."),
"offline_banner": ("You are offline. Showing saved listings.", "آفلاین هستید. آگهی‌های ذخیره‌شده نمایش داده می‌شوند."),
"sync_failed": ("Could not update listings. Showing saved data.", "به‌روزرسانی آگهی‌ها انجام نشد. داده‌های ذخیره‌شده نمایش داده می‌شوند."),
"last_synced": ("Updated %1$s", "به‌روزرسانی: %1$s"),
"sync_now": ("Update now", "به‌روزرسانی اکنون"),
"no_results": ("No listings found", "آگهی‌ای پیدا نشد"),
"no_results_hint": ("Try another filter, category or city.", "فیلتر، دسته یا شهر دیگری را امتحان کنید."),
"no_results_offline": ("Nothing saved for this filter. Connect to the internet to load more.", "برای این فیلتر چیزی ذخیره نشده است. برای دریافت بیشتر به اینترنت وصل شوید."),
"retry": ("Try again", "تلاش دوباره"),
"ad_label": ("Advertisement", "تبلیغ"),
"type_event": ("Event", "رویداد"),
"type_announcement": ("Announcement", "اطلاعیه"),
"type_gathering": ("Gathering", "دورهمی"),
"type_call_for_participation": ("Call for participation", "فراخوان مشارکت"),
"admission_free": ("Free", "رایگان"),
"admission_paid": ("Paid", "پولی"),
"admission_donation": ("Donation", "اهدای داوطلبانه"),
"admission_invitation_only": ("Invitation only", "فقط با دعوت‌نامه"),
"admission_not_applicable": ("Admission n/a", "ورودی ندارد"),
"attendance_in_person": ("In person", "حضوری"),
"attendance_online": ("Online", "آنلاین"),
"attendance_hybrid": ("In person and online", "حضوری و آنلاین"),
"attendance_not_applicable": ("Attendance not applicable", "حضور موضوعیت ندارد"),
"detail_published_by": ("Published by %1$s", "منتشرکننده: %1$s"),
"detail_organizer": ("Organizer: %1$s", "برگزارکننده: %1$s"),
"published_by_eventeu": ("Published by EventEU", "منتشرشده توسط EventEU"),
"expires_on": ("Listed until %1$s", "نمایش تا %1$s"),
"detail_expired": ("This listing is no longer available", "این آگهی دیگر در دسترس نیست"),
"detail_expired_hint": ("It may have ended or been removed by its publisher.", "ممکن است به پایان رسیده یا توسط منتشرکننده حذف شده باشد."),
"link_website": ("Website", "وب‌سایت"),
"link_registration": ("Registration", "ثبت‌نام"),
"link_tickets": ("Tickets (external)", "بلیت (سایت بیرونی)"),
"action_directions": ("Directions", "مسیریابی"),
"action_show_on_map": ("Show on map", "نمایش روی نقشه"),
"action_share": ("Share", "اشتراک‌گذاری"),
"action_report": ("Report this listing", "گزارش این آگهی"),
"action_update_report": ("Report an event update", "گزارش تغییر رویداد"),
"translate": ("Translate", "ترجمه"),
"translating": ("Translating on your device…", "در حال ترجمه روی دستگاه…"),
"translated_from": ("Translated on your device from %1$s", "ترجمه‌شده روی دستگاه از %1$s"),
"show_original": ("Show original", "نمایش متن اصلی"),
"show_translation": ("Show translation", "نمایش ترجمه"),
"report_translation": ("Report incorrect translation", "گزارش ترجمه نادرست"),
"translation_unavailable": ("Translation is not available for this language. Showing the original text.", "ترجمه برای این زبان در دسترس نیست. متن اصلی نمایش داده می‌شود."),
"translation_download_hint": ("The language model (about 30 MB) is downloaded once and translation then works offline.", "مدل زبان (حدود ۳۰ مگابایت) یک بار دانلود می‌شود و پس از آن ترجمه بدون اینترنت کار می‌کند."),
"report_title": ("Why are you reporting this?", "دلیل گزارش چیست؟"),
"report_explanation": ("Details (optional)", "توضیحات (اختیاری)"),
"report_submit": ("Send report", "ارسال گزارش"),
"report_thanks": ("Thank you. Our team will review it.", "سپاس. تیم ما آن را بررسی می‌کند."),
"report_duplicate": ("You have already reported this listing.", "شما قبلاً این آگهی را گزارش کرده‌اید."),
"reason_fake_scam": ("Fake or scam", "جعلی یا کلاهبرداری"),
"reason_spam": ("Spam", "هرزنامه"),
"reason_inappropriate": ("Inappropriate content", "محتوای نامناسب"),
"reason_illegal": ("Illegal content", "محتوای غیرقانونی"),
"reason_privacy_violation": ("Privacy violation", "نقض حریم خصوصی"),
"reason_harassment": ("Harassment", "آزار و اذیت"),
"reason_misleading_link": ("Misleading link", "پیوند گمراه‌کننده"),
"reason_other": ("Other", "سایر"),
"update_report_title": ("Event update", "گزارش تغییر رویداد"),
"update_report_intro": ("Tell EventEU about a change to this event. Our team checks the information before anything is changed.", "تغییر این رویداد را به EventEU اطلاع دهید. تیم ما پیش از هر تغییری اطلاعات را بررسی می‌کند."),
"update_report_privacy": ("Your email and phone are visible only to EventEU staff and are used only to verify this report.", "ایمیل و تلفن شما فقط برای کارکنان EventEU قابل مشاهده است و فقط برای بررسی همین گزارش استفاده می‌شود."),
"update_report_sign_in_hint": ("Sign in with Google to report an event update.", "برای گزارش تغییر رویداد با گوگل وارد شوید."),
"update_change_type": ("What changed?", "چه چیزی تغییر کرده است؟"),
"change_date_change": ("Date changed", "تغییر تاریخ"),
"change_time_change": ("Time changed", "تغییر ساعت"),
"change_venue_change": ("Venue changed", "تغییر محل برگزاری"),
"change_address_correction": ("Address correction", "اصلاح نشانی"),
"change_cancelled": ("Cancelled", "لغو شده"),
"change_no_longer_taking_place": ("No longer taking place", "دیگر برگزار نمی‌شود"),
"change_other_detail": ("Other detail", "جزئیات دیگر"),
"change_new_information": ("New information", "اطلاعات جدید"),
"update_description": ("Describe the change", "تغییر را توضیح دهید"),
"proposed_date": ("New date and time (if known)", "تاریخ و ساعت جدید (در صورت اطلاع)"),
"update_report_thanks": ("Thank you. EventEU will review your report.", "سپاس. EventEU گزارش شما را بررسی می‌کند."),
"field_email": ("Email", "ایمیل"),
"field_phone": ("Phone", "تلفن"),
"submit": ("Submit", "ارسال"),
"sign_in_with_google": ("Sign in with Google", "ورود با گوگل"),
"sign_in_to_publish": ("Sign in to publish. Publishing is free and unlimited.", "برای انتشار وارد شوید. انتشار رایگان و نامحدود است."),
"sign_in_my_listings": ("Sign in to see and manage your listings.", "برای دیدن و مدیریت آگهی‌هایتان وارد شوید."),
"sign_in_benefits": ("Sign in to publish and manage listings. Browsing never needs an account.", "برای انتشار و مدیریت آگهی‌ها وارد شوید. برای مرور نیازی به حساب نیست."),
"sign_in_privacy_note": ("Your email stays private. Listings show only the public name you choose.", "ایمیل شما خصوصی می‌ماند. آگهی‌ها فقط نام عمومی انتخابی شما را نشان می‌دهند."),
"sign_in_failed": ("Sign-in failed.", "ورود انجام نشد."),
"signed_in_as": ("Signed in as %1$s (private)", "واردشده با %1$s (خصوصی)"),
"public_profile": ("Public publisher profile", "نمایه عمومی منتشرکننده"),
"public_profile_hint": ("This name appears on your listings. It can be a person, company, organization or community.", "این نام روی آگهی‌های شما نمایش داده می‌شود و می‌تواند نام شخص، شرکت، سازمان یا گروه باشد."),
"display_name": ("Public display name", "نام نمایشی عمومی"),
"bio": ("About (optional)", "درباره (اختیاری)"),
"save": ("Save", "ذخیره"),
"profile_saved": ("Profile saved", "نمایه ذخیره شد"),
"offline_area": ("Offline area", "محدوده آفلاین"),
"change": ("Change", "تغییر"),
"language": ("App language", "زبان برنامه"),
"language_system": ("System default", "پیش‌فرض دستگاه"),
"auto_translate": ("Translate listings automatically", "ترجمه خودکار آگهی‌ها"),
"auto_translate_hint": ("Uses on-device translation when the language model is already downloaded.", "اگر مدل زبان از قبل دانلود شده باشد، از ترجمه روی دستگاه استفاده می‌کند."),
"privacy_settings": ("Ad privacy settings", "تنظیمات حریم خصوصی تبلیغات"),
"privacy_policy": ("Privacy Policy", "سیاست حریم خصوصی"),
"terms": ("Terms of Use", "شرایط استفاده"),
"sign_out": ("Sign out", "خروج"),
"delete_account": ("Delete account", "حذف حساب"),
"delete_account_text": ("This permanently deletes your account, public profile, listings and images.", "این کار حساب، نمایه عمومی، آگهی‌ها و تصاویر شما را برای همیشه حذف می‌کند."),
"delete_account_type": ("Type %1$s to confirm", "برای تأیید %1$s را بنویسید"),
"delete_confirm_word": ("DELETE", "حذف"),
"version": ("Version %1$s", "نسخه %1$s"),
"my_listings_empty": ("You have not published anything yet", "هنوز چیزی منتشر نکرده‌اید"),
"my_listings_empty_hint": ("Publishing is free and unlimited.", "انتشار رایگان و نامحدود است."),
"edit": ("Edit", "ویرایش"),
"delete": ("Delete", "حذف"),
"delete_confirm_title": ("Delete listing?", "آگهی حذف شود؟"),
"delete_confirm_text": ("“%1$s” will be removed permanently.", "«%1$s» برای همیشه حذف می‌شود."),
"cancel": ("Cancel", "انصراف"),
"ok": ("OK", "تأیید"),
"back": ("Back", "بازگشت"),
"next": ("Next", "بعدی"),
"publish": ("Publish", "انتشار"),
"save_changes": ("Save changes", "ذخیره تغییرات"),
"published_success": ("Your listing is published", "آگهی شما منتشر شد"),
"updated_success": ("Your changes are saved", "تغییرات ذخیره شد"),
"view_listing": ("View listing", "مشاهده آگهی"),
"step_type": ("Type and category", "نوع و دسته"),
"step_text": ("Title and description", "عنوان و توضیحات"),
"step_date": ("Date or listing period", "تاریخ یا مدت نمایش"),
"step_location": ("Country and city", "کشور و شهر"),
"step_map": ("Map location (optional)", "موقعیت روی نقشه (اختیاری)"),
"step_links": ("Organizer and links", "برگزارکننده و پیوندها"),
"step_image": ("Image (optional)", "تصویر (اختیاری)"),
"step_preview": ("Preview", "پیش‌نمایش"),
"field_category": ("Category", "دسته"),
"field_subcategory": ("Subcategory", "زیردسته"),
"field_custom_subcategory": ("Describe the category", "دسته را توصیف کنید"),
"field_title": ("Title", "عنوان"),
"field_description": ("Description", "توضیحات"),
"field_language": ("Language of the text", "زبان متن"),
"field_tags": ("Tags (optional)", "برچسب‌ها (اختیاری)"),
"field_tags_hint": ("Up to 10, separated by commas", "حداکثر ۱۰ مورد، با ویرگول جدا کنید"),
"has_dates": ("This listing has an event date", "این آگهی تاریخ برگزاری دارد"),
"field_start_date": ("Start date", "تاریخ شروع"),
"field_start_time": ("Start time", "ساعت شروع"),
"field_end_date": ("End date", "تاریخ پایان"),
"field_end_time": ("End time", "ساعت پایان"),
"field_timezone": ("Time zone", "منطقه زمانی"),
"field_expiry": ("Show this listing for", "مدت نمایش آگهی"),
"max_future_days": ("Events can start at most %1$d days from today.", "رویداد حداکثر می‌تواند %1$d روز بعد از امروز شروع شود."),
"field_attendance": ("Attendance", "نوع حضور"),
"field_admission": ("Admission", "ورودی"),
"field_country": ("Country", "کشور"),
"field_city": ("City", "شهر"),
"field_location_name": ("Venue name", "نام محل"),
"field_address": ("Address", "نشانی"),
"location_optional_hint": ("Optionally tap the exact place on the map. Without it, the listing still appears in lists but not as a map marker.", "در صورت تمایل محل دقیق را روی نقشه انتخاب کنید. بدون آن، آگهی در فهرست‌ها نمایش داده می‌شود ولی نشانگر نقشه ندارد."),
"pick_on_map": ("Pick on map", "انتخاب روی نقشه"),
"pick_on_map_hint": ("Tap the map to place the marker", "برای قرار دادن نشانگر روی نقشه بزنید"),
"use_this_location": ("Use this location", "استفاده از این موقعیت"),
"clear_location": ("Remove location", "حذف موقعیت"),
"field_organizer": ("Organizer (optional)", "برگزارکننده (اختیاری)"),
"field_website": ("Website (optional)", "وب‌سایت (اختیاری)"),
"field_registration": ("Registration link (optional)", "پیوند ثبت‌نام (اختیاری)"),
"field_tickets": ("External ticket link (optional)", "پیوند بلیت بیرونی (اختیاری)"),
"field_tickets_hint": ("EventEU does not sell tickets. Link to your ticket provider.", "EventEU بلیت نمی‌فروشد. به ارائه‌دهنده بلیت خود پیوند دهید."),
"image_hint": ("One image per listing. It is resized and location data is removed before upload.", "هر آگهی یک تصویر دارد. پیش از ارسال اندازه آن کوچک و اطلاعات مکانی آن حذف می‌شود."),
"add_image": ("Add image", "افزودن تصویر"),
"change_image": ("Change image", "تغییر تصویر"),
"remove_image": ("Remove image", "حذف تصویر"),
"image_too_small": ("The image is too small (at least 200 × 200 pixels).", "تصویر خیلی کوچک است (حداقل ۲۰۰ × ۲۰۰ پیکسل)."),
"upload_failed": ("Upload failed. Please try again.", "ارسال تصویر انجام نشد. دوباره تلاش کنید."),
"preview_hint": ("This is how your listing will look in lists.", "آگهی شما در فهرست‌ها این‌گونه دیده می‌شود."),
"error_required": ("Required", "الزامی"),
"error_title_length": ("Use 3 to 160 characters", "بین ۳ تا ۱۶۰ نویسه"),
"error_description_length": ("Use at least 10 characters", "حداقل ۱۰ نویسه"),
"error_end_before_start": ("The end must be after the start", "پایان باید بعد از شروع باشد"),
"error_start_in_past": ("The event is already over", "زمان رویداد گذشته است"),
"error_url": ("Enter a full link starting with https://", "پیوند کامل که با https:// شروع شود"),
"error_expiry": ("Choose how long to show the listing", "مدت نمایش را انتخاب کنید"),
"error_email": ("Enter a valid email", "ایمیل معتبر وارد کنید"),
"error_generic": ("Something went wrong. Please try again.", "مشکلی پیش آمد. دوباره تلاش کنید."),
"error_network": ("No connection. Please check your internet.", "اتصال برقرار نیست. اینترنت را بررسی کنید."),
"map_unavailable": ("Map is not available", "نقشه در دسترس نیست"),
"map_unavailable_hint": ("The map service is not configured yet. You can still browse the list.", "سرویس نقشه هنوز پیکربندی نشده است. همچنان می‌توانید فهرست را مرور کنید."),
"map_truncated": ("Zoom in to see all listings", "برای دیدن همه آگهی‌ها بزرگ‌نمایی کنید"),
"open_details": ("Open details", "مشاهده جزئیات"),
"ad_free_title": ('Ad-free for 24 hours', '۲۴ ساعت بدون تبلیغ'),
"ad_free_hint": ('Watch a short video to hide all ads for 24 hours.', 'یک ویدیوی کوتاه ببینید تا همه تبلیغات ۲۴ ساعت پنهان شوند.'),
"ad_free_button": ('Watch video', 'تماشای ویدیو'),
"ad_free_active": ('Ads are hidden until %1$s', 'تبلیغات تا %1$s پنهان هستند'),
"ad_unavailable": ('No video is available right now. Please try again later.', 'الان ویدیویی در دسترس نیست. بعداً دوباره امتحان کنید.'),
"appearance": ("Appearance", "ظاهر"),
"color_theme": ("Color theme", "تم رنگی"),
"theme_teal": ("EventEU Teal", "فیروزه‌ای EventEU"),
"theme_ocean": ("Ocean Blue", "آبی اقیانوسی"),
"theme_violet": ("Night Violet", "بنفش شب"),
"theme_sunset": ("Sunset Orange", "غروب نارنجی"),
"theme_berry": ("Berry Pink", "تمشکی صورتی"),
"mode": ("Mode", "حالت"),
"mode_light": ("Light", "روشن"),
"mode_dark": ("Dark", "تیره"),
"mode_system": ("Same as phone", "مطابق گوشی"),
"detail_title": ('Listing details', 'جزئیات آگهی'),
"profile_link": ('Profile', 'پروفایل'),
"about_listing": ('About this listing', 'درباره این آگهی'),
"link_organizer_website": ('Organizer website', 'وب\u200cسایت برگزارکننده'),
"time_zone": ('Time zone: %1$s', 'منطقه زمانی: %1$s'),
"download_progress": ('Downloading events: %1$d of %2$d', 'در حال دریافت رویدادها: %1$d از %2$d'),
"saved_on_phone": ('Saved on your phone', 'در گوشی شما ذخیره شد'),
"saved_on_phone_hint": ('It is sent to EventEU by itself as soon as there is a connection. Until then you find it in My Listings.', 'به محض وصل شدن اینترنت، خودکار به EventEU فرستاده می\u200cشود. تا آن زمان آن را در آگهی\u200cهای من می\u200cبینید.'),
"listing_waiting": ('Waiting to be sent', 'در انتظار ارسال'),
"listing_refused": ('Not published: %1$s', 'منتشر نشد: %1$s'),
"saved_offline": ('Saved offline', 'ذخیره\u200cشده برای آفلاین'),
"publisher_title": ('Public publisher profile', 'پروفایل عمومی منتشرکننده'),
"active_listings_count": ('%1$d active listings', '%1$d آگهی فعال'),
"active_listings": ('Active listings', 'آگهی\u200cهای فعال'),
"no_active_listings": ('No active listings right now.', 'در حال حاضر آگهی فعالی وجود ندارد.'),
"share_profile": ('Share profile', 'اشتراک\u200cگذاری پروفایل'),
"publisher_about": ('About', 'درباره'),
"publisher_not_found": ('This profile is not available', 'این پروفایل در دسترس نیست'),
}

PLURALS = {"days": ({"one": "%1$d day", "other": "%1$d days"}, {"one": "%1$d روز", "other": "%1$d روز"})}


def android_escape(s):
    s = escape(s)
    return s.replace("\\", "\\\\").replace("'", "\\'").replace('"', '\\"')


def write(path, idx):
    out = ['<?xml version="1.0" encoding="utf-8"?>', "<resources>"]
    for k, v in S.items():
        attr = ' translatable="false"' if k == "app_name" and idx == 0 else ""
        if k == "app_name" and idx == 1:
            continue
        out.append(f'    <string name="{k}"{attr}>{android_escape(v[idx])}</string>')
    for k, v in PLURALS.items():
        out.append(f'    <plurals name="{k}">')
        for q, t in v[idx].items():
            out.append(f'        <item quantity="{q}">{android_escape(t)}</item>')
        out.append("    </plurals>")
    out.append("</resources>")
    open(path, "w", encoding="utf-8").write("\n".join(out) + "\n")


res = sys.argv[1]
write(res + "/values/strings.xml", 0)
write(res + "/values-fa/strings.xml", 1)

# Additional UI languages: tr/<lang>.txt with "key|text" lines, plurals as "@days.<quantity>|text".
import glob, os, re
SPEC = re.compile(r"%\d+\$[sd]")
problems = []
for path in sorted(glob.glob(os.path.join(os.path.dirname(os.path.abspath(__file__)), "tr", "*.txt"))):
    lang = os.path.basename(path)[:-4]
    tr, plur = {}, {}
    for line in open(path, encoding="utf-8"):
        line = line.rstrip("\n")
        if not line:
            continue
        k, v = line.split("|", 1)
        if k.startswith("@"):
            name, q = k[1:].split(".")
            plur.setdefault(name, {})[q] = v
        else:
            tr[k] = v
    want = set(S) - {"app_name"}
    if set(tr) != want:
        problems.append(f"{lang}: missing {sorted(want - set(tr))} extra {sorted(set(tr) - want)}")
    for k, v in tr.items():
        if k in S and sorted(SPEC.findall(v)) != sorted(SPEC.findall(S[k][0])):
            problems.append(f"{lang}:{k} format specifiers differ")
    if set(plur) != set(PLURALS) or "other" not in plur.get("days", {}):
        problems.append(f"{lang}: plurals incomplete")
    out = ['<?xml version="1.0" encoding="utf-8"?>', "<resources>"]
    for k in S:
        if k in tr:
            out.append(f'    <string name="{k}">{android_escape(tr[k])}</string>')
    for k, v in plur.items():
        out.append(f'    <plurals name="{k}">')
        for q, t in v.items():
            out.append(f'        <item quantity="{q}">{android_escape(t)}</item>')
        out.append("    </plurals>")
    out.append("</resources>")
    os.makedirs(f"{res}/values-{lang}", exist_ok=True)
    open(f"{res}/values-{lang}/strings.xml", "w", encoding="utf-8").write("\n".join(out) + "\n")
if problems:
    sys.exit("\n".join(problems))
