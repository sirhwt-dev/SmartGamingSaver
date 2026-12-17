# Smart Gaming Saver Beta 0.1

Early Android beta for testing Shizuku connectivity, refresh-rate setting requests, restoring saved refresh-rate values, and manually force-stopping explicitly entered third-party packages.

## Important limitations
- This app does not turn on or control Xiaomi Ultra Battery Saver.
- HyperOS may override the requested 120 Hz setting while Ultra Battery Saver is active.
- `peak_refresh_rate`, `min_refresh_rate`, and `user_refresh_rate` are vendor/OS dependent. A successful shell command does not prove the panel is currently running at 120 Hz.
- Force-stop is manual and package-by-package. System, Google, Xiaomi and Android packages are blocked in this beta. Stopped apps may miss notifications or background sync until opened again.
- No automatic game detection or automatic restore is implemented yet.

## Build
GitHub Actions builds a debug APK on push to `main` or via Actions > Build Smart Gaming Saver Beta APK > Run workflow.


## نسخه 0.2 آزمایشی
- انتخاب بازی از فهرست برنامه‌های نصب‌شده همراه با نمایش آیکون واقعی.
- انتخاب جداگانه برنامه‌های عادی پس‌زمینه برای توقف هنگام شروع بازی.
- فعال‌سازی حالت، درخواست نرخ نوسازی ۱۲۰ هرتز و اجرای بازی انتخاب‌شده.
- خاموش‌کردن حالت و بازیابی تنظیمات نرخ نوسازی ذخیره‌شده.

نکته: این برنامه نرخ ۱۲۰ هرتز یا ۱۲۰ فریم را تضمین نمی‌کند. سیاست HyperOS، محدودیت خود بازی و توان دستگاه مؤثرند. برنامه‌های متوقف‌شده خودکار باز نمی‌شوند. اجزای اصلی اندروید، لانچر و سرویس‌های گوگل در فهرست توقف قرار نمی‌گیرند.


## نسخه 0.3 آزمایشی
- افزودن فهرست تصویری برای چند بسته اختیاری شناخته‌شده شیائومی: Analytics، MSA، System Ad Solution و Bugreport (فقط در صورت نصب روی دستگاه).
- بسته‌های انتخاب‌شده همراه با برنامه‌های پس‌زمینه عادی در شروع حالت گیمینگ متوقف می‌شوند.
- لانچر، Google Play Services، System UI، بسته‌های اصلی اندروید و بیشتر بسته‌های سیستمی همچنان محافظت می‌شوند. این نسخه ابزار توقف عمومی برای تمام سرویس‌های سیستمی نیست.
- توقف بسته‌های اختیاری ممکن است گزارش خطا، تحلیل/تبلیغات یا بعضی قابلیت‌های جانبی را موقتاً متوقف کند. فقط مواردی را انتخاب کن که با اثرشان آشنایی داری.
- برای برگشت، حالت گیمینگ را خاموش کن؛ برنامه‌های Force-stop شده ممکن است لازم باشد دستی دوباره باز شوند.


## نسخه 0.3.1 – توقف اختیاری Google Play Services

- لانچر شیائومی همچنان محافظت می‌شود و قابل توقف نیست.
- بسته `com.google.android.gms` به فهرست بسته‌های اختیاری اضافه شده و فقط با انتخاب صریح کاربر هنگام شروع حالت گیمینگ force-stop می‌شود.
- توقف Google Play Services ممکن است اعلان‌های پوش، مکان‌یابی، همگام‌سازی حساب، ورود به برنامه‌ها و Play Integrity را مختل کند. توقف اجباری آن برگشت خودکار تضمین‌شده ندارد؛ ممکن است راه‌اندازی مجدد گوشی یا اجرای دوباره یک سرویس وابسته لازم شود.
- این قابلیت روی همه نسخه‌های HyperOS تضمین‌شده نیست؛ Android ممکن است سرویس را دوباره اجرا کند یا فرمان را رد کند.
