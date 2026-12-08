# التغييرات في المرحلة 4 - القرآن الكريم (النسخة النهائية)

## الملفات الجديدة (17 ملف)

### قاعدة البيانات (4 ملفات)
- `app/src/main/java/com/burhan/app/data/local/quran/QuranEntities.kt`
- `app/src/main/java/com/burhan/app/data/local/quran/QuranDao.kt`
- `app/src/main/java/com/burhan/app/data/local/quran/QuranDatabase.kt`
- `app/src/main/java/com/burhan/app/data/repository/QuranRepository.kt`

### المشغل الصوتي (1 ملف)
- `app/src/main/java/com/burhan/app/domain/quran/QuranAudioPlayer.kt`

### التطبيع العربي (1 ملف)
- `app/src/main/java/com/burhan/app/utils/ArabicNormalizer.kt`

### الشاشات (6 ملفات)
- `app/src/main/java/com/burhan/app/ui/quran/QuranRtl.kt`
- `app/src/main/java/com/burhan/app/ui/quran/QuranMainScreen.kt`
- `app/src/main/java/com/burhan/app/ui/quran/SurahListScreen.kt`
- `app/src/main/java/com/burhan/app/ui/quran/QuranReaderScreen.kt`
- `app/src/main/java/com/burhan/app/ui/quran/BookmarksScreen.kt`
- `app/src/main/java/com/burhan/app/ui/quran/SearchScreen.kt`

### شاشات من DeepSeek (معدلة للتوافق مع كود كلود)
- `app/src/main/java/com/burhan/app/ui/quran/KhatmaScreen.kt`
- `app/src/main/java/com/burhan/app/ui/quran/QuranAboutScreen.kt`

### ملفات الأصول (3 ملفات)
- `app/src/main/assets/surahs.json` (114 سورة)
- `app/src/main/assets/ayahs.json` (نموذج أولي - يحتاج بيانات كاملة 6236 آية)
- `app/src/main/assets/tafsir.json` (نموذج أولي - يحتاج بيانات كاملة)

## التعديلات على ملفات المراحل السابقة (4 ملفات)

### 1. `gradle/libs.versions.toml`
- إضافة: `gson = "2.10.1"` (موجودة مسبقاً)

### 2. `app/build.gradle.kts`
- إضافة: `implementation(libs.gson)` (موجودة مسبقاً)
- التأكد من وجود: `room-ktx`, `material-icons-extended` (موجودة مسبقاً)

### 3. `app/src/main/java/com/burhan/app/di/AppContainer.kt`
- إضافة imports: `QuranDatabase`, `QuranRepository`, `QuranAudioPlayer`, `launch`
- إضافة lazy properties: `quranDatabase`, `quranRepository`, `quranAudioPlayer`
- إضافة init block لتحميل بيانات القرآن

### 4. `app/src/main/java/com/burhan/app/ui/main/MainShell.kt`
- إضافة imports: `QuranMainScreen`, `QuranRtl`, `QuranReaderScreen`, `QuranAboutScreen`, `NavType`, `navArgument`
- إضافة routes القرآن في NavHost:
  - `quran` → `QuranMainScreen` مع `QuranRtl`
  - `quran_reader/{surahId}?ayah={ayah}` → `QuranReaderScreen` مع `QuranRtl`
  - `quran_about` → `QuranAboutScreen` مع `QuranRtl`

## الميزات المطبقة (8 نقاط)

1. **التحميل المعاملاتي**: `populateIfEmpty` داخل `db.withTransaction` مع علامة `data_loaded` في `quran_meta`. فحص صارم: 114 سورة و 6236 آية.
2. **التطبيع العربي**: `ArabicNormalizer` يزيل التشكيل ويوحد الألف والياء والتاء المربوطة.
3. **Gson آمن**: DTOs nullable، `source` الافتراضي "تفسير ابن كثير"، حقول مطلوبة تتحقق بـ `requireNotNull`.
4. **الحفظ المنفصل**: `saveReadingPosition` للموضع، `updateReciter` للقارئ + الموضع، كلاهما داخل `withTransaction`.
5. **زرار "أكمل"**: يعرض السورة والآية المحفوظة، ويمرر `startAyah` للشاشة.
6. **الـ route**: `quran_reader/{surahId}?ayah={ayah}` بدون اسم السورة (يُجلب من DB).
7. **البسملة**: تظهر قبل كل سورة ما عدا الفاتحة (1) والتوبة (9). تُزال من نص الآية 1 لو موجودة في JSON.
8. **الصوت**: Bitrate لكل قارئ (العفاسي 128، المنشاوي 128، عبد الباسط 192). `onPlayerError` لإيقاف الزرار عند فشل التشغيل.

## إصلاحات مصاحبة
- `readJsonArrayInBatches` صارت `private suspend inline` و `onBatch` صارت `suspend (List<T>) -> Unit`.
- `remember { repository.getX() }` للـ Flows لمنع إعادة الاستعلام.
- `HorizontalDivider` بدلاً من `Divider`، imports للـ scroll.
- `AppContainer`: imports الـ coroutines + `QuranRepository(quranDatabase)`.

## محفوظ من إصلاحات DeepSeek
- `JsonReader` على دفعات 500، مفيش `!!`، `updateReciter` يحفظ الآية الحالية.
- `QuranAboutScreen` كامل، `release()` للمشغل عند `ON_STOP`.
- `heightIn` + `verticalScroll` في التفسير، ختمة بحد 604 ومرة واحدة في اليوم.

## مطلوب من المطور
1. **ملفات الأصول الكاملة**: استبدال `ayahs.json` (6236 آية من Tanzil CC BY 3.0) و `tafsir.json` (تفسير ابن كثير كامل).
2. **Uninstall/Reinstall**: الـ schema اتغير (جدول `quran_meta` مضاف، version=1).
3. **Minify/R8**: keep rule لكلاسات `*Json` في `QuranRepository.kt`.

## اختبار القراء (curl)
```bash
curl -sI https://cdn.islamic.network/quran/audio/128/ar.alafasy/1.mp3 | head -1
curl -sI https://cdn.islamic.network/quran/audio/128/ar.minshawi/1.mp3 | head -1
curl -sI https://cdn.islamic.network/quran/audio/192/ar.abdulbasitmurattal/1.mp3 | head -1
```
المفروض الكل يرجع `200` أو `206`.
