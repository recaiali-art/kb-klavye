package com.kb.klavye

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Yerel yedek: ayarlar, kısayollar, kişisel sözlük ve pano tek bir dosyada.
 * Dosya kullanıcının seçtiği yere yazılır; hiçbir yere gönderilmez.
 * Şifre verilirse içerik AES-256-GCM ile şifrelenir (anahtar: PBKDF2-SHA256, 120 000 tur).
 */
object Yedek {
    private const val ACIK = "KBYEDEK0\n"
    private const val SIFRELI = "KBYEDEK1"
    private val DOSYALAR = listOf("ogrenilen.tsv", "kisayollar.json", "pano.json")

    fun olustur(ctx: Context, sifre: String?): ByteArray {
        Sozluk.kaydet(ctx)
        val kok = JSONObject()
        kok.put("surum", 1)
        val ayar = JSONObject()
        for ((k, v) in Ayarlar(ctx).hepsi()) {
            val tur = when (v) {
                is Boolean -> "b"; is Int -> "i"; is Long -> "l"; is Float -> "f"; is String -> "s"; else -> null
            } ?: continue
            ayar.put(k, JSONObject().put("t", tur).put("v", if (v is Float) v.toDouble() else v))
        }
        kok.put("ayarlar", ayar)
        val dosyalar = JSONObject()
        for (ad in DOSYALAR) {
            val f = File(ctx.applicationContext.filesDir, ad)
            if (f.exists()) dosyalar.put(ad, f.readText(Charsets.UTF_8))
        }
        kok.put("dosyalar", dosyalar)
        val duz = kok.toString().toByteArray(Charsets.UTF_8)
        if (sifre.isNullOrEmpty()) return ACIK.toByteArray(Charsets.UTF_8) + duz
        val tuz = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, anahtar(sifre, tuz), GCMParameterSpec(128, iv))
        return SIFRELI.toByteArray(Charsets.UTF_8) + tuz + iv + c.doFinal(duz)
    }

    fun sifreliMi(veri: ByteArray): Boolean =
        veri.size > 8 && String(veri, 0, 8, Charsets.UTF_8) == SIFRELI

    /** Başarılıysa null, değilse hata mesajı döner. */
    fun geriYukle(ctx: Context, veri: ByteArray, sifre: String?): String? {
        val duz: ByteArray = when {
            sifreliMi(veri) -> {
                if (sifre.isNullOrEmpty()) return "Bu yedek şifreli. Şifreyi girin."
                if (veri.size < 8 + 16 + 12 + 16) return "Yedek dosyası bozuk."
                val tuz = veri.copyOfRange(8, 24)
                val iv = veri.copyOfRange(24, 36)
                runCatching {
                    val c = Cipher.getInstance("AES/GCM/NoPadding")
                    c.init(Cipher.DECRYPT_MODE, anahtar(sifre, tuz), GCMParameterSpec(128, iv))
                    c.doFinal(veri.copyOfRange(36, veri.size))
                }.getOrElse { return "Şifre yanlış ya da dosya bozuk." }
            }
            veri.size > 9 && String(veri, 0, 9, Charsets.UTF_8) == ACIK -> veri.copyOfRange(9, veri.size)
            else -> return "Bu bir K&B yedek dosyası değil."
        }
        return runCatching {
            val kok = JSONObject(String(duz, Charsets.UTF_8))
            val ayar = kok.getJSONObject("ayarlar")
            val degerler = HashMap<String, Any?>()
            ayar.keys().forEach { k ->
                val o = ayar.getJSONObject(k)
                degerler[k] = when (o.getString("t")) {
                    "b" -> o.getBoolean("v")
                    "i" -> o.getInt("v")
                    "l" -> o.getLong("v")
                    "f" -> o.getDouble("v").toFloat()
                    else -> o.getString("v")
                }
            }
            Ayarlar(ctx).geriYukle(degerler)
            val dosyalar = kok.getJSONObject("dosyalar")
            for (ad in DOSYALAR) {
                val f = File(ctx.applicationContext.filesDir, ad)
                if (dosyalar.has(ad)) f.writeText(dosyalar.getString(ad), Charsets.UTF_8) else f.delete()
            }
            Sozluk.kisiselYenidenOku(ctx)
            KisayolDeposu.yenidenOku()
            PanoDeposu.yenidenOku()
            null
        }.getOrElse { "Yedek okunamadı." }
    }

    private fun anahtar(sifre: String, tuz: ByteArray): SecretKeySpec {
        val f = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val k = f.generateSecret(PBEKeySpec(sifre.toCharArray(), tuz, 120_000, 256)).encoded
        return SecretKeySpec(k, "AES")
    }
}
