package com.kb.klavye

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path

/**
 * Klavyede kullanılan çizgi simgeleri. Hepsi 24 birimlik bir kutuda tanımlıdır,
 * [boyut] piksele ölçeklenip (cx, cy) merkezine çizilir.
 */
class Simgeler(private val d: Float) {
    private val cizgi = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val dolgu = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val yol = Path()

    private var cx = 0f
    private var cy = 0f
    private var s = 1f

    /** Çizgi kalınlığı çarpanı; araç çubuğu gibi yerlerde ince çizim için 1'in altına çekilir. */
    var incelik = 1f

    private fun hazirla(c: Float, y: Float, boyut: Float, renk: Int, kalinlik: Float = 2f) {
        cx = c; cy = y; s = boyut / 24f
        cizgi.color = renk
        cizgi.strokeWidth = kalinlik * incelik * d * (boyut / (22f * d)).coerceIn(0.7f, 1.3f)
        dolgu.color = renk
    }

    private fun X(x: Float) = cx + (x - 12f) * s
    private fun Y(y: Float) = cy + (y - 12f) * s

    private fun cokgen(vararg n: Float, kapali: Boolean = true): Path {
        yol.reset()
        var i = 0
        while (i < n.size) {
            if (i == 0) yol.moveTo(X(n[i]), Y(n[i + 1])) else yol.lineTo(X(n[i]), Y(n[i + 1]))
            i += 2
        }
        if (kapali) yol.close()
        return yol
    }

    private fun cizgiCek(c: Canvas, x1: Float, y1: Float, x2: Float, y2: Float) =
        c.drawLine(X(x1), Y(y1), X(x2), Y(y2), cizgi)

    fun shift(c: Canvas, x: Float, y: Float, boyut: Float, renk: Int, dolu: Boolean, kilit: Boolean) {
        hazirla(x, y - if (kilit) 2f * d else 0f, boyut, renk)
        val p = cokgen(12f, 4f, 4f, 12f, 8.5f, 12f, 8.5f, 19f, 15.5f, 19f, 15.5f, 12f, 20f, 12f)
        if (dolu) c.drawPath(p, dolgu)
        c.drawPath(p, cizgi)
        if (kilit) {
            cizgi.strokeWidth = 2.5f * d
            cizgiCek(c, 8f, 23.5f, 16f, 23.5f)
        }
    }

    fun sil(c: Canvas, x: Float, y: Float, boyut: Float, renk: Int) {
        hazirla(x, y, boyut, renk)
        c.drawPath(cokgen(21f, 5f, 9f, 5f, 3f, 12f, 9f, 19f, 21f, 19f), cizgi)
        cizgiCek(c, 12f, 9f, 18f, 15f)
        cizgiCek(c, 18f, 9f, 12f, 15f)
    }

    fun enter(c: Canvas, x: Float, y: Float, boyut: Float, renk: Int) {
        hazirla(x, y, boyut, renk, 2.2f)
        yol.reset()
        yol.moveTo(X(20f), Y(5f)); yol.lineTo(X(20f), Y(12f))
        yol.quadTo(X(20f), Y(15f), X(17f), Y(15f)); yol.lineTo(X(5f), Y(15f))
        c.drawPath(yol, cizgi)
        c.drawPath(cokgen(9f, 11f, 5f, 15f, 9f, 19f, kapali = false), cizgi)
    }

    fun bosluk(c: Canvas, x: Float, y: Float, boyut: Float, renk: Int) {
        hazirla(x, y, boyut, renk)
        c.drawPath(cokgen(4f, 10f, 4f, 14f, 20f, 14f, 20f, 10f, kapali = false), cizgi)
    }

    fun emoji(c: Canvas, x: Float, y: Float, boyut: Float, renk: Int) {
        hazirla(x, y, boyut, renk)
        c.drawCircle(X(12f), Y(12f), 9f * s, cizgi)
        yol.reset()
        yol.moveTo(X(8.5f), Y(14.5f)); yol.quadTo(X(12f), Y(18f), X(15.5f), Y(14.5f))
        c.drawPath(yol, cizgi)
        c.drawCircle(X(9f), Y(9.5f), 1.1f * s, dolgu)
        c.drawCircle(X(15f), Y(9.5f), 1.1f * s, dolgu)
    }

    fun arti(c: Canvas, x: Float, y: Float, boyut: Float, renk: Int) {
        hazirla(x, y, boyut, renk)
        cizgiCek(c, 12f, 5f, 12f, 19f)
        cizgiCek(c, 5f, 12f, 19f, 12f)
    }

    fun kapat(c: Canvas, x: Float, y: Float, boyut: Float, renk: Int) {
        hazirla(x, y, boyut, renk)
        cizgiCek(c, 6f, 6f, 18f, 18f)
        cizgiCek(c, 18f, 6f, 6f, 18f)
    }

    fun pano(c: Canvas, x: Float, y: Float, boyut: Float, renk: Int) {
        hazirla(x, y, boyut, renk)
        c.drawRoundRect(X(5f), Y(4f), X(19f), Y(21f), 2f * s, 2f * s, cizgi)
        c.drawPath(cokgen(9f, 4.5f, 9f, 3f, 15f, 3f, 15f, 4.5f, kapali = false), cizgi)
        cizgiCek(c, 9f, 10f, 15f, 10f)
        cizgiCek(c, 9f, 14f, 13f, 14f)
    }

    fun simsek(c: Canvas, x: Float, y: Float, boyut: Float, renk: Int, dolu: Boolean = false) {
        hazirla(x, y, boyut, renk)
        val p = cokgen(13f, 3f, 5f, 14f, 11f, 14f, 10f, 21f, 18f, 10f, 12f, 10f)
        if (dolu) c.drawPath(p, dolgu) else c.drawPath(p, cizgi)
    }

    fun maske(c: Canvas, x: Float, y: Float, boyut: Float, renk: Int) {
        hazirla(x, y, boyut, renk, 2.2f)
        c.drawPath(cokgen(3f, 10f, 5.5f, 5f, 18.5f, 5f, 21f, 10f, kapali = false), cizgi)
        c.drawCircle(X(7f), Y(15f), 3f * s, cizgi)
        c.drawCircle(X(17f), Y(15f), 3f * s, cizgi)
        cizgiCek(c, 10f, 15f, 14f, 15f)
    }

    fun tema(c: Canvas, x: Float, y: Float, boyut: Float, renk: Int) {
        hazirla(x, y, boyut, renk)
        yol.reset()
        yol.moveTo(X(12f), Y(3f))
        yol.cubicTo(X(6f), Y(3f), X(3f), Y(7.5f), X(3f), Y(12f))
        yol.cubicTo(X(3f), Y(17f), X(7f), Y(21f), X(12f), Y(21f))
        yol.cubicTo(X(13.5f), Y(21f), X(13.5f), Y(19f), X(13.5f), Y(18.5f))
        yol.cubicTo(X(13.5f), Y(17f), X(14.5f), Y(16.5f), X(15.5f), Y(16.5f))
        yol.lineTo(X(18f), Y(16.5f))
        yol.cubicTo(X(20f), Y(16.5f), X(21f), Y(15f), X(21f), Y(13.5f))
        yol.cubicTo(X(21f), Y(7.5f), X(17f), Y(3f), X(12f), Y(3f))
        c.drawPath(yol, cizgi)
        val nokta = if (incelik < 1f) 0.95f else 1.2f
        c.drawCircle(X(7.5f), Y(11f), nokta * s, dolgu)
        c.drawCircle(X(10f), Y(7.5f), nokta * s, dolgu)
        c.drawCircle(X(14.5f), Y(7.5f), nokta * s, dolgu)
    }

    fun ayarlar(c: Canvas, x: Float, y: Float, boyut: Float, renk: Int) {
        hazirla(x, y, boyut, renk)
        cizgiCek(c, 4f, 7f, 14f, 7f); cizgiCek(c, 18f, 7f, 20f, 7f)
        cizgiCek(c, 4f, 17f, 8f, 17f); cizgiCek(c, 12f, 17f, 20f, 17f)
        cizgiCek(c, 16f, 5f, 16f, 9f); cizgiCek(c, 10f, 15f, 10f, 19f)
    }

    fun geriAl(c: Canvas, x: Float, y: Float, boyut: Float, renk: Int) {
        hazirla(x, y, boyut, renk)
        c.drawPath(cokgen(9f, 14f, 4f, 9f, 9f, 4f, kapali = false), cizgi)
        yol.reset()
        yol.moveTo(X(4f), Y(9f)); yol.lineTo(X(14f), Y(9f))
        yol.quadTo(X(20f), Y(9f), X(20f), Y(15f))
        yol.quadTo(X(20f), Y(21f), X(14f), Y(21f)); yol.lineTo(X(11f), Y(21f))
        c.drawPath(yol, cizgi)
    }

    fun raptiye(c: Canvas, x: Float, y: Float, boyut: Float, renk: Int, dolu: Boolean) {
        hazirla(x, y, boyut, renk)
        val p = cokgen(9f, 3f, 15f, 3f, 14f, 9f, 18f, 13f, 6f, 13f, 10f, 9f)
        if (dolu) c.drawPath(p, dolgu)
        c.drawPath(p, cizgi)
        cizgiCek(c, 12f, 13f, 12f, 21f)
    }

    fun cop(c: Canvas, x: Float, y: Float, boyut: Float, renk: Int) {
        hazirla(x, y, boyut, renk)
        cizgiCek(c, 4f, 7f, 20f, 7f)
        c.drawPath(cokgen(6f, 7f, 7f, 20f, 17f, 20f, 18f, 7f, kapali = false), cizgi)
        c.drawPath(cokgen(9f, 7f, 9f, 4f, 15f, 4f, 15f, 7f, kapali = false), cizgi)
        cizgiCek(c, 10f, 11f, 10f, 17f)
        cizgiCek(c, 14f, 11f, 14f, 17f)
    }

    fun kilit(c: Canvas, x: Float, y: Float, boyut: Float, renk: Int) {
        hazirla(x, y, boyut, renk)
        c.drawRoundRect(X(5f), Y(11f), X(19f), Y(21f), 2f * s, 2f * s, cizgi)
        yol.reset()
        yol.moveTo(X(8f), Y(11f)); yol.lineTo(X(8f), Y(8f))
        yol.quadTo(X(8f), Y(4f), X(12f), Y(4f))
        yol.quadTo(X(16f), Y(4f), X(16f), Y(8f)); yol.lineTo(X(16f), Y(11f))
        c.drawPath(yol, cizgi)
    }

    fun ara(c: Canvas, x: Float, y: Float, boyut: Float, renk: Int) {
        hazirla(x, y, boyut, renk, 2.2f)
        c.drawCircle(X(11f), Y(11f), 6f * s, cizgi)
        cizgiCek(c, 16f, 16f, 20f, 20f)
    }

    fun tamEkran(c: Canvas, x: Float, y: Float, boyut: Float, renk: Int) {
        hazirla(x, y, boyut, renk)
        c.drawPath(cokgen(4f, 9f, 4f, 4f, 9f, 4f, kapali = false), cizgi)
        c.drawPath(cokgen(15f, 4f, 20f, 4f, 20f, 9f, kapali = false), cizgi)
        c.drawPath(cokgen(4f, 15f, 4f, 20f, 9f, 20f, kapali = false), cizgi)
        c.drawPath(cokgen(15f, 20f, 20f, 20f, 20f, 15f, kapali = false), cizgi)
    }

    fun ok(c: Canvas, x: Float, y: Float, boyut: Float, renk: Int, sola: Boolean) {
        hazirla(x, y, boyut, renk, 2.4f)
        if (sola) c.drawPath(cokgen(15f, 6f, 9f, 12f, 15f, 18f, kapali = false), cizgi)
        else c.drawPath(cokgen(9f, 6f, 15f, 12f, 9f, 18f, kapali = false), cizgi)
    }

    fun klavyeModu(c: Canvas, x: Float, y: Float, boyut: Float, renk: Int) {
        hazirla(x, y, boyut, renk)
        c.drawRoundRect(X(3f), Y(6f), X(21f), Y(18f), 2f * s, 2f * s, cizgi)
        cizgiCek(c, 7f, 10f, 9f, 10f); cizgiCek(c, 11f, 10f, 13f, 10f); cizgiCek(c, 15f, 10f, 17f, 10f)
        cizgiCek(c, 8f, 14f, 16f, 14f)
    }
}
