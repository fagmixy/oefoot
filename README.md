# OELive — Android TV / Google TV

تطبيق أصلي 100% بـ **Kotlin** و**Jetpack Compose** مخصص حصرياً لـ **Android TV / Google TV** بتحكم كامل بالريموت (`D-Pad`)، لعرض مباريات ونتائج **24 بطولة إلزامية** مرتبة بالأولوية (`1 → 24`) ضمن نافذة **الأربعة أيام فقط** (`الأمس، اليوم، الغد، بعد غد`) بتوقيت `Africa/Casablanca` دون أي `WebView` أو قنوات ناقلة أو معلقين.

## تشغيل البناء والتوقيع عبر GitHub Actions

1. أضف الأسرار التالية في مستودع GitHub (`Settings → Secrets and variables → Actions`):
   - `KEYSTORE_BASE64`: محتوى ملف `my-upload-key.jks` بصيغة Base64 (سطر واحد، بالاسم المستعار `upload`).
   - `STORE_PASSWORD`: كلمة مرور الـ Keystore.
   - `KEY_PASSWORD`: كلمة مرور المفتاح `upload`.

   *(يمكنك توليد المفتاح مرة واحدة عبر السكربت:)*
   ```bash
   STORE_PASSWORD='your-store-password' KEY_PASSWORD='your-key-password' bash scripts/generate_keystore.sh
   ```

2. لبناء إصدار **`v1.0`** الموقّع والمقلّص بـ **R8**:
   - افتح تبويب **Actions → Build OELive TV Release APK → Run workflow**.
   - اترك `version_name = 1.0` و`version_code = 1` و`publish_release = true`.
   - أو ادفع Tag جديداً مثل `git tag v1.0 && git push origin v1.0`.
   - سيُنشأ الملف `OELive-TV-release.apk` مع بصمة `OELive-TV-release.apk.sha256` في الـ Artifacts وداخل **GitHub Releases**.

3. لتحديث بيانات المباريات تلقائياً:
   - يعمل المسار **Update fixtures.json** تلقائياً كل 15 دقيقة (ويدوياً من تبويب Actions)، وينفّذ `scripts/fetch_fixtures.py` مع فلترة البطولات الـ 24 وحذف أي قنوات أو معلقين أو أسماء مصادر.

## التحديث الذاتي داخل التطبيق (OTA)

- يفحص التطبيق: `https://api.github.com/repos/fagmixy/OELive/releases/latest`.
- يتحقق من حجم الملف و`.apk` وبيانات `PackageManager.getPackageArchiveInfo` وتطابق التوقيع (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`) ثم يثبّت التحديث عبر `FileProvider` و`REQUEST_INSTALL_PACKAGES`.
