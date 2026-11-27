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

    /** Tuşlar arasındaki yatay boşluk (dp). Satır arası bunun iki katıdır. */
    var tusAraligi: Float
        get() = p.getFloat("tus_araligi", 4f)
        set(v) = p.edit().putFloat("tus_araligi", v).apply()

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

    /** "tam" | "tekel" | "yuzen" | "bolunmus" */
    var mod: String
        get() = p.getString("mod", "tam") ?: "tam"
        set(v) = p.edit().putString("mod", v).apply()

    var tekelSag: Boolean
        get() = p.getBoolean("tekel_sag", true)
        set(v) = p.edit().putBoolean("tekel_sag", v).apply()

    /** Tuş yüksekliği çarpanı (0.75–1.4). */
    var olcek: Float
        get() = p.getFloat("olcek", 1f)
        set(v) = p.edit().putFloat("olcek", v).apply()

    /** Klavyenin altındaki ek boşluk (dp). */
    var altBosluk: Float
        get() = p.getFloat("alt_bosluk", 0f)
        set(v) = p.edit().putFloat("alt_bosluk", v).apply()

    /** Yüzen klavyenin konumu, ekran oranı olarak (-1: varsayılan). */
    var yuzenX: Float
        get() = p.getFloat("yuzen_x", -1f)
        set(v) = p.edit().putFloat("yuzen_x", v).apply()
    var yuzenY: Float
        get() = p.getFloat("yuzen_y", -1f)
        set(v) = p.edit().putFloat("yuzen_y", v).apply()

    /** Cam temada galeriden seçilen görsel kullanılsın mı? */
    var camGorsel: Boolean
        get() = p.getBoolean("cam_gorsel", false)
        set(v) = p.edit().putBoolean("cam_gorsel", v).apply()
    var gorselBulanik: Int
        get() = p.getInt("gorsel_bulanik", 12)
        set(v) = p.edit().putInt("gorsel_bulanik", v).apply()
    var gorselPerde: Int
        get() = p.getInt("gorsel_perde", 30)
        set(v) = p.edit().putInt("gorsel_perde", v).apply()

    /** Yedekleme için tüm ayarlar. */
    fun hepsi(): Map<String, *> = p.all

    fun geriYukle(degerler: Map<String, Any?>) {
        val e = p.edit().clear()
        for ((k, v) in degerler) {
            when (v) {
                is Boolean -> e.putBoolean(k, v)
                is Int -> e.putInt(k, v)
                is Long -> e.putLong(k, v)
                is Float -> e.putFloat(k, v)
                is Double -> e.putFloat(k, v.toFloat())
                is String -> e.putString(k, v)
            }
        }
        e.apply()
    }

    val uzunBasmaMs: Long
        get() = when (uzunBasma) {
            "kisa" -> 250L
            "uzun" -> 600L
            else -> 400L
        }

    var ozelZemin: Int
        get() = p.getInt("ozel_zemin", 0xFF1F3A4D.toInt())
        set(v) = p.edit().putInt("ozel_zemin", v).apply()
    var ozelTus: Int
        get() = p.getInt("ozel_tus", 0xFFF3EEE4.toInt())
        set(v) = p.edit().putInt("ozel_tus", v).apply()
    var ozelVurgu: Int
        get() = p.getInt("ozel_vurgu", 0xFFA4492E.toInt())
        set(v) = p.edit().putInt("ozel_vurgu", v).apply()
    var ozelCam: Boolean
        get() = p.getBoolean("ozel_cam", false)
        set(v) = p.edit().putBoolean("ozel_cam", v).apply()

    /** Kullanıcının oluşturduğu, adlandırdığı tema. Kimliği ayarlarda "ozel:<id>" olarak tutulur. */
    data class OzelTema(
        val id: String, val ad: String, val zemin: Int, val tus: Int, val vurgu: Int, val cam: Boolean,
        /** Renk geçişinin alt rengi; [zemin] ile aynıysa düz renk. */
        val zemin2: Int = zemin,
    ) {
        val kimlik get() = "ozel:$id"
        fun tema(): Tema = Tema.ozel(zemin, tus, vurgu, cam, kimlik, ad, zemin2)
    }

    // ------------------------------------------------------------ Hazır ifadeler
    var ifadeOner: Boolean
        get() = p.getBoolean("ifade_oner", true)
        set(v) = p.edit().putBoolean("ifade_oner", v).apply()
    var saateGoreSelam: Boolean
        get() = p.getBoolean("ifade_selam", true)
        set(v) = p.edit().putBoolean("ifade_selam", v).apply()
    var ifadeOgren: Boolean
        get() = p.getBoolean("ifade_ogren", true)
        set(v) = p.edit().putBoolean("ifade_ogren", v).apply()

    var ifadeler: List<String>
        get() = p.getString("ifadeler", null)?.split('\u0001')?.filter { it.isNotBlank() } ?: VARSAYILAN_IFADELER
        set(v) = p.edit().putString("ifadeler", v.joinToString("\u0001")).apply()

    /** İfade → kaç kez kullanıldı. Yalnızca telefonda tutulur. */
    var ifadeSayaclari: Map<String, Int>
        get() = (p.getString("ifade_sayac", "") ?: "").split('\u0001').mapNotNull { s ->
            val i = s.lastIndexOf('=')
            if (i <= 0) null else s.substring(0, i) to (s.substring(i + 1).toIntOrNull() ?: 0)
        }.toMap()
        set(v) = p.edit().putString("ifade_sayac", v.entries.joinToString("\u0001") { "${it.key}=${it.value}" }).apply()

    fun ifadeKullanildi(ifade: String) {
        val m = ifadeSayaclari.toMutableMap()
        m[ifade] = (m[ifade] ?: 0) + 1
        ifadeSayaclari = m
    }

    /** Kendi temaların listesi. Eski tek "Kendi temam" ayarı ilk okumada listeye taşınır. */
    var ozelTemalar: List<OzelTema>
        get() {
            val ham = p.getString("ozel_temalar", null)
            if (ham == null) {
                if (!p.contains("ozel_zemin")) return emptyList()
                val eski = OzelTema("1", "Kendi temam", ozelZemin, ozelTus, ozelVurgu, ozelCam)
                ozelTemalar = listOf(eski)
                if (tema == "ozel") tema = eski.kimlik
                return listOf(eski)
            }
            return runCatching {
                val dizi = org.json.JSONArray(ham)
                (0 until dizi.length()).map { i ->
                    val o = dizi.getJSONObject(i)
                    OzelTema(o.getString("id"), o.getString("ad"), o.getInt("zemin"), o.getInt("tus"), o.getInt("vurgu"), o.getBoolean("cam"),
                        o.optInt("zemin2", o.getInt("zemin")))
                }
            }.getOrDefault(emptyList())
        }
        set(v) {
            val dizi = org.json.JSONArray()
            v.forEach { t ->
                dizi.put(org.json.JSONObject().put("id", t.id).put("ad", t.ad).put("zemin", t.zemin)
                    .put("tus", t.tus).put("vurgu", t.vurgu).put("cam", t.cam).put("zemin2", t.zemin2))
            }
            p.edit().putString("ozel_temalar", dizi.toString()).apply()
        }

    fun ozelTemaBul(id: String): OzelTema? = ozelTemalar.firstOrNull { it.id == id }

    /** Aynı kimlikli temayı günceller ya da sona ekler. */
    fun ozelTemaKaydet(t: OzelTema) {
        val liste = ozelTemalar.toMutableList()
        val i = liste.indexOfFirst { it.id == t.id }
        if (i >= 0) liste[i] = t else liste.add(t)
        ozelTemalar = liste
    }

    fun ozelTemaSil(id: String) {
        ozelTemalar = ozelTemalar.filter { it.id != id }
        if (tema == "ozel:$id") tema = TEMA_OTO_CAM
    }

    fun yeniOzelTemaId(): String = ((ozelTemalar.mapNotNull { it.id.toIntOrNull() }.maxOrNull() ?: 0) + 1).toString()

    /** Hazır temalar ve kendi temaların, sırayla. */
    fun tumTemalar(): List<Tema> = Tema.HEPSI + ozelTemalar.map { it.tema() }

    /** Seçili temanın kendisi (kendi temaların dahil). */
    fun temaNesnesi(): Tema {
        val k = etkinTema()
        if (k.startsWith("ozel")) {
            val liste = ozelTemalar
            val t = liste.firstOrNull { it.kimlik == k } ?: liste.firstOrNull()
            if (t != null) return t.tema()
        }
        return Tema.bul(k)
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
        val VARSAYILAN_IFADELER = listOf("Merhaba", "Teşekkürler", "Tamam, görüşürüz", "Kolay gelsin", "Hayırlı akşamlar")
    }
}
