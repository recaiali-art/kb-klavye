# K&B — Türkçe Klavye

Android için gizlilik odaklı Türkçe Q klavye. **İnternet izni yoktur**: yazdıklarınız, öğrendiği kelimeler ve ayarlar yalnızca telefonda kalır.

## Kurulum
1. [Releases](../../releases) sayfasından en son `KB-Klavye-v0.1.x.apk` dosyasını telefona indirin ve açın.
2. Uygulamayı açın; üç adımlı kurulum klavyeyi etkinleştirip varsayılan yapmanızı sağlar.

## 1. aşamada olanlar
- Türkçe Q düzeni, büyük harf / büyük harf kilidi (i→İ, ı→I)
- Sembol sayfaları, sayı / telefon / tarih tuş takımları
- Uzun basma balonları (â, î, û, ç, ş… ve köşe ipuçları)
- Kelime önerisi, otomatik düzeltme ve tek dokunuşla geri alma
- Altı tema: Açık cam, Koyu cam (varsayılan, gece moduna göre otomatik; görselsiz, sade renk geçişi), Açık, Koyu, İznik, K&B
- Boşluğa uzun basınca klavye değiştirme

## 2. aşamada eklenenler
- Araç çubuğu (+): pano, kısayollar, gizli mod, hızlı tema değiştirme, ayarlar
- Pano geçmişi: sabitleme, süreli silme, şifre gibi hassas metinleri kaydetmeme
- Metin kısayolları ("ev11" → adres)
- Gizli mod: öğrenme ve geçmiş kapalı (gizli sekmelerde kendiliğinden açılır)
- Emoji paneli: gruplar, son kullanılanlar, cilt tonu, Türkçe arama (Unicode CLDR)
- Boşluğa basılı tutup kaydırarak imleç; sil tuşundan sola kaydırarak kelime silme
- Kişisel sözlük ekranı

## 3. aşamada eklenenler
- Klavye modları: Tam, Tek el (sağ/sol), Yüzen (sürüklenebilir), Bölünmüş, Boyut ayarı
- Cam tema için galeriden görsel (bulanıklık ve perde ayarıyla)
- Yerel yedekleme ve geri yükleme (isteğe bağlı AES-256 şifreleme)

## Derleme
Her `main` gönderiminde GitHub Actions APK'yı derleyip **Releases**'a yükler.
Yerelde: Android Studio ile açıp `assembleRelease`.

## Kaynaklar ve lisanslar
Bkz. [KAYNAKLAR.md](KAYNAKLAR.md). Kelime listesi ve engel listesi CC BY-SA 4.0 lisanslıdır.
- Proje kaydı ve belgeler: [PROJE_KAYDI.md](PROJE_KAYDI.md)
