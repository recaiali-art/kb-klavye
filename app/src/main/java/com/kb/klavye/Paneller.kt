package com.kb.klavye

import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.view.MotionEvent
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** Klavyenin yerine açılan panel (pano, emoji). Klavyenin tüm alanına çizilir. */
abstract class Panel(protected val v: KlavyeView) {
    protected val d = v.yogunluk
    protected val sp = v.yaziYogunlugu
    protected val boya = Paint(Paint.ANTI_ALIAS_FLAG)
    protected val yazi = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; typeface = Yazilar.normal }
    protected val cizgi = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    protected val simge = Simgeler(v.yogunluk)
    protected val tema get() = v.tema

    protected val kutular = ArrayList<Pair<RectF, () -> Unit>>()
    protected fun kutuEkle(r: RectF, is_: () -> Unit) {
        kutular.add(Pair(r, is_))
    }

    protected var kaydirma = 0f
    protected var enFazlaKaydirma = 0f
    private var basY = 0f
    private var basKaydirma = 0f
    protected var kaydiriliyor = false
    protected var basX = 0f

    abstract fun ciz(c: Canvas)

    open fun dokun(e: MotionEvent) {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                basX = e.x; basY = e.y; basKaydirma = kaydirma; kaydiriliyor = false
                basildi(e.x, e.y)
            }
            MotionEvent.ACTION_MOVE -> {
                if (!kaydiriliyor && abs(e.y - basY) > 8f * d) {
                    kaydiriliyor = true
                    kaydirmaBasladi()
                }
                if (kaydiriliyor) {
                    kaydirma = (basKaydirma - (e.y - basY)).coerceIn(0f, max(0f, enFazlaKaydirma))
                    v.invalidate()
                } else {
                    surukle(e.x, e.y)
                }
            }
            MotionEvent.ACTION_UP -> {
                if (!kaydiriliyor) birakildi(e.x, e.y) else iptal()
            }
            MotionEvent.ACTION_CANCEL -> iptal()
        }
    }

    protected open fun basildi(x: Float, y: Float) {}
    protected open fun surukle(x: Float, y: Float) {}
    protected open fun kaydirmaBasladi() {}
    protected open fun iptal() {}
    protected open fun birakildi(x: Float, y: Float) {
        kutular.firstOrNull { it.first.contains(x, y) }?.second?.invoke()
    }

    protected fun sigdir(s: String, gen: Float): String {
        if (yazi.measureText(s) <= gen) return s
        var k = s
        while (k.length > 1 && yazi.measureText("$k…") > gen) k = k.dropLast(1)
        return "$k…"
    }

    /** Cam temada yarı saydam kart, diğerlerinde düz kart. */
    protected fun kartCiz(c: Canvas, r: RectF, yaricap: Float, renk: Int = tema.tus) {
        boya.style = Paint.Style.FILL
        boya.color = tema.golge
        c.drawRoundRect(r.left, r.top + 1.5f * d, r.right, r.bottom + 1.5f * d, yaricap, yaricap, boya)
        boya.color = renk
        c.drawRoundRect(r, yaricap, yaricap, boya)
        if (tema.camKenar != 0) {
            cizgi.color = tema.camKenar
            cizgi.strokeWidth = max(1f, d)
            cizgi.pathEffect = null
            c.drawRoundRect(r, yaricap, yaricap, cizgi)
        }
    }

    protected fun abcDugmesi(c: Canvas, r: RectF) {
        kartCiz(c, r, r.height() / 2, tema.ozel)
        yazi.color = tema.ozelYazi
        yazi.textSize = 14f * sp
        yazi.typeface = Yazilar.kalin
        c.drawText("ABC", r.centerX(), r.centerY() + 5f * d, yazi)
        yazi.typeface = Yazilar.normal
        kutuEkle(r) { v.dinleyici?.panelKapat() }
    }
}

// ============================================================================ Pano

class PanoPaneli(v: KlavyeView) : Panel(v) {
    var kayitlar: List<PanoDeposu.Kayit> = emptyList()
    var hassasUyari = false
    var sureMetni = "1 saat"

    override fun ciz(c: Canvas) {
        kutular.clear()
        val w = v.width.toFloat()
        val h = v.height.toFloat()
        val t = tema
        // Üst çubuk
        abcDugmesi(c, RectF(8f * d, 7f * d, 72f * d, 43f * d))
        yazi.color = t.serit
        yazi.textSize = 16f * sp
        yazi.typeface = Yazilar.kalin
        c.drawText("Pano", w / 2, 31f * d, yazi)
        yazi.typeface = Yazilar.normal
        val copKutu = RectF(w - 52f * d, 3f * d, w - 8f * d, 47f * d)
        simge.cop(c, copKutu.centerX(), copKutu.centerY(), 22f * d, t.serit)
        kutuEkle(copKutu) { v.dinleyici?.panoTemizle() }

        val ust = 50f * d
        c.save()
        c.clipRect(0f, ust, w, h)
        var y = ust + 4f * d - kaydirma
        val sabitler = kayitlar.filter { it.sabit }
        val digerleri = kayitlar.filter { !it.sabit }
        if (kayitlar.isEmpty()) {
            yazi.color = t.ipucu
            yazi.textSize = 15f * sp
            c.drawText("Kopyaladığınız metinler burada görünür.", w / 2, ust + 70f * d, yazi)
            y += 100f * d
        }
        fun bolum(baslik: String, liste: List<PanoDeposu.Kayit>) {
            if (liste.isEmpty()) return
            yazi.textAlign = Paint.Align.LEFT
            yazi.textSize = 12f * sp
            yazi.typeface = Yazilar.kalin
            yazi.color = t.serit
            c.drawText(baslik, 14f * d, y + 15f * d, yazi)
            yazi.typeface = Yazilar.normal
            yazi.textAlign = Paint.Align.CENTER
            y += 24f * d
            for (k in liste) {
                val kart = RectF(8f * d, y, w - 8f * d, y + 56f * d)
                kartCiz(c, kart, 12f * d)
                yazi.textAlign = Paint.Align.LEFT
                yazi.color = t.yazi
                yazi.textSize = 15f * sp
                val tek = k.metin.replace('\n', ' ').trim()
                c.drawText(sigdir(tek, kart.width() - 70f * d), kart.left + 14f * d, kart.top + 24f * d, yazi)
                yazi.color = t.ipucu
                yazi.textSize = 12f * sp
                c.drawText(if (k.sabit) "Sabit" else zamanMetni(k.zaman), kart.left + 14f * d, kart.top + 44f * d, yazi)
                yazi.textAlign = Paint.Align.CENTER
                val pin = RectF(kart.right - 50f * d, kart.top + 6f * d, kart.right - 6f * d, kart.bottom - 6f * d)
                simge.raptiye(c, pin.centerX(), pin.centerY(), 20f * d, if (k.sabit) t.vurgu else t.ipucu, k.sabit)
                val metin = k.metin
                gorunurseEkle(pin, ust, h) { v.dinleyici?.panoSabitle(metin) }
                gorunurseEkle(RectF(kart.left, kart.top, pin.left, kart.bottom), ust, h) { v.dinleyici?.panoYapistir(metin) }
                y += 64f * d
            }
        }
        bolum("SABİTLENENLER", sabitler)
        bolum("SON KOPYALANANLAR", digerleri)
        if (hassasUyari) {
            val r = RectF(8f * d, y + 2f * d, w - 8f * d, y + 44f * d)
            cizgi.color = t.ipucu
            cizgi.strokeWidth = max(1f, d)
            cizgi.pathEffect = DashPathEffect(floatArrayOf(5f * d, 4f * d), 0f)
            c.drawRoundRect(r, 12f * d, 12f * d, cizgi)
            cizgi.pathEffect = null
            simge.kilit(c, r.left + 22f * d, r.centerY(), 18f * d, t.serit)
            yazi.textAlign = Paint.Align.LEFT
            yazi.textSize = 14f * sp
            yazi.color = t.serit
            c.drawText(sigdir("Bir şifre kopyalandı, güvenlik için kaydedilmedi.", r.width() - 50f * d), r.left + 40f * d, r.centerY() + 5f * d, yazi)
            yazi.textAlign = Paint.Align.CENTER
            y += 52f * d
        }
        yazi.textSize = 12f * sp
        yazi.color = t.ipucu
        c.drawText(if (sureMetni.isEmpty()) "Pano geçmişi otomatik silinmez." else "Sabitlenmeyenler $sureMetni sonra silinir.", w / 2, y + 16f * d, yazi)
        y += 28f * d
        c.restore()
        enFazlaKaydirma = max(0f, (y + kaydirma) - h)
    }

    private fun gorunurseEkle(r: RectF, ust: Float, alt: Float, is_: () -> Unit) {
        val k = RectF(r.left, max(r.top, ust), r.right, min(r.bottom, alt))
        if (k.height() > 4f * d) kutuEkle(k, is_)
    }

    private fun zamanMetni(z: Long): String {
        val dk = ((System.currentTimeMillis() - z) / 60000L).toInt()
        return when {
            dk < 1 -> "şimdi"
            dk < 60 -> "$dk dk önce"
            dk < 60 * 24 -> "${dk / 60} sa önce"
            else -> "${dk / (60 * 24)} gün önce"
        }
    }
}

// ============================================================================ Emoji

class EmojiPaneli(v: KlavyeView) : Panel(v) {
    var sekme = 1
        set(value) { field = value; kaydirma = 0f }
    var sonKullanilanlar: List<String> = emptyList()
    var tonTercihleri: Map<String, String> = emptyMap()

    private var hedef: String? = null
    private var hedefRect: RectF? = null
    private var balon: List<String> = emptyList()
    private var balonSecili = 0
    private val balonRect = RectF()
    private var taban: String = ""
    private val uzunBasma = Runnable { balonAc() }

    private val ustYuk get() = 46f * d
    private val altYuk get() = 48f * d

    private fun gorunenler(): List<String> =
        if (sekme == 0) sonKullanilanlar
        else Emojiler.grup(sekme).map { tonTercihleri[it.ch] ?: it.ch }

    override fun ciz(c: Canvas) {
        kutular.clear()
        val w = v.width.toFloat()
        val h = v.height.toFloat()
        val t = tema
        // Arama kutusu
        val ara = RectF(8f * d, 6f * d, w - 8f * d, 40f * d)
        kartCiz(c, ara, 17f * d, t.ozel)
        simge.ara(c, ara.left + 20f * d, ara.centerY(), 16f * d, t.ipucu)
        yazi.textAlign = Paint.Align.LEFT
        yazi.color = t.ipucu
        yazi.textSize = 15f * sp
        c.drawText("Emoji ara", ara.left + 36f * d, ara.centerY() + 5f * d, yazi)
        yazi.textAlign = Paint.Align.CENTER
        kutuEkle(ara) { v.dinleyici?.emojiAramaBaslat() }

        // Başlık
        yazi.textAlign = Paint.Align.LEFT
        yazi.textSize = 12f * sp
        yazi.typeface = Yazilar.kalin
        yazi.color = t.serit
        c.drawText(Emojiler.GRUPLAR[sekme].ad.uppercase(Sozluk.TR), 10f * d, ustYuk + 14f * d, yazi)
        yazi.typeface = Yazilar.normal
        yazi.textAlign = Paint.Align.CENTER

        // Izgara
        val izgaraUst = ustYuk + 20f * d
        val izgaraAlt = h - altYuk - 4f * d
        val sutun = 8
        val hucreG = (w - 8f * d) / sutun
        val hucreY = 44f * d
        val liste = gorunenler()
        c.save()
        c.clipRect(0f, izgaraUst, w, izgaraAlt)
        yazi.textSize = 26f * sp
        yazi.typeface = Typeface.DEFAULT
        liste.forEachIndexed { i, e ->
            val sat = i / sutun
            val sut = i % sutun
            val l = 4f * d + sut * hucreG
            val u = izgaraUst + sat * hucreY - kaydirma
            if (u + hucreY < izgaraUst || u > izgaraAlt) return@forEachIndexed
            val r = RectF(l, u, l + hucreG, u + hucreY)
            if (hedef == e && hedefRect == r) {
                boya.style = Paint.Style.FILL
                boya.color = t.basili
                c.drawRoundRect(r, 10f * d, 10f * d, boya)
            }
            yazi.color = 0xFF000000.toInt()
            c.drawText(e, r.centerX(), r.centerY() + 9f * d, yazi)
            val gorunur = RectF(r.left, max(r.top, izgaraUst), r.right, min(r.bottom, izgaraAlt))
            if (gorunur.height() > 4f * d) kutuEkle(gorunur) { emojiSec(e) }
        }
        if (liste.isEmpty() && sekme == 0) {
            yazi.textSize = 14f * sp
            yazi.color = t.ipucu
            c.drawText("Kullandığınız emojiler burada görünür.", w / 2, izgaraUst + 50f * d, yazi)
        }
        c.restore()
        yazi.typeface = Yazilar.normal
        val satirSayisi = (liste.size + sutun - 1) / sutun
        enFazlaKaydirma = max(0f, satirSayisi * hucreY - (izgaraAlt - izgaraUst))

        // Alt çubuk
        val altUst = h - altYuk
        boya.style = Paint.Style.FILL
        boya.color = t.ayrac
        c.drawRect(0f, altUst, w, altUst + max(1f, d), boya)
        abcDugmesi(c, RectF(6f * d, altUst + 7f * d, 58f * d, altUst + 41f * d))
        val silR = RectF(w - 46f * d, altUst + 2f * d, w - 4f * d, h - 2f * d)
        simge.sil(c, silR.centerX(), silR.centerY(), 22f * d, t.serit)
        kutuEkle(silR) { v.dinleyici?.silBasildi() }
        val sekmeAlani = silR.left - 62f * d
        val sg = sekmeAlani / Emojiler.GRUPLAR.size
        Emojiler.GRUPLAR.forEachIndexed { i, g ->
            val r = RectF(62f * d + i * sg, altUst + 6f * d, 62f * d + (i + 1) * sg, h - 6f * d)
            if (i == sekme) {
                boya.color = t.basili
                c.drawRoundRect(r, 10f * d, 10f * d, boya)
            }
            yazi.textSize = min(20f * sp, sg * 0.62f)
            yazi.typeface = Typeface.DEFAULT
            yazi.alpha = if (i == sekme) 255 else 150
            c.drawText(g.simge, r.centerX(), r.centerY() + yazi.textSize * 0.36f, yazi)
            yazi.alpha = 255
            yazi.typeface = Yazilar.normal
            kutuEkle(r) { sekme = i; v.invalidate() }
        }

        if (balon.isNotEmpty()) balonCiz(c)
    }

    private fun balonCiz(c: Canvas) {
        val t = tema
        boya.style = Paint.Style.FILL
        boya.color = 0x47000000
        c.drawRoundRect(balonRect.left, balonRect.top + 3f * d, balonRect.right, balonRect.bottom + 6f * d, 12f * d, 12f * d, boya)
        boya.color = t.balon
        c.drawRoundRect(balonRect, 12f * d, 12f * d, boya)
        val hg = 42f * d
        balon.forEachIndexed { i, e ->
            val l = balonRect.left + 5f * d + i * hg
            val r = RectF(l, balonRect.top + 5f * d, l + hg, balonRect.bottom - 5f * d)
            if (i == balonSecili) {
                boya.color = t.vurgu
                c.drawRoundRect(r, 10f * d, 10f * d, boya)
            }
            yazi.textSize = 26f * sp
            yazi.typeface = Typeface.DEFAULT
            c.drawText(e, r.centerX(), r.centerY() + 9f * d, yazi)
            yazi.typeface = Yazilar.normal
        }
    }

    private fun emojiSec(e: String) {
        v.dinleyici?.emojiSecildi(e, tabanBul(e))
    }

    private fun tabanBul(e: String): String {
        if (Emojiler.bul(e) != null) return e
        return tonTercihleri.entries.firstOrNull { it.value == e }?.key ?: e
    }

    override fun basildi(x: Float, y: Float) {
        val k = kutular.firstOrNull { it.first.contains(x, y) }
        val r = k?.first
        val izgaraUst = ustYuk + 20f * d
        if (r != null && y > izgaraUst && y < v.height - altYuk) {
            val i = izgaraIndeksi(x, y)
            val liste = gorunenler()
            if (i in liste.indices) {
                hedef = liste[i]
                hedefRect = r
                val tb = tabanBul(liste[i])
                val e = Emojiler.bul(tb)
                if (e != null && e.tonlar.isNotEmpty()) {
                    taban = tb
                    v.postDelayed(uzunBasma, 400)
                }
                v.invalidate()
            }
        }
    }

    private fun izgaraIndeksi(x: Float, y: Float): Int {
        val hucreG = (v.width - 8f * d) / 8
        val sat = ((y - (ustYuk + 20f * d) + kaydirma) / (44f * d)).toInt()
        val sut = ((x - 4f * d) / hucreG).toInt().coerceIn(0, 7)
        return sat * 8 + sut
    }

    private fun balonAc() {
        val r = hedefRect ?: return
        val e = Emojiler.bul(taban) ?: return
        balon = listOf(e.ch) + e.tonlar
        balonSecili = 0
        val g = balon.size * 42f * d + 10f * d
        var l = r.centerX() - 26f * d
        l = min(max(4f * d, l), v.width - g - 4f * d)
        val ust = max(0f, r.top - 56f * d)
        balonRect.set(l, ust, l + g, ust + 52f * d)
        v.invalidate()
    }

    override fun surukle(x: Float, y: Float) {
        if (balon.isEmpty()) return
        val i = ((x - balonRect.left - 5f * d) / (42f * d)).toInt().coerceIn(0, balon.size - 1)
        if (i != balonSecili) {
            balonSecili = i
            v.invalidate()
        }
    }

    override fun dokun(e: MotionEvent) {
        if (balon.isNotEmpty()) {
            when (e.actionMasked) {
                MotionEvent.ACTION_MOVE -> surukle(e.x, e.y)
                MotionEvent.ACTION_UP -> {
                    val sec = balon[balonSecili]
                    balonKapat()
                    v.dinleyici?.emojiSecildi(sec, taban)
                }
                MotionEvent.ACTION_CANCEL -> balonKapat()
            }
            return
        }
        super.dokun(e)
    }

    private fun balonKapat() {
        balon = emptyList()
        hedef = null
        hedefRect = null
        v.invalidate()
    }

    override fun kaydirmaBasladi() {
        v.removeCallbacks(uzunBasma)
        hedef = null
        hedefRect = null
    }

    override fun iptal() {
        v.removeCallbacks(uzunBasma)
        hedef = null
        hedefRect = null
        v.invalidate()
    }

    override fun birakildi(x: Float, y: Float) {
        v.removeCallbacks(uzunBasma)
        hedef = null
        hedefRect = null
        super.birakildi(x, y)
        v.invalidate()
    }
}
