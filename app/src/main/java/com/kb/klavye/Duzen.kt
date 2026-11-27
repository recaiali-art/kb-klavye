package com.kb.klavye

enum class Sayfa { HARF, SEMBOL1, SEMBOL2, SAYI, TELEFON, TARIH }

enum class TusTuru { HARF, SHIFT, SIL, ENTER, BOSLUK, SAYFA, EMOJI, ARALIK }

enum class Shift { KUCUK, TEK, KILIT }

/**
 * Bir tuş. [deger] yazılacak metin (HARF için), [secenekler] uzun basınca açılan karakterler,
 * [ipucu] tuşun köşesinde gösterilen karakter, [alt] telefon tuşlarındaki harf grubu.
 */
data class Tus(
    val etiket: String,
    val tur: TusTuru = TusTuru.HARF,
    val deger: String = etiket,
    val agirlik: Float = 1f,
    val secenekler: List<String> = emptyList(),
    val ipucu: String = "",
    val alt: String = "",
    val hedef: Sayfa = Sayfa.HARF,
    val buyukYazi: Boolean = false,
)

object Duzen {
    private val aksanlar = mapOf(
        "a" to listOf("â", "ä", "á", "à", "æ", "ã", "å"),
        "e" to listOf("é", "ê", "è", "ë", "€"),
        "i" to listOf("î", "ï", "í", "ì"),
        "o" to listOf("ô", "ö", "ó", "ò", "õ", "ø", "œ"),
        "u" to listOf("û", "ü", "ú", "ù"),
        "c" to listOf("ç", "ć", "č"),
        "s" to listOf("ş", "ß", "ś", "š"),
        "g" to listOf("ğ"),
        "n" to listOf("ñ", "ń"),
        "y" to listOf("ý", "ÿ"),
        "z" to listOf("ž", "ź", "ż"),
    )

    private val ipucu1 = "1 2 3 4 5 6 7 8 9 0 - _".split(" ")
    private val ipucu2 = "@ # ₺ & * - + ( ) / ;".split(" ")
    private val ipucu3 = "! \" ' : ; / ? . ,".split(" ")

    private fun harf(h: String, ipucu: String): Tus {
        val sec = (aksanlar[h] ?: emptyList()) + listOf(ipucu)
        return Tus(h, secenekler = sec, ipucu = ipucu)
    }

    private fun sembol(s: String): Tus {
        val sec = when (s) {
            "₺" -> listOf("₺", "$", "€", "£", "¥")
            "\"" -> listOf("\"", "“", "”", "„", "«", "»")
            "'" -> listOf("'", "‘", "’", "‚", "‹", "›")
            "-" -> listOf("-", "–", "—", "·")
            "?" -> listOf("?", "¿")
            "!" -> listOf("!", "¡")
            "%" -> listOf("%", "‰")
            "*" -> listOf("*", "★", "†")
            else -> emptyList()
        }
        return Tus(s, secenekler = sec)
    }

    private val noktaSecenekleri = listOf("?", "!", ",", ";", ":", "'", "\"", "-", "…")

    fun satirlar(sayfa: Sayfa, rakamSatiri: Boolean, bolunmus: Boolean = false): List<List<Tus>> = when (sayfa) {
        Sayfa.HARF -> if (bolunmus) bol(harfSayfasi(rakamSatiri)) else harfSayfasi(rakamSatiri)
        Sayfa.SEMBOL1 -> sembol1()
        Sayfa.SEMBOL2 -> sembol2()
        Sayfa.SAYI -> sayiSayfasi(tarih = false)
        Sayfa.TARIH -> sayiSayfasi(tarih = true)
        Sayfa.TELEFON -> telefonSayfasi()
    }

    private fun altSatir(solEtiket: String, solHedef: Sayfa): List<Tus> = listOf(
        Tus(solEtiket, TusTuru.SAYFA, agirlik = 1.6f, hedef = solHedef),
        Tus("", TusTuru.EMOJI, agirlik = 1f),
        Tus(",", agirlik = 1f, secenekler = listOf("!", ",", ";", ":"), ipucu = "!"),
        Tus("Türkçe", TusTuru.BOSLUK, deger = " ", agirlik = 5f),
        Tus(".", agirlik = 1f, secenekler = noktaSecenekleri, ipucu = "?"),
        Tus("", TusTuru.ENTER, agirlik = 1.6f),
    )

    private fun harfSayfasi(rakamSatiri: Boolean): List<List<Tus>> {
        val satirlar = mutableListOf<List<Tus>>()
        if (rakamSatiri) {
            satirlar += "1 2 3 4 5 6 7 8 9 0".split(" ").map { Tus(it) }
        }
        val s1 = "q w e r t y u ı o p ğ ü".split(" ").mapIndexed { i, h -> harf(h, ipucu1[i]) }
        val s2 = "a s d f g h j k l ş i".split(" ").mapIndexed { i, h -> harf(h, ipucu2[i]) }
        val s3 = listOf(Tus("", TusTuru.SHIFT, agirlik = 1.45f)) +
            "z x c v b n m ö ç".split(" ").mapIndexed { i, h -> harf(h, ipucu3[i]) } +
            listOf(Tus("", TusTuru.SIL, agirlik = 1.45f))
        satirlar += s1
        satirlar += s2
        satirlar += s3
        satirlar += altSatir("?123", Sayfa.SEMBOL1)
        return satirlar
    }

    private fun sembol1(): List<List<Tus>> = listOf(
        "1 2 3 4 5 6 7 8 9 0".split(" ").map { Tus(it) },
        "@ # ₺ _ & - + ( ) /".split(" ").map { sembol(it) },
        listOf(Tus("=\\<", TusTuru.SAYFA, agirlik = 1.45f, hedef = Sayfa.SEMBOL2)) +
            "* \" ' : ; ! ? %".split(" ").map { sembol(it) } +
            listOf(Tus("", TusTuru.SIL, agirlik = 1.45f)),
        altSatir("ABC", Sayfa.HARF),
    )

    private fun sembol2(): List<List<Tus>> = listOf(
        "~ ` | • ° π ÷ × § ∆".split(" ").map { sembol(it) },
        "€ $ £ ¥ ^ = { } \\ ¶".split(" ").map { sembol(it) },
        listOf(Tus("?123", TusTuru.SAYFA, agirlik = 1.45f, hedef = Sayfa.SEMBOL1)) +
            "© ® ™ [ ] < > …".split(" ").map { sembol(it) } +
            listOf(Tus("", TusTuru.SIL, agirlik = 1.45f)),
        altSatir("ABC", Sayfa.HARF),
    )

    private fun rakam(r: String, alt: String = "") = Tus(r, alt = alt, buyukYazi = true)

    private fun sayiSayfasi(tarih: Boolean): List<List<Tus>> = listOf(
        listOf(rakam("1"), rakam("2"), rakam("3"), Tus(if (tarih) "/" else "−", deger = if (tarih) "/" else "-", agirlik = 0.8f, buyukYazi = true)),
        listOf(rakam("4"), rakam("5"), rakam("6"), Tus("", TusTuru.BOSLUK, deger = " ", agirlik = 0.8f)),
        listOf(rakam("7"), rakam("8"), rakam("9"), Tus("", TusTuru.SIL, agirlik = 0.8f)),
        listOf(
            Tus(if (tarih) "." else ",", buyukYazi = true),
            rakam("0"),
            Tus(if (tarih) ":" else ".", buyukYazi = true),
            Tus("", TusTuru.ENTER, agirlik = 0.8f),
        ),
    )

    private fun telefonSayfasi(): List<List<Tus>> = listOf(
        listOf(rakam("1"), rakam("2", "ABC"), rakam("3", "DEF"), Tus("+", agirlik = 0.8f, buyukYazi = true)),
        listOf(rakam("4", "GHI"), rakam("5", "JKL"), rakam("6", "MNO"), Tus("", TusTuru.BOSLUK, deger = " ", agirlik = 0.8f)),
        listOf(rakam("7", "PQRS"), rakam("8", "TUV"), rakam("9", "WXYZ"), Tus("", TusTuru.SIL, agirlik = 0.8f)),
        listOf(Tus("*", buyukYazi = true), rakam("0", "+"), Tus("#", buyukYazi = true), Tus("", TusTuru.ENTER, agirlik = 0.8f)),
    )

    /** Bölünmüş mod: her satırın ortasına boşluk koyar; boşluk tuşu iki yarıda da bulunur. */
    private fun bol(satirlar: List<List<Tus>>): List<List<Tus>> = satirlar.map { satir ->
        val aralik = Tus("", TusTuru.ARALIK, agirlik = 2.2f)
        val bosluk = satir.indexOfFirst { it.tur == TusTuru.BOSLUK }
        if (bosluk >= 0) {
            val yarim = satir[bosluk].copy(etiket = "", agirlik = 2.4f)
            satir.subList(0, bosluk) + listOf(yarim, aralik, yarim) + satir.subList(bosluk + 1, satir.size)
        } else {
            val orta = (satir.size + 1) / 2
            satir.subList(0, orta) + listOf(aralik) + satir.subList(orta, satir.size)
        }
    }

    fun sayisalMi(s: Sayfa) = s == Sayfa.SAYI || s == Sayfa.TELEFON || s == Sayfa.TARIH
}
