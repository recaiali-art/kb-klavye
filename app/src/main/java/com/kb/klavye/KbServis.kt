package com.kb.klavye

import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.inputmethodservice.InputMethodService
import android.inputmethodservice.InputMethodService.Insets
import android.media.AudioManager
import android.os.Build
import android.text.InputType
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.View
import android.view.WindowInsetsController
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager

/**
 * K&B klavye servisi. İnternet izni yoktur; yazılanlar, pano ve sözlük yalnızca bu telefonda işlenir.
 */
class KbServis : InputMethodService(), KlavyeView.Dinleyici {

    private lateinit var ayarlar: Ayarlar
    private var gorunum: KlavyeView? = null

    private var sifreAlani = false
    private var adresAlani = false
    private var oneriAcik = true
    private var duzeltmeAcik = true
    private var otoBuyuk = true
    private var anaSayfa = Sayfa.HARF
    /** Uygulama gizli öğrenme istedi (ör. tarayıcının gizli sekmesi) ya da kullanıcı gizli modu açtı. */
    private var gizli = false
    private var alanGizli = false

    private var otoBosluk = false
    private var sonShiftZamani = 0L

    private data class Duzeltme(val orijinal: String, val duzeltilmis: String, val ayirac: String)
    private var sonDuzeltme: Duzeltme? = null
    private val duzeltmeYapma = HashSet<String>()

    private val sembolGecmisi = ArrayDeque<String>()

    // Paneller
    private var panoPaneli: PanoPaneli? = null
    private var emojiPaneli: EmojiPaneli? = null
    private var hassasUyari = false
    private var aramaMetni: String? = null
    /** Açık arama kutusu panoda mı arıyor (değilse emojide). */
    private var panoAramasi = false

    private var pano: ClipboardManager? = null
    private val panoDinleyici = ClipboardManager.OnPrimaryClipChangedListener { panoDegisti() }

    override fun onCreate() {
        super.onCreate()
        ayarlar = Ayarlar(this)
        Thread {
            Sozluk.yukle(applicationContext)
            Emojiler.yukle(applicationContext)
            KisayolDeposu.yukle(applicationContext)
        }.start()
        ayarlar.sembolGecmisi.split('\u0001').filter { it.isNotEmpty() }.take(8).forEach { sembolGecmisi.addLast(it) }
        pano = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        pano?.addPrimaryClipChangedListener(panoDinleyici)
    }

    override fun onDestroy() {
        pano?.removePrimaryClipChangedListener(panoDinleyici)
        super.onDestroy()
    }

    override fun onCreateInputView(): View {
        val v = KlavyeView(this)
        v.dinleyici = this
        gorunum = v
        v.altRenkDegisti = { gezinmeCubugunuBoya(v.tema) }
        panoPaneli = PanoPaneli(v)
        emojiPaneli = EmojiPaneli(v)
        return v
    }

    override fun onEvaluateFullscreenMode(): Boolean = false

    override fun onStartInputView(info: EditorInfo, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        ayarlar = Ayarlar(this)
        val v = gorunum ?: return

        val sinif = info.inputType and InputType.TYPE_MASK_CLASS
        val varyasyon = info.inputType and InputType.TYPE_MASK_VARIATION
        sifreAlani = (sinif == InputType.TYPE_CLASS_TEXT && (
            varyasyon == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                varyasyon == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                varyasyon == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD)) ||
            (sinif == InputType.TYPE_CLASS_NUMBER && varyasyon == InputType.TYPE_NUMBER_VARIATION_PASSWORD)
        adresAlani = sinif == InputType.TYPE_CLASS_TEXT && (
            varyasyon == InputType.TYPE_TEXT_VARIATION_URI ||
                varyasyon == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS ||
                varyasyon == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS)
        val otoTamamlamaKapali = (info.inputType and InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS) != 0
        alanGizli = (info.imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) != 0

        anaSayfa = when (sinif) {
            InputType.TYPE_CLASS_NUMBER -> Sayfa.SAYI
            InputType.TYPE_CLASS_PHONE -> Sayfa.TELEFON
            InputType.TYPE_CLASS_DATETIME -> Sayfa.TARIH
            else -> Sayfa.HARF
        }
        oneriAcik = ayarlar.kelimeOnerisi && !sifreAlani && anaSayfa == Sayfa.HARF
        duzeltmeAcik = ayarlar.otoDuzeltme && oneriAcik && !adresAlani && !otoTamamlamaKapali
        otoBuyuk = ayarlar.otoBuyukHarf && !sifreAlani
        gizli = ayarlar.gizliMod || alanGizli

        v.tema = ayarlar.temaNesnesi()
        v.tusAra = ayarlar.tusAraligi
        v.modAyarla(ayarlar.mod, ayarlar.tekelSag, ayarlar.olcek, ayarlar.altBosluk, ayarlar.yuzenX, ayarlar.yuzenY)
        v.gorselAyarla(if (v.tema.gorselKabul) gorselYukle() else null, ayarlar.gorselBulanik, ayarlar.gorselPerde)
        v.boyutModu = false
        v.modSecimAcik = false
        gezinmeCubugunuBoya(v.tema)
        v.ipuclari = ayarlar.ipuclari
        v.uzunBasmaMs = ayarlar.uzunBasmaMs
        v.imlecAcik = ayarlar.imlecKaydirma
        v.kaydirSilAcik = ayarlar.kaydirarakSil
        v.gizli = gizli
        v.aracAcik = false
        v.panel = null
        aramaMetni = null
        panoAramasi = false
        v.aramaGoster(null, emptyList())
        v.shift = Shift.KUCUK
        v.ayarla(anaSayfa, ayarlar.rakamSatiri, !Duzen.sayisalMi(anaSayfa))
        sonDuzeltme = null
        otoBosluk = false
        buyukHarfGuncelle()
        onerileriGuncelle()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        gorunum?.panel = null
        Thread { Sozluk.kaydet(applicationContext) }.start()
    }

    override fun onUpdateSelection(
        oldSelStart: Int, oldSelEnd: Int, newSelStart: Int, newSelEnd: Int,
        candidatesStart: Int, candidatesEnd: Int,
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        val d = sonDuzeltme
        if (d != null && !onceki().endsWith(d.duzeltilmis + d.ayirac)) sonDuzeltme = null
        if (newSelStart != newSelEnd || aramaMetni != null) return
        buyukHarfGuncelle()
        onerileriGuncelle()
    }

    // ------------------------------------------------------------ Yardımcılar
    private fun onceki(n: Int = 64): String =
        currentInputConnection?.getTextBeforeCursor(n, 0)?.toString() ?: ""

    private fun mevcutKelime(): String {
        val s = onceki(48)
        var i = s.length
        while (i > 0 && (s[i - 1].isLetterOrDigit() || s[i - 1] == '\'')) i--
        val k = s.substring(i)
        // Yalnızca harften oluşan kelimeler öneri/düzeltme alır; kısayollar rakam içerebilir.
        return k
    }

    private fun harfKelime(k: String) = k.isNotEmpty() && k.all { it.isLetter() || it == '\'' }

    private fun buyukHarfGuncelle() {
        val v = gorunum ?: return
        if (v.shift == Shift.KILIT) return
        if (v.sayfa != Sayfa.HARF) return
        val ic = currentInputConnection
        val bilgi = currentInputEditorInfo
        if (!otoBuyuk || ic == null || bilgi == null) {
            if (v.shift == Shift.TEK && System.currentTimeMillis() - sonShiftZamani > 600) v.shift = Shift.KUCUK
            return
        }
        val mod = ic.getCursorCapsMode(bilgi.inputType)
        v.shift = if (mod != 0) Shift.TEK else Shift.KUCUK
    }

    private fun kisayolBul(k: String): String? =
        if (k.isEmpty() || sifreAlani || anaSayfa != Sayfa.HARF) null else KisayolDeposu.bul(this, k)

    /** Önizlemesi kapatılan ya da yapıştırılan son pano metni; tekrar gösterilmez. */
    private var panoOnizlemeGizlenen: String? = null

    /** Alan boşken ya da kelime arasında değilken, son 10 dakikada kopyalanan metni şeritte önerir. */
    private fun panoOnizlemesi(k: String): String? {
        if (k.isNotEmpty() || sifreAlani || !ayarlar.panoGecmisi) return null
        val son = PanoDeposu.liste(this, ayarlar.panoSureMs).maxByOrNull { it.zaman } ?: return null
        if (System.currentTimeMillis() - son.zaman > 10 * 60_000L) return null
        if (son.metin == panoOnizlemeGizlenen) return null
        return son.metin
    }

    override fun panoOnizlemeKapat() {
        panoOnizlemeGizlenen = gorunum?.panoOnizleme
        gorunum?.panoOnizleme = null
    }

    private fun selam(): String {
        val saat = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        return when {
            saat < 5 -> "İyi geceler"
            saat < 11 -> "Günaydın"
            saat < 17 -> "İyi günler"
            saat < 22 -> "İyi akşamlar"
            else -> "İyi geceler"
        }
    }

    /** Yazı alanı tamamen boşsa: saate göre selam + en çok kullanılan ifadeler (toplam 3). */
    private fun hazirIfadeler(): List<String> {
        if (!ayarlar.ifadeOner || sifreAlani || adresAlani) return emptyList()
        val ic = currentInputConnection ?: return emptyList()
        val once = ic.getTextBeforeCursor(1, 0)?.toString() ?: ""
        val sonra = ic.getTextAfterCursor(1, 0)?.toString() ?: ""
        if (once.isNotEmpty() || sonra.isNotEmpty()) return emptyList()
        val liste = ArrayList<String>()
        if (ayarlar.saateGoreSelam) liste += selam()
        val sayac = ayarlar.ifadeSayaclari
        ayarlar.ifadeler.withIndex()
            .sortedWith(compareByDescending<IndexedValue<String>> { sayac[it.value] ?: 0 }.thenBy { it.index })
            .map { it.value }
            .filter { a -> liste.none { it.equals(a, ignoreCase = true) } }
            .take(3 - liste.size)
            .forEach { liste += it }
        return liste
    }

    private fun ifadeNormal(s: String) = s.trim().trimEnd('.', ',', '!', '?', ';', ':').lowercase(Sozluk.TR)

    /** Mesaja liste dışından değil, listedeki bir ifadeyle başlanmışsa onu öne almak için sayar. */
    private fun ifadeyiOgrenKontrol() {
        if (!ayarlar.ifadeOgren || gizli || sifreAlani) return
        val once = onceki(80)
        if (once.isEmpty() || once.length >= 80) return
        val n = ifadeNormal(once)
        ayarlar.ifadeler.firstOrNull { ifadeNormal(it) == n }?.let { ayarlar.ifadeKullanildi(it) }
    }

    override fun ifadeSecildi(ifade: String) {
        val ic = currentInputConnection ?: return
        ic.commitText("$ifade ", 1)
        if (ayarlar.ifadeOgren && !gizli && ayarlar.ifadeler.contains(ifade)) ayarlar.ifadeKullanildi(ifade)
        otoBosluk = false
        sonDuzeltme = null
        gorunum?.let { if (it.shift == Shift.TEK) it.shift = Shift.KUCUK }
        buyukHarfGuncelle()
        onerileriGuncelle()
    }

    private fun onerileriGuncelle() {
        val v = gorunum ?: return
        v.panoOnizleme = null
        v.ifadeler = emptyList()
        if (v.sayfa == Sayfa.SEMBOL1 || v.sayfa == Sayfa.SEMBOL2) {
            v.onerileriGoster(emptyList())
            v.sonSembolleriGoster(if (ayarlar.sonSemboller) sembolGecmisi.toList() else emptyList())
            return
        }
        val d = sonDuzeltme
        if (oneriAcik && d != null && onceki().endsWith(d.duzeltilmis + d.ayirac)) {
            v.geriAlGoster(d.orijinal, d.duzeltilmis)
            return
        }
        val k = mevcutKelime()
        val kisa = kisayolBul(k)
        if (kisa != null) {
            v.onerileriGoster(emptyList())
            v.kisayolGoster(kisa)
            return
        }
        if (!oneriAcik || !harfKelime(k)) {
            v.onerileriGoster(emptyList())
            val pano = panoOnizlemesi(k)
            v.panoOnizleme = pano
            if (pano == null && k.isEmpty() && v.sayfa == Sayfa.HARF) {
                v.ifadeIlkKalin = ayarlar.saateGoreSelam
                v.ifadeler = hazirIfadeler()
            }
            return
        }
        val tamam = Sozluk.tamamla(k, 4)
        val duz = if (duzeltmeAcik && !duzeltmeYapma.contains(k.lowercase(Sozluk.TR))) Sozluk.duzelt(k) else null
        val liste = ArrayList<Oneri>()
        if (duz != null) {
            liste += Oneri(k, tirnakli = true)
            liste += Oneri(duz, kalin = true)
            tamam.firstOrNull { it != duz && it != k }?.let { liste += Oneri(it) }
        } else {
            val digerleri = tamam.filter { it != k }
            when {
                Sozluk.bilinen(k) -> {
                    digerleri.getOrNull(0)?.let { liste += Oneri(it) }
                    liste += Oneri(k, kalin = true)
                    digerleri.getOrNull(1)?.let { liste += Oneri(it) }
                }
                digerleri.isNotEmpty() -> {
                    liste += Oneri(k, tirnakli = true)
                    liste += Oneri(digerleri[0], kalin = true)
                    digerleri.getOrNull(1)?.let { liste += Oneri(it) }
                }
                else -> liste += Oneri(k, tirnakli = true)
            }
        }
        v.onerileriGoster(liste)
    }

    private fun ogren(k: String, hemen: Boolean = false) {
        if (!gizli && !sifreAlani) Sozluk.ogren(k, hemen)
    }

    // ------------------------------------------------------------ Yazma
    override fun metin(s: String, sembolSayfasindan: Boolean) {
        // Emoji araması açıksa harfler arama kutusuna gider.
        val ara = aramaMetni
        if (ara != null) {
            when {
                s == " " -> aramaGuncelle("$ara ")
                s.length == 1 && (s[0].isLetterOrDigit() || panoAramasi) -> aramaGuncelle(ara + s.lowercase(Sozluk.TR))
            }
            return
        }
        val ic = currentInputConnection ?: return
        val v = gorunum ?: return
        if (s == " " || (s.length == 1 && s[0] in ".,!?")) ifadeyiOgrenKontrol()
        val kelimeKarakteri = s.length == 1 && (s[0].isLetterOrDigit() || s[0] == '\'')
        if (kelimeKarakteri) {
            ic.commitText(s, 1)
            otoBosluk = false
            sonDuzeltme = null
            if (v.shift == Shift.TEK) v.shift = Shift.KUCUK
        } else {
            ayiracGir(s)
        }
        if (sembolSayfasindan && !kelimeKarakteri && s.isNotBlank()) sembolKaydet(s)
        buyukHarfGuncelle()
        onerileriGuncelle()
    }

    /** Boşluk ya da noktalama: önce kısayolu aç / kelimeyi gerekirse düzelt, sonra ayıracı yaz. */
    private fun ayiracGir(s: String) {
        val ic = currentInputConnection ?: return
        val noktalama = s.length == 1 && s[0] in ".,!?;:"
        if (otoBosluk && s == " ") {
            otoBosluk = false
            return
        }
        if (otoBosluk && noktalama) {
            if (onceki(1) == " ") ic.deleteSurroundingText(1, 0)
            ic.commitText("$s ", 1)
            otoBosluk = true
            sonDuzeltme = null
            return
        }
        otoBosluk = false
        val k = mevcutKelime()
        if (s == " ") {
            val kisa = kisayolBul(k)
            if (kisa != null) {
                ic.beginBatchEdit()
                ic.deleteSurroundingText(k.length, 0)
                ic.commitText("$kisa ", 1)
                ic.endBatchEdit()
                sonDuzeltme = null
                return
            }
        }
        if (harfKelime(k) && (s == " " || noktalama)) {
            val duz = if (duzeltmeAcik && !duzeltmeYapma.contains(k.lowercase(Sozluk.TR))) Sozluk.duzelt(k) else null
            if (duz != null && duz != k) {
                val ek = if (virgulBoslugu(s)) ", " else s
                ic.beginBatchEdit()
                ic.deleteSurroundingText(k.length, 0)
                ic.commitText(duz + ek, 1)
                ic.endBatchEdit()
                sonDuzeltme = Duzeltme(k, duz, ek)
                otoBosluk = ek == ", "
                return
            }
            ogren(k)
        }
        sonDuzeltme = null
        if (virgulBoslugu(s)) {
            ic.commitText(", ", 1)
            otoBosluk = true
            return
        }
        ic.commitText(s, 1)
    }

    /** Virgülden sonra kendiliğinden boşluk; sayılarda (3,5) ve adres/e-posta alanlarında eklenmez. */
    private fun virgulBoslugu(s: String): Boolean {
        if (s != "," || adresAlani || sifreAlani) return false
        val once = onceki(1)
        return !(once.isNotEmpty() && once[0].isDigit())
    }

    override fun ozelTus(tus: Tus) {
        val v = gorunum ?: return
        when (tus.tur) {
            TusTuru.SHIFT -> {
                val simdi = System.currentTimeMillis()
                v.shift = when (v.shift) {
                    Shift.KUCUK -> Shift.TEK
                    Shift.TEK -> if (simdi - sonShiftZamani < 350) Shift.KILIT else Shift.KUCUK
                    Shift.KILIT -> Shift.KUCUK
                }
                sonShiftZamani = simdi
            }
            TusTuru.BOSLUK -> metin(" ", false)
            TusTuru.ENTER -> if (aramaMetni != null) aramaKapat() else enter()
            TusTuru.EMOJI -> emojiAc()
            TusTuru.SAYFA -> {
                val hedef = if (tus.hedef == Sayfa.HARF && Duzen.sayisalMi(anaSayfa)) anaSayfa else tus.hedef
                v.ayarla(hedef, ayarlar.rakamSatiri, !Duzen.sayisalMi(hedef))
                if (hedef == Sayfa.HARF) buyukHarfGuncelle()
                onerileriGuncelle()
            }
            else -> Unit
        }
    }

    private fun enter() {
        val ic = currentInputConnection ?: return
        val bilgi = currentInputEditorInfo
        val k = mevcutKelime()
        if (harfKelime(k)) ogren(k)
        otoBosluk = false
        sonDuzeltme = null
        val eylem = (bilgi?.imeOptions ?: 0) and EditorInfo.IME_MASK_ACTION
        val enterYok = ((bilgi?.imeOptions ?: 0) and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0
        val cokSatir = ((bilgi?.inputType ?: 0) and InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0
        if (!enterYok && !cokSatir && eylem != EditorInfo.IME_ACTION_NONE && eylem != EditorInfo.IME_ACTION_UNSPECIFIED) {
            ic.performEditorAction(eylem)
        } else {
            sendKeyChar('\n')
        }
        buyukHarfGuncelle()
        onerileriGuncelle()
    }

    override fun silBasildi() {
        val ara = aramaMetni
        if (ara != null) {
            if (ara.isNotEmpty()) aramaGuncelle(ara.dropLast(1))
            return
        }
        val ic = currentInputConnection ?: return
        val d = sonDuzeltme
        if (d != null && onceki().endsWith(d.duzeltilmis + d.ayirac)) {
            ic.beginBatchEdit()
            ic.deleteSurroundingText(d.duzeltilmis.length + d.ayirac.length, 0)
            ic.commitText(d.orijinal, 1)
            ic.endBatchEdit()
            duzeltmeYapma.add(d.orijinal.lowercase(Sozluk.TR))
            ogren(d.orijinal, hemen = true)
            sonDuzeltme = null
        } else {
            val secili = ic.getSelectedText(0)
            if (secili != null && secili.isNotEmpty()) ic.commitText("", 1)
            else sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
        }
        otoBosluk = false
        if (gorunum?.panel == null) {
            buyukHarfGuncelle()
            onerileriGuncelle()
        }
    }

    override fun kelimeSil(adet: Int) {
        val ic = currentInputConnection ?: return
        val s = onceki(400)
        var i = s.length
        repeat(adet) {
            while (i > 0 && s[i - 1].isWhitespace()) i--
            if (i > 0 && !s[i - 1].isLetterOrDigit()) {
                while (i > 0 && !s[i - 1].isLetterOrDigit() && !s[i - 1].isWhitespace()) i--
            } else {
                while (i > 0 && s[i - 1].isLetterOrDigit()) i--
            }
        }
        val n = s.length - i
        if (n > 0) ic.deleteSurroundingText(n, 0)
        sonDuzeltme = null
        otoBosluk = false
        buyukHarfGuncelle()
        onerileriGuncelle()
    }

    override fun imlecKaydir(adim: Int) {
        val kod = if (adim > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
        repeat(kotlin.math.abs(adim)) { sendDownUpKeyEvents(kod) }
        sonDuzeltme = null
        otoBosluk = false
    }

    override fun oneriSecildi(oneri: Oneri) {
        val ic = currentInputConnection ?: return
        val k = mevcutKelime()
        ic.beginBatchEdit()
        if (k.isNotEmpty()) ic.deleteSurroundingText(k.length, 0)
        ic.commitText(oneri.metin + " ", 1)
        ic.endBatchEdit()
        if (oneri.tirnakli) {
            duzeltmeYapma.add(oneri.metin.lowercase(Sozluk.TR))
            ogren(oneri.metin, hemen = true)
        } else {
            ogren(oneri.metin)
        }
        otoBosluk = true
        sonDuzeltme = null
        gorunum?.let { if (it.shift == Shift.TEK) it.shift = Shift.KUCUK }
        buyukHarfGuncelle()
        onerileriGuncelle()
    }

    override fun kisayolSecildi() {
        val ic = currentInputConnection ?: return
        val k = mevcutKelime()
        val kisa = kisayolBul(k) ?: return
        ic.beginBatchEdit()
        ic.deleteSurroundingText(k.length, 0)
        ic.commitText("$kisa ", 1)
        ic.endBatchEdit()
        otoBosluk = true
        buyukHarfGuncelle()
        onerileriGuncelle()
    }

    override fun geriAlSecildi() = silBasildi()

    override fun shiftKilitle() {
        gorunum?.shift = Shift.KILIT
        sonShiftZamani = 0L
    }

    override fun bosluktaUzunBasildi() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.showInputMethodPicker()
    }

    override fun geriBildirim(tus: Tus) {
        val v = gorunum ?: return
        if (ayarlar.titresim) {
            @Suppress("DEPRECATION")
            v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP, HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING)
        }
        if (ayarlar.tusSesi) {
            val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val efekt = when (tus.tur) {
                TusTuru.SIL -> AudioManager.FX_KEYPRESS_DELETE
                TusTuru.ENTER -> AudioManager.FX_KEYPRESS_RETURN
                TusTuru.BOSLUK -> AudioManager.FX_KEYPRESS_SPACEBAR
                else -> AudioManager.FX_KEYPRESS_STANDARD
            }
            am.playSoundEffect(efekt, -1f)
        }
    }

    private fun sembolKaydet(s: String) {
        if (!ayarlar.sonSemboller || gizli) return
        sembolGecmisi.remove(s)
        sembolGecmisi.addFirst(s)
        while (sembolGecmisi.size > 8) sembolGecmisi.removeLast()
        ayarlar.sembolGecmisi = sembolGecmisi.joinToString("\u0001")
    }

    // ------------------------------------------------------------ Araç çubuğu
    override fun aracSecildi(kimlik: String) {
        val v = gorunum ?: return
        when (kimlik) {
            "ac" -> v.aracAcik = true
            "kapat" -> v.aracAcik = false
            "pano" -> { v.aracAcik = false; panoAc() }
            "gizli" -> {
                ayarlar.gizliMod = !ayarlar.gizliMod
                gizli = ayarlar.gizliMod || alanGizli
                v.gizli = gizli
                v.aracAcik = false
                onerileriGuncelle()
            }
            "tema" -> {
                val liste = ayarlar.tumTemalar()
                val simdiki = liste.indexOfFirst { it.kimlik == v.tema.kimlik }
                val yeni = liste[(simdiki + 1) % liste.size]
                ayarlar.tema = yeni.kimlik
                v.tema = yeni
                v.gorselAyarla(if (yeni.gorselKabul) gorselYukle() else null, ayarlar.gorselBulanik, ayarlar.gorselPerde)
                gezinmeCubugunuBoya(yeni)
            }
            "kisayol" -> { v.aracAcik = false; uygulamayiAc("kisayollar") }
            "mod" -> { v.aracAcik = false; v.modSecimAcik = true }
            "ayarlar" -> { v.aracAcik = false; uygulamayiAc(null) }
        }
    }

    /** Klavyenin altındaki Android gezinme çubuğunu klavyenin alt rengine boyar; simgeleri zemine göre açık/koyu yapar. */
    private fun gezinmeCubugunuBoya(t: Tema) {
        val w = window?.window ?: return
        val v = gorunum
        val renk = when {
            ayarlar.mod == "yuzen" -> Color.TRANSPARENT
            t.gorselli && v != null && v.gorselVar && v.altRenk != 0 -> v.altRenk
            t.gorselli -> t.gradAlt
            else -> t.zemin
        }
        runCatching {
            w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
            @Suppress("DEPRECATION")
            w.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION)
            @Suppress("DEPRECATION")
            w.navigationBarColor = renk
            val acik = if (renk == Color.TRANSPARENT) !t.kimlik.contains("koyu") else Color.luminance(renk) > 0.5f
            if (Build.VERSION.SDK_INT >= 30) {
                w.insetsController?.setSystemBarsAppearance(
                    if (acik) WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS else 0,
                    WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS,
                )
            } else {
                @Suppress("DEPRECATION")
                val dv = w.decorView
                @Suppress("DEPRECATION")
                val bayrak = View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
                @Suppress("DEPRECATION")
                dv.systemUiVisibility = if (acik) dv.systemUiVisibility or bayrak else dv.systemUiVisibility and bayrak.inv()
            }
        }
    }

    // ------------------------------------------------------------ Klavye modları
    override fun modSecildi(mod: String) {
        val v = gorunum ?: return
        v.modSecimAcik = false
        if (mod == "boyut") {
            if (v.mod == "yuzen") {
                ayarlar.mod = "tam"
                v.modAyarla("tam", ayarlar.tekelSag, ayarlar.olcek, ayarlar.altBosluk, ayarlar.yuzenX, ayarlar.yuzenY)
            }
            v.boyutModu = true
        } else {
            ayarlar.mod = mod
            v.modAyarla(mod, ayarlar.tekelSag, ayarlar.olcek, ayarlar.altBosluk, ayarlar.yuzenX, ayarlar.yuzenY)
            gezinmeCubugunuBoya(v.tema)
        }
    }

    override fun boyutKaydet(olcek: Float, altBosluk: Float) {
        ayarlar.olcek = olcek
        ayarlar.altBosluk = altBosluk
    }

    override fun yuzenKonumKaydet(x: Float, y: Float) {
        ayarlar.yuzenX = x
        ayarlar.yuzenY = y
    }

    override fun tekelTarafDegistir() {
        val v = gorunum ?: return
        ayarlar.tekelSag = !ayarlar.tekelSag
        v.modAyarla("tekel", ayarlar.tekelSag, ayarlar.olcek, ayarlar.altBosluk, ayarlar.yuzenX, ayarlar.yuzenY)
    }

    /** Yüzen modda uygulama tam ekran kalır; yalnızca klavye kartı dokunmaya açıktır. */
    override fun onComputeInsets(outInsets: Insets) {
        super.onComputeInsets(outInsets)
        val v = gorunum ?: return
        if (v.mod != "yuzen" || !v.isShown) return
        val konum = IntArray(2)
        v.getLocationInWindow(konum)
        val alt = konum[1] + v.height
        outInsets.contentTopInsets = alt
        outInsets.visibleTopInsets = alt
        outInsets.touchableInsets = Insets.TOUCHABLE_INSETS_REGION
        val k = v.kartRect
        outInsets.touchableRegion.set(
            konum[0] + k.left.toInt(), konum[1] + k.top.toInt(),
            konum[0] + k.right.toInt(), konum[1] + k.bottom.toInt(),
        )
    }

    // ------------------------------------------------------------ Cam görseli
    private var gorselOnbellek: android.graphics.Bitmap? = null
    private var gorselZamani = 0L

    private fun gorselYukle(): android.graphics.Bitmap? {
        if (!ayarlar.camGorsel) return null
        val f = java.io.File(filesDir, GorselDeposu.DOSYA)
        if (!f.exists()) return null
        if (gorselOnbellek != null && gorselZamani == f.lastModified()) return gorselOnbellek
        val bmp = runCatching { android.graphics.BitmapFactory.decodeFile(f.absolutePath) }.getOrNull()
        gorselOnbellek = bmp
        gorselZamani = f.lastModified()
        return bmp
    }

    private fun uygulamayiAc(ekran: String?) {
        val i = Intent(this, MainActivity::class.java)
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        if (ekran != null) i.putExtra("ekran", ekran)
        startActivity(i)
    }

    // ------------------------------------------------------------ Pano
    private fun panoDegisti() {
        if (!ayarlar.panoGecmisi || gizli) return
        val klip = runCatching { pano?.primaryClip }.getOrNull() ?: return
        val aciklama = klip.description
        val hassas = Build.VERSION.SDK_INT >= 24 &&
            (aciklama?.extras?.getBoolean(if (Build.VERSION.SDK_INT >= 33) ClipDescription.EXTRA_IS_SENSITIVE else "android.content.extra.IS_SENSITIVE") == true)
        if (hassas && ayarlar.hassasKaydetme) {
            hassasUyari = true
            panoPaneliGuncelle()
            return
        }
        if (klip.itemCount == 0) return
        val metin = klip.getItemAt(0).coerceToText(this)?.toString() ?: return
        if (metin.isBlank() || metin.length > 5000) return
        PanoDeposu.ekle(this, metin)
        panoPaneliGuncelle()
        if (gorunum?.isShown == true) onerileriGuncelle()
    }

    private fun panoPaneliGuncelle() {
        val p = panoPaneli ?: return
        p.kayitlar = PanoDeposu.liste(this, ayarlar.panoSureMs)
        p.hassasUyari = hassasUyari
        p.sureMetni = ayarlar.panoSureMetni
        gorunum?.invalidate()
    }

    private fun panoAc() {
        val v = gorunum ?: return
        panoPaneliGuncelle()
        v.panel = panoPaneli
    }

    override fun panelKapat() {
        val v = gorunum ?: return
        v.panel = null
        hassasUyari = false
        buyukHarfGuncelle()
        onerileriGuncelle()
    }

    override fun panoYapistir(metin: String) {
        val v = gorunum
        if (aramaMetni != null && v != null) {
            aramaMetni = null
            panoAramasi = false
            v.aramaGoster(null, emptyList())
            v.ayarla(anaSayfa, ayarlar.rakamSatiri, !Duzen.sayisalMi(anaSayfa))
        }
        panoOnizlemeGizlenen = metin
        currentInputConnection?.commitText(metin, 1)
        panelKapat()
    }

    override fun panoSil(metin: String) {
        PanoDeposu.sil(this, metin)
        panoPaneliGuncelle()
    }

    override fun panoAyarlari() {
        uygulamayiAc("pano")
    }

    override fun panoAramaBaslat() {
        val v = gorunum ?: return
        v.panel = null
        v.ayarla(Sayfa.HARF, false, true)
        v.shift = Shift.KUCUK
        panoAramasi = true
        aramaGuncelle("")
    }

    override fun panoSabitle(metin: String) {
        PanoDeposu.sabitle(this, metin)
        panoPaneliGuncelle()
    }

    override fun panoTemizle() {
        PanoDeposu.temizle(this)
        hassasUyari = false
        panoPaneliGuncelle()
    }

    // ------------------------------------------------------------ Emoji
    private fun sonEmojiler(): List<String> = ayarlar.sonEmojiler.split('\u0001').filter { it.isNotEmpty() }

    private fun tonTercihleri(): Map<String, String> = ayarlar.emojiTonlari.split('\u0001')
        .mapNotNull { s -> s.indexOf('=').takeIf { it > 0 }?.let { s.substring(0, it) to s.substring(it + 1) } }
        .toMap()

    private fun emojiAc() {
        val v = gorunum ?: return
        val p = emojiPaneli ?: return
        p.sonKullanilanlar = sonEmojiler()
        p.tonTercihleri = tonTercihleri()
        p.sekme = if (p.sonKullanilanlar.isEmpty()) 1 else 0
        v.panel = p
    }

    override fun emojiSecildi(emoji: String, taban: String) {
        currentInputConnection?.commitText(emoji, 1)
        otoBosluk = false
        if (!gizli) {
            val son = sonEmojiler().toMutableList()
            son.remove(emoji)
            son.add(0, emoji)
            ayarlar.sonEmojiler = son.take(32).joinToString("\u0001")
            if (taban != emoji && Emojiler.bul(taban)?.tonlar?.contains(emoji) == true) {
                val t = tonTercihleri().toMutableMap()
                t[taban] = emoji
                ayarlar.emojiTonlari = t.entries.joinToString("\u0001") { "${it.key}=${it.value}" }
                emojiPaneli?.tonTercihleri = t
            } else if (taban == emoji && Emojiler.bul(taban)?.tonlar?.isNotEmpty() == true) {
                val t = tonTercihleri().toMutableMap()
                if (t.remove(taban) != null) {
                    ayarlar.emojiTonlari = t.entries.joinToString("\u0001") { "${it.key}=${it.value}" }
                    emojiPaneli?.tonTercihleri = t
                }
            }
            emojiPaneli?.sonKullanilanlar = sonEmojiler()
        }
        gorunum?.invalidate()
    }

    override fun emojiAramaBaslat() {
        val v = gorunum ?: return
        v.panel = null
        v.ayarla(Sayfa.HARF, false, true)
        v.shift = Shift.KUCUK
        panoAramasi = false
        aramaGuncelle("")
    }

    private fun aramaGuncelle(metin: String) {
        aramaMetni = metin
        if (panoAramasi) {
            val aranan = metin.trim()
            val sonuclar = PanoDeposu.liste(this, ayarlar.panoSureMs).map { it.metin }
                .filter { aranan.isEmpty() || it.lowercase(Sozluk.TR).contains(aranan) }
            gorunum?.aramaGoster(metin, sonuclar, pano = true)
            return
        }
        val sonuc = Emojiler.ara(metin).map { e -> tonTercihleri()[e.ch] ?: e.ch }
        gorunum?.aramaGoster(metin, sonuc)
    }

    override fun aramaKapat() {
        val v = gorunum ?: return
        aramaMetni = null
        v.aramaGoster(null, emptyList())
        v.ayarla(anaSayfa, ayarlar.rakamSatiri, !Duzen.sayisalMi(anaSayfa))
        if (panoAramasi) { panoAramasi = false; panoAc() } else emojiAc()
    }
}
