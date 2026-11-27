# AGENTS.md — K&B Klavye

Bu depoda çalışan her yapay zekâ ajanı ve geliştirici için kurallar. Önce `PROJE_KAYDI.md`'yi oku.

## Değişmez kurallar

1. **İnternet izni yok, hiçbir zaman.** `AndroidManifest.xml`'de `INTERNET` ve `ACCESS_NETWORK_STATE` `tools:node="remove"` ile kaldırılmıştır. Ağ kullanan kütüphane ya da kod eklenmez.
2. **Her veri telefonda kalır:** sözlük, öğrenilen kelimeler, pano, kısayollar, ifadeler, ayarlar. Bulut eşitleme, analitik, çökme raporu yok.
3. **Depolama izni yok.** Görsel yalnızca fotoğraf seçiciyle (`PickVisualMedia`) alınır; yedek dosyası `CreateDocument` / `OpenDocument` ile.
4. **Hassas pano içeriği kaydedilmez** (`EXTRA_IS_SENSITIVE`). Şifre alanlarında öneri, öğrenme, pano önizlemesi ve hazır ifade gösterilmez.
5. **Gizli modda öğrenme yok:** kelime, emoji geçmişi, ifade sayacı ve pano geçmişi kaydedilmez.
6. **Önce tasarım, sonra kod.** Yeni bir ekran ya da görünüş değişikliği önce tasarım tuvaline çizilir, Ali onaylarsa kodlanır. Küçük düzeltmeler (boyut, renk tonu, hata) bundan muaftır.
7. **Kod ve belgeler Türkçe.** Sınıf, fonksiyon ve değişken adları Türkçedir (`KlavyeView`, `onerileriGuncelle`, `panoOnizleme`). Bu düzen korunur.
8. **Uygulamadaki metinler sade ve sıcak Türkçe.** Teknik terim yerine gündelik söz.
9. **Simgeler kodla çizilir** (`Simgeler.kt`, SVG yol verisi). Stil: 24 birimlik kutu, 1.2 birim çizgi, düz kesik uç, sivri köşe, 1.6 birimlik kare noktalar. Ayrıntı: `belgeler/tasarim.md`.
10. **Yazı tipi Inter** (assets/yazi), metin boyutu telefonun yazı ölçeğinden etkilenmez.
11. Gizli anahtar, şifre ya da kişisel bilgi hiçbir dosyaya yazılmaz. (İmza anahtarı bilinçli olarak depodadır; bkz. `belgeler/ci-ve-surum.md`.)

## Çalışma düzeni

- `main`'e her gönderim GitHub Actions'ta APK derler ve `v0.1.<çalıştırma no>` sürümüyle Releases'a koyar.
- Derleme hatasında günlük `derleme-gunlugu` dalına yazılır.
- Kalıcı bir karar alındığında `belgeler/kararlar.md`, iş bitince `belgeler/yol-haritasi.md` ve `CHANGELOG.md` güncellenir (proje-hafizasi becerisi).
