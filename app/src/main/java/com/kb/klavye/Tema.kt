package com.kb.klavye

/** Klavye renkleri. Renkler ARGB tamsayı. Cam temalarda arkada bulanık bir görsel olur. */
data class Tema(
    val kimlik: String,
    val ad: String,
    val zemin: Int,
    val tus: Int,
    val yazi: Int,
    val ozel: Int,
    val ozelYazi: Int,
    val vurgu: Int,
    val vurguYazi: Int,
    val golge: Int,
    val serit: Int,
    val ayrac: Int,
    val ipucu: Int,
    val balon: Int,
    val basili: Int,
    val camKenar: Int = 0,
    val perde: Int = 0,
    val gorselli: Boolean = false,
    /** Cam temalarda zemin: yukarıdan aşağıya yumuşak renk geçişi (görsel yok). */
    val gradUst: Int = 0,
    val gradAlt: Int = 0,
    /** Galeriden seçilen arka plan görseli bu temada gösterilsin mi (renk geçişli kendi temalarında hayır). */
    val gorselKabul: Boolean = true,
) {
    companion object {
        private fun c(hex: Long): Int = hex.toInt()

        val ACIK = Tema(
            "acik", "Açık",
            zemin = c(0xFFE4EAEE), tus = c(0xFFFFFFFF), yazi = c(0xFF14222B),
            ozel = c(0xFFC3CFD7), ozelYazi = c(0xFF14222B),
            vurgu = c(0xFF0E4464), vurguYazi = c(0xFFFFFFFF),
            golge = c(0xFF9FB0BC), serit = c(0xFF14222B), ayrac = c(0xFFC3CFD7),
            ipucu = c(0xFF52646F), balon = c(0xFFFFFFFF), basili = c(0x220E2B3A),
        )
        val KOYU = Tema(
            "koyu", "Koyu",
            zemin = c(0xFF0F1C24), tus = c(0xFF22333E), yazi = c(0xFFEEF3F6),
            ozel = c(0xFF18262F), ozelYazi = c(0xFFDCE6EC),
            vurgu = c(0xFF90B2C6), vurguYazi = c(0xFF0B1A22),
            golge = c(0xFF060C10), serit = c(0xFFEEF3F6), ayrac = c(0xFF2A3D49),
            ipucu = c(0xFF9DB2BF), balon = c(0xFF22333E), basili = c(0x33FFFFFF),
        )
        val IZNIK = Tema(
            "iznik", "İznik",
            zemin = c(0xFF0E2B4D), tus = c(0xFFF7F2E8), yazi = c(0xFF0E2B4D),
            ozel = c(0xFF1F527F), ozelYazi = c(0xFFFFFFFF),
            vurgu = c(0xFF22B3AE), vurguYazi = c(0xFF06222A),
            golge = c(0xFF071A30), serit = c(0xFFF7F2E8), ayrac = c(0xFF2A5A87),
            ipucu = c(0xFF4A6480), balon = c(0xFFF7F2E8), basili = c(0x330E2B4D),
        )
        val KB = Tema(
            "kb", "K&B",
            zemin = c(0xFF9DBACB), tus = c(0xFFF3EEE4), yazi = c(0xFF0E2B3A),
            ozel = c(0xFF7FA2B6), ozelYazi = c(0xFF0E2B3A),
            vurgu = c(0xFFA4492E), vurguYazi = c(0xFFFFFFFF),
            golge = c(0xFF5E7F92), serit = c(0xFF0E2B3A), ayrac = c(0xFF7FA2B6),
            ipucu = c(0xFF3D5A6A), balon = c(0xFFF3EEE4), basili = c(0x330E2B3A),
        )
        val CAM = Tema(
            "cam", "Açık cam",
            zemin = c(0xFF9DBACB), tus = c(0xC7FFFFFF), yazi = c(0xFF0E2B3A),
            ozel = c(0x6BFFFFFF), ozelYazi = c(0xFF0E2B3A),
            vurgu = c(0xE60E4464), vurguYazi = c(0xFFFFFFFF),
            golge = c(0x290E2B3A), serit = c(0xFF0E2B3A), ayrac = c(0x380E2B3A),
            ipucu = c(0xFF2E4A5A), balon = c(0xF5FAFCFD), basili = c(0x40FFFFFF),
            camKenar = c(0xA6FFFFFF), perde = 0, gorselli = true,
            gradUst = c(0xFFD6E3EA), gradAlt = c(0xFFAEC6D4),
        )
        val CAM_KOYU = Tema(
            "camkoyu", "Koyu cam",
            zemin = c(0xFF0F1C24), tus = c(0x26FFFFFF), yazi = c(0xFFFFFFFF),
            ozel = c(0x12FFFFFF), ozelYazi = c(0xFFEAF2F6),
            vurgu = c(0xEB90B2C6), vurguYazi = c(0xFF0B1A22),
            golge = c(0x40000000), serit = c(0xFFFFFFFF), ayrac = c(0x33FFFFFF),
            ipucu = c(0xFFC7D7E0), balon = c(0xF514242E), basili = c(0x33FFFFFF),
            camKenar = c(0x33FFFFFF), perde = 0, gorselli = true,
            gradUst = c(0xFF1D3C4F), gradAlt = c(0xFF0A1820),
        )

        val HEPSI = listOf(CAM, CAM_KOYU, ACIK, KOYU, IZNIK, KB)

        fun bul(kimlik: String): Tema = HEPSI.firstOrNull { it.kimlik == kimlik } ?: CAM

        // ---- Kendi teman: kullanıcının seçtiği üç renkten tüm tema türetilir ----
        private fun parlaklik(renk: Int): Double = android.graphics.Color.luminance(renk or 0xFF000000.toInt()).toDouble()
        private fun karistir(a: Int, b: Int, oran: Float): Int {
            fun k(x: Int, y: Int) = (x + (y - x) * oran).toInt().coerceIn(0, 255)
            return android.graphics.Color.argb(
                k(android.graphics.Color.alpha(a), android.graphics.Color.alpha(b)),
                k(android.graphics.Color.red(a), android.graphics.Color.red(b)),
                k(android.graphics.Color.green(a), android.graphics.Color.green(b)),
                k(android.graphics.Color.blue(a), android.graphics.Color.blue(b)),
            )
        }
        private fun saydam(renk: Int, alfa: Int) = (renk and 0x00FFFFFF) or (alfa shl 24)
        private fun karsit(renk: Int): Int = if (parlaklik(renk) > 0.42) c(0xFF14222B) else c(0xFFF4F7F9)

        /** Zemin, tuş ve vurgu renginden okunaklı bir tema kurar. [cam]: yarı saydam tuşlar ve renk geçişli zemin. */
        /**
         * [zemin2] verilirse ve [zemin]'den farklıysa zemin yukarıdan aşağıya [zemin] → [zemin2] renk geçişi olur.
         * Yazı renkleri iki rengin ortasına göre seçilir.
         */
        fun ozel(zemin: Int, tus: Int, vurgu: Int, cam: Boolean, kimlik: String = "ozel", ad: String = "Kendi temam", zemin2: Int? = null): Tema {
            val gecisli = zemin2 != null && zemin2 != zemin
            if (gecisli) {
                val orta = karistir(zemin, zemin2!!, 0.5f)
                return ozel(orta, tus, vurgu, cam, kimlik, ad).copy(
                    gorselli = true, gradUst = zemin, gradAlt = zemin2, gorselKabul = cam,
                )
            }
            val koyuZemin = parlaklik(zemin) < 0.35
            val tusRenk = if (cam) saydam(tus, 0xBF) else tus
            val ozelRenk = if (cam) saydam(karistir(tus, zemin, 0.5f), 0x80) else karistir(tus, zemin, 0.45f)
            val seritYazi = karsit(zemin)
            return Tema(
                kimlik, ad,
                zemin = zemin,
                tus = tusRenk,
                yazi = karsit(karistir(tus, zemin, if (cam) 0.25f else 0f)),
                ozel = ozelRenk,
                ozelYazi = karsit(karistir(tus, zemin, 0.5f)),
                vurgu = vurgu,
                vurguYazi = karsit(vurgu),
                golge = if (cam) saydam(c(0xFF000000), if (koyuZemin) 0x40 else 0x22) else karistir(zemin, c(0xFF000000), 0.3f),
                serit = seritYazi,
                ayrac = karistir(zemin, seritYazi, 0.25f),
                ipucu = karistir(seritYazi, zemin, 0.35f),
                balon = tus,
                basili = saydam(karsit(tus), 0x30),
                camKenar = if (cam) saydam(c(0xFFFFFFFF), if (koyuZemin) 0x33 else 0xA6) else 0,
                perde = 0,
                gorselli = cam,
                gradUst = if (cam) karistir(zemin, c(0xFFFFFFFF), if (koyuZemin) 0.12f else 0.35f) else 0,
                gradAlt = if (cam) karistir(zemin, c(0xFF000000), 0.12f) else 0,
            )
        }
    }
}
