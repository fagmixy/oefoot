# OEFoot — سجل التحديثات (Changelog)

## v1.6 (versionCode: 7)

### العربية
- **تحديث `applicationId` إلى `com.fagmixy.oefoot`** لتوحيد هوية التطبيق بالكامل تحت اسم **OEFoot** (يتطلب حذف النسخة القديمة `com.fagmixy.oelive` مرة واحدة عند الترقية من إصدار سابق، وبعدها تعمل تحديثات OTA مباشرة فوقها بنفس مفتاح التوقيع).
- **عنوان الإصدار `OEFoot`** بدون `TV` مع الحفاظ على توافق أسماء ملفات التحديث (`OEFoot-TV-release.apk` و`OEFoot-TV-release.cert.sha256` و`OEFoot-TV-release.apk.sha256`) مع `OEFootUpdater`.
- **تصميم المباريات المباشرة:** جعل شارة **مباشر** ومربع نتيجة المباريات المباشرة (في التلفاز والهاتف) بخلفيّة شفافة مع إطار ونص باللون الأحمر، وإظهار **شعار البطولة بجانب علم البلد** في كل مباراة.
- **نافذة تفاصيل المباراة والقنوات الناقلة (ضغطة مطوّلة / OK مطوّل):** عرض تفاصيل المباراة كاملة (الشعار، العلم، الفريقين، النتيجة/الحالة، اسم اليوم والتاريخ والساعة) مع جلب القنوات الناقلة عند الطلب من **LiveOnSat** (مصدر أول) و**jdwel.com** (احتياطي) وترتيب **القنوات العربية أولاً** ثم بقية القنوات.
- **إعادة هيكلة الأقسام:** حذف المفضلة بالكامل من الشريط العلوي وبطاقات المباريات والمنطق الداخلي، وإزالة تبويب الترتيب المستقل من الشريط العلوي، مع الإبقاء على وضع إعادة ترتيب البطولات بالريموت (`OK` مطوّل).
- **صفحة تفاصيل البطولة (4 تبويبات):** **المباريات السابقة**، **المباريات المباشرة**، **المباريات اللاحقة**، **الترتيب** — التبويب الافتراضي هو المباشرة إن وُجدت وإلا اللاحقة، مع عرض اسم اليوم والتاريخ والساعة.
- **بطولات جديدة:** الدوري السويسري (95)، كأس سويسرا (97)، الدوري اليوناني (84)، كأس اليونان (87)، تصفيات أوروبا لكأس العالم (`EU/Europe`)، تصفيات آسيا لكأس العالم (6977)، وتحديث مسمّيات تصفيات أمريكا الجنوبية لكأس العالم (613).

### English
- **Updated `applicationId` to `com.fagmixy.oefoot`** to unify branding under **OEFoot** (requires a one-time uninstall of legacy `com.fagmixy.oelive`; subsequent OTA updates install in-place with the same signing key).
- **Release title set to `OEFoot`** (without `TV`) while keeping release asset filenames (`OEFoot-TV-release.apk`, `OEFoot-TV-release.cert.sha256`, `OEFoot-TV-release.apk.sha256`) compatible with `OEFootUpdater`.
- **Live match styling:** transparent background with red border and text for both the **Live** badge and live score boxes (TV & Phone), plus league logo alongside country flag on every match row.
- **Long-press Match Details & Channels dialog:** full match info (league logo, flag, crests, score/status, weekday + date + time) with on-demand broadcast channels from **LiveOnSat** (primary) and **jdwel.com** (fallback), showing **Arabic channels first**.
- **Navigation restructure:** removed Favorites completely and removed the standalone Standings tab from the top bar and phone bottom bar, keeping D-Pad long-press league reordering intact.
- **4-tab League Detail view:** **Previous**, **Live**, **Upcoming**, and **Standings** (defaults to Live if available, otherwise Upcoming) with full weekday, date, and time.
- **New competitions:** Swiss Super League (95), Swiss Cup (97), Greek Super League (84), Greek Cup (87), UEFA World Cup Qualifiers (`EU/Europe`), AFC World Cup Qualifiers (6977), and updated CONMEBOL World Cup Qualifiers labels (613).

---

## v1.5 (versionCode: 6)
- Rebranded OELive to OEFoot with BroadcastCrimson dark identity, launcher icons, and Leanback banner.
- Hardened GitHub Actions release signing and added SHA-256 certificate verification inside the in-app OTA updater.
- Updated GitHub OTA endpoints and feed fallbacks to `fagmixy/oefoot`.
