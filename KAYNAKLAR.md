# Türkçe Klavye – Referans Dosyaları

İndirme tarihi: 27 Kasım 2026. Uygulamanın "Hakkında" ekranında kaynak ve lisansların belirtilmesi gerekir.

## kelime-tahmini/
| Dosya | İçerik | Kaynak | Lisans |
|---|---|---|---|
| turkce_kelime_frekans.tsv | En sık 48.644 kelime + kullanım sayısı (temizlenmiş) | FrequencyWords, 2018 tr_50k (OpenSubtitles) – github.com/hermitdave/FrequencyWords | CC BY-SA 4.0 |
| turkce_kelime_frekans_genis.tsv | 541.234 kelime (en az 5 kez geçen), çekimli hâller dahil | Aynı kaynak, tr_full | CC BY-SA 4.0 |

Temizlik: Türk alfabesi dışı karakter, rakam ve tekrar eden satırlar çıkarıldı. Küçük liste hızlı öneri için, geniş liste nadir çekimler ("evlerimizden") için.

## yazim-denetimi/
| Dosya | İçerik | Kaynak | Lisans |
|---|---|---|---|
| zemberek_kok_sozlugu.dict | ~29 bin kök sözcük ve türleri | Zemberek-NLP – github.com/ahmetaa/zemberek-nlp | Apache 2.0 |
| tr_TR.dic, tr_TR.aff | Hunspell Türkçe yazım sözlüğü (otomatik düzeltme için) | github.com/tdd-ai/hunspell-tr | MPL 2.0 |

## emoji/
| Dosya | İçerik | Kaynak | Lisans |
|---|---|---|---|
| emoji-test_17.0.txt | Tüm emojiler, gruplar ve cilt tonları | Unicode Emoji 17.0 | Unicode License |
| emoji_turkce_adlar*.xml | Emojilerin Türkçe adları ve arama kelimeleri ("kalp", "gülen yüz") | Unicode CLDR | Unicode License |

## engel-listesi/
| Dosya | İçerik | Kaynak | Lisans |
|---|---|---|---|
| kufur_karaliste.txt | ~700 küfür/argo ifade; bunlar öneri olarak gösterilmeyecek | github.com/ooguz/turkce-kufur-karaliste | CC BY-SA 4.0 |

Not: Engel listesi fazla geniş ("allah", "ahmak" gibi kelimeler de var). Kod aşamasında gözden geçirilip yalnızca gerçek küfürler engellenecek.

## Eksik kalan
Sonraki kelime tahmini ("iyi" → "akşamlar") için ikili kelime (bigram) verisi hazır bulunamadı. İlk sürümde klavye bunu kullanıcının yazdıklarından öğrenecek.

Uygulamadaki `emoji.tsv`, Unicode Emoji 17.0 listesi ile Unicode CLDR Türkçe adlarından türetilmiştir (Unicode License).

Klavyedeki yazı tipi **Inter**'dir (The Inter Project Authors, SIL Open Font License 1.1). Lisans metni: `app/src/main/assets/yazi/OFL-Inter.txt`.
