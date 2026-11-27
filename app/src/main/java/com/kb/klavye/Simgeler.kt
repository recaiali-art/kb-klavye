package com.kb.klavye

import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import androidx.core.graphics.PathParser

/**
 * Klavyede kullanılan çizgi simgeleri, Minik Sofra ikon setinin çizgi diliyle:
 * 24 birimlik kutuda 1.2 birim kalınlık, düz kesik uçlar, sivri köşeler,
 * yer yer birbirine değmeyen parçalar ve 1.6 birimlik kare noktalar.
 * Çizimler SVG yol verisi olarak tutulur, [boyut] piksele ölçeklenip (cx, cy) merkezine çizilir.
 */
class Simgeler(private val d: Float) {
    private val cizgi = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.BUTT
        strokeJoin = Paint.Join.MITER
        strokeMiter = 4f
    }
    private val dolgu = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val yol = Path()
    private val matris = Matrix()

    private var cx = 0f
    private var cy = 0f
    private var s = 1f

    /** Çizgi kalınlığı çarpanı (1 = setin kendi kalınlığı). */
    var incelik = 1f

    private fun hazirla(c: Float, y: Float, boyut: Float, renk: Int) {
        cx = c; cy = y; s = boyut / 24f
        cizgi.color = renk
        cizgi.strokeWidth = maxOf(1f, 1.2f * s * incelik)
        dolgu.color = renk
        matris.setScale(s, s)
        matris.postTranslate(cx - 12f * s, cy - 12f * s)
    }

    private fun X(x: Float) = cx + (x - 12f) * s
    private fun Y(y: Float) = cy + (y - 12f) * s

    // SVG yolları bir kez çözümlenip saklanır.
    private val onbellek = HashMap<String, Path>()
    private fun cozumle(veri: String): Path = onbellek.getOrPut(veri) { PathParser.createPathFromPathData(veri) }

    /** SVG yol verisini çizgi olarak çizer. */
    private fun c(k: Canvas, veri: String) {
        yol.set(cozumle(veri))
        yol.transform(matris)
        k.drawPath(yol, cizgi)
    }

    /** SVG yol verisini dolu olarak çizer. */
    private fun f(k: Canvas, veri: String) {
        yol.set(cozumle(veri))
        yol.transform(matris)
        k.drawPath(yol, dolgu)
    }

    private fun daire(k: Canvas, x: Float, y: Float, r: Float) = k.drawCircle(X(x), Y(y), r * s, cizgi)

    private fun kutu(k: Canvas, x: Float, y: Float, g: Float, h: Float, r: Float) =
        k.drawRoundRect(X(x), Y(y), X(x + g), Y(y + h), r * s, r * s, cizgi)

    /** 1.6 birimlik kare nokta (sol üst köşesi x, y). */
    private fun nokta(k: Canvas, x: Float, y: Float) = k.drawRect(X(x), Y(y), X(x + 1.6f), Y(y + 1.6f), dolgu)

    // ------------------------------------------------------------------ Tuşlar

    private val SHIFT_OK = "M8.5 19.5v-7H4.3L12 4.3l7.7 8.2h-4.2v7Z"
    private val SHIFT_OK_YUKARIDA = "M8.5 17.6v-7H4.3L12 2.4l7.7 8.2h-4.2v7Z"

    /** Boş ok: küçük harf. Dolu ok: tek büyük harf. Dolu ok + alt çizgi: büyük harf kilidi. */
    fun shift(k: Canvas, x: Float, y: Float, boyut: Float, renk: Int, dolu: Boolean, kilit: Boolean) {
        hazirla(x, y, boyut, renk)
        if (kilit) {
            f(k, SHIFT_OK_YUKARIDA)
            c(k, SHIFT_OK_YUKARIDA)
            c(k, "M8.5 21h7")
        } else {
            if (dolu) f(k, SHIFT_OK)
            c(k, SHIFT_OK)
        }
    }

    fun sil(k: Canvas, x: Float, y: Float, boyut: Float, renk: Int) {
        hazirla(x, y, boyut, renk)
        c(k, "M21 5H9.2L3 12l6.2 7H21Z")
        c(k, "M11.6 9.4l5.2 5.2M16.8 9.4l-1.9 1.9M13.5 12.5l-1.9 1.9")
    }

    fun enter(k: Canvas, x: Float, y: Float, boyut: Float, renk: Int) {
        hazirla(x, y, boyut, renk)
        c(k, "M20.5 4v8a3 3 0 0 1-3 3H8")
        c(k, "M9.5 10.5 5 15l4.5 4.5")
    }

    fun bosluk(k: Canvas, x: Float, y: Float, boyut: Float, renk: Int) {
        hazirla(x, y, boyut, renk)
        c(k, "M4 9.5V14h16V9.5")
    }

    fun emoji(k: Canvas, x: Float, y: Float, boyut: Float, renk: Int) {
        hazirla(x, y, boyut, renk)
        daire(k, 12f, 12f, 9f)
        c(k, "M8.3 14.6a4.4 4.4 0 0 0 7.4 0")
        nokta(k, 8.2f, 8.6f)
        nokta(k, 14.2f, 8.6f)
    }

    // ------------------------------------------------------------------ Araç çubuğu

    fun kapat(k: Canvas, x: Float, y: Float, boyut: Float, renk: Int) {
        hazirla(x, y, boyut, renk)
        c(k, "M5 19 19 5M5 5l5.6 5.6M13.4 13.4 19 19")
    }

    fun pano(k: Canvas, x: Float, y: Float, boyut: Float, renk: Int) {
        hazirla(x, y, boyut, renk)
        c(k, "M8 4.5h-.5A2.5 2.5 0 0 0 5 7v11.5A2.5 2.5 0 0 0 7.5 21h9a2.5 2.5 0 0 0 2.5-2.5V7a2.5 2.5 0 0 0-2.5-2.5H16")
        c(k, "M9.5 2.8h5v3.4h-5z")
        c(k, "M8.5 11h7M8.5 15h4")
    }

    fun simsek(k: Canvas, x: Float, y: Float, boyut: Float, renk: Int, dolu: Boolean = false) {
        hazirla(x, y, boyut, renk)
        if (dolu) {
            f(k, "M13 3 5 14h6l-1 7 8-11h-6z")
        } else {
            c(k, "M13.2 2.5 5.5 13h5.6")
            c(k, "M10.8 21.5 18.5 11h-5.6l.7-4.6")
        }
    }

    fun maske(k: Canvas, x: Float, y: Float, boyut: Float, renk: Int) {
        hazirla(x, y, boyut, renk)
        c(k, "M2.5 10.5h19")
        c(k, "M5.6 8.3 7.3 3.8h9.4l1.7 4.5")
        daire(k, 7f, 16.2f, 3.2f)
        daire(k, 17f, 16.2f, 3.2f)
        c(k, "M10.6 15.8h2.8")
    }

    fun klavyeModu(k: Canvas, x: Float, y: Float, boyut: Float, renk: Int) {
        hazirla(x, y, boyut, renk)
        kutu(k, 2.5f, 5.5f, 19f, 13f, 2.5f)
        nokta(k, 6.2f, 8.7f); nokta(k, 9.6f, 8.7f); nokta(k, 13f, 8.7f); nokta(k, 16.4f, 8.7f)
        c(k, "M8 15h8")
    }

    fun tema(k: Canvas, x: Float, y: Float, boyut: Float, renk: Int) {
        hazirla(x, y, boyut, renk)
        c(k, "M12 3C6.6 3 2.8 6.9 2.8 11.6 2.8 17 7 21 12.2 21c1.6 0 2.5-.9 2.5-2.1 0-1.1-.8-1.7-.8-2.7 0-1.2.9-2 2.1-2h1.7c2.2 0 3.5-1.5 3.5-3.6C21.2 6.6 17.2 3 12 3Z")
        daire(k, 8.3f, 15.6f, 1.7f)
        nokta(k, 5.8f, 9.6f); nokta(k, 9.3f, 6f); nokta(k, 13.9f, 5.8f); nokta(k, 17.4f, 8.6f)
    }

    fun ayarlar(k: Canvas, x: Float, y: Float, boyut: Float, renk: Int) {
        hazirla(x, y, boyut, renk)
        c(k, "M3 7h10.5M17.5 7H21M3 17h3.5M10.5 17H21M15.5 4.2v5.6M8.5 14.2v5.6")
    }

    // ------------------------------------------------------------------ Şerit ve paneller

    fun arti(k: Canvas, x: Float, y: Float, boyut: Float, renk: Int) {
        hazirla(x, y, boyut, renk)
        c(k, "M12 4.5v15M4.5 12h5.5M14 12h5.5")
    }

    fun geriAl(k: Canvas, x: Float, y: Float, boyut: Float, renk: Int) {
        hazirla(x, y, boyut, renk)
        c(k, "M8.5 4.5 4 9l4.5 4.5")
        c(k, "M6.5 9h8a5.5 5.5 0 0 1 0 11H11")
    }

    fun raptiye(k: Canvas, x: Float, y: Float, boyut: Float, renk: Int, dolu: Boolean) {
        hazirla(x, y, boyut, renk)
        c(k, "M8.5 3h7")
        if (dolu) f(k, "M10 5.2 9.5 9 6 12.8h12L14.5 9 14 5.2Z")
        c(k, "M10 5.2 9.5 9 6 12.8h12L14.5 9 14 5.2")
        c(k, "M12 15v6.5")
    }

    fun cop(k: Canvas, x: Float, y: Float, boyut: Float, renk: Int) {
        hazirla(x, y, boyut, renk)
        c(k, "M3 6h18M9 4V2.8h6V4M5.2 8l1.1 11.6A1.6 1.6 0 0 0 7.9 21h8.2a1.6 1.6 0 0 0 1.6-1.4L18.8 8M10 11v6.5M14 11v6.5")
    }

    fun kilit(k: Canvas, x: Float, y: Float, boyut: Float, renk: Int) {
        hazirla(x, y, boyut, renk)
        kutu(k, 4.5f, 10.5f, 15f, 10.5f, 2.5f)
        c(k, "M8 8.6V7.5a4 4 0 0 1 8 0v1.1")
        nokta(k, 11.2f, 14.2f)
        c(k, "M12 17.2v1.3")
    }

    fun ara(k: Canvas, x: Float, y: Float, boyut: Float, renk: Int) {
        hazirla(x, y, boyut, renk)
        daire(k, 9.8f, 9.6f, 6.9f)
        c(k, "M17 16.4l4.2 5")
    }

    fun tamEkran(k: Canvas, x: Float, y: Float, boyut: Float, renk: Int) {
        hazirla(x, y, boyut, renk)
        c(k, "M3.5 9V3.5H9M15 3.5h5.5V9M3.5 15v5.5H9M15 20.5h5.5V15")
    }

    fun ok(k: Canvas, x: Float, y: Float, boyut: Float, renk: Int, sola: Boolean) {
        hazirla(x, y, boyut, renk)
        c(k, if (sola) "M15.5 4.5 8 12l7.5 7.5" else "M8.5 4.5 16 12l-7.5 7.5")
    }
}
