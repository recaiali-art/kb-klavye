package com.kb.klavye

import android.graphics.Bitmap

/** Üç geçişli kutu bulanıklaştırma (Gauss'a yakın, yumuşak sonuç). Telefonda, bir kez hesaplanır. */
object Bulaniklastir {
    fun uygula(kaynak: Bitmap, yaricap: Int): Bitmap {
        val w = kaynak.width
        val h = kaynak.height
        val px = IntArray(w * h)
        kaynak.copy(Bitmap.Config.ARGB_8888, false).getPixels(px, 0, w, 0, 0, w, h)
        val tmp = IntArray(w * h)
        val r = yaricap.coerceIn(1, 40)
        repeat(3) {
            yatay(px, tmp, w, h, r)
            dikey(tmp, px, w, h, r)
        }
        return Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun yatay(kay: IntArray, hedef: IntArray, w: Int, h: Int, r: Int) {
        val n = 2 * r + 1
        for (y in 0 until h) {
            var ra = 0; var rr = 0; var rg = 0; var rb = 0
            val satir = y * w
            for (i in -r..r) {
                val c = kay[satir + i.coerceIn(0, w - 1)]
                ra += c ushr 24; rr += (c shr 16) and 0xFF; rg += (c shr 8) and 0xFF; rb += c and 0xFF
            }
            for (x in 0 until w) {
                hedef[satir + x] = ((ra / n) shl 24) or ((rr / n) shl 16) or ((rg / n) shl 8) or (rb / n)
                val cik = kay[satir + (x - r).coerceIn(0, w - 1)]
                val gir = kay[satir + (x + r + 1).coerceIn(0, w - 1)]
                ra += (gir ushr 24) - (cik ushr 24)
                rr += ((gir shr 16) and 0xFF) - ((cik shr 16) and 0xFF)
                rg += ((gir shr 8) and 0xFF) - ((cik shr 8) and 0xFF)
                rb += (gir and 0xFF) - (cik and 0xFF)
            }
        }
    }

    private fun dikey(kay: IntArray, hedef: IntArray, w: Int, h: Int, r: Int) {
        val n = 2 * r + 1
        for (x in 0 until w) {
            var ra = 0; var rr = 0; var rg = 0; var rb = 0
            for (i in -r..r) {
                val c = kay[i.coerceIn(0, h - 1) * w + x]
                ra += c ushr 24; rr += (c shr 16) and 0xFF; rg += (c shr 8) and 0xFF; rb += c and 0xFF
            }
            for (y in 0 until h) {
                hedef[y * w + x] = ((ra / n) shl 24) or ((rr / n) shl 16) or ((rg / n) shl 8) or (rb / n)
                val cik = kay[(y - r).coerceIn(0, h - 1) * w + x]
                val gir = kay[(y + r + 1).coerceIn(0, h - 1) * w + x]
                ra += (gir ushr 24) - (cik ushr 24)
                rr += ((gir shr 16) and 0xFF) - ((cik shr 16) and 0xFF)
                rg += ((gir shr 8) and 0xFF) - ((cik shr 8) and 0xFF)
                rb += (gir and 0xFF) - (cik and 0xFF)
            }
        }
    }
}
