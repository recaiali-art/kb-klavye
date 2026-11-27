# CLAUDE.md

Ortak kurallar `AGENTS.md`'dedir; önce onu ve `PROJE_KAYDI.md`'yi oku. Burada yalnızca Claude'a özel notlar var.

- Ali ile Türkçe konuş. Bir değişikliği bitirince APK bağlantısını ver ve neyin değiştiğini kısa maddelerle anlat.
- Yerelde derleme yapılamayabilir (Google Maven erişimi kapalı olabilir). Derlemeyi GitHub Actions yapar; durumu `gh api repos/recaiali-art/kb-klavye/commits/<sha>/check-runs` ve `.../releases/latest` ile izle. Actions API'si kapalıysa bu iki uç yeterlidir.
- Tasarım tuvali bir Design artifact'idir. Yeni pano eklerken `project/canvas.json`'u yeniden oku, boş bir yere yerleştir.
- Oturum sonunda ya da bir karar alındığında `.claude/skills/proje-hafizasi` becerisini izle.
