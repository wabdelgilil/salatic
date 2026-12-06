# صلاتي — Salatic 🕌

**تطبيق أندرويد خفيف جداً ومفتوح المصدر لمواقيت الصلاة، الأذان، الإقامة، وإيقاف الصوت فور قلب الهاتف.**

> **Zero Bloat Philosophy:** No ads, no compass, no heavy libraries, no Play Services required — just fast, accurate prayer times, Adhan & Iqama alerts, and **Flip-to-Silence**.

---

## 📥 تحميل التطبيق (Download APK)

**[⬇️ تحميل أحدث إصدار للأندرويد — Salatic v1.0.0 (APK)](https://github.com/wabdelgilil/salatic/releases/latest/download/Salatic-v1.0.0-debug.apk)**

*(أو من صفحة [Releases](https://github.com/wabdelgilil/salatic/releases))*

---

## ✨ المميزات الرئيسية (Key Features)

- **قلب الهاتف لإيقاف الصوت (Flip-to-Silence):** يوقف صوت الأذان أو الإقامة تلقائياً بمجرد قلب الهاتف على وجهه، مع حماية ذكية ضد الإيقاف الخاطئ (لا يُكتم الصوت إذا كان الهاتف مقلوباً مسبقاً على المكتب)، واستهلاك بطارية **0%** في باقي اليوم (لا يعمل المستشعر إلا لحظة تشغيل الصوت).
- **تنبيه وعدّاد الإقامة (Iqama Countdown & Alert):** مدة قابلة للتعديل لكل صلاة + عدّاد تنازلي حي يظهر تلقائياً بين الأذان والإقامة + تنبيه صوتي مستقل للإقامة.
- **تحديد موقع ذكي بدون اشتراط GPS:** يعتمد على الشبكة (`ACCESS_COARSE_LOCATION`) مع fallback تلقائي عبر IP حتى لو كان الموقع مغلقاً، بالإضافة لقائمة مدن مدمجة أوفلاين وتحديث صامت تلقائي عند السفر.
- **يعمل أوفلاين بالكامل:** حساب فلكي محلي عبر مكتبة `Adhan` مع اختيار تلقائي لطريقة الحساب الرسمية لبلدك (أم القرى، الهيئة المصرية، رابطة العالم الإسلامي، دبي، قطر، الكويت، تركيا، كراتشي، ISNA).
- **أصوات مدمجة وتخصيص لكل صلاة:** أذان / تكبيرة قصيرة / إشعار صامت / مكتوم بنقرة واحدة لكل صلاة.
- **عربي (RTL) وإنجليزي (LTR)** + الوضع الليلي والنهاري.
- **ويدجت للشاشة الرئيسية (Jetpack Glance):** يعرض الصلاة القادمة والوقت المتبقي أو عدّاد الإقامة.

---

## 🛠️ التقنيات المستخدمة (Tech Stack)

- **Kotlin + Jetpack Compose + Material 3**
- **Jetpack DataStore** (lightweight preferences storage)
- **Jetpack Glance** (Home Screen Widget)
- **Adhan (Batoul Apps)** (100% offline astronomical calculation)
- **AlarmManager (`setAlarmClock`) + ForegroundService (`mediaPlayback`) + SensorManager**

---

## 📄 الرخصة (License)

هذا المشروع مفتوح المصدر تحت رخصة [MIT License](LICENSE).
