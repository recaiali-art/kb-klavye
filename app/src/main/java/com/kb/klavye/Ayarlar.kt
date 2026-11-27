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
