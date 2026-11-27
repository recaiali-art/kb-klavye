package com.kb.klavye

import android.content.Context
import android.inputmethodservice.InputMethodService
import android.media.AudioManager
import android.text.InputType
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager

/**
 * K&B klavye servisi. İnternet izni yoktur; yazılanlar yalnızca bu telefonda işlenir.
 */
class KbServis : InputMethodService(), KlavyeView.Dinleyici {

    private lateinit var ayarlar: Ayarlar
    private var gorunum: KlavyeView? = null

    private var sifreAlani = false
    private var oneriAcik = true
    private var duzeltmeAcik = true
    private var otoBuyuk = true
    private var anaSayfa = Sayfa.HARF
    private var adresAlani = false

    /** Öneri seçildikten sonra eklenen boşluk; noktalama gelirse silinir. */
    private var otoBosluk = false
    private var sonShiftZamani = 0L

    private data class Duzeltme(val orijinal: String, val duzeltilmis: String, val ayirac: String)
    private var sonDuzeltme: Duzeltme? = null
    private val duzeltme_yapma = HashSet<String>()

    private val sembolGecmisi = ArrayDeque<String>()

    override fun onCreate() {
        super.onCreate()
        ayarlar = Ayarlar(this)
        Thread { Sozluk.yukle(applicationContext) }.start()
        ayarlar.sembolGecmisi.split('\u0001').filter { it.isNotEmpty() }.take(8).forEach { sembolGecmisi.addLast(it) }
    }

    override fun onCreateInputView(): View {
        val v = KlavyeView(this)
        v.dinleyici = this
        gorunum = v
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
        val adresVeyaEposta = sinif == InputType.TYPE_CLASS_TEXT && (
            varyasyon == InputType.TYPE_TEXT_VARIATION_URI ||
                varyasyon == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS ||
                varyasyon == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS)
        adresAlani = adresVeyaEposta
        val otoTamamlamaKapali = (info.inputType and InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS) != 0

        anaSayfa = when (sinif) {
            InputType.TYPE_CLASS_NUMBER -> Sayfa.SAYI
            InputType.TYPE_CLASS_PHONE -> Sayfa.TELEFON
            InputType.TYPE_CLASS_DATETIME -> Sayfa.TARIH
            else -> Sayfa.HARF
        }
        oneriAcik = ayarlar.kelimeOnerisi && !sifreAlani && anaSayfa == Sayfa.HARF
        duzeltmeAcik = ayarlar.otoDuzeltme && oneriAcik && !adresVeyaEposta && !otoTamamlamaKapali
        otoBuyuk = ayarlar.otoBuyukHarf && !sifreAlani

        v.tema = Tema.bul(ayarlar.etkinTema())
        v.ipuclari = ayarlar.ipuclari
        v.uzunBasmaMs = ayarlar.uzunBasmaMs
        v.shift = Shift.KUCUK
        v.ayarla(anaSayfa, ayarlar.rakamSatiri, seritGerekli(anaSayfa))
        sonDuzeltme = null
        otoBosluk = false
        buyukHarfGuncelle()
        onerileriGuncelle()
    }

    private fun seritGerekli(s: Sayfa): Boolean =
        !Duzen.sayisalMi(s) && (oneriAcik || (s != Sayfa.HARF && ayarlar.sonSemboller))

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        Thread { Sozluk.kaydet(applicationContext) }.start()
    }

    override fun onUpdateSelection(
        oldSelStart: Int, oldSelEnd: Int, newSelStart: Int, newSelEnd: Int,
        candidatesStart: Int, candidatesEnd: Int,
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        // İmleç kullanıcı tarafından taşındıysa geri alma artık geçerli değil.
        val d = sonDuzeltme
        if (d != null) {
            val once = currentInputConnection?.getTextBeforeCursor(64, 0)?.toString() ?: ""
            if (!once.endsWith(d.duzeltilmis + d.ayirac)) sonDuzeltme = null
        }
        if (newSelStart != newSelEnd) return
        buyukHarfGuncelle()
        onerileriGuncelle()
    }

    // ------------------------------------------------------------ Yardımcılar
    private fun onceki(n: Int = 64): String =
        currentInputConnection?.getTextBeforeCursor(n, 0)?.toString() ?: ""

    private fun mevcutKelime(): String {
        val s = onceki(48)
        var i = s.length
        while (i > 0 && (s[i - 1].isLetter() || s[i - 1] == '\'')) i--
        return s.substring(i)
    }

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

    private fun onerileriGuncelle() {
        val v = gorunum ?: return
        if (v.sayfa == Sayfa.SEMBOL1 || v.sayfa == Sayfa.SEMBOL2) {
            v.onerileriGoster(emptyList())
            v.sonSembolleriGoster(if (ayarlar.sonSemboller) sembolGecmisi.toList() else emptyList())
            return
        }
        if (!oneriAcik) {
            v.onerileriGoster(emptyList()); return
        }
        val d = sonDuzeltme
        if (d != null && onceki().endsWith(d.duzeltilmis + d.ayirac)) {
            v.geriAlGoster(d.orijinal, d.duzeltilmis)
            return
        }
        val k = mevcutKelime()
        if (k.isEmpty()) {
            v.onerileriGoster(emptyList()); return
        }
        val tamam = Sozluk.tamamla(k, 4)
        val duz = if (duzeltmeAcik && !duzeltme_yapma.contains(k.lowercase(Sozluk.TR))) Sozluk.duzelt(k) else null
        val liste = ArrayList<Oneri>()
        if (duz != null) {
            liste += Oneri(k, tirnakli = true)
            liste += Oneri(duz, kalin = true)
            tamam.firstOrNull { it != duz && it != k }?.let { liste += Oneri(it) }
        } else {
            val digerleri = tamam.filter { it != k }
            val bilinen = Sozluk.bilinen(k)
            when {
                bilinen -> {
                    // Yazılan kelime doğru: ortada o, yanlarda tamamlamalar.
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

    // ------------------------------------------------------------ Dinleyici
    override fun metin(s: String, sembolSayfasindan: Boolean) {
        val ic = currentInputConnection ?: return
        val v = gorunum ?: return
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

    /** Boşluk ya da noktalama: önce kelimeyi gerekirse düzelt, sonra ayıracı yaz. */
    private fun ayiracGir(s: String) {
        val ic = currentInputConnection ?: return
        val noktalama = s.length == 1 && s[0] in ".,!?;:"
        // Otomatik eklenen boşluktan sonra basılan boşluk çift boşluk yapmasın.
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
        if (k.isNotEmpty() && (s == " " || noktalama)) {
            val duz = if (duzeltmeAcik && !duzeltme_yapma.contains(k.lowercase(Sozluk.TR))) Sozluk.duzelt(k) else null
            if (duz != null && duz != k) {
                ic.beginBatchEdit()
                ic.deleteSurroundingText(k.length, 0)
                val ek = if (virgulBoslugu(s)) ", " else s
                ic.commitText(duz + ek, 1)
                ic.endBatchEdit()
                sonDuzeltme = Duzeltme(k, duz, ek)
                otoBosluk = ek == ", "
                return
            }
            if (!sifreAlani) Sozluk.ogren(k)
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
            TusTuru.ENTER -> enter()
            TusTuru.SAYFA -> {
                val hedef = if (tus.hedef == Sayfa.HARF) anaSayfaHarfMi() else tus.hedef
                v.ayarla(hedef, ayarlar.rakamSatiri, seritGerekli(hedef))
                if (hedef == Sayfa.HARF) buyukHarfGuncelle()
                onerileriGuncelle()
            }
            else -> Unit
        }
    }

    private fun anaSayfaHarfMi(): Sayfa = if (Duzen.sayisalMi(anaSayfa)) anaSayfa else Sayfa.HARF

    private fun enter() {
        val ic = currentInputConnection ?: return
        val bilgi = currentInputEditorInfo
        // Enter'dan önce kelimeyi tamamla (düzeltme yapılmaz, sadece öğrenilir)
        val k = mevcutKelime()
        if (k.isNotEmpty() && !sifreAlani) Sozluk.ogren(k)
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
        val ic = currentInputConnection ?: return
        val d = sonDuzeltme
        if (d != null && onceki().endsWith(d.duzeltilmis + d.ayirac)) {
            // Otomatik düzeltmeyi geri al: yazılan hâli geri getir ve bir daha düzeltme.
            ic.beginBatchEdit()
            ic.deleteSurroundingText(d.duzeltilmis.length + d.ayirac.length, 0)
            ic.commitText(d.orijinal, 1)
            ic.endBatchEdit()
            duzeltme_yapma.add(d.orijinal.lowercase(Sozluk.TR))
            Sozluk.ogren(d.orijinal, hemen = true)
            sonDuzeltme = null
        } else {
            val secili = ic.getSelectedText(0)
            if (secili != null && secili.isNotEmpty()) {
                ic.commitText("", 1)
            } else {
                sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
            }
        }
        otoBosluk = false
        buyukHarfGuncelle()
        onerileriGuncelle()
    }

    override fun oneriSecildi(oneri: Oneri) {
        val ic = currentInputConnection ?: return
        val k = mevcutKelime()
        ic.beginBatchEdit()
        if (k.isNotEmpty()) ic.deleteSurroundingText(k.length, 0)
        ic.commitText(oneri.metin + " ", 1)
        ic.endBatchEdit()
        if (oneri.tirnakli) {
            duzeltme_yapma.add(oneri.metin.lowercase(Sozluk.TR))
            Sozluk.ogren(oneri.metin, hemen = true)
        } else {
            Sozluk.ogren(oneri.metin)
        }
        otoBosluk = true
        sonDuzeltme = null
        gorunum?.let { if (it.shift == Shift.TEK) it.shift = Shift.KUCUK }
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
            v.performHapticFeedback(
                HapticFeedbackConstants.KEYBOARD_TAP,
                HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING,
            )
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
        if (!ayarlar.sonSemboller) return
        sembolGecmisi.remove(s)
        sembolGecmisi.addFirst(s)
        while (sembolGecmisi.size > 8) sembolGecmisi.removeLast()
        ayarlar.sembolGecmisi = sembolGecmisi.joinToString("\u0001")
    }
}
