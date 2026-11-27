package com.kb.klavye

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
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

    data class Durum(val etkin: Boolean, val varsayilan: Boolean, val bitti: Boolean)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        durum = durumOku()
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
                        AyarlarEkrani(Ayarlar(this@MainActivity))
                    }
                }
            }
        }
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
private fun AyarlarEkrani(ayarlar: Ayarlar) {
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
        item { Baslik("YAZMA") }
        item {
            Kart {
                AnahtarSatiri("Kelime önerisi", ayarlar.kelimeOnerisi) { ayarlar.kelimeOnerisi = it }
                AnahtarSatiri("Otomatik düzeltme", ayarlar.otoDuzeltme) { ayarlar.otoDuzeltme = it }
                AnahtarSatiri("Cümle başı büyük harf", ayarlar.otoBuyukHarf) { ayarlar.otoBuyukHarf = it }
                AnahtarSatiri("Rakam satırı", ayarlar.rakamSatiri, son = true) { ayarlar.rakamSatiri = it }
            }
        }
        item { Baslik("TUŞLAR VE ÖZEL KARAKTERLER") }
        item {
            Kart {
                AnahtarSatiri("Tuş köşesi ipuçları", ayarlar.ipuclari) { ayarlar.ipuclari = it }
                AnahtarSatiri("Son kullanılan semboller", ayarlar.sonSemboller, son = true) { ayarlar.sonSemboller = it }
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
private fun AnahtarSatiri(etiket: String, baslangic: Boolean, son: Boolean = false, degisti: (Boolean) -> Unit) {
    var acik by remember { mutableStateOf(baslangic) }
    Column {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable { acik = !acik; degisti(acik) }.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(etiket, fontSize = 16.sp, color = Metin, modifier = Modifier.weight(1f))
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
                Image(
                    painterResource(R.drawable.cam_varsayilan), contentDescription = null,
                    contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize(),
                )
                Box(Modifier.fillMaxSize().background(Color(t.perde)))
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
