package com.kb.klavye

import android.content.Context
import android.graphics.Paint

/** Unicode 17.0 emoji listesi, Unicode CLDR Türkçe adları ve anahtar kelimeleriyle. Telefonda çalışır. */
object Emojiler {
    data class Emoji(val ch: String, val grup: Int, val adlar: List<String>, val tonlar: List<String>)
    data class Grup(val simge: String, val ad: String)

    val GRUPLAR = listOf(
        Grup("🕒", "Son kullanılanlar"),
        Grup("😀", "Yüzler"),
        Grup("👋", "İnsanlar"),
        Grup("🐶", "Hayvanlar ve doğa"),
        Grup("🍎", "Yiyecek ve içecek"),
        Grup("🚗", "Yolculuk ve yerler"),
        Grup("⚽", "Etkinlikler"),
        Grup("💡", "Nesneler"),
        Grup("❤️", "Semboller"),
        Grup("🏳️", "Bayraklar"),
    )

    private var hepsi: List<Emoji> = emptyList()
    private val tabanaGore = HashMap<String, Emoji>()

    @Volatile
    var hazir = false
        private set

    fun yukle(context: Context) {
        if (hazir) return
        synchronized(this) {
            if (hazir) return
            val boya = Paint()
            val liste = ArrayList<Emoji>(2000)
            context.applicationContext.assets.open("emoji.tsv").bufferedReader(Charsets.UTF_8).useLines { satirlar ->
                satirlar.forEach { s ->
                    val p = s.split('\t')
                    if (p.size >= 3) {
                        val ch = p[1]
                        // Telefonun yazı tipinde olmayan (yeni) emojileri gösterme.
                        if (boya.hasGlyph(ch)) {
                            val tonlar = if (p.size > 3 && p[3].isNotBlank()) p[3].split(' ').filter { boya.hasGlyph(it) } else emptyList()
                            val e = Emoji(ch, (p[0].toIntOrNull() ?: 0) + 1, p[2].split('|'), if (tonlar.size == 5) tonlar else emptyList())
                            liste += e
                            tabanaGore[ch] = e
                        }
                    }
                }
            }
            hepsi = liste
            hazir = true
        }
    }

    fun grup(i: Int): List<Emoji> = hepsi.filter { it.grup == i }

    fun bul(ch: String): Emoji? = tabanaGore[ch]

    /** Türkçe adla arama: "kalp", "gülen", "çiçek"… */
    fun ara(sorgu: String, adet: Int = 24): List<Emoji> {
        val q = sorgu.trim().lowercase(Sozluk.TR)
        if (q.isEmpty() || !hazir) return emptyList()
        val bas = ArrayList<Emoji>()
        val icinde = ArrayList<Emoji>()
        for (e in hepsi) {
            val ad = e.adlar.firstOrNull() ?: ""
            when {
                ad.startsWith(q) || e.adlar.any { it.startsWith(q) } -> bas += e
                e.adlar.any { it.contains(q) } -> icinde += e
            }
            if (bas.size >= adet) break
        }
        return (bas + icinde).take(adet)
    }
}
