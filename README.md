# X28 Network Switch — Android

[فارسی](#فارسی) · [English](#english)

---

## فارسی

**اپ اندروید برای تغییر اپراتور (همراه اول، ایرانسل، رایتل، خودکار) در مودم‌های ZLT X28 — از جمله X28 شاتل.**

اگر مودم X28 شما (مثلاً مودم سیم‌کارتی شاتل موبایل) روی یک اپراتور گیر کرده، یا از پنل وب مودم نمی‌توانید اپراتور را عوض کنید، این پروژه از طریق API وب مودم و دستورهای `AT+COPS` اپراتور را انتخاب می‌کند. بدون نیاز به کامپیوتر؛ فقط گوشی و وای‌فای مودم.

> کلیدواژه‌ها: ZLT X28، مودم شاتل، تغییر اپراتور مودم، قفل اپراتور، همراه اول، MCI، ایرانسل، رایتل، AT+COPS، مودم 4G/5G، اپ اندروید.

### امکانات
- رابط کاملاً فارسی و راست‌چین، فونت وزیرمتن، تم روشن/تیره/خودکار
- انتخاب شبکه: همراه اول (`43211`)، ایرانسل (`43235`)، رایتل (`43220`)، خودکار
- خواندن وضعیت واقعی شبکه (`AT+COPS?`) و نمایش حالت خودکار/دستی
- اگر شبکه‌ی انتخابی از قبل فعال باشد، دستوری ارسال نمی‌شود
- اتصال به وای‌فای مودم حتی با روشن بودن دیتای سیم‌کارت گوشی
- فقط با مودم در شبکه‌ی محلی (IP خصوصی) و HTTP کار می‌کند؛ هیچ سرور دیگری تماس گرفته نمی‌شود
- رمز عبور ذخیره نمی‌شود

### وضعیت تست (صادقانه)
| مورد | وضعیت |
|---|---|
| ورود به مودم و خواندن وضعیت | ✅ تست‌شده روی مودم واقعی |
| تغییر اپراتور (`AT+COPS=1,2,"…"`) | ⚠️ در حال بررسی؛ در یک تست مودم پاسخ «ERROR» داد (متن کامل خطا در اپ نمایش داده می‌شود) |
| رایتل | ⚠️ تست‌نشده |
| فریمورهای غیر از ۱.۵.۰ | ❓ تأییدنشده |

اگر روی مودم شما کار کرد (یا نکرد)، لطفاً در بخش Issues بنویسید: مدل مودم، نسخه‌ی فریمور، سیم‌کارت و متن خطا.

### نصب
1. از بخش [Releases](../../releases) فایل `X28Switch.apk` را دانلود کنید.
2. نصب از منبع ناشناس را برای مرورگر/فایل‌منیجر مجاز کنید و APK را نصب کنید.
3. گوشی را به وای‌فای مودم وصل کنید. آدرس پیش‌فرض: `http://192.168.70.1`
4. نام کاربری و رمز مودم را وارد کنید، «اتصال و بررسی» را بزنید و اپراتور را انتخاب کنید.

### ساخت از سورس
Kotlin + Jetpack Compose. بیلد با GitHub Actions انجام می‌شود (`.github/workflows/build.yml`) و APK را در Releases منتشر می‌کند. فونت وزیرمتن (لایسنس OFL) موقع بیلد دانلود می‌شود. بیلد محلی: JDK 17 + Gradle 8.9 و دانلود دو فایل فونت در `app/src/main/res/font/` با نام‌های `vazirmatn_regular.ttf` و `vazirmatn_bold.ttf`.

### پروتکل مودم (فریمور ۱.۵.۰)
`POST /cgi-bin/http.cgi` با بدنه‌ی JSON: دستور `232` دریافت چالش، `100` ورود با `SHA-256(challenge + password)`، `233` تمدید توکن، `270` ارسال دستور AT (Base64 در `atInfo`).

### هشدار
تغییر اپراتور ممکن است اینترنت را موقتاً قطع کند. ارتباط با مودم HTTP ساده است؛ فقط در شبکه‌ی مطمئن استفاده کنید. استفاده با مسئولیت خودتان است.

### قدردانی
پروتکل مودم از ابزار ویندوزی [KingMatrix1989/X28-Network-Switch](https://github.com/KingMatrix1989/X28-Network-Switch) استخراج و در این پروژه از نو پیاده‌سازی شده است (کدی کپی نشده).

---

## English

**Android app to switch the mobile operator (MCI/Hamrah-e Aval, Irancell, Rightel, Automatic) on ZLT X28 routers — including Shatel's X28.**

If your X28 SIM router (e.g. a Shatel mobile modem) is stuck on one operator, or you cannot change the operator from its web panel, this app selects the network through the router's web API using `AT+COPS` commands. No PC needed — just your phone on the router's Wi-Fi.

> Keywords: ZLT X28, Shatel router, change operator, operator lock, network selection, MCI, Hamrah-e Aval, Irancell, Rightel, AT+COPS, 4G/5G CPE, Android APK, Iran.

### Features
- Fully Persian (RTL) UI, Vazirmatn font, light / dark / system theme
- Select MCI (`43211`), Irancell (`43235`), Rightel (`43220`) or Automatic
- Reads real registration state (`AT+COPS?`), shows automatic/manual mode
- Sends nothing if the requested network is already active
- Binds to the Wi-Fi network, so it reaches the router even while mobile data is on
- Talks only to the router on your LAN (private IPv4, plain HTTP); no other host is contacted
- The password is never stored

### Test status (honest)
| Item | Status |
|---|---|
| Login and status read | ✅ verified on a real router |
| Operator switch (`AT+COPS=1,2,"…"`) | ⚠️ under investigation; one test returned an `ERROR` from the radio module (the app now shows the exact command and response) |
| Rightel | ⚠️ untested |
| Firmware other than 1.5.0 | ❓ unverified |

If it works (or fails) on your device, please open an Issue with: router model, firmware version, SIM/operator, and the error text.

### Install
1. Download `X28Switch.apk` from [Releases](../../releases).
2. Allow installs from unknown sources and install the APK.
3. Connect your phone to the router's Wi-Fi. Default address: `http://192.168.70.1`
4. Enter the router username/password, tap "Connect & check" (اتصال و بررسی), then pick an operator.

### Build from source
Kotlin + Jetpack Compose. Built by GitHub Actions (`.github/workflows/build.yml`), which publishes the APK to Releases. The Vazirmatn font (OFL) is downloaded at build time. Local build: JDK 17 + Gradle 8.9, and place `vazirmatn_regular.ttf` / `vazirmatn_bold.ttf` in `app/src/main/res/font/`.

### Router protocol (firmware 1.5.0)
`POST /cgi-bin/http.cgi` with JSON bodies: `232` get challenge, `100` login with `SHA-256(challenge + password)`, `233` refresh token, `270` send AT command (Base64 in `atInfo`).

### Disclaimer
Switching operators can interrupt your internet. Traffic to the router is plain HTTP; use only on a trusted network. Use at your own risk.

### Credits
The router protocol was derived from the Windows tool [KingMatrix1989/X28-Network-Switch](https://github.com/KingMatrix1989/X28-Network-Switch) and reimplemented from scratch here (no code copied).
