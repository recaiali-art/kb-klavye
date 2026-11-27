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
            zemin = c(0xFF9DBACB), tus = c(0x8CFFFFFF), yazi = c(0xFF0E2B3A),
            ozel = c(0x47FFFFFF), ozelYazi = c(0xFF0E2B3A),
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
    }
}
