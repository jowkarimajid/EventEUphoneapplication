# Error codes / کدهای خطا

The app shows these codes beside its error messages and lists them in **Account > Log center**
(`ErrorCode.kt`, `ErrorLog.kt`). A code never changes its meaning and is never reused.

For 2xx and 903 the Log center also names what the app was doing, for example "Events could not be updated".

| Code | Meaning | معنی | What support should check / کار پشتیبانی |
|---|---|---|---|
| E101 | Google sign-in was closed or refused | ورود با گوگل بسته یا رد شد | اگر مشتری خودش پنجره را نبسته، تنظیم کلاینت اندروید در Google Cloud (نام بسته و SHA-1) را بررسی کنید |
| E102 | Google did not answer within 12 seconds | گوگل پاسخ نداد | به‌روز کردن Google Play services و بررسی اینترنت |
| E103 | Google sign-in did not work | ورود با گوگل انجام نشد | متن فنی زیر کد را بخواهید |
| E104 | The app is signed with another key than Google Play's | نسخهٔ نصب‌شده از گوگل پلی نیست | حذف برنامه و نصب از گوگل پلی |
| E105 | No Google account found on the phone | حساب گوگل روی گوشی نیست | افزودن حساب گوگل در تنظیمات گوشی |
| E106 | The server did not accept the sign-in | سرور ورود را نپذیرفت | تنظیم ورود گوگل روی سرور و لاگ سرور |
| E107 | The session ended | ورود به پایان رسیده | ورود دوباره |
| E201 | No connection to the server | ارتباط با سرور نیست | اینترنت مشتری؛ اگر چند نفر گزارش دادند، خود سرور |
| E202 | The server took too long to answer | پاسخ سرور طول کشید | سرعت اینترنت و بار سرور |
| E203 | No secure connection | اتصال امن برقرار نشد | تاریخ و ساعت گوشی؛ گواهی SSL سایت |
| E204 | The server has a problem (HTTP 5xx) | سرور مشکل دارد | لاگ سرور در همان ساعت |
| E205 | Too many requests (HTTP 429) | درخواست‌ها زیاد بود | کمی صبر؛ تنظیم محدودیت سرور |
| E206 | The answer was not understood | پاسخ سرور نامعتبر بود | هماهنگی نسخهٔ برنامه و سرور |
| E207 | Sign-in needed (HTTP 401) | باید دوباره وارد شد | ورود دوباره |
| E301 | Events could not be updated | رویدادها به‌روز نشدند | متن فنی زیر کد را بخواهید |
| E302 | A listing or publisher page could not be opened | صفحه باز نشد | نشانی صفحه را بخواهید |
| E303 | The search did not work | جستجو انجام نشد | عبارت جستجو و فیلترها را بخواهید |
| E304 | The map could not be loaded | نقشه بارگیری نشد | اینترنت؛ تنظیم نقشه روی سرور |
| E305 | The translation did not work | ترجمه انجام نشد | اینترنت برای دریافت زبان؛ فضای خالی گوشی |
| E306 | Countries, cities or categories are missing | فهرست‌ها در دسترس نیست | اینترنت؛ فهرست‌ها روی سرور |
| E601 | The server refused the listing | سرور آگهی را نپذیرفت | دلیل در متن خطا نوشته شده |
| E602 | The listing could not be saved on the phone | آگهی ذخیره نشد | فضای خالی گوشی |
| E603 | The picture could not be used | عکس قابل استفاده نیست | عکس دیگر، دست‌کم ۲۰۰ × ۲۰۰ پیکسل |
| E604 | My Listings could not be opened, edited or deleted | آگهی‌های من باز نشد یا تغییر نکرد | متن فنی زیر کد را بخواهید |
| E701 | The profile could not be loaded or saved | پروفایل بارگیری یا ذخیره نشد | متن فنی زیر کد را بخواهید |
| E702 | The account could not be deleted | حساب حذف نشد | حذف از پنل مدیریت |
| E703 | A report could not be sent | گزارش ارسال نشد | متن فنی زیر کد را بخواهید |
| E901 | The app closed unexpectedly | برنامه ناگهان بسته شد | متن فنی زیر کد را برای برنامه‌نویس بفرستید |
| E902 | The app stopped responding | برنامه پاسخ نداد | مدل گوشی و کاری که مشتری می‌کرد |
| E903 | The phone's storage is full | حافظهٔ گوشی پر است | خالی کردن حافظهٔ گوشی |
