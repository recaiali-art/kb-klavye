package com.kb.klavye

import android.content.Context
import java.io.File
import java.util.Locale

/**
 * Kelime önerisi ve otomatik düzeltme. Tamamen telefonda çalışır.
 * Kaynak: FrequencyWords (OpenSubtitles 2018, CC BY-SA 4.0) Türkçe frekans listesi.
 */
object Sozluk {
    val TR: Locale = Locale.forLanguageTag("tr-TR")

    private val frekans = HashMap<String, Int>(70000)
    private var sirali: Array<String> = emptyArray()
    private val engel = HashSet<String>()
    private val ogrenilen = HashMap<String, Int>()
    private var degisti = false

    @Volatile
    var hazir = false
        private set

    private const val OGRENME_ESIGI = 2
    private const val ALFABE = "abcçdefgğhıijklmnoöprsştuüvyzâîûqwx"

    fun yukle(context: Context) {
        if (hazir) return
        synchronized(this) {
            if (hazir) return
            val ctx = context.applicationContext
            ctx.assets.open("sozluk.tsv").bufferedReader(Charsets.UTF_8).useLines { satirlar ->
                satirlar.forEach { s ->
                    val i = s.indexOf('\t')
                    if (i > 0) {
                        val k = s.substring(0, i)
                        val f = s.substring(i + 1).trim().toIntOrNull() ?: 1
                        frekans[k] = f
                    }
                }
            }
            sirali = frekans.keys.toTypedArray().also { it.sort() }
            ctx.assets.open("engel.txt").bufferedReader(Charsets.UTF_8).useLines { satirlar ->
                satirlar.forEach { s -> if (s.isNotBlank()) engel.add(s.trim()) }
            }
            val dosya = File(ctx.filesDir, "ogrenilen.tsv")
            if (dosya.exists()) {
                dosya.readLines(Charsets.UTF_8).forEach { s ->
                    val i = s.indexOf('\t')
                    if (i > 0) ogrenilen[s.substring(0, i)] = s.substring(i + 1).toIntOrNull() ?: 1
                }
            }
            hazir = true
        }
    }

    @Synchronized
    fun kaydet(context: Context) {
        if (!degisti || !hazir) return
        val dosya = File(context.applicationContext.filesDir, "ogrenilen.tsv")
        dosya.writeText(ogrenilen.entries.joinToString("\n") { "${it.key}\t${it.value}" }, Charsets.UTF_8)
        degisti = false
    }

    private fun kucuk(s: String) = s.lowercase(TR)

    fun engelli(kelime: String) = engel.contains(kucuk(kelime))

    /** Sözlükte ya da kullanıcının öğrettikleri arasında mı? */
    fun bilinen(kelime: String): Boolean {
        val k = kucuk(kelime)
        return frekans.containsKey(k) || (ogrenilen[k] ?: 0) >= OGRENME_ESIGI
    }

    /** Kullanıcının yazdığı bir kelimeyi sayar; iki kez yazılan kelime artık düzeltilmez. */
    @Synchronized
    fun ogren(kelime: String, hemen: Boolean = false) {
        if (!hazir || kelime.length < 2) return
        val k = kucuk(kelime)
        if (!k.all { it.isLetter() || it == '\'' }) return
        if (frekans.containsKey(k)) return
        val eski = ogrenilen[k] ?: 0
        if (eski >= ELLE_EKLENDI) return
        val yeni = if (hemen) maxOf(OGRENME_ESIGI, eski + 1) else eski + 1
        ogrenilen[k] = yeni
        degisti = true
    }

    const val ELLE_EKLENDI = 1000

    /** Yedekten geri yüklendikten sonra kişisel sözlüğü dosyadan yeniden okur. */
    @Synchronized
    fun kisiselYenidenOku(context: Context) {
        ogrenilen.clear()
        val dosya = File(context.applicationContext.filesDir, "ogrenilen.tsv")
        if (dosya.exists()) {
            dosya.readLines(Charsets.UTF_8).forEach { s ->
                val i = s.indexOf('\t')
                if (i > 0) ogrenilen[s.substring(0, i)] = s.substring(i + 1).toIntOrNull() ?: 1
            }
        }
        degisti = false
    }

    /** Kişisel sözlük: kelime ve sayısı. Sayı [ELLE_EKLENDI] ve üstüyse kullanıcı elle eklemiştir. */
    @Synchronized
    fun kisiselListe(): List<Pair<String, Int>> =
        ogrenilen.entries.filter { it.value >= OGRENME_ESIGI }.map { it.key to it.value }.sortedBy { it.first }

    @Synchronized
    fun elleEkle(kelime: String) {
        val k = kucuk(kelime.trim())
        if (k.isEmpty() || frekans.containsKey(k)) return
        ogrenilen[k] = ELLE_EKLENDI
        degisti = true
    }

    @Synchronized
    fun unut(kelime: String) {
        if (ogrenilen.remove(kucuk(kelime)) != null) degisti = true
    }

    @Synchronized
    fun ogrenilenleriUnut() {
        val once = ogrenilen.size
        ogrenilen.entries.removeAll { it.value < ELLE_EKLENDI }
        if (ogrenilen.size != once) degisti = true
    }

    /** Yazılan ön eke göre en olası kelimeler, en olası önce. */
    fun tamamla(onek: String, adet: Int): List<String> {
        if (!hazir || onek.isEmpty()) return emptyList()
        val k = kucuk(onek)
        val adaylar = ArrayList<Pair<String, Int>>()
        var i = altSinir(k)
        var sayac = 0
        while (i < sirali.size && sayac < 8000) {
            val w = sirali[i]
            if (!w.startsWith(k)) break
            if (!engel.contains(w)) adaylar += w to (frekans[w] ?: 0)
            i++
            sayac++
        }
        for ((w, n) in ogrenilen) {
            if (n >= OGRENME_ESIGI && w.startsWith(k) && !engel.contains(w)) adaylar += w to (n * 500)
        }
        return adaylar.sortedByDescending { it.second }
            .map { it.first }
            .distinct()
            .take(adet)
            .map { buyuklukUygula(onek, it) }
    }

    private fun altSinir(k: String): Int {
        var lo = 0
        var hi = sirali.size
        while (lo < hi) {
            val m = (lo + hi) ushr 1
            if (sirali[m] < k) lo = m + 1 else hi = m
        }
        return lo
    }

    /**
     * Yanlış yazılmış bir kelime için düzeltme önerir; emin değilse null döner.
     * Önce Türkçe karakter eksikleri (c→ç, g→ğ, i→ı, o→ö, s→ş, u→ü), sonra tek harflik hatalar.
     */
    fun duzelt(kelime: String): String? {
        if (!hazir || kelime.length < 2) return null
        if (kelime.any { !it.isLetter() }) return null
        val k = kucuk(kelime)
        if (bilinen(k) || engel.contains(k)) return null

        var enIyi: String? = null
        var enIyiF = 0
        for (v in turkceVaryantlar(k)) {
            val f = frekans[v] ?: continue
            if (f > enIyiF && !engel.contains(v)) {
                enIyi = v; enIyiF = f
            }
        }
        if (enIyi != null) return buyuklukUygula(kelime, enIyi)

        if (k.length < 3) return null
        for (v in duzenlemeler(k)) {
            val f = frekans[v] ?: continue
            if (f > enIyiF && !engel.contains(v)) {
                enIyi = v; enIyiF = f
            }
        }
        val esik = if (k.length <= 3) 2000 else 40
        return if (enIyi != null && enIyiF >= esik) buyuklukUygula(kelime, enIyi) else null
    }

    private val esler = mapOf('c' to 'ç', 'g' to 'ğ', 'i' to 'ı', 'o' to 'ö', 's' to 'ş', 'u' to 'ü', 'ı' to 'i')

    private fun turkceVaryantlar(k: String): List<String> {
        val konumlar = k.indices.filter { esler.containsKey(k[it]) }.take(8)
        if (konumlar.isEmpty()) return emptyList()
        val sonuc = ArrayList<String>()
        val toplam = 1 shl konumlar.size
        for (maske in 1 until toplam) {
            val sb = StringBuilder(k)
            for ((b, poz) in konumlar.withIndex()) {
                if (maske and (1 shl b) != 0) sb.setCharAt(poz, esler.getValue(k[poz]))
            }
            sonuc += sb.toString()
        }
        return sonuc
    }

    private fun duzenlemeler(k: String): Sequence<String> = sequence {
        for (i in k.indices) yield(k.removeRange(i, i + 1))
        for (i in 0 until k.length - 1) {
            yield(k.substring(0, i) + k[i + 1] + k[i] + k.substring(i + 2))
        }
        for (i in k.indices) for (h in ALFABE) {
            if (h != k[i]) yield(k.substring(0, i) + h + k.substring(i + 1))
        }
        for (i in 0..k.length) for (h in ALFABE) {
            yield(k.substring(0, i) + h + k.substring(i))
        }
    }

    /** Kullanıcı nasıl yazdıysa (Büyük / TÜMÜ BÜYÜK) öneriyi de öyle yazar. */
    fun buyuklukUygula(ornek: String, kelime: String): String {
        if (ornek.isEmpty()) return kelime
        val harfler = ornek.filter { it.isLetter() }
        return when {
            harfler.length > 1 && harfler.all { it.isUpperCase() } -> kelime.uppercase(TR)
            ornek[0].isUpperCase() -> kelime.substring(0, 1).uppercase(TR) + kelime.substring(1)
            else -> kelime
        }
    }
}
