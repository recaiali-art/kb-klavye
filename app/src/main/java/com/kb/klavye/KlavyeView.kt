package com.kb.klavye

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import kotlin.math.max
import kotlin.math.min

/** Öneri şeridindeki bir kutu. */
data class Oneri(val metin: String, val kalin: Boolean = false, val tirnakli: Boolean = false)

/**
 * Klavyenin tamamını (öneri şeridi + tuşlar + uzun basma balonu) tek bir View üzerinde çizer.
 * Çizim elle yapıldığı için hızlıdır ve her temaya uyar.
 */
@SuppressLint("ViewConstructor")
class KlavyeView(context: Context) : View(context) {

    interface Dinleyici {
        fun metin(s: String, sembolSayfasindan: Boolean)
        fun ozelTus(tus: Tus)
        fun silBasildi()
        fun oneriSecildi(oneri: Oneri)
        fun geriAlSecildi()
        fun bosluktaUzunBasildi()
        fun geriBildirim(tus: Tus)
    }

    var dinleyici: Dinleyici? = null

    private val d = resources.displayMetrics.density
    private val sp = resources.displayMetrics.scaledDensity

    // ---- Durum ----
    var tema: Tema = Tema.CAM
        set(v) { field = v; gorselHazirla(); invalidate() }
    var sayfa: Sayfa = Sayfa.HARF
        private set
    var shift: Shift = Shift.KUCUK
        set(v) { if (field != v) { field = v; invalidate() } }
    private var rakamSatiri = false
    var ipuclari = true
        set(v) { field = v; invalidate() }
    var uzunBasmaMs = 400L
    var seritAcik = true
        private set

    private var oneriler: List<Oneri> = emptyList()
    private var geriAlMetni: String? = null
    private var geriAlDuzeltilmis: String? = null
    private var sonSemboller: List<String> = emptyList()

    private data class Yerlesim(val tus: Tus, val r: RectF)

    private var yerlesim: List<Yerlesim> = emptyList()
    private var seritYuk = 0f
    private val seritKutulari = ArrayList<Pair<RectF, () -> Unit>>()

    // ---- Dokunma ----
    private val zamanlayici = Handler(Looper.getMainLooper())
    private var basili: Yerlesim? = null
    private var basiliId = -1
    private var uzunBasmaKullanildi = false
    private var seritBasili: RectF? = null

    private var balonAcik = false
    private var balonSecenek: List<String> = emptyList()
    private var balonSecili = 0
    private val balonRect = RectF()
    private var balonHucreG = 0f

    private val uzunBasma = Runnable { uzunBasmaTetikle() }
    private val silTekrar = object : Runnable {
        override fun run() {
            dinleyici?.silBasildi()
            zamanlayici.postDelayed(this, 55)
        }
    }

    // ---- Çizim araçları ----
    private val boya = Paint(Paint.ANTI_ALIAS_FLAG)
    private val yaziBoya = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val cizgi = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val gorselBoya = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
    private val tmp = RectF()
    private val yol = Path()

    private var hamGorsel: Bitmap? = null
    private var bulanikGorsel: Bitmap? = null

    fun ayarla(yeniSayfa: Sayfa, rakam: Boolean, serit: Boolean) {
        val degisti = yeniSayfa != sayfa || rakam != rakamSatiri || serit != seritAcik
        sayfa = yeniSayfa
        rakamSatiri = rakam
        seritAcik = serit
        if (degisti) {
            balonKapat()
            requestLayout()
            yerlestir()
            invalidate()
        }
    }

    fun sayfaDegistir(yeni: Sayfa) = ayarla(yeni, rakamSatiri, seritAcik)

    fun onerileriGoster(liste: List<Oneri>) {
        oneriler = liste
        geriAlMetni = null
        geriAlDuzeltilmis = null
        invalidate()
    }

    fun geriAlGoster(orijinal: String, duzeltilmis: String) {
        geriAlMetni = orijinal
        geriAlDuzeltilmis = duzeltilmis
        invalidate()
    }

    fun sonSembolleriGoster(liste: List<String>) {
        sonSemboller = liste
        invalidate()
    }

    // ---------------------------------------------------------------- Ölçü
    private fun satirYuk(sayisal: Boolean) = if (sayisal) 54f * d else 46f * d
    private fun satirAra(sayisal: Boolean) = if (sayisal) 6f * d else 10f * d

    private fun toplamYukseklik(): Int {
        val sayisal = Duzen.sayisalMi(sayfa)
        val satirlar = Duzen.satirlar(sayfa, rakamSatiri && sayfa == Sayfa.HARF)
        seritYuk = if (seritAcik && !sayisal) 42f * d else 0f
        var h = 4f * d + seritYuk + (if (seritYuk > 0) 10f * d else 4f * d)
        satirlar.forEachIndexed { i, s ->
            val rakamS = rakamSatiri && sayfa == Sayfa.HARF && i == 0
            h += if (rakamS) 38f * d else satirYuk(sayisal)
            if (i < satirlar.size - 1) h += satirAra(sayisal)
        }
        h += 14f * d
        return h.toInt()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        setMeasuredDimension(w, toplamYukseklik())
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        yerlestir()
        gorselHazirla()
    }

    private fun yerlestir() {
        if (width == 0) return
        toplamYukseklik()
        val sayisal = Duzen.sayisalMi(sayfa)
        val satirlar = Duzen.satirlar(sayfa, rakamSatiri && sayfa == Sayfa.HARF)
        val padX = (if (sayisal) 6f else 4f) * d
        val ara = (if (sayisal) 6f else 5f) * d
        var y = 4f * d + seritYuk + (if (seritYuk > 0) 10f * d else 4f * d)
        val liste = ArrayList<Yerlesim>()
        satirlar.forEachIndexed { i, satir ->
            val rakamS = rakamSatiri && sayfa == Sayfa.HARF && i == 0
            val yuk = if (rakamS) 38f * d else satirYuk(sayisal)
            val toplamAgirlik = satir.sumOf { it.agirlik.toDouble() }.toFloat()
            val kullanilabilir = width - 2 * padX - ara * (satir.size - 1)
            var x = padX
            for (t in satir) {
                val g = kullanilabilir * t.agirlik / toplamAgirlik
                liste += Yerlesim(t, RectF(x, y, x + g, y + yuk))
                x += g + ara
            }
            y += yuk + satirAra(sayisal)
        }
        yerlesim = liste
    }

    // ---------------------------------------------------------------- Cam görseli
    private fun gorselHazirla() {
        if (!tema.gorselli || width == 0 || height == 0) {
            bulanikGorsel = null
            return
        }
        val ham = hamGorsel ?: BitmapFactory.decodeResource(resources, R.drawable.cam_varsayilan).also { hamGorsel = it }
        // Görseli klavye oranında ortadan kırp (cover), sonra küçültüp büyüterek bulanıklaştır.
        val oran = width.toFloat() / height
        val gw: Int
        val gh: Int
        if (ham.width.toFloat() / ham.height > oran) {
            gh = ham.height; gw = (gh * oran).toInt()
        } else {
            gw = ham.width; gh = (gw / oran).toInt()
        }
        val x0 = (ham.width - gw) / 2
        val y0 = ((ham.height - gh) * 0.65f).toInt()
        val kirpik = Bitmap.createBitmap(ham, x0, y0, max(1, gw), max(1, gh))
        val k1 = Bitmap.createScaledBitmap(kirpik, max(8, gw / 6), max(8, gh / 6), true)
        val k2 = Bitmap.createScaledBitmap(k1, max(4, gw / 18), max(4, gh / 18), true)
        bulanikGorsel = k2
    }

    // ---------------------------------------------------------------- Çizim
    override fun onDraw(canvas: Canvas) {
        val t = tema
        val bg = bulanikGorsel
        if (t.gorselli && bg != null) {
            canvas.drawBitmap(bg, null, RectF(0f, 0f, width.toFloat(), height.toFloat()), gorselBoya)
            boya.style = Paint.Style.FILL
            boya.color = t.perde
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), boya)
        } else {
            canvas.drawColor(t.zemin)
        }
        if (seritYuk > 0) seritCiz(canvas)
        val r = 7f * d
        for (y in yerlesim) tusCiz(canvas, y, r)
        if (balonAcik) balonCiz(canvas)
    }

    private fun seritCiz(canvas: Canvas) {
        seritKutulari.clear()
        val t = tema
        val ust = 4f * d
        val alt = ust + seritYuk
        val orta = (ust + alt) / 2
        yaziBoya.color = t.serit
        yaziBoya.typeface = Typeface.DEFAULT

        val geriAl = geriAlMetni
        if (geriAl != null) {
            // Kesikli çerçeveli geri al düğmesi + düzeltilmiş kelime
            yaziBoya.textSize = 15f * sp
            val metin = geriAl
            val genislik = yaziBoya.measureText(metin) + 46f * d
            val kutu = RectF(8f * d, orta - 16f * d, 8f * d + genislik, orta + 16f * d)
            cizgi.color = t.ipucu
            cizgi.strokeWidth = 1.2f * d
            cizgi.pathEffect = DashPathEffect(floatArrayOf(5f * d, 4f * d), 0f)
            canvas.drawRoundRect(kutu, 16f * d, 16f * d, cizgi)
            cizgi.pathEffect = null
            geriAlSimgesi(canvas, kutu.left + 18f * d, orta, t.serit)
            yaziBoya.textAlign = Paint.Align.LEFT
            canvas.drawText(metin, kutu.left + 32f * d, orta + yaziBoya.textSize * 0.35f, yaziBoya)
            yaziBoya.textAlign = Paint.Align.CENTER
            kutuEkle(kutu) { dinleyici?.geriAlSecildi() }
            val duz = geriAlDuzeltilmis ?: ""
            yaziBoya.textSize = 16f * sp
            yaziBoya.typeface = Typeface.DEFAULT_BOLD
            canvas.drawText(duz, (kutu.right + width) / 2, orta + yaziBoya.textSize * 0.35f, yaziBoya)
            yaziBoya.typeface = Typeface.DEFAULT
            return
        }

        if (Duzen.sayisalMi(sayfa)) return

        if (sayfa != Sayfa.HARF && sonSemboller.isNotEmpty()) {
            yaziBoya.textSize = 12f * sp
            yaziBoya.color = t.ipucu
            yaziBoya.typeface = Typeface.DEFAULT_BOLD
            yaziBoya.textAlign = Paint.Align.LEFT
            canvas.drawText("Son", 10f * d, orta + 4f * d, yaziBoya)
            yaziBoya.textAlign = Paint.Align.CENTER
            yaziBoya.typeface = Typeface.DEFAULT
            val bas = 44f * d
            val g = (width - bas - 4f * d) / 8f
            yaziBoya.color = t.serit
            yaziBoya.textSize = 18f * sp
            sonSemboller.take(8).forEachIndexed { i, s ->
                val kutu = RectF(bas + i * g, ust, bas + (i + 1) * g, alt)
                if (seritBasili == kutu) {
                    boya.color = t.basili; canvas.drawRoundRect(kutu, 8f * d, 8f * d, boya)
                }
                canvas.drawText(s, kutu.centerX(), orta + 6f * d, yaziBoya)
                kutuEkle(kutu) { dinleyici?.metin(s, true) }
            }
            return
        }

        if (oneriler.isEmpty()) return
        val n = oneriler.size
        val g = (width - 8f * d) / n
        oneriler.forEachIndexed { i, o ->
            val kutu = RectF(4f * d + i * g, ust, 4f * d + (i + 1) * g, alt)
            if (seritBasili == kutu) {
                boya.style = Paint.Style.FILL
                boya.color = t.basili
                canvas.drawRoundRect(kutu, 8f * d, 8f * d, boya)
            }
            if (i > 0) {
                boya.style = Paint.Style.FILL
                boya.color = t.ayrac
                canvas.drawRect(kutu.left, orta - 12f * d, kutu.left + max(1f, d), orta + 12f * d, boya)
            }
            yaziBoya.textSize = 16f * sp
            yaziBoya.color = t.serit
            yaziBoya.typeface = if (o.kalin) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            val goster = sigdir(if (o.tirnakli) "«${o.metin}»" else o.metin, kutu.width() - 12f * d)
            canvas.drawText(goster, kutu.centerX(), orta + yaziBoya.textSize * 0.35f, yaziBoya)
            kutuEkle(kutu) { dinleyici?.oneriSecildi(o) }
        }
        yaziBoya.typeface = Typeface.DEFAULT
    }

    private fun kutuEkle(r: RectF, is_: () -> Unit) {
        seritKutulari.add(Pair(r, is_))
    }

    private fun sigdir(s: String, gen: Float): String {
        if (yaziBoya.measureText(s) <= gen) return s
        var k = s
        while (k.length > 1 && yaziBoya.measureText("$k…") > gen) k = k.dropLast(1)
        return "$k…"
    }

    private fun tusCiz(canvas: Canvas, y: Yerlesim, r: Float) {
        val t = tema
        val tus = y.tus
        val rect = y.r
        val ozelMi = tus.tur == TusTuru.SHIFT || tus.tur == TusTuru.SIL || tus.tur == TusTuru.SAYFA ||
            (Duzen.sayisalMi(sayfa) && (tus.tur == TusTuru.BOSLUK || tus.agirlik < 1f))
        val zemin = when {
            tus.tur == TusTuru.ENTER -> t.vurgu
            tus.tur == TusTuru.SHIFT && shift == Shift.KILIT -> t.vurgu
            tus.tur == TusTuru.SHIFT && shift == Shift.TEK -> t.tus
            ozelMi -> t.ozel
            else -> t.tus
        }
        val yazi = when {
            tus.tur == TusTuru.ENTER -> t.vurguYazi
            tus.tur == TusTuru.SHIFT && shift == Shift.KILIT -> t.vurguYazi
            tus.tur == TusTuru.SHIFT && shift == Shift.TEK -> if (t.gorselli || t.vurgu == t.tus) t.yazi else t.vurgu
            ozelMi -> t.ozelYazi
            else -> t.yazi
        }
        // gölge
        boya.style = Paint.Style.FILL
        boya.color = t.golge
        tmp.set(rect.left, rect.top + 1.5f * d, rect.right, rect.bottom + 1.5f * d)
        canvas.drawRoundRect(tmp, r, r, boya)
        // gövde
        boya.color = zemin
        canvas.drawRoundRect(rect, r, r, boya)
        if (t.camKenar != 0) {
            cizgi.color = t.camKenar
            cizgi.strokeWidth = max(1f, d)
            cizgi.pathEffect = null
            tmp.set(rect.left + 0.5f * d, rect.top + 0.5f * d, rect.right - 0.5f * d, rect.bottom - 0.5f * d)
            canvas.drawRoundRect(tmp, r, r, cizgi)
        }
        if (basili?.tus === tus && basili?.r === rect) {
            boya.color = t.basili
            canvas.drawRoundRect(rect, r, r, boya)
        }

        val cx = rect.centerX()
        val cy = rect.centerY()
        when (tus.tur) {
            TusTuru.SHIFT -> shiftSimgesi(canvas, cx, cy, yazi, shift != Shift.KUCUK, shift == Shift.KILIT)
            TusTuru.SIL -> silSimgesi(canvas, cx, cy, yazi)
            TusTuru.ENTER -> enterSimgesi(canvas, cx, cy, yazi)
            TusTuru.BOSLUK -> {
                if (tus.etiket.isNotEmpty()) {
                    yaziBoya.color = yazi
                    yaziBoya.textSize = 14f * sp
                    yaziBoya.typeface = Typeface.DEFAULT
                    canvas.drawText(tus.etiket, cx, cy + yaziBoya.textSize * 0.35f, yaziBoya)
                } else {
                    boslukSimgesi(canvas, cx, cy, yazi)
                }
            }
            else -> {
                val etiket = gosterilecek(tus)
                yaziBoya.color = yazi
                yaziBoya.typeface = Typeface.DEFAULT
                yaziBoya.textSize = when {
                    tus.buyukYazi -> 24f * sp
                    tus.tur == TusTuru.SAYFA -> 15f * sp
                    etiket.length > 1 && tus.tur == TusTuru.HARF -> 15f * sp
                    Duzen.sayisalMi(sayfa) -> 22f * sp
                    sayfa == Sayfa.HARF && rakamSatiri && rect.height() < 40f * d -> 18f * sp
                    sayfa == Sayfa.HARF -> 21f * sp
                    else -> 19f * sp
                }
                if (tus.alt.isNotEmpty()) {
                    canvas.drawText(etiket, cx, cy + 2f * d, yaziBoya)
                    yaziBoya.textSize = 10f * sp
                    yaziBoya.color = t.ipucu
                    yaziBoya.typeface = Typeface.DEFAULT_BOLD
                    canvas.drawText(tus.alt, cx, cy + 16f * d, yaziBoya)
                    yaziBoya.typeface = Typeface.DEFAULT
                } else {
                    canvas.drawText(etiket, cx, cy + yaziBoya.textSize * 0.36f, yaziBoya)
                }
                if (ipuclari && tus.ipucu.isNotEmpty() && sayfa == Sayfa.HARF) {
                    yaziBoya.textSize = 10f * sp
                    yaziBoya.color = t.ipucu
                    yaziBoya.textAlign = Paint.Align.RIGHT
                    canvas.drawText(tus.ipucu, rect.right - 4f * d, rect.top + 11f * d, yaziBoya)
                    yaziBoya.textAlign = Paint.Align.CENTER
                }
            }
        }
    }

    private fun gosterilecek(tus: Tus): String =
        if (tus.tur == TusTuru.HARF && shift != Shift.KUCUK && sayfa == Sayfa.HARF) tus.etiket.uppercase(Sozluk.TR) else tus.etiket

    private fun balonCiz(canvas: Canvas) {
        val t = tema
        boya.style = Paint.Style.FILL
        boya.color = 0x47000000
        tmp.set(balonRect.left, balonRect.top + 3f * d, balonRect.right, balonRect.bottom + 6f * d)
        canvas.drawRoundRect(tmp, 12f * d, 12f * d, boya)
        boya.color = t.balon
        canvas.drawRoundRect(balonRect, 12f * d, 12f * d, boya)
        val pad = 5f * d
        balonSecenek.forEachIndexed { i, s ->
            val l = balonRect.left + pad + i * (balonHucreG + 2f * d)
            tmp.set(l, balonRect.top + pad, l + balonHucreG, balonRect.bottom - pad)
            if (i == balonSecili) {
                boya.color = t.vurgu
                canvas.drawRoundRect(tmp, 8f * d, 8f * d, boya)
                yaziBoya.color = t.vurguYazi
            } else {
                yaziBoya.color = if (t.gorselli && t.kimlik == "camkoyu") 0xFFFFFFFF.toInt() else t.yazi
            }
            yaziBoya.textSize = 21f * sp
            yaziBoya.typeface = Typeface.DEFAULT
            canvas.drawText(s, tmp.centerX(), tmp.centerY() + 7f * d, yaziBoya)
        }
    }

    // ---------------------------------------------------------------- Simgeler (24 birimlik kutu)
    private fun olcekle(cx: Float, cy: Float, boyut: Float): (Float, Float) -> Pair<Float, Float> {
        val s = boyut / 24f
        return { x, y -> Pair(cx + (x - 12f) * s, cy + (y - 12f) * s) }
    }

    private fun shiftSimgesi(c: Canvas, cx: Float, cy: Float, renk: Int, dolu: Boolean, kilit: Boolean) {
        val p = olcekle(cx, cy - if (kilit) 2f * d else 0f, 22f * d)
        yol.reset()
        val n = listOf(12f to 4f, 4f to 12f, 8.5f to 12f, 8.5f to 19f, 15.5f to 19f, 15.5f to 12f, 20f to 12f)
        n.forEachIndexed { i, (x, y) ->
            val (a, b) = p(x, y)
            if (i == 0) yol.moveTo(a, b) else yol.lineTo(a, b)
        }
        yol.close()
        if (dolu) {
            boya.style = Paint.Style.FILL
            boya.color = renk
            c.drawPath(yol, boya)
        }
        cizgi.color = renk
        cizgi.strokeWidth = 2f * d * 22f / 24f
        cizgi.pathEffect = null
        c.drawPath(yol, cizgi)
        if (kilit) {
            val (a1, b1) = p(8f, 23.5f)
            val (a2, _) = p(16f, 23.5f)
            cizgi.strokeWidth = 2.5f * d
            c.drawLine(a1, b1, a2, b1, cizgi)
        }
    }

    private fun silSimgesi(c: Canvas, cx: Float, cy: Float, renk: Int) {
        val p = olcekle(cx, cy, 24f * d)
        yol.reset()
        listOf(21f to 5f, 9f to 5f, 3f to 12f, 9f to 19f, 21f to 19f).forEachIndexed { i, (x, y) ->
            val (a, b) = p(x, y)
            if (i == 0) yol.moveTo(a, b) else yol.lineTo(a, b)
        }
        yol.close()
        cizgi.color = renk
        cizgi.strokeWidth = 2f * d
        cizgi.pathEffect = null
        c.drawPath(yol, cizgi)
        val (x1, y1) = p(12f, 9f); val (x2, y2) = p(18f, 15f)
        c.drawLine(x1, y1, x2, y2, cizgi)
        val (x3, y3) = p(18f, 9f); val (x4, y4) = p(12f, 15f)
        c.drawLine(x3, y3, x4, y4, cizgi)
    }

    private fun enterSimgesi(c: Canvas, cx: Float, cy: Float, renk: Int) {
        val p = olcekle(cx, cy, 22f * d)
        cizgi.color = renk
        cizgi.strokeWidth = 2.2f * d
        cizgi.pathEffect = null
        yol.reset()
        p(20f, 5f).let { yol.moveTo(it.first, it.second) }
        p(20f, 12f).let { yol.lineTo(it.first, it.second) }
        p(17f, 15f).let { yol.quadTo(p(20f, 15f).first, p(20f, 15f).second, it.first, it.second) }
        p(5f, 15f).let { yol.lineTo(it.first, it.second) }
        c.drawPath(yol, cizgi)
        yol.reset()
        p(9f, 11f).let { yol.moveTo(it.first, it.second) }
        p(5f, 15f).let { yol.lineTo(it.first, it.second) }
        p(9f, 19f).let { yol.lineTo(it.first, it.second) }
        c.drawPath(yol, cizgi)
    }

    private fun boslukSimgesi(c: Canvas, cx: Float, cy: Float, renk: Int) {
        val p = olcekle(cx, cy, 24f * d)
        cizgi.color = renk
        cizgi.strokeWidth = 2f * d
        yol.reset()
        p(4f, 10f).let { yol.moveTo(it.first, it.second) }
        p(4f, 14f).let { yol.lineTo(it.first, it.second) }
        p(20f, 14f).let { yol.lineTo(it.first, it.second) }
        p(20f, 10f).let { yol.lineTo(it.first, it.second) }
        c.drawPath(yol, cizgi)
    }

    private fun geriAlSimgesi(c: Canvas, cx: Float, cy: Float, renk: Int) {
        val p = olcekle(cx, cy, 16f * d)
        cizgi.color = renk
        cizgi.strokeWidth = 2f * d
        yol.reset()
        p(9f, 14f).let { yol.moveTo(it.first, it.second) }
        p(4f, 9f).let { yol.lineTo(it.first, it.second) }
        p(9f, 4f).let { yol.lineTo(it.first, it.second) }
        c.drawPath(yol, cizgi)
        yol.reset()
        p(4f, 9f).let { yol.moveTo(it.first, it.second) }
        p(14f, 9f).let { yol.lineTo(it.first, it.second) }
        p(14f, 21f).let { yol.quadTo(p(21f, 15f).first, p(21f, 15f).second, it.first, it.second) }
        p(11f, 21f).let { yol.lineTo(it.first, it.second) }
        c.drawPath(yol, cizgi)
    }

    // ---------------------------------------------------------------- Dokunma
    private fun tusBul(x: Float, y: Float): Yerlesim? {
        yerlesim.firstOrNull { it.r.contains(x, y) }?.let { return it }
        // Tuşlar arasındaki boşluklar için en yakın tuşu seç.
        var enIyi: Yerlesim? = null
        var enKisa = Float.MAX_VALUE
        for (k in yerlesim) {
            val dx = max(0f, max(k.r.left - x, x - k.r.right))
            val dy = max(0f, max(k.r.top - y, y - k.r.bottom))
            val m = dx * dx + dy * dy
            if (m < enKisa) { enKisa = m; enIyi = k }
        }
        return if (enKisa < (14f * d) * (14f * d)) enIyi else null
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean {
        val idx = e.actionIndex
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val x = e.getX(idx)
                val y = e.getY(idx)
                if (balonAcik) return true
                // önceki parmağı bitir (hızlı yazım)
                if (basili != null) bitir(iptal = false)
                if (seritYuk > 0 && y < 4f * d + seritYuk + 4f * d) {
                    seritBasili = seritKutulari.firstOrNull { it.first.contains(x, y) }?.first
                    basiliId = e.getPointerId(idx)
                    invalidate()
                    return true
                }
                val k = tusBul(x, y) ?: return true
                basili = k
                basiliId = e.getPointerId(idx)
                uzunBasmaKullanildi = false
                dinleyici?.geriBildirim(k.tus)
                if (k.tus.tur == TusTuru.SIL) {
                    dinleyici?.silBasildi()
                    zamanlayici.postDelayed(silTekrar, 420)
                } else if (k.tus.secenekler.isNotEmpty() || k.tus.tur == TusTuru.BOSLUK) {
                    zamanlayici.postDelayed(uzunBasma, if (k.tus.tur == TusTuru.BOSLUK) 550L else uzunBasmaMs)
                }
                invalidate()
            }
            MotionEvent.ACTION_MOVE -> {
                if (balonAcik) {
                    val i = e.findPointerIndex(basiliId)
                    if (i >= 0) balonSec(e.getX(i))
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                if (e.getPointerId(idx) != basiliId) return true
                val sb = seritBasili
                if (sb != null) {
                    seritBasili = null
                    if (sb.contains(e.getX(idx), e.getY(idx))) {
                        seritKutulari.firstOrNull { it.first == sb }?.second?.invoke()
                    }
                    invalidate()
                    return true
                }
                bitir(iptal = false)
            }
            MotionEvent.ACTION_CANCEL -> bitir(iptal = true)
        }
        return true
    }

    private fun bitir(iptal: Boolean) {
        zamanlayici.removeCallbacks(uzunBasma)
        zamanlayici.removeCallbacks(silTekrar)
        val k = basili
        if (balonAcik) {
            if (!iptal) balonSecenek.getOrNull(balonSecili)?.let { dinleyici?.metin(it, sayfa != Sayfa.HARF) }
            balonKapat()
        } else if (k != null && !iptal && !uzunBasmaKullanildi) {
            tusBirak(k.tus)
        }
        basili = null
        basiliId = -1
        invalidate()
    }

    private fun tusBirak(tus: Tus) {
        when (tus.tur) {
            TusTuru.HARF -> {
                val s = if (sayfa == Sayfa.HARF && shift != Shift.KUCUK) tus.deger.uppercase(Sozluk.TR) else tus.deger
                dinleyici?.metin(s, sayfa == Sayfa.SEMBOL1 || sayfa == Sayfa.SEMBOL2)
            }
            TusTuru.SIL -> Unit
            else -> dinleyici?.ozelTus(tus)
        }
    }

    private fun uzunBasmaTetikle() {
        val k = basili ?: return
        val tus = k.tus
        if (tus.tur == TusTuru.BOSLUK) {
            uzunBasmaKullanildi = true
            dinleyici?.bosluktaUzunBasildi()
            invalidate()
            return
        }
        val buyuk = sayfa == Sayfa.HARF && shift != Shift.KUCUK
        val sec = tus.secenekler.map { if (buyuk) it.uppercase(Sozluk.TR) else it }
        if (sec.isEmpty()) return
        uzunBasmaKullanildi = true
        if (sec.size == 1) {
            dinleyici?.metin(sec[0], sayfa != Sayfa.HARF)
            invalidate()
            return
        }
        balonSecenek = sec
        balonSecili = 0
        balonHucreG = 34f * d
        val pad = 5f * d
        val g = sec.size * balonHucreG + (sec.size - 1) * 2f * d + 2 * pad
        val h = 46f * d + 2 * pad
        var l = k.r.centerX() - balonHucreG / 2 - pad
        l = min(max(4f * d, l), width - g - 4f * d)
        val ust = max(0f, k.r.top - h - 4f * d)
        balonRect.set(l, ust, l + g, ust + h)
        balonAcik = true
        invalidate()
    }

    private fun balonSec(x: Float) {
        val pad = 5f * d
        val i = ((x - balonRect.left - pad) / (balonHucreG + 2f * d)).toInt()
        val yeni = i.coerceIn(0, balonSecenek.size - 1)
        if (yeni != balonSecili) {
            balonSecili = yeni
            invalidate()
        }
    }

    private fun balonKapat() {
        balonAcik = false
        balonSecenek = emptyList()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        zamanlayici.removeCallbacksAndMessages(null)
    }

}
