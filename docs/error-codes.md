# Error codes / کدهای خطا

The app shows these codes beside its error messages and lists them in **Account > Log center**
(`ErrorCode.kt`, `ErrorLog.kt`). A code never changes its meaning and is never reused.

For the connection, the server, the database and the phone the Log center also names what the app was
doing, for example "Events could not be updated".

When the server names its own error, the technical line shows it too, for example
`(EU-API-LST-DB08)`. Search for that code in the server's log.

Version 14 of the app had 30 codes, some of them wider than now:

| Code in version 14 | also covered |
|---|---|
| E103 | E109 to E112, E114 |
| E106 | E113, E708 |
| E107 | E108 |
| E201 | E208 to E211 |
| E203 | E218 |
| E204 | E213 to E215 |
| E206 | E212 |
| E301 | E307 |
| E302 | E309 |
| E303 | E308 |
| E304 | E310, E311 |
| E305 | E312 |
| E306 | E315 |
| E601 | E605 to E608 |
| E603 | E610 to E613 |
| E604 | E614, E615 |
| E701 | E704 |
| E703 | E705, E706 |
| E901 | E904, E905, E920 to E928 |

What E101 and E104 prove (`signInErrorCode`): Google reports a refusal and a closed window with the same
words, so the app compares its own signature with Google Play's two keys (`PLAY_SIGNING_SHA1`).

- **E104**, Google Play build only: the installed copy is not signed with either key.
- **E101** in the Google Play build: one of them is among the copy's signatures, or the signature could not be
  read (then there is no `SHA-1` line under the code). Two `SHA-1` lines mean that the key was changed;
  the older one may need an Android OAuth client too.
- **E101** in a test APK (version ends in `-debug`): proves nothing. Test APKs skip the comparison, and they
  have another package name (`online.eventeu.app.debug`) and key, so Google refuses them unless they have
  an Android OAuth client of their own.

## Google sign-in and session / ورود با گوگل

| Code | Meaning | معنی | What support should check / کار پشتیبانی |
|---|---|---|---|
| E101 | Google sign-in was closed or refused | ورود با گوگل بسته یا رد شد | اگر مشتری خودش پنجره را نبسته، تنظیم کلاینت اندروید در Google Cloud (نام بسته و SHA-1) را بررسی کنید |
| E102 | Google did not answer within 12 seconds | گوگل پاسخ نداد | به‌روز کردن Google Play services و بررسی اینترنت |
| E103 | Google sign-in did not work | ورود با گوگل انجام نشد | متن فنی زیر کد را بخواهید |
| E104 | The app is signed with another key than Google Play's | نسخهٔ نصب‌شده از گوگل پلی نیست | حذف برنامه و نصب از گوگل پلی |
| E105 | No Google account found on the phone | حساب گوگل روی گوشی نیست | افزودن حساب گوگل در تنظیمات گوشی |
| E106 | The server did not accept the sign-in | سرور ورود را نپذیرفت | تنظیم ورود گوگل روی سرور و لاگ سرور |
| E107 | The session ended | ورود به پایان رسیده | ورود دوباره |
| E108 | The saved sign-in could not be read. Please sign in again | ورود ذخیره‌شده خوانده نشد. دوباره وارد شوید | ورود دوباره کافی است؛ اگر هر بار تکرار شد، مدل گوشی را بپرسید |
| E109 | Google sign-in is not set up on the server | ورود با گوگل روی سرور تنظیم نشده است | شناسهٔ کلاینت گوگل در تنظیمات سرور خالی است |
| E110 | Google Play services are missing or too old | سرویس‌های Google Play روی گوشی نیست یا قدیمی است | نصب یا به‌روز کردن Google Play services؛ گوشی‌های بدون سرویس گوگل پشتیبانی نمی‌شوند |
| E111 | Google sign-in was interrupted. Please try again | ورود با گوگل نیمه‌کاره قطع شد. دوباره امتحان کنید | دوباره امتحان کردن |
| E112 | Google's answer could not be read | پاسخ گوگل خوانده نشد | متن فنی زیر کد را برای برنامه‌نویس بفرستید |
| E113 | The sign-in took too long. Please try again | ورود بیش از حد طول کشید. دوباره امتحان کنید | دوباره امتحان کردن؛ تاریخ و ساعت سرور |
| E114 | The sign-in could not be saved on this phone | ورود روی این گوشی ذخیره نشد | فضای خالی گوشی؛ راه‌اندازی دوبارهٔ گوشی |

## Connection and server / اینترنت و سرور

| Code | Meaning | معنی | What support should check / کار پشتیبانی |
|---|---|---|---|
| E201 | No connection to the server | ارتباط با سرور نیست | اینترنت مشتری؛ اگر چند نفر گزارش دادند، خود سرور |
| E202 | The server took too long to answer | پاسخ سرور طول کشید | سرعت اینترنت و بار سرور |
| E203 | No secure connection | اتصال امن برقرار نشد | تاریخ و ساعت گوشی؛ گواهی SSL سایت |
| E204 | The server has a problem (HTTP 5xx) | سرور مشکل دارد | لاگ سرور در همان ساعت |
| E205 | Too many requests (HTTP 429) | درخواست‌ها زیاد بود | کمی صبر؛ تنظیم محدودیت سرور |
| E206 | The answer was not understood | پاسخ سرور نامعتبر بود | هماهنگی نسخهٔ برنامه و سرور |
| E207 | Sign-in needed (HTTP 401) | باید دوباره وارد شد | ورود دوباره |
| E208 | The phone is not connected to the internet | گوشی به اینترنت وصل نیست | روشن کردن وای‌فای یا دادهٔ همراه |
| E209 | The server's address was not found | نشانی سرور پیدا نشد | DNS یا فیلتر شبکهٔ مشتری؛ اگر چند نفر گزارش دادند، DNS دامنه |
| E210 | The server does not accept connections | سرور اتصال را نمی‌پذیرد | روشن بودن سرور و وب‌سرور؛ فایروال |
| E211 | The connection was lost midway | ارتباط در میانهٔ کار قطع شد | اینترنت ناپایدار؛ شبکهٔ دیگر را امتحان کنند |
| E212 | The network asks for a sign-in first (public Wi-Fi) | این شبکه اول ورود می‌خواهد (وای‌فای عمومی) | صفحهٔ ورود وای‌فای را در مرورگر باز کنند؛ اگر چند نفر گزارش دادند، خود سرور صفحهٔ وب می‌فرستد |
| E213 | The server's database has a problem | دیتابیس سرور مشکل دارد | کد EU-… زیر خطا را در لاگ سرور جستجو کنید؛ PostgreSQL |
| E214 | The server is temporarily unavailable | سرور موقتاً در دسترس نیست | حالت تعمیر یا راه‌اندازی دوبارهٔ سرور |
| E215 | The app on the server does not answer | برنامهٔ روی سرور پاسخ نمی‌دهد | سرویس eventeu روی سرور روشن است؟ |
| E216 | You are not allowed to do this | اجازهٔ این کار را ندارید | سطح دسترسی حساب در پنل مدیریت |
| E217 | The data is too large for the server | حجم داده برای سرور زیاد است | عکس کوچک‌تر؛ محدودیت حجم روی سرور |
| E218 | The server's certificate is not trusted | گواهی امنیتی سرور معتبر نیست | تاریخ و ساعت گوشی؛ گواهی SSL سایت؛ شبکهٔ شرکت یا فیلترشکن |

## Finding and reading events / دیدن رویدادها

| Code | Meaning | معنی | What support should check / کار پشتیبانی |
|---|---|---|---|
| E301 | Events could not be updated | رویدادها به‌روز نشدند | متن فنی زیر کد را بخواهید |
| E302 | A listing or publisher page could not be opened | صفحه باز نشد | نشانی صفحه را بخواهید |
| E303 | The search did not work | جستجو انجام نشد | عبارت جستجو و فیلترها را بخواهید |
| E304 | The map could not be loaded | نقشه بارگیری نشد | اینترنت؛ تنظیم نقشه روی سرور |
| E305 | The translation did not work | ترجمه انجام نشد | اینترنت برای دریافت زبان؛ فضای خالی گوشی |
| E306 | Countries, cities or categories are missing | فهرست‌ها در دسترس نیست | اینترنت؛ فهرست‌ها روی سرور |
| E307 | The country's events could not be downloaded | رویدادهای کشور دانلود نشد | اینترنت و فضای خالی گوشی؛ متن فنی زیر کد |
| E308 | More results could not be loaded | بقیهٔ نتیجه‌ها بارگیری نشد | دوباره امتحان کردن؛ متن فنی زیر کد |
| E309 | The publisher's page could not be opened | صفحهٔ منتشرکننده باز نشد | نشانی یا نام منتشرکننده را بپرسید |
| E310 | The events on the map could not be loaded | رویدادهای روی نقشه بارگیری نشد | اینترنت؛ متن فنی زیر کد |
| E311 | The map is not set up on the server | نقشه روی سرور تنظیم نشده است | نشانی نقشه در تنظیمات سرور خالی است |
| E312 | The language for the translation could not be downloaded | زبان لازم برای ترجمه دانلود نشد | اینترنت و فضای خالی گوشی؛ Google Play services |
| E313 | An event's picture could not be loaded | عکس یک رویداد بارگیری نشد | نشانی عکس در متن فنی یا خود آگهی؛ معمولاً عکس سایت مبدأ حذف شده |
| E314 | The link could not be opened | لینک باز نشد | مرورگری روی گوشی نصب است؟ |
| E315 | The city could not be added | شهر اضافه نشد | نام شهر را بپرسید؛ شاید شهر از قبل هست |

## Publishing / ارسال آگهی

| Code | Meaning | معنی | What support should check / کار پشتیبانی |
|---|---|---|---|
| E601 | The server refused the listing | سرور آگهی را نپذیرفت | دلیل در متن خطا نوشته شده |
| E602 | The listing could not be saved on the phone | آگهی ذخیره نشد | فضای خالی گوشی |
| E603 | The picture could not be used | عکس قابل استفاده نیست | عکس دیگر، دست‌کم ۲۰۰ × ۲۰۰ پیکسل |
| E604 | My Listings could not be loaded | آگهی‌های من بارگیری نشد | متن فنی زیر کد را بخواهید |
| E605 | The server found a mistake in the listing's details | سرور در مشخصات آگهی ایراد پیدا کرد | کنار هر بخش فرم دلیل نوشته شده؛ نام بخش‌ها در متن فنی هم هست |
| E606 | The listing no longer exists on the server | آگهی دیگر روی سرور نیست | آگهی از پنل مدیریت یا گوشی دیگر حذف شده |
| E607 | The listing was already sent or has changed meanwhile | آگهی قبلاً ارسال شده یا در این میان تغییر کرده است | آگهی‌های من را تازه کنند؛ شاید آگهی قبلاً رسیده |
| E608 | The picture could not be sent to the server | عکس به سرور ارسال نشد | عکس دیگر؛ متن فنی زیر کد |
| E609 | Sending the listing takes too long. The app keeps trying | ارسال آگهی طول کشید. برنامه دوباره تلاش می‌کند | لازم نیست کاری بکنند؛ برنامه خودش دوباره می‌فرستد |
| E610 | The picture is too small | عکس خیلی کوچک است | عکس دست‌کم ۲۰۰ × ۲۰۰ پیکسل |
| E611 | The picture's file could not be read | فایل عکس خوانده نشد | عکس را اول روی خود گوشی ذخیره کنند (نه فقط ابری) |
| E612 | This kind of picture is not supported | این نوع عکس پشتیبانی نمی‌شود | عکس JPG یا PNG |
| E613 | The picture could not be stored on this phone | عکس روی گوشی ذخیره نشد | فضای خالی گوشی |
| E614 | The listing could not be opened for editing | آگهی برای ویرایش باز نشد | اینترنت؛ آگهی هنوز وجود دارد؟ |
| E615 | The listing could not be deleted | آگهی حذف نشد | اینترنت؛ حذف از پنل مدیریت |
| E616 | The listing was sent, but the copy on this phone is old | آگهی ارسال شد، ولی نسخهٔ روی گوشی به‌روز نشد | آگهی رسیده است؛ برنامه را ببندند و دوباره باز کنند |
| E617 | The stored picture of a waiting listing is missing | عکس ذخیره‌شدهٔ آگهی منتظر ارسال پیدا نشد | آگهی را باز کنند و عکس را دوباره بگذارند |

## Account and reports / حساب و گزارش‌ها

| Code | Meaning | معنی | What support should check / کار پشتیبانی |
|---|---|---|---|
| E701 | The profile could not be loaded | پروفایل بارگیری نشد | متن فنی زیر کد را بخواهید |
| E702 | The account could not be deleted | حساب حذف نشد | حذف از پنل مدیریت |
| E703 | A report could not be sent | گزارش ارسال نشد | متن فنی زیر کد را بخواهید |
| E704 | The profile could not be saved | پروفایل ذخیره نشد | اینترنت؛ متن فنی زیر کد |
| E705 | The event update could not be sent | گزارش تغییر رویداد ارسال نشد | دوباره امتحان کردن؛ متن فنی زیر کد |
| E706 | The translation report could not be sent | گزارش اشکال ترجمه ارسال نشد | دوباره امتحان کردن؛ متن فنی زیر کد |
| E707 | Signed out here, but the server was not told | از گوشی خارج شدید، ولی به سرور خبر داده نشد | معمولاً اینترنت قطع بوده؛ مشکلی برای مشتری نیست |
| E708 | This account is suspended | این حساب مسدود شده است | وضعیت حساب در پنل مدیریت |
| E709 | The account is deleted, but data remains on this phone | حساب حذف شد، ولی داده‌هایی روی گوشی ماند | پاک کردن داده‌های برنامه در تنظیمات گوشی |

## Ads / تبلیغات

| Code | Meaning | معنی | What support should check / کار پشتیبانی |
|---|---|---|---|
| E801 | No ad is available right now | الان تبلیغی موجود نیست | طبیعی است؛ گوگل برای این لحظه تبلیغی ندارد. اگر همیشه است، وضعیت حساب AdMob |
| E802 | The ad could not be loaded: no connection | تبلیغ به‌خاطر قطع ارتباط بارگیری نشد | اینترنت؛ مسدودکنندهٔ تبلیغ یا DNS خصوصی |
| E803 | The ad request is not valid | درخواست تبلیغ نادرست است | شناسهٔ واحدهای تبلیغاتی در AdMob |
| E804 | The ad service has a problem | سرویس تبلیغات مشکل دارد | اگر چند ساعت ماند، وضعیت حساب AdMob |
| E805 | The app's AdMob ID is missing | شناسهٔ AdMob برنامه وجود ندارد | شناسهٔ برنامهٔ AdMob در نسخهٔ ساخته‌شده |
| E806 | The ad was loaded but could not be shown | تبلیغ بارگیری شد ولی نمایش داده نشد | متن فنی زیر کد؛ معمولاً برنامه از صفحه بیرون رفته |
| E807 | The ad consent could not be checked | رضایت تبلیغات بررسی نشد | اینترنت؛ پیام رضایت در AdMob (Privacy & messaging) |
| E808 | The ad consent form could not be shown | فرم رضایت تبلیغات نمایش داده نشد | پیام رضایت در AdMob منتشر شده است؟ |
| E809 | The ad privacy settings could not be opened | تنظیمات حریم خصوصی تبلیغات باز نشد | پیام رضایت در AdMob منتشر شده است؟ |

## App, phone and database / برنامه، گوشی و دیتابیس

| Code | Meaning | معنی | What support should check / کار پشتیبانی |
|---|---|---|---|
| E901 | The app closed unexpectedly | برنامه ناگهان بسته شد | متن فنی زیر کد را برای برنامه‌نویس بفرستید |
| E902 | The app stopped responding | برنامه پاسخ نداد | مدل گوشی و کاری که مشتری می‌کرد |
| E903 | The phone's storage is full | حافظهٔ گوشی پر است | خالی کردن حافظهٔ گوشی |
| E904 | The app ran out of memory | حافظهٔ موقت برنامه تمام شد | بستن برنامه‌های دیگر؛ مدل گوشی |
| E905 | A built-in component (such as the map) crashed | یک بخش داخلی (مثل نقشه) از کار افتاد | مدل گوشی و کاری که مشتری می‌کرد؛ متن فنی را برای برنامه‌نویس بفرستید |
| E906 | The app could not start | برنامه اجرا نشد | به‌روز کردن یا نصب دوبارهٔ برنامه |
| E907 | The phone closed the app because it needed memory | گوشی برای آزاد کردن حافظه برنامه را بست | بستن برنامه‌های دیگر؛ مدل گوشی |
| E908 | The app's settings are damaged | فایل تنظیمات برنامه خراب شده است | پاک کردن داده‌های برنامه در تنظیمات گوشی |
| E909 | Old data could not be removed from this phone | داده‌های قدیمی از گوشی پاک نشد | فضای خالی گوشی؛ متن فنی زیر کد |
| E920 | The database on this phone has a problem | دیتابیس روی گوشی مشکل دارد | متن فنی زیر کد را برای برنامه‌نویس بفرستید |
| E921 | The database on this phone is damaged | دیتابیس روی گوشی خراب شده است | پاک کردن داده‌های برنامه (آگهی‌های ارسال‌نشده از بین می‌روند) |
| E922 | The database on this phone could not be opened | دیتابیس روی گوشی باز نشد | فضای خالی گوشی؛ راه‌اندازی دوبارهٔ گوشی |
| E923 | The database on this phone is busy | دیتابیس روی گوشی مشغول یا قفل است | بستن و باز کردن برنامه |
| E924 | The database could not be read or written | خواندن یا نوشتن دیتابیس ممکن نشد | فضای خالی و سلامت حافظهٔ گوشی |
| E925 | The database refused contradictory data | دیتابیس دادهٔ ناسازگار را نپذیرفت | متن فنی زیر کد را برای برنامه‌نویس بفرستید |
| E926 | The database can only be read, not changed | دیتابیس فقط خواندنی شده است | فضای خالی گوشی؛ راه‌اندازی دوبارهٔ گوشی |
| E927 | A record is too big for the database | یک رکورد برای دیتابیس بیش از حد بزرگ است | متن فنی زیر کد را برای برنامه‌نویس بفرستید |
| E928 | The database could not be upgraded to the new version | دیتابیس به نسخهٔ جدید ارتقا نیافت | متن فنی را برای برنامه‌نویس بفرستید؛ راه موقت: پاک کردن داده‌های برنامه |
