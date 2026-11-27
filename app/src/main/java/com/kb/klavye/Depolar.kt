package com.kb.klavye

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Pano geçmişi: yalnızca telefonda, uygulamanın kendi klasöründe tutulur. */
object PanoDeposu {
    data class Kayit(val metin: String, val zaman: Long, val sabit: Boolean)

    private val kayitlar = ArrayList<Kayit>()
    private var yuklendi = false
    private const val EN_FAZLA = 40

    @Synchronized
    private fun yukle(ctx: Context) {
        if (yuklendi) return
        val f = File(ctx.applicationContext.filesDir, "pano.json")
        if (f.exists()) {
            runCatching {
                val a = JSONArray(f.readText(Charsets.UTF_8))
                for (i in 0 until a.length()) {
                    val o = a.getJSONObject(i)
                    kayitlar += Kayit(o.getString("m"), o.getLong("z"), o.optBoolean("s", false))
                }
            }
        }
        yuklendi = true
    }

    @Synchronized
    private fun kaydet(ctx: Context) {
        val a = JSONArray()
        kayitlar.forEach { a.put(JSONObject().put("m", it.metin).put("z", it.zaman).put("s", it.sabit)) }
        File(ctx.applicationContext.filesDir, "pano.json").writeText(a.toString(), Charsets.UTF_8)
    }

    /** Süresi dolanları siler ve güncel listeyi döner (sabitlenenler önce). */
    @Synchronized
    fun liste(ctx: Context, sureMs: Long?): List<Kayit> {
        yukle(ctx)
        if (sureMs != null) {
            val simdi = System.currentTimeMillis()
            val once = kayitlar.size
            kayitlar.removeAll { !it.sabit && simdi - it.zaman > sureMs }
            if (kayitlar.size != once) kaydet(ctx)
        }
        return kayitlar.sortedWith(compareByDescending<Kayit> { it.sabit }.thenByDescending { it.zaman })
    }

    @Synchronized
    fun ekle(ctx: Context, metin: String) {
        yukle(ctx)
        if (metin.isBlank()) return
        val eski = kayitlar.firstOrNull { it.metin == metin }
        kayitlar.removeAll { it.metin == metin }
        kayitlar += Kayit(metin, System.currentTimeMillis(), eski?.sabit ?: false)
        val sabitOlmayan = kayitlar.filter { !it.sabit }.sortedBy { it.zaman }
        if (sabitOlmayan.size > EN_FAZLA) kayitlar.removeAll(sabitOlmayan.take(sabitOlmayan.size - EN_FAZLA).toSet())
        kaydet(ctx)
    }

    @Synchronized
    fun sabitle(ctx: Context, metin: String) {
        yukle(ctx)
        val i = kayitlar.indexOfFirst { it.metin == metin }
        if (i >= 0) {
            kayitlar[i] = kayitlar[i].copy(sabit = !kayitlar[i].sabit)
            kaydet(ctx)
        }
    }

    @Synchronized
    fun sil(ctx: Context, metin: String) {
        yukle(ctx)
        kayitlar.removeAll { it.metin == metin }
        kaydet(ctx)
    }

    @Synchronized
    fun yenidenOku() { kayitlar.clear(); yuklendi = false }

    /** Sabitlenmeyenleri temizler. */
    @Synchronized
    fun temizle(ctx: Context) {
        yukle(ctx)
        kayitlar.removeAll { !it.sabit }
        kaydet(ctx)
    }
}

/** Metin kısayolları ("ev11" → adres). Yalnızca telefonda tutulur. */
object KisayolDeposu {
    private val harita = LinkedHashMap<String, String>()
    private var yuklendi = false

    @Synchronized
    fun yukle(ctx: Context) {
        if (yuklendi) return
        val f = File(ctx.applicationContext.filesDir, "kisayollar.json")
        if (f.exists()) {
            runCatching {
                val o = JSONObject(f.readText(Charsets.UTF_8))
                o.keys().forEach { k -> harita[k] = o.getString(k) }
            }
        }
        yuklendi = true
    }

    @Synchronized
    private fun kaydet(ctx: Context) {
        val o = JSONObject()
        harita.forEach { (k, v) -> o.put(k, v) }
        File(ctx.applicationContext.filesDir, "kisayollar.json").writeText(o.toString(), Charsets.UTF_8)
    }

    @Synchronized
    fun liste(ctx: Context): List<Pair<String, String>> {
        yukle(ctx)
        return harita.map { it.key to it.value }
    }

    @Synchronized
    fun bul(ctx: Context, kelime: String): String? {
        yukle(ctx)
        return harita[kelime.lowercase(Sozluk.TR)]
    }

    @Synchronized
    fun ekle(ctx: Context, kisa: String, uzun: String) {
        yukle(ctx)
        val k = kisa.trim().lowercase(Sozluk.TR)
        if (k.isEmpty() || uzun.isBlank()) return
        harita[k] = uzun
        kaydet(ctx)
    }

    @Synchronized
    fun sil(ctx: Context, kisa: String) {
        yukle(ctx)
        harita.remove(kisa)
        kaydet(ctx)
    }

    @Synchronized
    fun yenidenOku() { harita.clear(); yuklendi = false }
}

/** Cam tema için seçilen görsel: küçültülüp uygulamanın kendi klasörüne kopyalanır. */
object GorselDeposu {
    const val DOSYA = "cam_gorsel.jpg"

    fun kaydet(ctx: Context, uri: android.net.Uri): Boolean = runCatching {
        val cr = ctx.contentResolver
        val sinir = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        cr.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, sinir) }
        var ornek = 1
        while (maxOf(sinir.outWidth, sinir.outHeight) / ornek > 2160) ornek *= 2
        val bmp = cr.openInputStream(uri)?.use {
            android.graphics.BitmapFactory.decodeStream(it, null, android.graphics.BitmapFactory.Options().apply { inSampleSize = ornek })
        } ?: return false
        val olcek = minOf(1f, 1080f / maxOf(bmp.width, bmp.height))
        val son = if (olcek < 1f) android.graphics.Bitmap.createScaledBitmap(bmp, (bmp.width * olcek).toInt(), (bmp.height * olcek).toInt(), true) else bmp
        File(ctx.applicationContext.filesDir, DOSYA).outputStream().use { son.compress(android.graphics.Bitmap.CompressFormat.JPEG, 88, it) }
        true
    }.getOrDefault(false)

    fun sil(ctx: Context) {
        File(ctx.applicationContext.filesDir, DOSYA).delete()
    }

    fun var_mi(ctx: Context) = File(ctx.applicationContext.filesDir, DOSYA).exists()
}
