# قائمة مهام تطبيق صلاتي (Salatic Tasks)

## المرحلة 1: تأسيس المشروع (Project Setup)
- [x] تهيئة مشروع Android بـ Kotlin + Jetpack Compose + Material 3 (Gradle Kotlin DSL)
- [x] إعداد ملفات الترجمة العربية (`values-ar/strings.xml`) والإنجليزية (`values/strings.xml`)
- [x] إعداد الثيم والألوان (Light & Dark Mode)
- [x] تجهيز ملفات الصوت المدمجة في `res/raw/`

## المرحلة 2: محرك المواقيت والموقع (Core Engine & Data)
- [x] بناء نماذج البيانات (`PrayerType`, `PrayerSettings`, `City`, `UserPreferences`)
- [x] بناء `SettingsDataStore` لحفظ جميع الإعدادات
- [x] إضافة قائمة المدن المحلية (أوفلاين) + خدمة تحديد الموقع التقريبي عبر الشبكة و IP (`ACCESS_COARSE_LOCATION` / `LocationManager` / IP fallback)
- [x] بناء `PrayerTimeCalculator` (حساب المواقيت + الإقامة + التاريخ الهجري)
- [x] كتابة Unit Tests للتحقق من حساب المواقيت والعدّاد التنازلي

## المرحلة 3: الأذان، الإقامة، وقلب الهاتف (Alarms, Audio & Flip Sensor)
- [x] بناء `FlipToSilenceDetector` و `FlipStateMachine` مع حماية ضد الإيقاف الخاطئ + اختبارات وحدة
- [x] بناء `AdhanPlaybackService` (ForegroundService + MediaPlayer + Notification)
- [x] بناء `PrayerAlarmScheduler` لجدولة الأذان والإقامة عبر `AlarmManager`
- [x] بناء `PrayerAlarmReceiver` و `BootAndTimeReceiver`

## المرحلة 4: واجهة المستخدم (UI Screens)
- [x] بناء الشاشة الرئيسية (Hero Card + عدّاد الأذان/الإقامة + قائمة الصلوات)
- [x] بناء شاشة الإعدادات الكاملة (الموقع، طريقة الحساب، الأصوات، الإقامة، قلب الهاتف، اللغة، المظهر)
- [x] إضافة نافذة اختيار المدينة (مع البحث) + أداة تجربة قلب الهاتف (Test Flip)
- [x] معالجة الصلاحيات (الإشعارات، المنبهات الدقيقة، الموقع التقريبي)

## المرحلة 5: الويدجت (Home Screen Widget)
- [x] بناء ويدجت Jetpack Glance لعرض الصلاة القادمة والإقامة
- [x] تحديث الويدجت تلقائياً عند دخول وقت الصلاة أو تغيير الإعدادات

## المرحلة 6: الاختبار والتجميع (Verification & Build)
- [x] تشغيل Unit Tests والتحقق من نجاحها (`testDebugUnitTest`)
- [x] بناء حزمة `assembleDebug` والتأكد من خلوها من الأخطاء
