# CI ve sürüm

- İş akışı: `.github/workflows/derle.yml`. Java 17, Gradle 8.11.1, `gradle assembleRelease`.
- Sürüm numarası: `versionCode` = Actions çalıştırma numarası, `versionName` = `0.1.<no>`.
- Başarılı derleme `v0.1.<no>` etiketiyle Releases'a `KB-Klavye-v0.1.<no>.apk` olarak yüklenir.
- Hata olursa derleme günlüğü `derleme-gunlugu` dalına yazılır.
- İmza: `imza/kb-klavye.jks` depoda duruyor (herkese açık). Actions gizli değişkenleri bu ortamdan ayarlanamadığı için bilinçli bir seçim; Play Store'a çıkılacaksa yeni, gizli bir anahtara geçilmeli.
- Araçlar: AGP 8.7.3, Kotlin 2.0.21, Compose BOM 2024.12.01; minSdk 26, targetSdk 34, compileSdk 35. Lint sürüm derlemesinde kapalı.
- Kontrol: derlenen APK'da `INTERNET`, `READ_MEDIA_*` ve `STORAGE` izinleri olmamalı.
