package com.kb.klavye

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** Öneri şeridindeki bir kutu. */
data class Oneri(val metin: String, val kalin: Boolean = false, val tirnakli: Boolean = false)

/**
 * Klavyenin tamamını (üst şerit + tuşlar + balonlar + paneller) tek bir View üzerinde çizer.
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
        fun shiftKilitle()
        fun aracSecildi(kimlik: String)
        fun kisayolSecildi()
        fun imlecKaydir(adim: Int)
        fun kelimeSil(adet: Int)
        fun panelKapat()
        fun panoYapistir(metin: String)
        fun panoSabitle(metin: String)
        fun panoTemizle()
        fun emojiSecildi(emoji: String, taban: String)
        fun emojiAramaBaslat()
        fun aramaKapat()
        fun panoSil(metin: String)
        fun panoOnizlemeKapat()
        fun ifadeSecildi(ifade: String)
        fun panoAramaBaslat()
        fun panoAyarlari()
        fun modSecildi(mod: String)
        fun boyutKaydet(olcek: Float, altBosluk: Float)
        fun yuzenKonumKaydet(x: Float, y: Float)
        fun tekelTarafDegistir()
    }

    var dinleyici: Dinleyici? = null

    val yogunluk = resources.displayMetrics.density
    /** Yazı boyutu telefonun yazı ölçeğinden bağımsız: tasarımdaki gibi sabit. */
    val yaziYogunlugu = resources.displayMetrics.density
    private val d = yogunluk
    private val sp = yaziYogunlugu
    private val simge = Simgeler(yogunluk)

    init {
        Yazilar.yukle(context)
    }

    // ---- Durum ----
    var tema: Tema = Tema.CAM
        set(v) { field = v; invalidate() }
    var sayfa: Sayfa = Sayfa.HARF
        private set
    var shift: Shift = Shift.KUCUK
        set(v) { if (field != v) { field = v; invalidate() } }
    private var rakamSatiri = false
    var ipuclari = false

    /** Tuşlar arası yatay boşluk (dp); ayarlardan gelir. */
    var tusAra = 4f
        set(v) { field = v; invalidate() }
    var uzunBasmaMs = 400L
    var seritAcik = true
        private set
    var gizli = false
        set(v) { field = v; invalidate() }
    var aracAcik = false
        set(v) { field = v; invalidate() }
    var imlecAcik = true
    var kaydirSilAcik = true

    // ---- Klavye modları ----
    /** "tam" | "tekel" | "yuzen" | "bolunmus" */
    var mod = "tam"
        private set
    var tekelSag = true
        private set
    var olcek = 1f
        private set
    var altBoslukDp = 0f
        private set
    private var yuzenOranX = -1f
    private var yuzenOranY = -1f
    var boyutModu = false
        set(v) { field = v; invalidate() }
    var modSecimAcik = false
        set(v) { field = v; invalidate() }

    /** Klavyenin çizildiği alan (görünüm içinde). Tam modda tüm genişlik. */
    private var kw = 0f
    private var kx = 0f
    private var ky = 0f
    private var kh = 0f
    private val tutamacYuk get() = if (mod == "yuzen") 34f * d else 0f
    val alanG: Float get() = kw
    val alanY: Float get() = icerikTuslar()
    /** Yüzen modda dokunulabilir kart (görünüm koordinatı). */
    val kartRect = RectF()

    // ---- Cam görseli ----
    private var hamGorsel: android.graphics.Bitmap? = null
    private var hazirGorsel: android.graphics.Bitmap? = null

    /** Görselli arka planın alt kenarının ortalama rengi (perde dahil); gezinme çubuğu bununla boyanır. */
    var altRenk = 0
        private set
    var altRenkDegisti: ((Int) -> Unit)? = null
    val gorselVar get() = hamGorsel != null
    private val solmaBoya = Paint()
    private var gorselBulanik = 12
    private var gorselPerde = 30

    fun modAyarla(yeniMod: String, sag: Boolean, yeniOlcek: Float, altDp: Float, ox: Float, oy: Float) {
        mod = yeniMod; tekelSag = sag; olcek = yeniOlcek; altBoslukDp = altDp
        yuzenOranX = ox; yuzenOranY = oy
        requestLayout()
        geometri()
        invalidate()
    }

    fun gorselAyarla(bmp: android.graphics.Bitmap?, bulanik: Int, perde: Int) {
        hamGorsel = bmp; gorselBulanik = bulanik; gorselPerde = perde
        hazirGorsel = null
        invalidate()
    }

    private var oneriler: List<Oneri> = emptyList()
    private var geriAlMetni: String? = null
    private var geriAlDuzeltilmis: String? = null
    private var sonSemboller: List<String> = emptyList()
    private var kisayolMetni: String? = null
    /** Alan boşken şeritte gösterilen hazır ifadeler; ilki (selam) kalın yazılır. */
    var ifadeler: List<String> = emptyList()
        set(v) { field = v; invalidate() }
    var ifadeIlkKalin = false

    /** Son kopyalanan metnin şeritteki önizlemesi; dokununca yapıştırılır. */
    var panoOnizleme: String? = null
        set(v) { field = v; invalidate() }

    /** Emoji araması açıkken arama metni (null: arama kapalı). */
    var aramaMetni: String? = null
        private set
    private var aramaSonuclari: List<String> = emptyList()
    /** Arama kutusu pano için mi açık (değilse emoji araması). */
    private var aramaPano = false

    /** Pano ya da emoji paneli açıksa klavye yerine o çizilir. */
    var panel: Panel? = null
        set(v) { field = v; invalidate() }

    private data class Yerlesim(val tus: Tus, val r: RectF)

    private var yerlesim: List<Yerlesim> = emptyList()
    private var ustAlanYuk = 0f
    private val seritKutulari = ArrayList<Pair<RectF, () -> Unit>>()

    // ---- Dokunma ----
    private val zamanlayici = Handler(Looper.getMainLooper())
    private var basili: Yerlesim? = null
    private var basiliId = -1
    private var basX = 0f
    private var basZaman = 0L
    private var uzunBasmaKullanildi = false
    private var seritBasili: RectF? = null
    private var panelDokunuyor = false

    private var imlecModu = false
    private var sonImlecX = 0f
    private var silKaydirModu = false
    private var silAdet = 0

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
    private val tmp = RectF()
    private var gradyan: LinearGradient? = null
    private var gradyanYuk = -1
    private var gradyanTema: Tema? = null
    private var gradyanUst = -1f

    fun ayarla(yeniSayfa: Sayfa, rakam: Boolean, serit: Boolean) {
        val degisti = yeniSayfa != sayfa || rakam != rakamSatiri || serit != seritAcik
        sayfa = yeniSayfa
        rakamSatiri = rakam
        seritAcik = serit
        if (degisti) {
            balonKapat()
            requestLayout()
            geometri()
            invalidate()
        }
    }

    fun onerileriGoster(liste: List<Oneri>) {
        oneriler = liste
        geriAlMetni = null
        geriAlDuzeltilmis = null
        kisayolMetni = null
        invalidate()
    }

    fun geriAlGoster(orijinal: String, duzeltilmis: String) {
        geriAlMetni = orijinal
        geriAlDuzeltilmis = duzeltilmis
        kisayolMetni = null
        invalidate()
    }

    fun kisayolGoster(metin: String) {
        kisayolMetni = metin
        invalidate()
    }

    fun sonSembolleriGoster(liste: List<String>) {
        sonSemboller = liste
        invalidate()
    }

    fun aramaGoster(metin: String?, sonuclar: List<String>, pano: Boolean = false) {
        val degisti = (metin == null) != (aramaMetni == null)
        aramaMetni = metin
        aramaPano = pano
        aramaSonuclari = sonuclar
        if (degisti) {
            requestLayout()
            geometri()
        }
        invalidate()
    }

    // ---------------------------------------------------------------- Ölçü
    private fun satirYuk(sayisal: Boolean) = (if (sayisal) 54f * d else 46f * d) * olcek
    private fun satirAra(sayisal: Boolean) = if (sayisal) 6f * d else (tusAra * 2f + 1f) * d

    private fun ustAlanHesapla(): Float {
        val sayisal = Duzen.sayisalMi(sayfa)
        ustAlanYuk = when {
            aramaMetni != null -> 92f * d
            seritAcik && !sayisal -> 42f * d
            else -> 0f
        }
        return 4f * d + ustAlanYuk + (if (ustAlanYuk > 0) 10f * d else 4f * d)
    }

    private fun toplamYukseklik(): Int = icerikYuk().toInt()

    /** Şerit + tuşlar (+ yüzen modda tutamaç) yüksekliği. */
    private fun icerikYuk(): Float = icerikTuslar() + tutamacYuk

    private fun icerikTuslar(): Float {
        val sayisal = Duzen.sayisalMi(sayfa)
        val satirlar = Duzen.satirlar(sayfa, rakamSatiri && sayfa == Sayfa.HARF, mod == "bolunmus")
        var h = ustAlanHesapla()
        satirlar.forEachIndexed { i, _ ->
            val rakamS = rakamSatiri && sayfa == Sayfa.HARF && i == 0
            h += if (rakamS) 38f * d else satirYuk(sayisal)
            if (i < satirlar.size - 1) h += satirAra(sayisal)
        }
        h += 14f * d
        return h
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val g = MeasureSpec.getSize(widthMeasureSpec)
        val ust = MeasureSpec.getSize(heightMeasureSpec)
        val y = if (mod == "yuzen") {
            val ekran = resources.displayMetrics.heightPixels
            if (MeasureSpec.getMode(heightMeasureSpec) == MeasureSpec.UNSPECIFIED || ust <= 0) ekran else min(ekran, ust)
        } else (icerikYuk() + altBoslukDp * d).toInt()
        setMeasuredDimension(g, y)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        geometri()
    }

    /** Klavye alanının yerini ve boyunu moda göre hesaplar. */
    private fun geometri() {
        if (width == 0) return
        val g = width.toFloat()
        kh = icerikYuk()
        when (mod) {
            "tekel" -> { kw = g * 0.84f; kx = if (tekelSag) g - kw else 0f; ky = 0f }
            "yuzen" -> {
                kw = min(g * 0.92f, 420f * d)
                kx = if (yuzenOranX < 0) (g - kw) / 2 else (yuzenOranX * g).coerceIn(0f, g - kw)
                val enAlt = max(0f, height - kh)
                ky = if (yuzenOranY < 0) max(0f, enAlt - 72f * d) else (yuzenOranY * height).coerceIn(0f, enAlt)
            }
            else -> { kw = g; kx = 0f; ky = 0f }
        }
        kartRect.set(kx, ky, kx + kw, ky + kh)
        hazirGorsel = null
        yerlestir()
    }

    private fun yerlestir() {
        if (kw <= 0f) return
        val sayisal = Duzen.sayisalMi(sayfa)
        val satirlar = Duzen.satirlar(sayfa, rakamSatiri && sayfa == Sayfa.HARF, mod == "bolunmus")
        val padX = (if (sayisal) 6f else max(2f, min(4f, tusAra))) * d
        val ara = (if (sayisal) 6f else tusAra) * d
        var y = ustAlanHesapla()
        val liste = ArrayList<Yerlesim>()
        satirlar.forEachIndexed { i, satir ->
            val rakamS = rakamSatiri && sayfa == Sayfa.HARF && i == 0
            val yuk = if (rakamS) 38f * d else satirYuk(sayisal)
            val toplamAgirlik = satir.sumOf { it.agirlik.toDouble() }.toFloat()
            val kullanilabilir = kw - 2 * padX - ara * (satir.size - 1)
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

    // ---------------------------------------------------------------- Çizim
    override fun onDraw(canvas: Canvas) {
        if (kw <= 0f) geometri()
        val t = tema
        if (mod == "yuzen") {
            // Kartın gölgesi ve kendisi; dışı saydam.
            boya.style = Paint.Style.FILL
            boya.shader = null
            boya.color = 0x40000000
            canvas.drawRoundRect(kx, ky + 6f * d, kx + kw, ky + kh + 8f * d, 20f * d, 20f * d, boya)
            canvas.save()
            yol.reset()
            yol.addRoundRect(kartRect, 20f * d, 20f * d, android.graphics.Path.Direction.CW)
            canvas.clipPath(yol)
            arkaplanCiz(canvas, kartRect)
            // Tutamaç
            boya.color = t.ipucu
            canvas.drawRoundRect(kx + kw / 2 - 26f * d, ky + 14f * d, kx + kw / 2 + 26f * d, ky + 19f * d, 3f * d, 3f * d, boya)
            val tam = RectF(kx + kw - 40f * d, ky, kx + kw - 4f * d, ky + 34f * d)
            simge.tamEkran(canvas, tam.centerX(), tam.centerY(), 16f * d, t.serit)
            canvas.translate(kx, ky + tutamacYuk)
            icerikCiz(canvas)
            canvas.restore()
            return
        }
        arkaplanCiz(canvas, RectF(0f, 0f, width.toFloat(), height.toFloat()))
        if (mod == "tekel") tekelYanCiz(canvas)
        canvas.save()
        canvas.translate(kx, 0f)
        icerikCiz(canvas)
        if (boyutModu) boyutCiz(canvas)
        canvas.restore()
    }

    private val yol = android.graphics.Path()

    private fun arkaplanCiz(canvas: Canvas, r: RectF) {
        val t = tema
        boya.style = Paint.Style.FILL
        if (t.gorselli) {
            val ham = hamGorsel
            if (ham != null) {
                var hg = hazirGorsel
                val perdeRengi = if (t.kimlik == "camkoyu") android.graphics.Color.rgb(6, 18, 26) else android.graphics.Color.rgb(240, 244, 246)
                val a = (gorselPerde.coerceIn(0, 90) * 255 / 100)
                if (hg == null) {
                    hg = gorselHazirla(ham, r.width(), r.height()); hazirGorsel = hg
                    val yeni = altKenarRengi(hg, perdeRengi, a)
                    if (yeni != altRenk) { altRenk = yeni; post { altRenkDegisti?.invoke(yeni) } }
                }
                canvas.drawBitmap(hg, null, r, gorselBoya)
                boya.color = (perdeRengi and 0x00FFFFFF) or (a shl 24)
                canvas.drawRect(r, boya)
                // Alt kenarı gezinme çubuğunun düz rengine yumuşakça bağla; arada çizgi görünmesin.
                if (mod != "yuzen" && altRenk != 0) {
                    val solma = 22f * d
                    solmaBoya.shader = LinearGradient(0f, r.bottom - solma, 0f, r.bottom,
                        altRenk and 0x00FFFFFF, altRenk, Shader.TileMode.CLAMP)
                    canvas.drawRect(r.left, r.bottom - solma, r.right, r.bottom, solmaBoya)
                }
                return
            }
            if (gradyanYuk != r.height().toInt() || gradyanTema !== t || gradyanUst != r.top) {
                gradyanUst = r.top
                gradyan = LinearGradient(0f, r.top, 0f, r.bottom, t.gradUst, t.gradAlt, Shader.TileMode.CLAMP)
                gradyanYuk = r.height().toInt()
                gradyanTema = t
            }
            boya.shader = gradyan
            canvas.drawRect(r, boya)
            boya.shader = null
        } else {
            boya.color = t.zemin
            canvas.drawRect(r, boya)
        }
    }

    private val gorselBoya = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)

    /** Bulanık görselin en alt şeridinin ortalaması, üstüne perde rengi karıştırılmış hâli. */
    private fun altKenarRengi(b: android.graphics.Bitmap, perde: Int, alfa: Int): Int {
        val satir = max(1, b.height / 16)
        val px = IntArray(b.width * satir)
        b.getPixels(px, 0, b.width, 0, b.height - satir, b.width, satir)
        var r = 0L; var g = 0L; var m = 0L
        for (c in px) { r += (c shr 16) and 0xFF; g += (c shr 8) and 0xFF; m += c and 0xFF }
        val n = px.size.coerceAtLeast(1)
        val o = alfa / 255f
        fun kat(x: Long, p: Int) = ((x / n) * (1 - o) + p * o).toInt().coerceIn(0, 255)
        return android.graphics.Color.rgb(
            kat(r, (perde shr 16) and 0xFF), kat(g, (perde shr 8) and 0xFF), kat(m, perde and 0xFF))
    }

    /** Görseli alana göre ortadan kırpar; küçültüp büyüterek bulanıklaştırır. */
    private fun gorselHazirla(ham: android.graphics.Bitmap, g: Float, y: Float): android.graphics.Bitmap {
        val oran = g / max(1f, y)
        val gw: Int
        val gh: Int
        if (ham.width.toFloat() / ham.height > oran) { gh = ham.height; gw = (gh * oran).toInt().coerceAtLeast(1) }
        else { gw = ham.width; gh = (gw / oran).toInt().coerceAtLeast(1) }
        val kirp = android.graphics.Bitmap.createBitmap(ham, (ham.width - gw) / 2, (ham.height - gh) / 2, gw, gh)
        // Görseli makul bir boyuta indir (ekranın ~1/3'ü), sonra gerçek bulanıklaştırma uygula.
        // Küçük bulanık resim büyütülünce yumuşak görünür; piksel piksel olmaz.
        val hedefG = (g / 3f).toInt().coerceIn(32, 600)
        val hedefY = (y / 3f).toInt().coerceIn(32, 600)
        val kucuk = android.graphics.Bitmap.createScaledBitmap(kirp, hedefG, hedefY, true)
        val yaricap = (gorselBulanik.coerceIn(0, 30) * 0.6f).toInt()
        return if (yaricap > 0) Bulaniklastir.uygula(kucuk, yaricap) else kucuk
    }

    private fun tekelYanCiz(canvas: Canvas) {
        val t = tema
        val yanX = if (tekelSag) 0f else kw
        val yanG = width - kw
        val cx = yanX + yanG / 2
        val ust = kh * 0.3f
        listOf(ust, kh * 0.62f).forEachIndexed { i, cy ->
            boya.style = Paint.Style.FILL
            boya.color = t.ozel
            canvas.drawCircle(cx, cy, 22f * d, boya)
            if (i == 0) simge.ok(canvas, cx, cy, 20f * d, t.ozelYazi, sola = tekelSag)
            else simge.tamEkran(canvas, cx, cy, 20f * d, t.ozelYazi)
        }
    }

    private fun boyutCiz(canvas: Canvas) {
        val t = tema
        val alt = icerikTuslar()
        cizgi.color = t.vurgu
        cizgi.strokeWidth = 2f * d
        cizgi.pathEffect = DashPathEffect(floatArrayOf(8f * d, 6f * d), 0f)
        canvas.drawRect(1f * d, 1f * d, kw - 1f * d, alt - 1f * d, cizgi)
        cizgi.pathEffect = null
        boya.style = Paint.Style.FILL
        boya.color = t.vurgu
        canvas.drawRoundRect(kw / 2 - 30f * d, 0f, kw / 2 + 30f * d, 12f * d, 6f * d, 6f * d, boya)
        canvas.drawRoundRect(kw / 2 - 30f * d, alt - 12f * d, kw / 2 + 30f * d, alt, 6f * d, 6f * d, boya)
    }

    private fun icerikCiz(canvas: Canvas) {
        val p = panel
        if (p != null) {
            p.ciz(canvas)
            return
        }
        seritKutulari.clear()
        if (aramaMetni != null) aramaUstCiz(canvas) else if (ustAlanYuk > 0) seritCiz(canvas)
        val r = 7f * d
        for (y in yerlesim) if (y.tus.tur != TusTuru.ARALIK) tusCiz(canvas, y, r)
        if (balonAcik) balonCiz(canvas)
        if (silKaydirModu) silKaydirCiz(canvas)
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

    private fun aramaUstCiz(canvas: Canvas) {
        val t = tema
        val alan = RectF(8f * d, 8f * d, kw - 56f * d, 42f * d)
        boya.style = Paint.Style.FILL
        boya.color = t.tus
        canvas.drawRoundRect(alan, 17f * d, 17f * d, boya)
        simge.ara(canvas, alan.left + 20f * d, alan.centerY(), 16f * d, t.ipucu)
        yaziBoya.textAlign = Paint.Align.LEFT
        yaziBoya.textSize = 15f * sp
        yaziBoya.color = t.yazi
        val metin = aramaMetni ?: ""
        canvas.drawText(if (metin.isEmpty()) (if (aramaPano) "Panoda ara" else "Emoji ara") else metin, alan.left + 36f * d, alan.centerY() + 5f * d, yaziBoya)
        if (metin.isNotEmpty()) {
            val x = alan.left + 36f * d + yaziBoya.measureText(metin) + 2f * d
            boya.color = t.vurgu
            canvas.drawRect(x, alan.centerY() - 10f * d, x + 2f * d, alan.centerY() + 10f * d, boya)
        }
        yaziBoya.textAlign = Paint.Align.CENTER
        val kapat = RectF(kw - 50f * d, 4f * d, kw - 6f * d, 46f * d)
        simge.kapat(canvas, kapat.centerX(), kapat.centerY(), 20f * d, t.serit)
        kutuEkle(kapat) { dinleyici?.aramaKapat() }
        // Sonuçlar
        val ust = 50f * d
        val n = 8
        val g = (kw - 8f * d) / n
        yaziBoya.textSize = 24f * sp
        if (aramaSonuclari.isEmpty() && metin.isNotEmpty()) {
            yaziBoya.textSize = 14f * sp
            yaziBoya.color = t.ipucu
            canvas.drawText("Sonuç yok", kw / 2f, ust + 26f * d, yaziBoya)
        }
        if (aramaPano) {
            // Pano sonuçları: yan yana en fazla üç metin kartı; dokununca yapıştırılır.
            val adet = min(3, aramaSonuclari.size)
            val pg = (kw - 8f * d - (adet - 1) * 6f * d) / max(1, adet)
            aramaSonuclari.take(adet).forEachIndexed { i, e ->
                val k = RectF(4f * d + i * (pg + 6f * d), ust + 2f * d, 4f * d + i * (pg + 6f * d) + pg, ust + 40f * d)
                boya.color = if (seritBasili == k) t.basili else t.tus
                canvas.drawRoundRect(k, 10f * d, 10f * d, boya)
                yaziBoya.textAlign = Paint.Align.LEFT
                yaziBoya.color = t.yazi
                yaziBoya.textSize = 14f * sp
                var s = e.replace('\n', ' ').trim()
                val sigacak = k.width() - 20f * d
                if (yaziBoya.measureText(s) > sigacak) {
                    while (s.length > 1 && yaziBoya.measureText("$s…") > sigacak) s = s.dropLast(1)
                    s = "$s…"
                }
                canvas.drawText(s, k.left + 10f * d, k.centerY() + 5f * d, yaziBoya)
                yaziBoya.textAlign = Paint.Align.CENTER
                kutuEkle(k) { dinleyici?.panoYapistir(e) }
            }
            return
        }
        aramaSonuclari.take(n).forEachIndexed { i, e ->
            val k = RectF(4f * d + i * g, ust, 4f * d + (i + 1) * g, ust + 42f * d)
            if (seritBasili == k) {
                boya.color = t.basili; canvas.drawRoundRect(k, 8f * d, 8f * d, boya)
            }
            yaziBoya.color = 0xFF000000.toInt()
            yaziBoya.textSize = 24f * sp
            yaziBoya.typeface = Typeface.DEFAULT
            canvas.drawText(e, k.centerX(), k.centerY() + 8f * d, yaziBoya)
            yaziBoya.typeface = Yazilar.normal
            kutuEkle(k) { dinleyici?.emojiSecildi(e, e) }
        }
    }

    private fun seritCiz(canvas: Canvas) {
        val t = tema
        val ust = 4f * d
        val alt = ust + ustAlanYuk
        val orta = (ust + alt) / 2
        yaziBoya.color = t.serit
        yaziBoya.typeface = Yazilar.normal

        val geriAl = geriAlMetni
        if (geriAl != null) {
            yaziBoya.textSize = 15f * sp
            val genislik = yaziBoya.measureText(geriAl) + 46f * d
            val kutu = RectF(8f * d, orta - 16f * d, 8f * d + genislik, orta + 16f * d)
            cizgi.color = t.ipucu
            cizgi.strokeWidth = 1.2f * d
            cizgi.pathEffect = DashPathEffect(floatArrayOf(5f * d, 4f * d), 0f)
            canvas.drawRoundRect(kutu, 16f * d, 16f * d, cizgi)
            cizgi.pathEffect = null
            simge.geriAl(canvas, kutu.left + 18f * d, orta, 16f * d, t.serit)
            yaziBoya.textAlign = Paint.Align.LEFT
            canvas.drawText(geriAl, kutu.left + 32f * d, orta + yaziBoya.textSize * 0.35f, yaziBoya)
            yaziBoya.textAlign = Paint.Align.CENTER
            kutuEkle(kutu) { dinleyici?.geriAlSecildi() }
            yaziBoya.textSize = 16f * sp
            yaziBoya.typeface = Yazilar.kalin
            canvas.drawText(geriAlDuzeltilmis ?: "", (kutu.right + kw) / 2, orta + yaziBoya.textSize * 0.35f, yaziBoya)
            yaziBoya.typeface = Yazilar.normal
            return
        }

        if (sayfa != Sayfa.HARF) {
            if (sonSemboller.isEmpty()) return
            yaziBoya.textSize = 12f * sp
            yaziBoya.color = t.ipucu
            yaziBoya.typeface = Yazilar.kalin
            yaziBoya.textAlign = Paint.Align.LEFT
            canvas.drawText("Son", 10f * d, orta + 4f * d, yaziBoya)
            yaziBoya.textAlign = Paint.Align.CENTER
            yaziBoya.typeface = Yazilar.normal
            val bas = 44f * d
            val g = (kw - bas - 4f * d) / 8f
            yaziBoya.color = t.serit
            yaziBoya.textSize = 18f * sp
            sonSemboller.take(8).forEachIndexed { i, s ->
                val kutu = RectF(bas + i * g, ust, bas + (i + 1) * g, alt)
                if (seritBasili == kutu) {
                    boya.style = Paint.Style.FILL
                    boya.color = t.basili; canvas.drawRoundRect(kutu, 8f * d, 8f * d, boya)
                }
                canvas.drawText(s, kutu.centerX(), orta + 6f * d, yaziBoya)
                kutuEkle(kutu) { dinleyici?.metin(s, true) }
            }
            return
        }

        if (boyutModu) {
            yaziBoya.textAlign = Paint.Align.LEFT
            yaziBoya.textSize = 13f * sp
            yaziBoya.color = t.serit
            canvas.drawText("Tutamaçları sürükleyin", 10f * d, orta + 5f * d, yaziBoya)
            yaziBoya.textAlign = Paint.Align.CENTER
            val tamam = RectF(kw - 92f * d, orta - 16f * d, kw - 8f * d, orta + 16f * d)
            val sifirla = RectF(tamam.left - 92f * d, orta - 16f * d, tamam.left - 8f * d, orta + 16f * d)
            boya.style = Paint.Style.FILL
            boya.color = t.ozel
            canvas.drawRoundRect(sifirla, 16f * d, 16f * d, boya)
            boya.color = t.vurgu
            canvas.drawRoundRect(tamam, 16f * d, 16f * d, boya)
            yaziBoya.textSize = 14f * sp
            yaziBoya.typeface = Yazilar.kalin
            yaziBoya.color = t.ozelYazi
            canvas.drawText("Sıfırla", sifirla.centerX(), orta + 5f * d, yaziBoya)
            yaziBoya.color = t.vurguYazi
            canvas.drawText("Tamam", tamam.centerX(), orta + 5f * d, yaziBoya)
            yaziBoya.typeface = Yazilar.normal
            kutuEkle(sifirla) { olcek = 1f; altBoslukDp = 0f; requestLayout(); geometri(); invalidate(); dinleyici?.boyutKaydet(1f, 0f) }
            kutuEkle(tamam) { boyutModu = false; dinleyici?.boyutKaydet(olcek, altBoslukDp) }
            return
        }
        if (modSecimAcik) {
            val modlar = listOf("tam" to "Tam", "tekel" to "Tek el", "yuzen" to "Yüzen", "bolunmus" to "Bölünmüş", "boyut" to "Boyut")
            val kapat = RectF(4f * d, ust, 40f * d, alt)
            simge.kapat(canvas, kapat.centerX(), orta, 18f * d, t.serit)
            kutuEkle(kapat) { modSecimAcik = false }
            val bas = 44f * d
            val g = (kw - bas - 4f * d) / modlar.size
            modlar.forEachIndexed { i, (id, ad) ->
                val k = RectF(bas + i * g + 2f * d, orta - 15f * d, bas + (i + 1) * g - 2f * d, orta + 15f * d)
                val secili = id == mod
                boya.style = Paint.Style.FILL
                boya.color = if (secili) t.vurgu else t.ozel
                canvas.drawRoundRect(k, 15f * d, 15f * d, boya)
                yaziBoya.color = if (secili) t.vurguYazi else t.ozelYazi
                yaziBoya.textSize = 12.5f * sp
                yaziBoya.typeface = if (secili) Yazilar.kalin else Yazilar.normal
                canvas.drawText(sigdir(ad, k.width() - 6f * d), k.centerX(), orta + 4.5f * d, yaziBoya)
                yaziBoya.typeface = Yazilar.normal
                kutuEkle(k) { dinleyici?.modSecildi(id) }
            }
            return
        }
        if (aracAcik) {
            aracCubuguCiz(canvas, ust, alt, orta)
            return
        }

        // Sol düğme: araç çubuğu (gizli modda maske etiketi)
        val solG: Float
        if (gizli) {
            yaziBoya.textSize = 13f * sp
            yaziBoya.typeface = Yazilar.kalin
            val g = yaziBoya.measureText("Gizli") + 36f * d
            val kutu = RectF(6f * d, orta - 14f * d, 6f * d + g, orta + 14f * d)
            boya.style = Paint.Style.FILL
            boya.color = t.vurgu
            canvas.drawRoundRect(kutu, 14f * d, 14f * d, boya)
            simge.maske(canvas, kutu.left + 15f * d, orta, 16f * d, t.vurguYazi)
            yaziBoya.color = t.vurguYazi
            yaziBoya.textAlign = Paint.Align.LEFT
            canvas.drawText("Gizli", kutu.left + 27f * d, orta + 5f * d, yaziBoya)
            yaziBoya.textAlign = Paint.Align.CENTER
            yaziBoya.typeface = Yazilar.normal
            kutuEkle(RectF(kutu.left, ust, kutu.right, alt)) { dinleyici?.aracSecildi("ac") }
            solG = kutu.right + 4f * d
        } else {
            val kutu = RectF(4f * d, ust, 48f * d, alt)
            if (seritBasili == kutu) {
                boya.style = Paint.Style.FILL
                boya.color = t.basili; canvas.drawRoundRect(kutu, 8f * d, 8f * d, boya)
            }
            simge.arti(canvas, kutu.centerX(), orta, 22f * d, t.serit)
            boya.style = Paint.Style.FILL
            boya.color = t.ayrac
            canvas.drawRect(kutu.right, orta - 12f * d, kutu.right + max(1f, d), orta + 12f * d, boya)
            kutuEkle(kutu) { dinleyici?.aracSecildi("ac") }
            solG = kutu.right + 2f * d
        }

        val kisa = kisayolMetni
        if (kisa != null) {
            val kutu = RectF(solG + 4f * d, orta - 16f * d, kw - 8f * d, orta + 16f * d)
            boya.style = Paint.Style.FILL
            boya.color = t.tus
            canvas.drawRoundRect(kutu, 16f * d, 16f * d, boya)
            simge.simsek(canvas, kutu.left + 18f * d, orta, 16f * d, t.vurgu, dolu = true)
            yaziBoya.textAlign = Paint.Align.LEFT
            yaziBoya.textSize = 15f * sp
            yaziBoya.color = t.yazi
            canvas.drawText(sigdir(kisa.replace('\n', ' '), kutu.width() - 44f * d), kutu.left + 32f * d, orta + 5f * d, yaziBoya)
            yaziBoya.textAlign = Paint.Align.CENTER
            kutuEkle(kutu) { dinleyici?.kisayolSecildi() }
            return
        }

        val onizleme = panoOnizleme
        if (oneriler.isEmpty() && onizleme != null) {
            val kapat = RectF(kw - 44f * d, ust, kw - 4f * d, alt)
            val kutu = RectF(solG + 4f * d, orta - 16f * d, kapat.left - 2f * d, orta + 16f * d)
            boya.style = Paint.Style.FILL
            boya.color = if (seritBasili == kutu) t.basili else t.tus
            canvas.drawRoundRect(kutu, 16f * d, 16f * d, boya)
            simge.pano(canvas, kutu.left + 18f * d, orta, 17f * d, t.yazi)
            yaziBoya.textAlign = Paint.Align.LEFT
            yaziBoya.textSize = 15f * sp
            yaziBoya.color = t.yazi
            canvas.drawText(sigdir(onizleme.replace('\n', ' ').trim(), kutu.width() - 44f * d), kutu.left + 34f * d, orta + 5f * d, yaziBoya)
            yaziBoya.textAlign = Paint.Align.CENTER
            simge.kapat(canvas, kapat.centerX(), orta, 18f * d, t.ipucu)
            kutuEkle(kutu) { dinleyici?.panoYapistir(onizleme) }
            kutuEkle(kapat) { dinleyici?.panoOnizlemeKapat() }
            return
        }
        if (oneriler.isEmpty() && ifadeler.isNotEmpty()) {
            yaziBoya.textSize = 15f * sp
            yaziBoya.textAlign = Paint.Align.CENTER
            var x = solG + 6f * d
            ifadeler.forEachIndexed { i, ifade ->
                val kalin = i == 0 && ifadeIlkKalin
                yaziBoya.typeface = if (kalin) Yazilar.kalin else Yazilar.normal
                val g = yaziBoya.measureText(ifade) + 28f * d
                if (x + g > kw - 6f * d) return@forEachIndexed
                val kutu = RectF(x, orta - 16f * d, x + g, orta + 16f * d)
                boya.style = Paint.Style.FILL
                boya.color = if (seritBasili == kutu) t.basili else t.tus
                canvas.drawRoundRect(kutu, 16f * d, 16f * d, boya)
                yaziBoya.color = t.yazi
                canvas.drawText(ifade, kutu.centerX(), orta + 5f * d, yaziBoya)
                kutuEkle(kutu) { dinleyici?.ifadeSecildi(ifade) }
                x += g + 6f * d
            }
            yaziBoya.typeface = Yazilar.normal
            return
        }
        if (oneriler.isEmpty()) return
        val n = oneriler.size
        val bas = solG
        val g = (kw - bas - 4f * d) / n
        oneriler.forEachIndexed { i, o ->
            val kutu = RectF(bas + i * g, ust, bas + (i + 1) * g, alt)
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
            yaziBoya.typeface = if (o.kalin) Yazilar.kalin else Yazilar.normal
            val goster = sigdir(if (o.tirnakli) "«${o.metin}»" else o.metin, kutu.width() - 12f * d)
            canvas.drawText(goster, kutu.centerX(), orta + yaziBoya.textSize * 0.35f, yaziBoya)
            kutuEkle(kutu) { dinleyici?.oneriSecildi(o) }
        }
        yaziBoya.typeface = Yazilar.normal
    }

    private fun aracCubuguCiz(canvas: Canvas, ust: Float, alt: Float, orta: Float) {
        val t = tema
        val araclar = listOf("kapat", "pano", "kisayol", "gizli", "mod", "tema", "ayarlar")
        val g = (kw - 8f * d) / araclar.size
        araclar.forEachIndexed { i, a ->
            val kutu = RectF(4f * d + i * g, ust + 3f * d, 4f * d + (i + 1) * g, alt - 3f * d)
            val etkin = a == "gizli" && gizli
            boya.style = Paint.Style.FILL
            if (etkin) {
                boya.color = t.vurgu
                canvas.drawRoundRect(kutu, 10f * d, 10f * d, boya)
            } else if (seritBasili == kutu) {
                boya.color = t.basili
                canvas.drawRoundRect(kutu, 10f * d, 10f * d, boya)
            }
            val renk = if (etkin) t.vurguYazi else t.serit
            val cx = kutu.centerX()
            val s = 21f * d
            simge.incelik = 1f
            when (a) {
                "kapat" -> simge.kapat(canvas, cx, orta, s, renk)
                "pano" -> simge.pano(canvas, cx, orta, s, renk)
                "kisayol" -> simge.simsek(canvas, cx, orta, s, renk)
                "gizli" -> simge.maske(canvas, cx, orta, s, renk)
                "mod" -> simge.klavyeModu(canvas, cx, orta, s, renk)
                "tema" -> simge.tema(canvas, cx, orta, s, renk)
                "ayarlar" -> simge.ayarlar(canvas, cx, orta, s, renk)
            }
            simge.incelik = 1f
            if (i == 0) {
                boya.color = t.ayrac
                canvas.drawRect(kutu.right, orta - 9f * d, kutu.right + max(1f, 0.6f * d), orta + 9f * d, boya)
            }
            kutuEkle(kutu) { dinleyici?.aracSecildi(a) }
        }
    }

    private fun tusCiz(canvas: Canvas, y: Yerlesim, r: Float) {
        val t = tema
        val tus = y.tus
        val rect = y.r
        val ozelMi = tus.tur == TusTuru.SHIFT || tus.tur == TusTuru.SIL || tus.tur == TusTuru.SAYFA ||
            tus.tur == TusTuru.EMOJI ||
            (Duzen.sayisalMi(sayfa) && (tus.tur == TusTuru.BOSLUK || tus.agirlik < 1f))
        val imlecBosluk = imlecModu && tus.tur == TusTuru.BOSLUK
        val zemin = when {
            imlecBosluk -> t.vurgu
            tus.tur == TusTuru.ENTER -> t.vurgu
            tus.tur == TusTuru.SHIFT && shift == Shift.KILIT -> t.vurgu
            tus.tur == TusTuru.SHIFT && shift == Shift.TEK -> t.tus
            ozelMi -> t.ozel
            else -> t.tus
        }
        val yazi = when {
            imlecBosluk -> t.vurguYazi
            tus.tur == TusTuru.ENTER -> t.vurguYazi
            tus.tur == TusTuru.SHIFT && shift == Shift.KILIT -> t.vurguYazi
            tus.tur == TusTuru.SHIFT && shift == Shift.TEK -> if (t.gorselli || t.vurgu == t.tus) t.yazi else t.vurgu
            ozelMi -> t.ozelYazi
            else -> t.yazi
        }
        val soluk = imlecModu && !imlecBosluk
        val saveSay = if (soluk) canvas.saveLayerAlpha(rect.left - 2f * d, rect.top - 2f * d, rect.right + 2f * d, rect.bottom + 4f * d, 80) else -1

        boya.style = Paint.Style.FILL
        boya.color = t.golge
        tmp.set(rect.left, rect.top + 1.5f * d, rect.right, rect.bottom + 1.5f * d)
        canvas.drawRoundRect(tmp, r, r, boya)
        boya.color = zemin
        canvas.drawRoundRect(rect, r, r, boya)
        if (t.camKenar != 0) {
            cizgi.color = t.camKenar
            cizgi.strokeWidth = max(1f, d)
            cizgi.pathEffect = null
            tmp.set(rect.left + 0.5f * d, rect.top + 0.5f * d, rect.right - 0.5f * d, rect.bottom - 0.5f * d)
            canvas.drawRoundRect(tmp, r, r, cizgi)
        }
        if (basili?.tus === tus && basili?.r === rect && !imlecModu) {
            boya.color = t.basili
            canvas.drawRoundRect(rect, r, r, boya)
        }

        val cx = rect.centerX()
        val cy = rect.centerY()
        when (tus.tur) {
            TusTuru.SHIFT -> simge.shift(canvas, cx, cy, 22f * d, yazi, shift != Shift.KUCUK, shift == Shift.KILIT)
            TusTuru.SIL -> simge.sil(canvas, cx, cy, 24f * d, yazi)
            TusTuru.ENTER -> simge.enter(canvas, cx, cy, 22f * d, yazi)
            TusTuru.EMOJI -> simge.emoji(canvas, cx, cy, 22f * d, yazi)
            TusTuru.BOSLUK -> {
                yaziBoya.color = yazi
                yaziBoya.textSize = 14f * sp
                when {
                    imlecBosluk -> {
                        yaziBoya.typeface = Yazilar.kalin
                        canvas.drawText("‹   İmleç   ›", cx, cy + 5f * d, yaziBoya)
                        yaziBoya.typeface = Yazilar.normal
                    }
                    Duzen.sayisalMi(sayfa) -> simge.bosluk(canvas, cx, cy, 24f * d, yazi)
                    gizli -> {
                        yaziBoya.typeface = Yazilar.kalin
                        val g = yaziBoya.measureText("Gizli")
                        simge.maske(canvas, cx - g / 2 - 6f * d, cy, 17f * d, yazi)
                        canvas.drawText("Gizli", cx + 10f * d, cy + 5f * d, yaziBoya)
                        yaziBoya.typeface = Yazilar.normal
                    }
                    else -> canvas.drawText(tus.etiket, cx, cy + yaziBoya.textSize * 0.35f, yaziBoya)
                }
            }
            else -> {
                val etiket = gosterilecek(tus)
                yaziBoya.color = yazi
                yaziBoya.typeface = Yazilar.normal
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
                    yaziBoya.typeface = Yazilar.kalin
                    canvas.drawText(tus.alt, cx, cy + 16f * d, yaziBoya)
                    yaziBoya.typeface = Yazilar.normal
                } else {
                    canvas.drawText(etiket, cx, cy + yaziBoya.textSize * 0.36f, yaziBoya)
                }
                val noktalama = tus.etiket == "," || tus.etiket == "."
                if (tus.ipucu.isNotEmpty() && (noktalama || (ipuclari && sayfa == Sayfa.HARF))) {
                    yaziBoya.textSize = (if (noktalama) 15f else 10f) * sp
                    // Virgül/nokta ipucu: daha büyük ama solgun, ana karakterle yarışmasın.
                    yaziBoya.color = if (noktalama) (t.ipucu and 0x00FFFFFF) or ((android.graphics.Color.alpha(t.ipucu) * 0.55f).toInt() shl 24) else t.ipucu
                    yaziBoya.textAlign = Paint.Align.RIGHT
                    canvas.drawText(tus.ipucu, rect.right - (if (noktalama) 5f else 4f) * d, rect.top + (if (noktalama) 15f else 11f) * d, yaziBoya)
                    yaziBoya.textAlign = Paint.Align.CENTER
                }
            }
        }
        if (saveSay >= 0) canvas.restoreToCount(saveSay)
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
                yaziBoya.color = if (t.kimlik == "camkoyu") 0xFFFFFFFF.toInt() else t.yazi
            }
            yaziBoya.textSize = 21f * sp
            yaziBoya.typeface = Yazilar.normal
            canvas.drawText(s, tmp.centerX(), tmp.centerY() + 7f * d, yaziBoya)
        }
    }

    private fun silKaydirCiz(canvas: Canvas) {
        val t = tema
        val metin = when {
            silAdet <= 0 -> "Silmek için sola kaydırın"
            silAdet == 1 -> "← Son kelime silinecek"
            else -> "← $silAdet kelime silinecek"
        }
        yaziBoya.textSize = 14f * sp
        yaziBoya.typeface = Yazilar.kalin
        val g = yaziBoya.measureText(metin) + 28f * d
        val ust = ustAlanYuk + 14f * d
        tmp.set((kw - g) / 2, ust, (kw + g) / 2, ust + 34f * d)
        boya.style = Paint.Style.FILL
        boya.color = t.vurgu
        canvas.drawRoundRect(tmp, 17f * d, 17f * d, boya)
        yaziBoya.color = t.vurguYazi
        canvas.drawText(metin, tmp.centerX(), tmp.centerY() + 5f * d, yaziBoya)
        yaziBoya.typeface = Yazilar.normal
    }

    // ---------------------------------------------------------------- Dokunma
    private fun tusBul(x: Float, y: Float): Yerlesim? {
        yerlesim.firstOrNull { it.tus.tur != TusTuru.ARALIK && it.r.contains(x, y) }?.let { return it }
        var enIyi: Yerlesim? = null
        var enKisa = Float.MAX_VALUE
        for (k in yerlesim) {
            if (k.tus.tur == TusTuru.ARALIK) continue
            val dx = max(0f, max(k.r.left - x, x - k.r.right))
            val dy = max(0f, max(k.r.top - y, y - k.r.bottom))
            val m = dx * dx + dy * dy
            if (m < enKisa) { enKisa = m; enIyi = k }
        }
        return if (enKisa < (14f * d) * (14f * d)) enIyi else null
    }

    // Yüzen/tek el/boyut modlarının dokunma durumu
    private var surukleme = 0 // 0 yok, 1 yüzen kart, 2 boyut-üst, 3 boyut-alt, 4 tek el düğmesi
    private var surBasX = 0f
    private var surBasY = 0f
    private var surBasA = 0f
    private var surBasB = 0f
    private var surTasindi = false

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean {
        val x = e.x
        val y = e.y
        if (e.actionMasked == MotionEvent.ACTION_DOWN) {
            surukleme = 0
            surTasindi = false
            if (mod == "yuzen" && x in kx..(kx + kw) && y in ky..(ky + tutamacYuk)) {
                surukleme = 1; surBasX = x; surBasY = y; surBasA = kx; surBasB = ky
            } else if (mod == "tekel" && (x < kx || x > kx + kw)) {
                surukleme = 4; surBasY = y
            } else if (boyutModu && panel == null) {
                val ly = y - ky - tutamacYuk
                val alt = icerikTuslar()
                if (abs(ly) < 22f * d && abs(x - kx - kw / 2) < 70f * d) { surukleme = 2; surBasY = y; surBasA = olcek }
                else if (abs(ly - alt) < 22f * d && abs(x - kx - kw / 2) < 70f * d) { surukleme = 3; surBasY = y; surBasA = altBoslukDp }
            }
        }
        if (surukleme != 0) {
            when (e.actionMasked) {
                MotionEvent.ACTION_MOVE -> {
                    if (abs(x - surBasX) > 6f * d || abs(y - surBasY) > 6f * d) surTasindi = true
                    when (surukleme) {
                        1 -> {
                            kx = (surBasA + x - surBasX).coerceIn(0f, max(0f, width - kw))
                            ky = (surBasB + y - surBasY).coerceIn(0f, max(0f, height - kh))
                            kartRect.set(kx, ky, kx + kw, ky + kh)
                            invalidate()
                            // Dokunulabilir alanı (pencere iç kenarları) taşınan karta göre güncelle.
                            val simdi = e.eventTime
                            if (simdi - sonDuzen > 60) { sonDuzen = simdi; requestLayout() }
                        }
                        2 -> {
                            val tuslar = 4 * 46f * d
                            olcek = (surBasA + (surBasY - y) / tuslar).coerceIn(0.75f, 1.4f)
                            requestLayout(); geometri(); invalidate()
                        }
                        3 -> {
                            altBoslukDp = (surBasA + (surBasY - y) / d).coerceIn(0f, 120f)
                            requestLayout(); invalidate()
                        }
                    }
                }
                MotionEvent.ACTION_UP -> {
                    when (surukleme) {
                        1 -> {
                            if (!surTasindi && x > kx + kw - 44f * d) dinleyici?.modSecildi("tam")
                            else {
                                yuzenKonumunuKaydet()
                            }
                        }
                        2, 3 -> dinleyici?.boyutKaydet(olcek, altBoslukDp)
                        4 -> if (y < kh * 0.46f) dinleyici?.tekelTarafDegistir() else dinleyici?.modSecildi("tam")
                    }
                    surukleme = 0
                }
                MotionEvent.ACTION_CANCEL -> {
                    if (surukleme == 1) yuzenKonumunuKaydet()
                    surukleme = 0
                }
            }
            return true
        }
        val ox = kx
        val oy = ky + tutamacYuk
        e.offsetLocation(-ox, -oy)
        val sonuc = icerikDokun(e)
        e.offsetLocation(ox, oy)
        return sonuc
    }

    private var sonDuzen = 0L

    private fun yuzenKonumunuKaydet() {
        yuzenOranX = kx / max(1f, width.toFloat())
        yuzenOranY = ky / max(1f, height.toFloat())
        dinleyici?.yuzenKonumKaydet(yuzenOranX, yuzenOranY)
        requestLayout()
        invalidate()
    }

    private fun icerikDokun(e: MotionEvent): Boolean {
        val p = panel
        if (p != null) {
            if (e.actionMasked == MotionEvent.ACTION_DOWN) panelDokunuyor = true
            if (panelDokunuyor && e.pointerCount == 1) p.dokun(e)
            if (e.actionMasked == MotionEvent.ACTION_UP || e.actionMasked == MotionEvent.ACTION_CANCEL) panelDokunuyor = false
            return true
        }
        val idx = e.actionIndex
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val x = e.getX(idx)
                val y = e.getY(idx)
                if (balonAcik || imlecModu || silKaydirModu) return true
                if (basili != null) bitir(iptal = false, x = Float.NaN)
                if (ustAlanYuk > 0 && y < 4f * d + ustAlanYuk + 4f * d) {
                    seritBasili = seritKutulari.firstOrNull { it.first.contains(x, y) }?.first
                    basiliId = e.getPointerId(idx)
                    invalidate()
                    return true
                }
                if (boyutModu) return true
                val k = tusBul(x, y) ?: return true
                basili = k
                basiliId = e.getPointerId(idx)
                basX = x
                basZaman = e.eventTime
                uzunBasmaKullanildi = false
                dinleyici?.geriBildirim(k.tus)
                when {
                    k.tus.tur == TusTuru.SIL -> {
                        dinleyici?.silBasildi()
                        zamanlayici.postDelayed(silTekrar, 420)
                    }
                    k.tus.secenekler.isNotEmpty() || k.tus.tur == TusTuru.SHIFT -> zamanlayici.postDelayed(uzunBasma, uzunBasmaMs)
                    k.tus.tur == TusTuru.BOSLUK -> zamanlayici.postDelayed(uzunBasma, 600L)
                }
                invalidate()
            }
            MotionEvent.ACTION_MOVE -> {
                val i = e.findPointerIndex(basiliId)
                if (i < 0) return true
                val x = e.getX(i)
                if (balonAcik) {
                    balonSec(x, e.getY(i))
                    return true
                }
                val k = basili ?: return true
                val dx = x - basX
                if (k.tus.tur == TusTuru.BOSLUK && imlecAcik && !uzunBasmaKullanildi) {
                    if (!imlecModu && abs(dx) > 14f * d) {
                        imlecModu = true
                        sonImlecX = x
                        zamanlayici.removeCallbacks(uzunBasma)
                        invalidate()
                    }
                    if (imlecModu) {
                        val adim = ((x - sonImlecX) / (11f * d)).toInt()
                        if (adim != 0) {
                            dinleyici?.imlecKaydir(adim)
                            sonImlecX += adim * 11f * d
                        }
                    }
                } else if (k.tus.tur == TusTuru.SIL && kaydirSilAcik) {
                    if (dx < -24f * d) {
                        if (!silKaydirModu) {
                            silKaydirModu = true
                            zamanlayici.removeCallbacks(silTekrar)
                        }
                        val yeni = 1 + ((-dx - 24f * d) / (36f * d)).toInt()
                        if (yeni != silAdet) {
                            silAdet = yeni
                            invalidate()
                        }
                    } else if (silKaydirModu && dx > -12f * d && silAdet != 0) {
                        silAdet = 0
                        invalidate()
                    }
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
                    basiliId = -1
                    invalidate()
                    return true
                }
                bitir(iptal = false, x = e.getX(idx), zaman = e.eventTime)
            }
            MotionEvent.ACTION_CANCEL -> bitir(iptal = true, x = Float.NaN)
        }
        return true
    }

    private fun bitir(iptal: Boolean, x: Float, zaman: Long = 0L) {
        zamanlayici.removeCallbacks(uzunBasma)
        zamanlayici.removeCallbacks(silTekrar)
        val k = basili
        when {
            balonAcik -> {
                if (!iptal) balonSecenek.getOrNull(balonSecili)?.let { dinleyici?.metin(it, sayfa != Sayfa.HARF) }
                balonKapat()
            }
            imlecModu -> imlecModu = false
            silKaydirModu -> {
                silKaydirModu = false
                if (!iptal && silAdet > 0) dinleyici?.kelimeSil(silAdet)
                silAdet = 0
            }
            k != null && !iptal && !uzunBasmaKullanildi -> {
                val hizliSolKaydirma = kaydirSilAcik && k.tus.tur == TusTuru.HARF && !x.isNaN() &&
                    basX - x > kw * 0.35f && zaman - basZaman < 400
                if (hizliSolKaydirma) dinleyici?.kelimeSil(1) else tusBirak(k.tus)
            }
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
        if (tus.tur == TusTuru.SHIFT) {
            uzunBasmaKullanildi = true
            dinleyici?.shiftKilitle()
            invalidate()
            return
        }
        if (tus.tur == TusTuru.BOSLUK) {
            if (imlecModu) return
            uzunBasmaKullanildi = true
            dinleyici?.bosluktaUzunBasildi()
            invalidate()
            return
        }
        val buyuk = sayfa == Sayfa.HARF && shift != Shift.KUCUK
        val sec = tus.secenekler.map { if (buyuk) it.uppercase(Sozluk.TR) else it }
        if (sec.isEmpty()) return
        uzunBasmaKullanildi = true
        balonSecenek = sec
        balonSecili = 0
        balonHucreG = 34f * d
        val pad = 5f * d
        val g = sec.size * balonHucreG + (sec.size - 1) * 2f * d + 2 * pad
        val h = 46f * d + 2 * pad
        var l = k.r.centerX() - balonHucreG / 2 - pad
        l = min(max(4f * d, l), kw - g - 4f * d)
        val ust = max(0f, k.r.top - h - 4f * d)
        balonRect.set(l, ust, l + g, ust + h)
        balonAcik = true
        invalidate()
    }

    private fun balonSec(x: Float, y: Float) {
        val pad = 5f * d
        val i = ((x - balonRect.left - pad) / (balonHucreG + 2f * d)).toInt()
        val tusAlti = basili?.r?.bottom ?: Float.MAX_VALUE
        // Parmak tuşun epey altına inerse seçim bırakılır: bırakınca hiçbir şey yazılmaz.
        val yeni = if (y > tusAlti + 28f * d) -1 else i.coerceIn(0, balonSecenek.size - 1)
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
