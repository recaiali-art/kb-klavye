package com.kb.klavye

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Lacivert = Color(0xFF0E4464)
private val Zemin = Color(0xFFF4F5F7)
private val Metin = Color(0xFF161A20)
private val Soluk = Color(0xFF4A515C)
private val Cizgi = Color(0xFFECEEF2)

class MainActivity : ComponentActivity() {

    private var durum by mutableStateOf(Durum(false, false, false))
    private var ekran by mutableStateOf("ana")

    data class Durum(val etkin: Boolean, val varsayilan: Boolean, val bitti: Boolean)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        durum = durumOku()
        ekran = intent?.getStringExtra("ekran") ?: "ana"
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Lacivert, background = Zemin, surface = Color.White)) {
                Box(Modifier.fillMaxSize().background(Zemin).safeDrawingPadding()) {
                    val d = durum
                    if (!d.etkin || !d.varsayilan || !d.bitti) {
                        KurulumEkrani(
                            durum = d,
                            etkinlestir = { startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) },
                            sec = { (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker() },
                            bitir = {
                                Ayarlar(this@MainActivity).kurulumBitti = true
                                durum = durumOku()
                            },
                        )
                    } else {
                        BackHandler(enabled = ekran != "ana") { ekran = "ana" }
                        val geri = { ekran = "ana" }
                        val ozelId = if (ekran.startsWith("ozeltema:")) ekran.removePrefix("ozeltema:") else null
                        if (ozelId != null) OzelTemaEkrani(Ayarlar(this@MainActivity), ozelId, geri) { ekran = it }
                        else when (ekran) {
                            "kisayollar" -> KisayollarEkrani(geri)
                            "sozluk" -> SozlukEkrani(geri)
                            "ifadeler" -> IfadelerEkrani(Ayarlar(this@MainActivity), geri)
                            "pano" -> PanoAyarEkrani(Ayarlar(this@MainActivity), geri) { ekran = it }
                            "gorsel" -> GorselEkrani(Ayarlar(this@MainActivity), geri)
                            "yedek" -> YedekEkrani(geri)
                            "ozeltema" -> OzelTemaEkrani(Ayarlar(this@MainActivity), null, geri) { ekran = it }
                            else -> AyarlarEkrani(Ayarlar(this@MainActivity)) { ekran = it }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        ekran = intent.getStringExtra("ekran") ?: "ana"
    }

    override fun onResume() {
        super.onResume()
        durum = durumOku()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) durum = durumOku()
    }

    private fun durumOku(): Durum {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        val etkin = imm.enabledInputMethodList.any { it.packageName == packageName }
        val varsayilan = (Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD) ?: "")
            .startsWith("$packageName/")
        return Durum(etkin, varsayilan, Ayarlar(this).kurulumBitti)
    }
}

// ---------------------------------------------------------------- Kurulum

@Composable
private fun KurulumEkrani(durum: MainActivity.Durum, etkinlestir: () -> Unit, sec: () -> Unit, bitir: () -> Unit) {
    val adim = when {
        !durum.etkin -> 0
        !durum.varsayilan -> 1
        else -> 2
    }
    var deneme by remember { mutableStateOf("") }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Image(
            painterResource(R.drawable.logo), contentDescription = "K&B simgesi",
            modifier = Modifier.size(72.dp).clip(RoundedCornerShape(18.dp)),
        )
        Text("K&B'ye hoş geldiniz", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Metin)
        Text("Kullanmaya başlamak için üç kısa adım.", fontSize = 16.sp, color = Soluk)
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White)) {
            val adimlar = listOf(
                "Klavyeyi etkinleştirin" to "Ayarlarda \"K&B\"nin anahtarını açın.",
                "Varsayılan yapın" to "Klavye listesinden \"K&B\"yi seçin.",
                "Deneyin" to "Birkaç kelime yazıp nasıl çalıştığını görün.",
            )
            adimlar.forEachIndexed { i, (baslik, aciklama) ->
                val bitti = i < adim
                val etkin = i == adim
                Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(
                        Modifier.size(32.dp).clip(CircleShape)
                            .background(if (bitti) Color(0xFF067647) else if (etkin) Lacivert else Color(0xFFE2E5EA)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(if (bitti) "✓" else "${i + 1}", color = if (bitti || etkin) Color.White else Soluk, fontWeight = FontWeight.Bold)
                    }
                    Column {
                        Text(baslik, fontSize = 16.sp, fontWeight = if (etkin) FontWeight.Bold else FontWeight.Medium, color = if (bitti) Soluk else Metin)
                        Text(aciklama, fontSize = 14.sp, color = Color(0xFF5B6470))
                    }
                }
                if (i < 2) Box(Modifier.fillMaxWidth().height(1.dp).background(Cizgi))
            }
        }
        when (adim) {
            0 -> {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFFFFF4E0)).padding(14.dp),
                ) {
                    Text(
                        "Android \"Bu giriş yöntemi yazdığınız tüm metni toplayabilir\" uyarısını gösterecek. " +
                            "Bu, her klavye için çıkan standart bir uyarıdır. K&B'nin internet izni yoktur; " +
                            "yazdıklarınız telefondan çıkamaz.",
                        fontSize = 14.sp, color = Color(0xFF5A3A00),
                    )
                }
                AnaDugme("Ayarlarda etkinleştir", etkinlestir)
            }
            1 -> AnaDugme("Klavyeyi seç", sec)
            else -> {
                OutlinedTextField(
                    value = deneme, onValueChange = { deneme = it },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp),
                    placeholder = { Text("Bir şeyler yazın") },
                )
                Text(
                    "İpucu: Harflere uzun basınca şapkalı harfler ve semboller açılır. Boşluğa uzun basınca klavye değiştirilir.",
                    fontSize = 14.sp, color = Color(0xFF5B6470),
                )
                AnaDugme("Kurulumu bitir", bitir)
            }
        }
    }
}

@Composable
private fun AnaDugme(metin: String, tikla: () -> Unit) {
    Button(
        onClick = tikla,
        modifier = Modifier.fillMaxWidth().height(54.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Lacivert, contentColor = Color.White),
    ) { Text(metin, fontSize = 17.sp, fontWeight = FontWeight.SemiBold) }
}

// ---------------------------------------------------------------- Ayarlar

@Composable
private fun AyarlarEkrani(ayarlar: Ayarlar, git: (String) -> Unit) {
    var tema by remember { mutableStateOf(ayarlar.tema) }
    var deneme by remember { mutableStateOf("") }
    val etkin = if (tema == Ayarlar.TEMA_OTO_CAM) ayarlar.etkinTema() else tema

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Image(
                    painterResource(R.drawable.logo), contentDescription = null,
                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)),
                )
                Text("Klavye Ayarları", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Metin)
            }
        }
        item {
            OutlinedTextField(
                value = deneme, onValueChange = { deneme = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Klavyeyi burada deneyin") },
            )
        }
        item { Baslik("TEMA") }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(Tema.HEPSI) { t ->
                    TemaKarti(t, secili = t.kimlik == etkin) {
                        tema = t.kimlik
                        ayarlar.tema = t.kimlik
                    }
                }
                items(ayarlar.ozelTemalar) { o ->
                    TemaKarti(o.tema(), secili = etkin == o.kimlik) {
                        tema = o.kimlik
                        ayarlar.tema = o.kimlik
                    }
                }
            }
        }
        if (tema == Ayarlar.TEMA_OTO_CAM) {
            item {
                Text(
                    "Cam tema otomatik: telefon gece modundayken Koyu cam, gündüz Açık cam.",
                    fontSize = 13.sp, color = Color(0xFF5B6470),
                )
            }
        } else if (tema == "cam" || tema == "camkoyu") {
            item {
                Text(
                    "Gece moduna göre otomatik değişsin",
                    fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Lacivert,
                    modifier = Modifier.clickable {
                        tema = Ayarlar.TEMA_OTO_CAM
                        ayarlar.tema = Ayarlar.TEMA_OTO_CAM
                    }.padding(vertical = 10.dp),
                )
            }
        }
        item {
            Kart {
                ayarlar.ozelTemalar.forEach { o ->
                    BaglantiSatiri("“${o.ad}” temasını düzenle") { git("ozeltema:${o.id}") }
                }
                BaglantiSatiri("Yeni tema oluştur", son = true) { git("ozeltema") }
            }
        }
        if (tema.isNotEmpty() && ayarlar.temaNesnesi().gorselli) {
            item { Kart { BaglantiSatiri("Cam tema görseli", son = true) { git("gorsel") } } }
        }
        item { Baslik("KLAVYE MODU") }
        item {
            var mod by remember { mutableStateOf(ayarlar.mod) }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SecimSatiri(listOf("tam" to "Tam", "tekel" to "Tek el", "yuzen" to "Yüzen", "bolunmus" to "Bölünmüş"), mod) {
                    mod = it; ayarlar.mod = it
                }
                Text(
                    "Klavyedeyken + › Klavye modu ile de değiştirebilirsiniz. Tuş yüksekliği ve konum için oradaki \"Boyut\" seçeneğini kullanın.",
                    fontSize = 13.sp, color = Color(0xFF5B6470),
                )
                Text(
                    "Boyutu sıfırla", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Lacivert,
                    modifier = Modifier.clickable { ayarlar.olcek = 1f; ayarlar.altBosluk = 0f; ayarlar.yuzenX = -1f; ayarlar.yuzenY = -1f }.padding(vertical = 8.dp),
                )
            }
        }
        item { Baslik("YAZMA") }
        item {
            Kart {
                AnahtarSatiri("Kelime önerisi", ayarlar.kelimeOnerisi) { ayarlar.kelimeOnerisi = it }
                AnahtarSatiri("Otomatik düzeltme", ayarlar.otoDuzeltme) { ayarlar.otoDuzeltme = it }
                AnahtarSatiri("Cümle başı büyük harf", ayarlar.otoBuyukHarf) { ayarlar.otoBuyukHarf = it }
                AnahtarSatiri("Rakam satırı", ayarlar.rakamSatiri, son = true) { ayarlar.rakamSatiri = it }
            }
        }
        item {
            Kart {
                BaglantiSatiri("Kişisel sözlük") { git("sozluk") }
                BaglantiSatiri("Kısayollar") { git("kisayollar") }
                BaglantiSatiri("Hazır ifadeler") { git("ifadeler") }
                BaglantiSatiri("Pano", son = true) { git("pano") }
            }
        }
        item { Baslik("TUŞLAR VE ÖZEL KARAKTERLER") }
        item {
            Kart {
                AnahtarSatiri("Tuş köşesi ipuçları", ayarlar.ipuclari) { ayarlar.ipuclari = it }
                AnahtarSatiri("Son kullanılan semboller", ayarlar.sonSemboller) { ayarlar.sonSemboller = it }
                AnahtarSatiri("Boşlukla imleç kaydırma", ayarlar.imlecKaydirma) { ayarlar.imlecKaydirma = it }
                AnahtarSatiri("Kaydırarak kelime silme", ayarlar.kaydirarakSil, son = true) { ayarlar.kaydirarakSil = it }
            }
        }
        item {
            var aralik by remember { mutableStateOf(ayarlar.tusAraligi) }
            var yukseklik by remember { mutableStateOf(ayarlar.olcek) }
            Kart {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Tuş aralığı", fontSize = 15.sp, color = Metin)
                        Text(when {
                            aralik < 2.5f -> "Çok dar"
                            aralik < 4.5f -> "Dar"
                            aralik < 6.5f -> "Orta"
                            else -> "Geniş"
                        }, fontSize = 14.sp, color = Color(0xFF5B6470))
                    }
                    Slider(value = aralik, onValueChange = { aralik = it }, valueRange = 1f..9f, steps = 7,
                        onValueChangeFinished = { ayarlar.tusAraligi = aralik })
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Tuş yüksekliği", fontSize = 15.sp, color = Metin)
                        Text("%${(yukseklik * 100).toInt()}", fontSize = 14.sp, color = Color(0xFF5B6470))
                    }
                    Slider(value = yukseklik, onValueChange = { yukseklik = it }, valueRange = 0.75f..1.4f,
                        onValueChangeFinished = { ayarlar.olcek = yukseklik })
                    Text(
                        "Tuş aralığı azaldıkça tuşlar genişler. Varsayılan: Dar, %100.",
                        fontSize = 13.sp, color = Color(0xFF5B6470),
                    )
                }
            }
        }
        item {
            var sure by remember { mutableStateOf(ayarlar.uzunBasma) }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Uzun basma süresi", fontSize = 15.sp, color = Metin)
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFFE2E5EA)).padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf("kisa" to "Kısa", "orta" to "Orta", "uzun" to "Uzun").forEach { (id, ad) ->
                        val secili = sure == id
                        Box(
                            Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(10.dp))
                                .background(if (secili) Color.White else Color.Transparent)
                                .clickable { sure = id; ayarlar.uzunBasma = id },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(ad, fontSize = 14.sp, fontWeight = if (secili) FontWeight.SemiBold else FontWeight.Medium, color = Metin)
                        }
                    }
                }
            }
        }
        item { Baslik("SES VE TİTREŞİM") }
        item {
            Kart {
                AnahtarSatiri("Tuş sesi", ayarlar.tusSesi) { ayarlar.tusSesi = it }
                AnahtarSatiri("Titreşim", ayarlar.titresim, son = true) { ayarlar.titresim = it }
            }
        }
        item { Baslik("GİZLİLİK") }
        item {
            Kart {
                AnahtarSatiri(
                    "Gizli mod", ayarlar.gizliMod, son = true,
                    aciklama = "Açıkken klavye yeni kelime öğrenmez, panoya ve son kullanılanlara bir şey eklemez.",
                ) { ayarlar.gizliMod = it }
            }
        }
        item {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFFE3EDF2)).padding(16.dp),
            ) {
                Text(
                    "K&B'nin internet izni yoktur. Yazdıklarınız, öğrendiği kelimeler ve ayarlarınız yalnızca bu telefonda tutulur. " +
                        "Bunu telefonunuzun Ayarlar › Uygulamalar › K&B › İzinler bölümünden kendiniz doğrulayabilirsiniz.",
                    fontSize = 14.sp, color = Color(0xFF0E2B3A),
                )
            }
        }
        item { Baslik("YEDEKLEME") }
        item { Kart { BaglantiSatiri("Yedek al / geri yükle", son = true) { git("yedek") } } }
        item { Baslik("HAKKINDA") }
        item {
            Kart {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val ctx = LocalContext.current
                    val surum = remember { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "" }
                    Text("K&B · sürüm $surum", fontWeight = FontWeight.SemiBold, color = Metin)
                    Text(
                        "Kelime önerileri: FrequencyWords Türkçe listesi (Hermit Dave, OpenSubtitles 2018), CC BY-SA 4.0.\n" +
                            "Engel listesi: turkce-kufur-karaliste (ooguz), CC BY-SA 4.0.\n" +
                            "Yazı tipi: Inter (The Inter Project Authors), SIL Open Font License 1.1.\n" +
                            "Emoji adları: Unicode CLDR, Unicode License.\n" +
                            "Bu verilerden türetilen listeler aynı lisansla paylaşılır.",
                        fontSize = 13.sp, color = Soluk,
                    )
                }
            }
        }
        item { Spacer(Modifier.height(40.dp)) }
    }
}

@Composable
private fun Baslik(metin: String) {
    Text(metin, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Soluk, letterSpacing = 0.4.sp)
}

@Composable
private fun Kart(icerik: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White)) { icerik() }
}

@Composable
private fun AnahtarSatiri(etiket: String, baslangic: Boolean, son: Boolean = false, aciklama: String? = null, degisti: (Boolean) -> Unit) {
    var acik by remember { mutableStateOf(baslangic) }
    Column {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable { acik = !acik; degisti(acik) }.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.weight(1f).padding(vertical = 10.dp)) {
                Text(etiket, fontSize = 16.sp, color = Metin)
                if (aciklama != null) Text(aciklama, fontSize = 13.sp, color = Color(0xFF5B6470))
            }
            Switch(
                checked = acik,
                onCheckedChange = { acik = it; degisti(it) },
                colors = SwitchDefaults.colors(checkedTrackColor = Lacivert),
            )
        }
        if (!son) Box(Modifier.fillMaxWidth().padding(start = 16.dp).height(1.dp).background(Cizgi))
    }
}

@Composable
private fun TemaKarti(t: Tema, secili: Boolean, tikla: () -> Unit) {
    Column(
        Modifier.width(100.dp).clip(RoundedCornerShape(14.dp)).background(Color.White)
            .border(BorderStroke(2.dp, if (secili) Lacivert else Color.White), RoundedCornerShape(14.dp))
            .clickable(onClick = tikla).padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(10.dp))) {
            if (t.gorselli) {
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(t.gradUst), Color(t.gradAlt)))))
            } else {
                Box(Modifier.fillMaxSize().background(Color(t.zemin)))
            }
            Column(
                Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                repeat(2) {
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        repeat(5) { Box(Modifier.weight(1f).height(10.dp).clip(RoundedCornerShape(3.dp)).background(Color(t.tus))) }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Box(Modifier.weight(1f).height(10.dp).clip(RoundedCornerShape(3.dp)).background(Color(t.tus)))
                    Box(Modifier.weight(3f).height(10.dp).clip(RoundedCornerShape(3.dp)).background(Color(t.tus)))
                    Box(Modifier.weight(1f).height(10.dp).clip(RoundedCornerShape(3.dp)).background(Color(t.vurgu)))
                }
            }
        }
        Text(t.ad, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Metin, maxLines = 1)
    }
}

// ---------------------------------------------------------------- Ortak parçalar

@Composable
private fun BaglantiSatiri(etiket: String, son: Boolean = false, tikla: () -> Unit) {
    Column {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable(onClick = tikla).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(etiket, fontSize = 16.sp, color = Metin)
            Text("›", fontSize = 22.sp, color = Color(0xFF5B6470))
        }
        if (!son) Box(Modifier.fillMaxWidth().padding(start = 16.dp).height(1.dp).background(Cizgi))
    }
}

@Composable
private fun UstCubuk(baslik: String, geriEtiket: String = "Ayarlar", geri: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            "‹ $geriEtiket", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = Lacivert,
            modifier = Modifier.clickable(onClick = geri).padding(vertical = 10.dp),
        )
        Text(baslik, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Metin)
    }
}

@Composable
private fun SecimSatiri(secenekler: List<Pair<String, String>>, secili: String, sec: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFFE2E5EA)).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        secenekler.forEach { (id, ad) ->
            val on = secili == id
            Box(
                Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(10.dp))
                    .background(if (on) Color.White else Color.Transparent)
                    .clickable { sec(id) },
                contentAlignment = Alignment.Center,
            ) {
                Text(ad, fontSize = 14.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium, color = Metin)
            }
        }
    }
}

// ---------------------------------------------------------------- Pano ayarları

@Composable
private fun PanoAyarEkrani(ayarlar: Ayarlar, geri: () -> Unit, git: (String) -> Unit) {
    val ctx = LocalContext.current
    var sure by remember { mutableStateOf(ayarlar.panoSure) }
    var temizlendi by remember { mutableStateOf(false) }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { UstCubuk("Pano", geri = geri) }
        item {
            Kart {
                AnahtarSatiri(
                    "Pano geçmişi", ayarlar.panoGecmisi,
                    aciklama = "Kopyaladıklarınız klavyedeki Pano panelinde listelenir.",
                ) { ayarlar.panoGecmisi = it }
                AnahtarSatiri(
                    "Hassas metinleri kaydetme", ayarlar.hassasKaydetme, son = true,
                    aciklama = "Şifre ve banka uygulamalarından kopyalananlar geçmişe alınmaz.",
                ) { ayarlar.hassasKaydetme = it }
            }
        }
        item { Baslik("OTOMATİK SİLME") }
        item {
            SecimSatiri(listOf("15d" to "15 dk", "1s" to "1 saat", "1g" to "1 gün", "yok" to "Silme"), sure) {
                sure = it; ayarlar.panoSure = it
            }
        }
        item { Text("Sabitlenen metinler hiçbir zaman otomatik silinmez.", fontSize = 13.sp, color = Color(0xFF5B6470)) }
        item { Kart { BaglantiSatiri("Kısayollar", son = true) { git("kisayollar") } } }
        item {
            Box(
                Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(16.dp)).background(Color.White)
                    .clickable { PanoDeposu.temizle(ctx); temizlendi = true },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (temizlendi) "Pano geçmişi temizlendi" else "Pano geçmişini temizle",
                    fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFB42318),
                )
            }
        }
        item {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFFE3EDF2)).padding(16.dp)) {
                Text(
                    "Pano geçmişi yalnızca bu telefonda tutulur. Klavyenin internet izni yoktur, hiçbir şey dışarı gönderilmez.",
                    fontSize = 14.sp, color = Color(0xFF0E2B3A),
                )
            }
        }
    }
}

// ---------------------------------------------------------------- Kısayollar

@Composable
private fun IfadelerEkrani(ayarlar: Ayarlar, geri: () -> Unit) {
    var liste by remember { mutableStateOf(ayarlar.ifadeler) }
    var ekleAcik by remember { mutableStateOf(false) }
    var yeni by remember { mutableStateOf("") }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { UstCubuk("Hazır ifadeler", geri = geri) }
        item {
            Kart {
                AnahtarSatiri("Boş alanda ifade öner", ayarlar.ifadeOner, aciklama = "Yazı alanı boşken şeritte 3 ifade gösterir.") { ayarlar.ifadeOner = it }
                AnahtarSatiri("Saate göre selam", ayarlar.saateGoreSelam, aciklama = "Günaydın, İyi günler, İyi akşamlar, İyi geceler.") { ayarlar.saateGoreSelam = it }
                AnahtarSatiri("Benden öğrensin", ayarlar.ifadeOgren, son = true, aciklama = "Mesaja en sık başladığınız ifadeleri öne alır. Gizli modda öğrenmez.") { ayarlar.ifadeOgren = it }
            }
        }
        item { Baslik("İFADELERİM") }
        item {
            Kart {
                liste.forEachIndexed { i, ifade ->
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(start = 16.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(ifade, fontSize = 15.sp, color = Metin, modifier = Modifier.weight(1f))
                        TextButton(onClick = {
                            liste = liste.filterIndexed { j, _ -> j != i }
                            ayarlar.ifadeler = liste
                        }) { Text("Sil", color = Color(0xFFB42318), fontSize = 14.sp) }
                    }
                }
                Text(
                    "+ İfade ekle", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Lacivert,
                    modifier = Modifier.fillMaxWidth().clickable { yeni = ""; ekleAcik = true }.padding(16.dp),
                )
            }
        }
        item {
            Text(
                "Hepsi yalnızca bu telefonda saklanır. Öğrenilenler Kişisel sözlük'teki \"Öğrendiklerimi unut\" ile silinir.",
                fontSize = 13.sp, color = Color(0xFF5B6470),
            )
        }
    }

    if (ekleAcik) {
        AlertDialog(
            onDismissRequest = { ekleAcik = false },
            title = { Text("İfade ekle") },
            text = {
                OutlinedTextField(
                    value = yeni, onValueChange = { yeni = it.take(40) }, singleLine = true,
                    placeholder = { Text("Örneğin: Hayırlı işler") },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val s = yeni.trim()
                    if (s.isNotEmpty() && liste.none { it.equals(s, ignoreCase = true) }) {
                        liste = liste + s
                        ayarlar.ifadeler = liste
                    }
                    ekleAcik = false
                }) { Text("Ekle") }
            },
            dismissButton = { TextButton(onClick = { ekleAcik = false }) { Text("Vazgeç") } },
        )
    }
}

@Composable
private fun KisayollarEkrani(geri: () -> Unit) {
    val ctx = LocalContext.current
    var liste by remember { mutableStateOf(KisayolDeposu.liste(ctx)) }
    var duzenlenen by remember { mutableStateOf<Pair<String, String>?>(null) }
    var yeniAcik by remember { mutableStateOf(false) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { UstCubuk("Kısayollar", geri = geri) }
        item {
            Text(
                "Kısayolu yazdığınızda öneri şeridinde uzun metin çıkar; dokununca ya da boşluğa basınca yerine yazılır.",
                fontSize = 14.sp, color = Soluk,
            )
        }
        if (liste.isEmpty()) {
            item {
                Text("Henüz kısayol yok. Örneğin \"ev11\" yazınca adresinizin çıkmasını sağlayabilirsiniz.", fontSize = 14.sp, color = Color(0xFF5B6470))
            }
        }
        items(liste) { (kisa, uzun) ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White)
                    .clickable { duzenlenen = kisa to uzun }.padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "⚡ $kisa", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Lacivert,
                        modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(Color(0xFFE3EDF2)).padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                    Text(uzun, fontSize = 15.sp, color = Color(0xFF3D4450))
                }
                Text("Düzenle", fontSize = 14.sp, color = Lacivert)
            }
        }
        item {
            AnaDugme("+  Yeni kısayol ekle") { yeniAcik = true }
        }
        item {
            Text(
                "Kısayollar yalnızca bu telefonda saklanır. Gizli modda da kullanılabilir.",
                fontSize = 13.sp, color = Color(0xFF5B6470),
            )
        }
    }

    val d = duzenlenen
    if (yeniAcik || d != null) {
        KisayolPenceresi(
            ilk = d,
            kapat = { yeniAcik = false; duzenlenen = null },
            kaydet = { k, u ->
                if (d != null && d.first != k.trim().lowercase(Sozluk.TR)) KisayolDeposu.sil(ctx, d.first)
                KisayolDeposu.ekle(ctx, k, u)
                liste = KisayolDeposu.liste(ctx)
                yeniAcik = false; duzenlenen = null
            },
            sil = if (d != null) {
                {
                    KisayolDeposu.sil(ctx, d.first)
                    liste = KisayolDeposu.liste(ctx)
                    duzenlenen = null
                }
            } else null,
        )
    }
}

@Composable
private fun KisayolPenceresi(ilk: Pair<String, String>?, kapat: () -> Unit, kaydet: (String, String) -> Unit, sil: (() -> Unit)?) {
    var kisa by remember { mutableStateOf(ilk?.first ?: "") }
    var uzun by remember { mutableStateOf(ilk?.second ?: "") }
    AlertDialog(
        onDismissRequest = kapat,
        title = { Text(if (ilk == null) "Yeni kısayol" else "Kısayolu düzenle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = kisa, onValueChange = { kisa = it.replace(" ", "") },
                    label = { Text("Kısayol (ör. ev11)") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = uzun, onValueChange = { uzun = it },
                    label = { Text("Yazılacak metin") }, modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { kaydet(kisa, uzun) }, enabled = kisa.isNotBlank() && uzun.isNotBlank()) { Text("Kaydet") }
        },
        dismissButton = {
            Row {
                if (sil != null) TextButton(onClick = sil) { Text("Sil", color = Color(0xFFB42318)) }
                TextButton(onClick = kapat) { Text("Vazgeç") }
            }
        },
    )
}

// ---------------------------------------------------------------- Kişisel sözlük

@Composable
private fun SozlukEkrani(geri: () -> Unit) {
    val ctx = LocalContext.current
    var hazir by remember { mutableStateOf(Sozluk.hazir) }
    var liste by remember { mutableStateOf(if (Sozluk.hazir) Sozluk.kisiselListe() else emptyList()) }
    var arama by remember { mutableStateOf("") }
    var filtre by remember { mutableStateOf("hepsi") }
    var ekleAcik by remember { mutableStateOf(false) }
    var onay by remember { mutableStateOf(false) }

    if (!hazir) {
        remember {
            Thread {
                Sozluk.yukle(ctx.applicationContext)
                liste = Sozluk.kisiselListe()
                hazir = true
            }.start()
            0
        }
    }
    fun yenile() {
        liste = Sozluk.kisiselListe()
        Thread { Sozluk.kaydet(ctx.applicationContext) }.start()
    }

    val gorunen = liste.filter { (k, n) ->
        (arama.isBlank() || k.contains(arama.trim().lowercase(Sozluk.TR))) &&
            when (filtre) {
                "ogrenilen" -> n < Sozluk.ELLE_EKLENDI
                "eklenen" -> n >= Sozluk.ELLE_EKLENDI
                else -> true
            }
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { UstCubuk("Kişisel Sözlük", geri = geri) }
        item {
            Text("Klavyenin öğrendiği ve sizin eklediğiniz kelimeler. Yalnızca bu telefonda.", fontSize = 14.sp, color = Soluk)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = arama, onValueChange = { arama = it }, singleLine = true,
                    placeholder = { Text("Kelime ara") }, modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = { ekleAcik = true },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Lacivert),
                    modifier = Modifier.height(54.dp),
                ) { Text("Ekle") }
            }
        }
        item {
            SecimSatiri(listOf("hepsi" to "Hepsi", "ogrenilen" to "Öğrenilen", "eklenen" to "Eklenen"), filtre) { filtre = it }
        }
        if (!hazir) {
            item { Text("Yükleniyor…", color = Color(0xFF5B6470)) }
        } else if (gorunen.isEmpty()) {
            item {
                Text(
                    if (liste.isEmpty()) "Henüz kelime yok. Sözlükte olmayan bir kelimeyi iki kez yazdığınızda klavye onu öğrenir." else "Eşleşen kelime yok.",
                    fontSize = 14.sp, color = Color(0xFF5B6470),
                )
            }
        } else {
            item {
                Kart {
                    gorunen.forEachIndexed { i, (k, n) ->
                        Column {
                            Row(
                                Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = 16.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(k, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = Metin)
                                    Text(
                                        if (n >= Sozluk.ELLE_EKLENDI) "Siz eklediniz" else "Öğrenildi · $n kez yazıldı",
                                        fontSize = 12.sp, color = Color(0xFF5B6470),
                                    )
                                }
                                TextButton(onClick = { Sozluk.unut(k); yenile() }) { Text("Sil", color = Color(0xFFB42318)) }
                            }
                            if (i < gorunen.size - 1) Box(Modifier.fillMaxWidth().padding(start = 16.dp).height(1.dp).background(Cizgi))
                        }
                    }
                }
            }
        }
        item {
            Box(
                Modifier.fillMaxWidth().height(50.dp).clip(RoundedCornerShape(16.dp)).background(Color.White)
                    .clickable { onay = true },
                contentAlignment = Alignment.Center,
            ) {
                Text("Öğrenilen tüm kelimeleri unut", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFB42318))
            }
        }
        item { Spacer(Modifier.height(30.dp)) }
    }

    if (ekleAcik) {
        var yeni by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { ekleAcik = false },
            title = { Text("Kelime ekle") },
            text = {
                OutlinedTextField(value = yeni, onValueChange = { yeni = it.trim() }, singleLine = true, label = { Text("Kelime") })
            },
            confirmButton = {
                TextButton(onClick = { Sozluk.elleEkle(yeni); yenile(); ekleAcik = false }, enabled = yeni.isNotBlank() && hazir) { Text("Ekle") }
            },
            dismissButton = { TextButton(onClick = { ekleAcik = false }) { Text("Vazgeç") } },
        )
    }
    if (onay) {
        AlertDialog(
            onDismissRequest = { onay = false },
            title = { Text("Emin misiniz?") },
            text = { Text("Klavyenin öğrendiği kelimeler silinir. Sizin elle eklediğiniz kelimeler kalır.") },
            confirmButton = {
                TextButton(onClick = { Sozluk.ogrenilenleriUnut(); Ayarlar(ctx).ifadeSayaclari = emptyMap(); yenile(); onay = false }) { Text("Unut", color = Color(0xFFB42318)) }
            },
            dismissButton = { TextButton(onClick = { onay = false }) { Text("Vazgeç") } },
        )
    }
}


// ---------------------------------------------------------------- Cam tema görseli

@Composable
private fun GorselEkrani(ayarlar: Ayarlar, geri: () -> Unit) {
    val ctx = LocalContext.current
    var surum by remember { mutableStateOf(0) }
    var acik by remember { mutableStateOf(ayarlar.camGorsel && GorselDeposu.var_mi(ctx)) }
    var bulanik by remember { mutableStateOf(ayarlar.gorselBulanik.toFloat()) }
    var perde by remember { mutableStateOf(ayarlar.gorselPerde.toFloat()) }
    var koyu by remember { mutableStateOf(ayarlar.etkinTema() == "camkoyu") }
    var mesaj by remember { mutableStateOf<String?>(null) }
    val secici = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            mesaj = "Görsel hazırlanıyor…"
            Thread {
                val ok = GorselDeposu.kaydet(ctx, uri)
                ayarlar.camGorsel = ok
                acik = ok
                mesaj = if (ok) null else "Görsel açılamadı."
                surum++
            }.start()
        }
    }
    val bmp = remember(surum, acik) {
        if (acik) runCatching {
            android.graphics.BitmapFactory.decodeFile(java.io.File(ctx.filesDir, GorselDeposu.DOSYA).absolutePath)?.asImageBitmap()
        }.getOrNull() else null
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { UstCubuk("Cam Tema Görseli", geri = geri) }
        item {
            Box(Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(18.dp))) {
                if (bmp != null) {
                    Image(bmp, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().blur((bulanik / 2f).dp))
                    Box(Modifier.fillMaxSize().background(if (koyu) Color(6, 18, 26, (perde * 2.55f).toInt()) else Color(240, 244, 246, (perde * 2.55f).toInt())))
                } else {
                    val t = if (koyu) Tema.CAM_KOYU else Tema.CAM
                    Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(t.gradUst), Color(t.gradAlt)))))
                }
                val t = if (koyu) Tema.CAM_KOYU else Tema.CAM
                Column(
                    Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.Bottom),
                ) {
                    listOf(10, 9, 7).forEach { n ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)) {
                            repeat(n) {
                                Box(Modifier.width(26.dp).height(30.dp).clip(RoundedCornerShape(6.dp)).background(Color(t.tus)).border(1.dp, Color(t.camKenar), RoundedCornerShape(6.dp)))
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(Modifier.weight(1.6f).height(30.dp).clip(RoundedCornerShape(6.dp)).background(Color(t.ozel)))
                        Box(Modifier.weight(5f).height(30.dp).clip(RoundedCornerShape(6.dp)).background(Color(t.tus)))
                        Box(Modifier.weight(1.6f).height(30.dp).clip(RoundedCornerShape(6.dp)).background(Color(t.vurgu)))
                    }
                }
            }
        }
        item {
            SecimSatiri(listOf("acik" to "Açık cam", "koyu" to "Koyu cam"), if (koyu) "koyu" else "acik") {
                koyu = it == "koyu"
                ayarlar.tema = if (koyu) "camkoyu" else "cam"
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { secici.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.weight(1f).height(52.dp), shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Lacivert),
                ) { Text("Galeriden seç") }
                Button(
                    onClick = { GorselDeposu.sil(ctx); ayarlar.camGorsel = false; acik = false; surum++ },
                    enabled = acik,
                    modifier = Modifier.weight(1f).height(52.dp), shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Lacivert),
                ) { Text("Renk geçişine dön") }
            }
        }
        mesaj?.let { m -> item { Text(m, fontSize = 14.sp, color = Color(0xFF5B6470)) } }
        item {
            Column {
                Text("Bulanıklık", fontSize = 15.sp, color = Metin)
                Slider(value = bulanik, onValueChange = { bulanik = it }, valueRange = 0f..30f,
                    onValueChangeFinished = { ayarlar.gorselBulanik = bulanik.toInt() }, enabled = acik)
                Text("Perde koyuluğu", fontSize = 15.sp, color = Metin)
                Slider(value = perde, onValueChange = { perde = it }, valueRange = 0f..80f,
                    onValueChangeFinished = { ayarlar.gorselPerde = perde.toInt() }, enabled = acik)
            }
        }
        item {
            Text(
                "Görsel yalnızca bu telefonda, uygulamanın kendi klasöründe saklanır. Fotoğraf seçici izin istemez; yalnızca seçtiğiniz görsele erişilir.",
                fontSize = 13.sp, color = Color(0xFF5B6470),
            )
        }
    }
}

// ---------------------------------------------------------------- Yedekleme

@Composable
private fun YedekEkrani(geri: () -> Unit) {
    val ctx = LocalContext.current
    var sifre by remember { mutableStateOf("") }
    var mesaj by remember { mutableStateOf<String?>(null) }
    val kaydedici = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) {
            mesaj = runCatching {
                if (!Sozluk.hazir) Sozluk.yukle(ctx.applicationContext)
                val veri = Yedek.olustur(ctx, sifre.ifBlank { null })
                ctx.contentResolver.openOutputStream(uri)?.use { it.write(veri) }
                if (sifre.isBlank()) "Yedek kaydedildi (şifresiz)." else "Yedek şifreli olarak kaydedildi. Şifreyi unutmayın; şifre olmadan açılamaz."
            }.getOrElse { "Yedek kaydedilemedi." }
        }
    }
    val acici = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            mesaj = runCatching {
                if (!Sozluk.hazir) Sozluk.yukle(ctx.applicationContext)
                val veri = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
                Yedek.geriYukle(ctx, veri, sifre.ifBlank { null }) ?: "Yedek geri yüklendi. Klavye bir sonraki açılışta yeni ayarlarla gelir."
            }.getOrElse { "Dosya okunamadı." }
        }
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { UstCubuk("Yedekleme", geri = geri) }
        item {
            Text(
                "Ayarlar, kısayollar, kişisel sözlük ve pano geçmişi tek bir dosyaya kaydedilir. Dosyayı yeni telefona kendiniz taşırsınız; bulut kullanılmaz.",
                fontSize = 14.sp, color = Soluk,
            )
        }
        item {
            OutlinedTextField(
                value = sifre, onValueChange = { sifre = it }, singleLine = true,
                label = { Text("Şifre (isteğe bağlı)") },
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            Text("Şifre verirseniz yedek AES-256 ile şifrelenir. Geri yüklerken aynı şifreyi yazmanız gerekir.", fontSize = 13.sp, color = Color(0xFF5B6470))
        }
        item { AnaDugme("Yedek dosyası oluştur") { kaydedici.launch("KB-yedek.kbyedek") } }
        item {
            Button(
                onClick = { acici.launch(arrayOf("*/*")) },
                modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Lacivert),
            ) { Text("Yedekten geri yükle", fontSize = 17.sp, fontWeight = FontWeight.SemiBold) }
        }
        mesaj?.let { m ->
            item {
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFFE3EDF2)).padding(16.dp)) {
                    Text(m, fontSize = 14.sp, color = Color(0xFF0E2B3A))
                }
            }
        }
        item {
            Text(
                "Not: Cam tema görseli yedeğe dahil değildir; yeni telefonda yeniden seçebilirsiniz. Geri yükleme mevcut ayarların yerine geçer.",
                fontSize = 13.sp, color = Color(0xFF5B6470),
            )
        }
    }
}


// ---------------------------------------------------------------- Kendi teman

private val RENK_PALETI = listOf(
    0xFFFFFFFF, 0xFFF3EEE4, 0xFFE4EAEE, 0xFFC3CFD7, 0xFF9DBACB, 0xFF7FA2B6, 0xFF34647B, 0xFF0E4464,
    0xFF1F3A4D, 0xFF22333E, 0xFF0F1C24, 0xFF1F2937, 0xFF000000, 0xFF5B6470, 0xFFA4492E, 0xFFB95C3F,
    0xFFE0A526, 0xFF3F7D58, 0xFF22B3AE, 0xFF2F6FB0, 0xFF6B4FA0, 0xFFC2185B, 0xFFF6D6D9, 0xFFDDEBDD,
).map { it.toInt() }

@Composable
private fun OzelTemaEkrani(ayarlar: Ayarlar, duzenlenen: String?, geri: () -> Unit, git: (String) -> Unit) {
    val mevcut = remember { duzenlenen?.let { ayarlar.ozelTemaBul(it) } }
    var id by remember { mutableStateOf(mevcut?.id) }
    val varsayilanAd = remember { "Temam ${ayarlar.ozelTemalar.size + 1}" }
    var ad by remember { mutableStateOf(mevcut?.ad ?: varsayilanAd) }
    var zemin by remember { mutableStateOf(mevcut?.zemin ?: 0xFF1F3A4D.toInt()) }
    var zemin2 by remember { mutableStateOf(mevcut?.zemin2 ?: zemin) }
    var tus by remember { mutableStateOf(mevcut?.tus ?: 0xFFF3EEE4.toInt()) }
    var vurgu by remember { mutableStateOf(mevcut?.vurgu ?: 0xFFA4492E.toInt()) }
    var cam by remember { mutableStateOf(mevcut?.cam ?: false) }
    var kullanildi by remember { mutableStateOf(false) }
    var silmeSor by remember { mutableStateOf(false) }
    val t = Tema.ozel(zemin, tus, vurgu, cam, ad = ad, zemin2 = zemin2)

    fun kaydet(): Ayarlar.OzelTema {
        val kimlik = id ?: ayarlar.yeniOzelTemaId().also { id = it }
        val o = Ayarlar.OzelTema(kimlik, ad.trim().ifEmpty { varsayilanAd }, zemin, tus, vurgu, cam, zemin2)
        ayarlar.ozelTemaKaydet(o)
        return o
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { UstCubuk(if (id == null) "Yeni Tema" else "Temayı Düzenle", geri = geri) }
        item {
            OutlinedTextField(
                value = ad,
                onValueChange = { ad = it.take(24); kullanildi = false },
                label = { Text("Tema adı") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item { TemaOnizleme(t) }
        item {
            HazirZeminSatiri(zemin, zemin2) { u, a, oneri ->
                zemin = u; zemin2 = a
                if (oneri != null) tus = oneri
                kullanildi = false
            }
        }
        item { RenkSatiri("Zemin (düz renk)", if (zemin == zemin2) zemin else 0) { zemin = it; zemin2 = it; kullanildi = false } }
        item { RenkSatiri("Tuşlar", tus) { tus = it; kullanildi = false } }
        item { RenkSatiri("Gönder tuşu ve vurgu", vurgu) { vurgu = it; kullanildi = false } }
        item {
            Kart {
                AnahtarSatiri(
                    "Buzlu cam görünümü", cam, son = true,
                    aciklama = "Tuşlar yarı saydam olur, zemine renk geçişi gelir. Galeriden görsel de eklenebilir.",
                ) { cam = it; kullanildi = false }
            }
        }
        item {
            Text("Yazı renkleri seçtiğiniz renklere göre otomatik ayarlanır; her zaman okunur kalır.", fontSize = 13.sp, color = Color(0xFF5B6470))
        }
        item {
            AnaDugme(if (kullanildi) "Kaydedildi ve kullanılıyor ✓" else "Kaydet ve kullan") {
                val o = kaydet()
                ayarlar.tema = o.kimlik
                kullanildi = true
            }
        }
        if (cam) {
            item {
                Kart {
                    BaglantiSatiri("Arka plana görsel ekle", son = true) {
                        val o = kaydet()
                        ayarlar.tema = o.kimlik
                        git("gorsel")
                    }
                }
            }
        }
        if (id != null) {
            item {
                TextButton(onClick = { silmeSor = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Bu temayı sil", color = Color(0xFFB3261E), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        item { Spacer(Modifier.height(30.dp)) }
    }

    if (silmeSor) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { silmeSor = false },
            title = { Text("“${ad.trim()}” silinsin mi?") },
            text = { Text("Bu tema kullanılıyorsa klavye otomatik cam temaya döner.") },
            confirmButton = {
                TextButton(onClick = {
                    id?.let { ayarlar.ozelTemaSil(it) }
                    silmeSor = false
                    geri()
                }) { Text("Sil", color = Color(0xFFB3261E)) }
            },
            dismissButton = { TextButton(onClick = { silmeSor = false }) { Text("Vazgeç") } },
        )
    }
}

/** Hazır zeminler: ad, üst renk, alt renk (aynıysa düz), uyumlu tuş rengi. */
private class HazirZemin(val ad: String, val ust: Long, val alt: Long, val tus: Long)

private val HAZIR_ZEMINLER = listOf(
    HazirZemin("Okyanus", 0xFF1D4E6B, 0xFF0A1F2E, 0xFF2C5A75),
    HazirZemin("Gün batımı", 0xFFF6B17A, 0xFFC2566B, 0xFFFFF4EA),
    HazirZemin("Lavanta", 0xFFD9CDF2, 0xFF8C78C2, 0xFFFFFFFF),
    HazirZemin("Orman", 0xFF2F5D45, 0xFF0F2A1E, 0xFF3A6A50),
    HazirZemin("Şafak", 0xFFFDE6CF, 0xFFF2A3AE, 0xFFFFFFFF),
    HazirZemin("Gece", 0xFF2B2E4A, 0xFF0B0C1A, 0xFF35395A),
    HazirZemin("Nane", 0xFFD8F1E9, 0xFF7CC5B0, 0xFFFFFFFF),
    HazirZemin("Altın", 0xFFEED58F, 0xFFA8762E, 0xFFFFF8E8),
    HazirZemin("Gece mavisi", 0xFF1F3A4D, 0xFF1F3A4D, 0xFF2E4D63),
    HazirZemin("Kömür", 0xFF1F2328, 0xFF1F2328, 0xFF31363D),
    HazirZemin("Krem", 0xFFF3EEE4, 0xFFF3EEE4, 0xFFFFFFFF),
    HazirZemin("Bordo", 0xFF5A1F2B, 0xFF5A1F2B, 0xFF6E2C39),
)

@Composable
private fun HazirZeminSatiri(ust: Int, alt: Int, sec: (Int, Int, Int?) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Hazır zeminler", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Metin)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(HAZIR_ZEMINLER) { z ->
                val u = z.ust.toInt()
                val a = z.alt.toInt()
                val on = u == ust && a == alt
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.width(64.dp).clickable { sec(u, a, z.tus.toInt()) },
                ) {
                    Box(
                        Modifier.size(56.dp).clip(RoundedCornerShape(14.dp))
                            .border(BorderStroke(if (on) 3.dp else 1.dp, if (on) Lacivert else Color(0xFFD5DAE1)), RoundedCornerShape(14.dp))
                            .padding(if (on) 4.dp else 0.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(Brush.verticalGradient(listOf(Color(u), Color(a)))),
                    )
                    Text(z.ad, fontSize = 11.sp, color = Color(0xFF3D4855), maxLines = 1)
                }
            }
        }
        Text("Seçince tuş rengi de uyumlu bir renge ayarlanır; aşağıdan değiştirebilirsiniz.", fontSize = 12.sp, color = Color(0xFF5B6470))
    }
}

@Composable
private fun RenkSatiri(baslik: String, secili: Int, sec: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(baslik, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Metin)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(RENK_PALETI) { r ->
                val on = r == secili
                Box(
                    Modifier.size(40.dp).clip(CircleShape)
                        .border(BorderStroke(if (on) 3.dp else 1.dp, if (on) Lacivert else Color(0xFFD5DAE1)), CircleShape)
                        .padding(if (on) 5.dp else 0.dp)
                        .clip(CircleShape)
                        .background(Color(r))
                        .clickable { sec(r) },
                )
            }
        }
    }
}

@Composable
private fun TemaOnizleme(t: Tema) {
    val zeminMod = if (t.gorselli) Modifier.background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(t.gradUst), Color(t.gradAlt))))
    else Modifier.background(Color(t.zemin))
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).then(zeminMod).padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(Modifier.fillMaxWidth().height(30.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("+", color = Color(t.serit), fontSize = 20.sp, modifier = Modifier.padding(horizontal = 10.dp))
            Text("merhaba", color = Color(t.serit), fontSize = 14.sp, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Text("merhabalar", color = Color(t.serit), fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
        listOf("qwertyuıopğü", "asdfghjklşi", "zxcvbnmöç").forEachIndexed { i, satir ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (i == 2) OnizlemeTus("⇧", t.ozel, t.ozelYazi, t, 1.4f)
                satir.forEach { h -> OnizlemeTus(h.toString(), t.tus, t.yazi, t, 1f) }
                if (i == 2) OnizlemeTus("⌫", t.ozel, t.ozelYazi, t, 1.4f)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            OnizlemeTus("?123", t.ozel, t.ozelYazi, t, 1.6f)
            OnizlemeTus("Türkçe", t.tus, t.yazi, t, 5f)
            OnizlemeTus("↵", t.vurgu, t.vurguYazi, t, 1.6f)
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.OnizlemeTus(etiket: String, zemin: Int, yazi: Int, t: Tema, agirlik: Float) {
    Box(
        Modifier.weight(agirlik).height(36.dp).clip(RoundedCornerShape(6.dp)).background(Color(zemin))
            .then(if (t.camKenar != 0) Modifier.border(1.dp, Color(t.camKenar), RoundedCornerShape(6.dp)) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Text(etiket, color = Color(yazi), fontSize = if (etiket.length > 1) 11.sp else 15.sp, maxLines = 1)
    }
}
