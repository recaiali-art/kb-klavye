package com.kb.klavye

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration

/** Tüm ayarlar telefonda, SharedPreferences içinde tutulur. Hiçbir şey dışarı gönderilmez. */
class Ayarlar(context: Context) {
    private val p: SharedPreferences =
        context.applicationContext.getSharedPreferences("kb_ayarlar", Context.MODE_PRIVATE)
    private val uiModu = context.resources.configuration.uiMode

    var tema: String
        get() = p.getString("tema", TEMA_OTO_CAM) ?: TEMA_OTO_CAM
        set(v) = p.edit().putString("tema", v).apply()

    var kelimeOnerisi: Boolean
        get() = p.getBoolean("oneri", true)
        set(v) = p.edit().putBoolean("oneri", v).apply()

    var otoDuzeltme: Boolean
        get() = p.getBoolean("duzelt", true)
        set(v) = p.edit().putBoolean("duzelt", v).apply()

    var otoBuyukHarf: Boolean
        get() = p.getBoolean("buyuk", true)
        set(v) = p.edit().putBoolean("buyuk", v).apply()

    var rakamSatiri: Boolean
        get() = p.getBoolean("rakam", false)
        set(v) = p.edit().putBoolean("rakam", v).apply()

    var tusSesi: Boolean
        get() = p.getBoolean("ses", false)
        set(v) = p.edit().putBoolean("ses", v).apply()

    var titresim: Boolean
        get() = p.getBoolean("titres", true)
        set(v) = p.edit().putBoolean("titres", v).apply()

    var ipuclari: Boolean
        get() = p.getBoolean("ipucu", false)
        set(v) = p.edit().putBoolean("ipucu", v).apply()

    var sonSemboller: Boolean
        get() = p.getBoolean("son_sembol", true)
        set(v) = p.edit().putBoolean("son_sembol", v).apply()

    /** "kisa" | "orta" | "uzun" */
    var uzunBasma: String
        get() = p.getString("uzun_basma", "orta") ?: "orta"
        set(v) = p.edit().putString("uzun_basma", v).apply()

    var kurulumBitti: Boolean
        get() = p.getBoolean("kurulum_bitti", false)
        set(v) = p.edit().putBoolean("kurulum_bitti", v).apply()

    var sembolGecmisi: String
        get() = p.getString("sembol_gecmisi", "") ?: ""
        set(v) = p.edit().putString("sembol_gecmisi", v).apply()

    var panoGecmisi: Boolean
        get() = p.getBoolean("pano", true)
        set(v) = p.edit().putBoolean("pano", v).apply()

    /** Şifre/banka uygulamalarının "hassas" işaretlediği metinleri kaydetme. */
    var hassasKaydetme: Boolean
        get() = p.getBoolean("pano_hassas", true)
        set(v) = p.edit().putBoolean("pano_hassas", v).apply()

    /** "15d" | "1s" | "1g" | "yok" */
    var panoSure: String
        get() = p.getString("pano_sure", "1s") ?: "1s"
        set(v) = p.edit().putString("pano_sure", v).apply()

    val panoSureMs: Long?
        get() = when (panoSure) {
            "15d" -> 15 * 60_000L
            "1g" -> 24 * 3_600_000L
            "yok" -> null
            else -> 3_600_000L
        }

    val panoSureMetni: String
        get() = when (panoSure) {
            "15d" -> "15 dakika"
            "1g" -> "1 gün"
            "yok" -> ""
            else -> "1 saat"
        }

    var imlecKaydirma: Boolean
        get() = p.getBoolean("imlec", true)
        set(v) = p.edit().putBoolean("imlec", v).apply()

    var kaydirarakSil: Boolean
        get() = p.getBoolean("kaydir_sil", true)
        set(v) = p.edit().putBoolean("kaydir_sil", v).apply()

    var gizliMod: Boolean
        get() = p.getBoolean("gizli", false)
        set(v) = p.edit().putBoolean("gizli", v).apply()

    var sonEmojiler: String
        get() = p.getString("son_emoji", "") ?: ""
        set(v) = p.edit().putString("son_emoji", v).apply()

    /** "taban=tonlu" çiftleri, \u0001 ile ayrılmış. */
    var emojiTonlari: String
        get() = p.getString("emoji_ton", "") ?: ""
        set(v) = p.edit().putString("emoji_ton", v).apply()

    val uzunBasmaMs: Long
        get() = when (uzunBasma) {
            "kisa" -> 250L
            "uzun" -> 600L
            else -> 400L
        }

    /** Otomatik cam: telefon gece modundaysa Koyu cam, değilse Açık cam. */
    fun etkinTema(): String {
        val t = tema
        if (t != TEMA_OTO_CAM) return t
        val gece = (uiModu and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        return if (gece) "camkoyu" else "cam"
    }

    companion object {
        const val TEMA_OTO_CAM = "oto_cam"
    }
}
