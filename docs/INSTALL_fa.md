<div dir="rtl">

# راهنمای ساخت و نصب اپ اندروید EventEU

این راهنما توضیح می‌دهد که چطور از روی کد این مخزن فایل نصبی (APK) بسازید، آن را به سرور EventEU وصل کنید و روی گوشی نصب کنید.

> **وضعیت فعلی:** ساخت کامل اپ با Gradle هنوز روی هیچ سیستمی اجرا نشده است. اولین ساخت روی کامپیوتر شما ممکن است خطای کوچکی بدهد. متن کامل خطا را بفرستید تا رفع شود.

---

## ۱. پیش‌نیازها

| مورد | توضیح |
|---|---|
| کامپیوتر | ویندوز، مک یا لینوکس با حداقل ۸ گیگابایت رم و ۱۵ گیگابایت فضای خالی |
| Android Studio | آخرین نسخه پایدار از [developer.android.com/studio](https://developer.android.com/studio). جاوا (JDK 17) و Android SDK همراه آن نصب می‌شوند |
| Android SDK | Platform 36 (Android 16). اگر نصب نیست، Android Studio هنگام باز کردن پروژه پیشنهاد نصبش را می‌دهد |
| گوشی | اندروید ۸ (API 26) یا جدیدتر |
| اینترنت | برای دانلود وابستگی‌ها از Google Maven و Maven Central در اولین ساخت |

---

## ۲. دریافت کد

</div>

```bash
git clone https://github.com/jowkarimajid/EventEUphoneapplication.git
cd EventEUphoneapplication
```

<div dir="rtl">

یا در Android Studio از منوی **File → New → Project from Version Control** همین آدرس را وارد کنید.

---

## ۳. تنظیمات (سرور، تبلیغات)

تنظیمات در کد ذخیره نمی‌شوند. آن‌ها را در فایل `gradle.properties` **شخصی خودتان** بنویسید (نه فایل داخل پروژه):

- ویندوز: `C:\Users\<نام کاربری>\.gradle\gradle.properties`
- مک و لینوکس: `~/.gradle/gradle.properties`

اگر فایل وجود ندارد، آن را بسازید:

</div>

```properties
# آدرس سرور EventEU (پیش‌فرض همین است)
eventeu.apiBaseUrl=https://eventeu.online

# AdMob - شناسه‌های واقعی را فقط برای نسخه انتشار وارد کنید
eventeu.admobAppId=ca-app-pub-XXXXXXXXXXXXXXXX~YYYYYYYYYY
eventeu.admobNativeUnitId=ca-app-pub-XXXXXXXXXXXXXXXX/ZZZZZZZZZZ
eventeu.admobBannerUnitId=ca-app-pub-XXXXXXXXXXXXXXXX/WWWWWWWWWW
```

<div dir="rtl">

| تنظیم | پیش‌فرض | توضیح |
|---|---|---|
| `eventeu.apiBaseUrl` | `https://eventeu.online` | آدرس سرور. برای سرور محلی روی شبیه‌ساز: `http://10.0.2.2:8080` |
| `eventeu.admobAppId` | شناسه آزمایشی گوگل | شناسه اپ در AdMob |
| `eventeu.admobNativeUnitId` | واحد آزمایشی گوگل | تبلیغ داخل فهرست رویدادها |
| `eventeu.admobBannerUnitId` | واحد آزمایشی گوگل | تبلیغ بنری |

اگر هیچ چیزی تنظیم نکنید، اپ به `https://eventeu.online` وصل می‌شود و فقط تبلیغات آزمایشی گوگل را نشان می‌دهد. این برای آزمایش کافی است.

**شناسه ورود با گوگل (Google Client ID) در اپ تنظیم نمی‌شود.** اپ آن را هنگام اجرا از سرور می‌گیرد (`/api/v1/meta`). کارهای لازم در بخش ۶ آمده است.

---

## ۴. ساخت نسخه آزمایشی (Debug)

### با Android Studio
1. پروژه را باز کنید و صبر کنید تا همگام‌سازی Gradle (Gradle Sync) تمام شود.
2. از منوی **Build → Build App Bundle(s) / APK(s) → Build APK(s)** را بزنید.
3. فایل در این مسیر ساخته می‌شود: `app/build/outputs/apk/debug/app-debug.apk`

### با خط فرمان

</div>

```bash
./gradlew testDebugUnitTest   # اجرای تست‌ها (اختیاری)
./gradlew assembleDebug       # ساخت APK آزمایشی
```

<div dir="rtl">

در ویندوز به جای `./gradlew` از `gradlew.bat` استفاده کنید.

نسخه آزمایشی با نام بسته `online.eventeu.app.debug` نصب می‌شود و می‌تواند کنار نسخه اصلی روی گوشی باشد.

---

## ۵. نصب روی گوشی

### روش الف: مستقیم از Android Studio (ساده‌ترین)
1. روی گوشی **حالت توسعه‌دهنده** را فعال کنید: **Settings → About phone** و هفت بار روی **Build number** بزنید.
2. در **Developer options** گزینه **USB debugging** را روشن کنید.
3. گوشی را با کابل وصل کنید و اجازه دسترسی را روی گوشی تأیید کنید.
4. در Android Studio گوشی را از فهرست دستگاه‌ها انتخاب کنید و دکمه سبز **Run** را بزنید.

### روش ب: با فایل APK
1. فایل `app-debug.apk` را به گوشی منتقل کنید (کابل، ایمیل، Google Drive و…).
2. روی فایل بزنید. اگر اندروید پرسید، اجازه **نصب از منابع ناشناس** را برای همان برنامه (مثلاً File Manager) بدهید.
3. **نصب** را بزنید.

### روش ج: با adb

</div>

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

<div dir="rtl">

---

## ۶. کارهای لازم روی سرور و Google Cloud

بدون این مراحل، مرور رویدادها کار می‌کند ولی **ورود با گوگل کار نمی‌کند**.

### ۶-۱. ورود با گوگل
1. در [Google Cloud Console](https://console.cloud.google.com/apis/credentials)، در **همان پروژه‌ای** که Client ID وب سایت در آن است، یک OAuth Client از نوع **Android** بسازید:
   - Package name: `online.eventeu.app` (و یک کلاینت دیگر با `online.eventeu.app.debug` برای نسخه آزمایشی)
   - SHA-1: اثر انگشت کلید امضای همان نسخه. برای دیدن SHA-1 نسخه آزمایشی در پوشه پروژه اجرا کنید:

</div>

```bash
./gradlew signingReport
```

<div dir="rtl">

2. روی سرور، در متغیر `EVENTEU_GOOGLE_CLIENT_IDS`، **Client ID وب باید اولین مقدار باشد**. اپ توکن را برای همین شناسه درخواست می‌کند.

### ۶-۲. نقشه
روی سرور متغیر `EVENTEU_MAP_STYLE_URL` را با آدرس استایل MapLibre سرویس نقشه انتخابی پر کنید. اگر خالی باشد، اپ پیام «نقشه در دسترس نیست» نشان می‌دهد و فهرست رویدادها همچنان کار می‌کند.

### ۶-۳. باز شدن لینک‌های سایت در اپ (اختیاری)
برای اینکه لینک‌های `https://eventeu.online/events/...` مستقیم در اپ باز شوند، فایل `/.well-known/assetlinks.json` را با SHA-256 کلید امضای نسخه انتشار روی سایت قرار دهید.

---

## ۷. ساخت نسخه انتشار (Release) برای Google Play

1. شناسه‌های واقعی AdMob را در `gradle.properties` شخصی وارد کنید (بخش ۳).
2. در Android Studio از منوی **Build → Generate Signed App Bundle / APK** گزینه **Android App Bundle** را انتخاب کنید.
3. یک کلید امضای جدید بسازید یا کلید موجود را انتخاب کنید. **فایل کلید و رمز آن را در جای امن نگه دارید و هرگز در گیت‌هاب قرار ندهید.** بدون آن نمی‌توانید نسخه‌های بعدی را منتشر کنید.
4. نوع ساخت را `release` انتخاب کنید. خروجی در `app/release/` ساخته می‌شود.
5. فایل `.aab` را در [Google Play Console](https://play.google.com/console) بارگذاری کنید.
6. SHA-1 کلید امضای Play (در Play Console، بخش **App integrity**) را هم به کلاینت Android گوگل اضافه کنید (بخش ۶-۱).

---

## ۸. زبان اپ

زبان پیش‌فرض انگلیسی است. در صفحه **حساب → زبان اپ** می‌توان یکی از ۵۹ زبان را انتخاب کرد.

- **رابط کاربری کامل ترجمه شده:** انگلیسی، فارسی، عربی، ترکی، اسپانیایی، فرانسوی، ایتالیایی، آلمانی، پرتغالی، روسی، هندی، اردو و چینی.
- **بقیه زبان‌ها:** منوها انگلیسی می‌مانند، اما محتوای رویدادها روی گوشی به زبان انتخاب‌شده ترجمه می‌شود. تنها استثنا پنجابی است: ML Kit از آن پشتیبانی نمی‌کند، پس متن اصلی رویداد نمایش داده می‌شود.
- فارسی، عربی، اردو و عبری راست‌به‌چپ نمایش داده می‌شوند.

در اندروید ۱۳ و بالاتر، زبان از **Settings → Apps → EventEU → Language** هم قابل تغییر است. آنجا فقط زبان‌هایی دیده می‌شوند که ترجمه کامل دارند.

## ۹. مشکلات رایج

| مشکل | راه‌حل |
|---|---|
| `SDK location not found` | در Android Studio از **Tools → SDK Manager** محل SDK را ببینید و در فایل `local.properties` بنویسید: `sdk.dir=...` |
| خطای دانلود وابستگی‌ها | اینترنت و دسترسی به `dl.google.com` و `repo.maven.apache.org` را بررسی کنید (در ایران ممکن است به ابزار تغییر IP نیاز باشد) |
| ورود با گوگل خطا می‌دهد | SHA-1 و نام بسته کلاینت Android را با بخش ۶-۱ مقایسه کنید |
| «نقشه در دسترس نیست» | `EVENTEU_MAP_STYLE_URL` روی سرور تنظیم نشده است |
| اپ به سرور محلی وصل نمی‌شود | روی شبیه‌ساز از `http://10.0.2.2:8080` استفاده کنید. اتصال بدون HTTPS فقط در نسخه آزمایشی مجاز است |

</div>
