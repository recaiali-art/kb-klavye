---
name: proje-hafizasi
description: K&B Klavye deposunda "hafızayı güncelle", "kaydet", "oturumu kapat" denince ya da bir karar verildiğinde kararları ve durumu doğru dosyaya işler.
---

# K&B Klavye — proje hafızası

Genel proje-hafizasi becerisinin bu depoya özel sürümü. Önce bu dosya geçerlidir.

## Dosyalar

| Bilgi | Dosya |
|---|---|
| Bağlantılar, "şu an neredeyiz", son sürüm | `PROJE_KAYDI.md` |
| Karar ve gerekçesi (vazgeçilen yol dahil) | `belgeler/kararlar.md` |
| Biten / sıradaki / fikir | `belgeler/yol-haritasi.md` |
| Her görevde geçerli kural | `AGENTS.md` → "Değişmez kurallar" |
| Renk, yazı, simge, ölçü | `belgeler/tasarim.md` |
| Derleme, sürüm, imza | `belgeler/ci-ve-surum.md` |
| Kullanıcıya görünen değişiklik | `CHANGELOG.md` (sürüm numarasıyla, sade Türkçe) |
| Claude Project'in durum dosyası | `belgeler/claude-project/00-simdiki-durum.md` (Ali bunu projeye yeniden yükler) |

## Kurallar
- Yalnız Ali'nin söylediği ya da onayladığı şeyi karar olarak yaz; kendi önerini karar gibi yazma.
- Koddan okunabilecek bilgiyi kopyalama; geçici durumu yazma.
- Çelişen eski satırı güncelle, iki satırı yan yana bırakma.
- Yeni sürüm çıktıysa `PROJE_KAYDI.md`'deki son sürümü ve `00-simdiki-durum.md`'yi de güncelle.
- `belgeler/` altında dosya eklenir ya da silinirse `belgeler/README.md` tablosunu düzelt.
- Gizli anahtar ya da şifre yazma.

## Rapor
Ali'ye kısa Türkçe liste: hangi dosyada ne değişti. Sonuna üç satır: ne yapıldı, nerede kalındı, sıradaki adım.
