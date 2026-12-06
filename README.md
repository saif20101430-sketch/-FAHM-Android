# فَهْم — FAHM | Qudrat Coach (Native Android Source Project)

## نظرة عامة
تطبيق أندرويد أصلي مكتوب بلغة **Kotlin** وواجهة **Jetpack Compose (Material 3)** مع دعم كامل للغة العربية والاتجاه من اليمين إلى اليسار (**RTL**)، ومعمارية **MVVM**، وقاعدة بيانات محلية **Room**، وحفظ تفضيلات **DataStore**.

## المتطلبات والبيئة
- Android Studio Ladybug / Meerkat أو أحدث
- JDK 17
- Android SDK 35 (الحد الأدنى للتشغيل `minSdk = 29` — Android 10 فأحدث)

## خطوات بناء ملف APK للتثبيت على جهازك
1. افتح مجلد `android-app` في **Android Studio**.
2. انتظر اكتمال مزامنة Gradle.
3. لتشغيل الاختبارات الآلية للمنطق الرياضي والإتقان:
   ```bash
   ./gradlew testDebugUnitTest
   ```
4. لبناء ملف APK مجاناً للتثبيت على جهاز Android 10 فأحدث (`minSdk = 29`) بأي من الطريقتين:
   - **الطريقة الأولى (محلياً عبر Android Studio المجاني):** افتح مجلد `android-app` واختر **Build > Build Bundle(s) / APK(s) > Build APK(s)** أو شغّل:
     ```bash
     ./gradlew assembleDebug
     ```
     سيظهر الملف الناتج في:
     `app/build/outputs/apk/debug/app-debug.apk`
   - **الطريقة الثانية (سحابياً مجاناً عبر GitHub Actions دون تثبيت أدوات على جهازك):** ارفع محتوى مجلد `android-app` إلى مستودع GitHub مجاني، وسيعمل الملف `.github/workflows/build-apk.yml` تلقائياً لبناء ورفع ملف `FAHM-Android-10-Debug-APK` القابل للتنزيل والتثبيت مباشرة.
   - لبناء نسخة الإطلاق الموقّعة (`app-release.apk`) من Android Studio اختر **Build > Generate Signed Bundle / APK > APK**.
5. عند أول تشغيل عند الاتصال بالخادم، تظهر شاشة **الإعداد الأولي للمدير** تلقائياً لإنشاء رمز دخول الإدارة من داخل التطبيق (أو تخطيها فوراً للمتابعة كطالب دون أي متطلبات مسبقة)، كما يتوفر خيار **إدارة المحتوى** في الإعدادات والرئيسية.
6. للربط مع خادم المعلم الذكي والإدارة (دون وضع أي مفاتيح API أو رموز سرية داخل تطبيق الأندرويد)، شغّل خادم المشروع (`npm run dev` أو انشره سحابياً) وحدّث `FAHM_BACKEND_URL` في `app/build.gradle.kts`.

## الحزم والمكتبات الخارجية وتراخيصها
- **AndroidX Core / Compose / Material 3 / Navigation / Room / DataStore** — Apache License 2.0
- **OkHttp (Square)** — Apache License 2.0
- **Kotlinx Coroutines** — Apache License 2.0
- **JUnit 4** — Eclipse Public License 1.0
