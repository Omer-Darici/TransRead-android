package app.transread.android

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.transread.android.ceviri.CeviriServisi
import app.transread.android.ceviri.Onbellek
import app.transread.android.metin.Diller
import app.transread.android.pdf.PdfBelgesi
import app.transread.android.ui.AyarlarPaneli
import app.transread.android.ui.KelimeSecimi
import app.transread.android.ui.Palet
import app.transread.android.ui.SayfaDurumu
import app.transread.android.ui.SayfaGorunumu
import app.transread.android.ui.SecimKarti
import app.transread.android.ui.Tema
import app.transread.android.ui.TransReadTema
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs

/**
 * Belgelerin varsayilan kaynak dili. Secim kartinda "Cumlede" satiri ve ters
 * ceviri bu dile gore yapilir (web surumundeki `sourceLang` yedegi ile ayni).
 */
private const val KAYNAK_DIL = "en"

class MainActivity : ComponentActivity() {

    private var gelenUri by mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        gelenUri = intent?.takeIf { it.action == Intent.ACTION_VIEW }?.data
        setContent {
            TransReadApp(baslangicUri = gelenUri)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        gelenUri = intent.takeIf { it.action == Intent.ACTION_VIEW }?.data
    }
}

/**
 * Uygulama kok bileseni.
 *
 * Sayfa akisi: goruntu (PdfRenderer) -> metin bloklari (PDFBox) -> ceviri ->
 * katman. Her adim ayri ayri duruma yazilir; boylece sayfa ceviri beklerken
 * de okunabilir kalir.
 */
@Composable
fun TransReadApp(baslangicUri: Uri? = null) {
    val context = LocalContext.current
    val kapsam = rememberCoroutineScope()
    val ayar = remember { context.getSharedPreferences("transread", 0) }
    val onbellek = remember { Onbellek(File(context.filesDir, "ceviri-cache.json")) }
    val servis = remember { CeviriServisi(onbellek) }

    var tema by remember { mutableStateOf(Tema.bul(ayar.getString("tema", "dark"))) }
    var hedef by remember { mutableStateOf(ayar.getString("hedef", "tr") ?: "tr") }
    var onbellekBoyut by remember { mutableIntStateOf(onbellek.boyut()) }

    var belge by remember { mutableStateOf<PdfBelgesi?>(null) }
    var dosyaAdi by remember { mutableStateOf<String?>(null) }
    val durumlar = remember { mutableStateMapOf<Int, SayfaDurumu>() }
    var hata by remember { mutableStateOf<String?>(null) }
    var hazirlaniyor by remember { mutableStateOf(false) }

    var secim by remember { mutableStateOf<KelimeSecimi?>(null) }
    var secimCeviri by remember { mutableStateOf<String?>(null) }
    var secimAlt by remember { mutableStateOf<List<String>>(emptyList()) }
    var secimYukleniyor by remember { mutableStateOf(false) }
    var secimJeton by remember { mutableIntStateOf(0) }

    var aramaAcik by remember { mutableStateOf(false) }
    var arama by remember { mutableStateOf("") }
    var aramaIndeks by remember { mutableIntStateOf(0) }
    var ayarlarAcik by remember { mutableStateOf(false) }

    val liste = rememberLazyListState()
    val odak = LocalFocusManager.current
    val ekranGenislikDp = LocalConfiguration.current.screenWidthDp

    val palet = tema.palet

    // --- Belge acma -------------------------------------------------------

    fun belgeAc(ac: () -> PdfBelgesi) {
        kapsam.launch {
            hazirlaniyor = true
            hata = null
            secim = null
            val yeni = withContext(Dispatchers.IO) { runCatching { ac() }.getOrElse { null } }
            if (yeni == null) {
                hata = "PDF açılamadı. Dosya bozuk veya şifreli olabilir."
                hazirlaniyor = false
                return@launch
            }
            runCatching { belge?.close() }
            durumlar.clear()
            belge = yeni
            dosyaAdi = yeni.ad
            hazirlaniyor = false
            liste.scrollToItem(0)
        }
    }

    val secici = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) belgeAc { PdfBelgesi.ac(context, uri) }
    }

    LaunchedEffect(baslangicUri) {
        if (baslangicUri != null && belge == null) belgeAc { PdfBelgesi.ac(context, baslangicUri) }
    }

    // --- Sayfa hazirlama --------------------------------------------------

    suspend fun bitmapYukle(index: Int) {
        val belgeAnlik = belge ?: return
        val genislikPx = (ekranGenislikDp * 2.2f).toInt().coerceIn(600, 2400)
        val bitmap = withContext(Dispatchers.IO) {
            runCatching { belgeAnlik.render(index, genislikPx) }.getOrNull()
        }
        val boyut = withContext(Dispatchers.IO) { runCatching { belgeAnlik.sayfaBoyutu(index) } }
            .getOrDefault(Pair(595f, 842f))
        durumlar[index] = (durumlar[index] ?: SayfaDurumu()).copy(
            genislikPt = boyut.first,
            yukseklikPt = boyut.second,
            bitmap = bitmap,
            yukleniyor = false,
        )
    }

    suspend fun sayfaHazirla(index: Int) {
        val belgeAnlik = belge ?: return
        bitmapYukle(index)

        val bloklar = withContext(Dispatchers.IO) {
            runCatching { belgeAnlik.bloklar(index) }.getOrDefault(emptyList())
        }
        durumlar[index] = (durumlar[index] ?: SayfaDurumu()).copy(
            bloklar = bloklar,
            ceviriyor = bloklar.isNotEmpty(),
        )
        if (bloklar.isEmpty()) return

        val sonuc = runCatching {
            servis.cevir(bloklar.map { it.metin }, hedef)
        }.getOrElse { CeviriServisi.Sonuc(bloklar.map { it.metin }, bloklar.indices.toSet()) }

        durumlar[index] = (durumlar[index] ?: SayfaDurumu()).copy(
            ceviriler = sonuc.ceviriler
                .mapIndexedNotNull { i, metin -> if (metin.isNotBlank()) i to metin else null }
                .toMap(),
            ceviriyor = false,
            hata = !sonuc.tamam,
        )
        onbellekBoyut = onbellek.boyut()
    }

    // Gorunen sayfalar disindaki bitmap'leri birak: 300 sayfalik bir belge
    // tum sayfalari bellekte tutamaz.
    LaunchedEffect(belge) {
        snapshotFlow { liste.layoutInfo.visibleItemsInfo.map { it.index }.toSet() }
            .collect { gorunen ->
                if (gorunen.isEmpty()) return@collect
                val alt = gorunen.min() - 2
                val ust = gorunen.max() + 2
                durumlar.keys.toList().forEach { i ->
                    if (i < alt || i > ust) {
                        val d = durumlar[i] ?: return@forEach
                        if (d.bitmap != null) durumlar[i] = d.copy(bitmap = null)
                    }
                }
            }
    }

    // --- Secim ------------------------------------------------------------

    fun secimYap(yeni: KelimeSecimi) {
        secimJeton += 1
        val jeton = secimJeton
        secim = yeni
        secimCeviri = null
        secimAlt = emptyList()

        // Butun blok secildiginde ve cevirisi zaten elde varsa aga gerek yok.
        if (yeni.tam && yeni.cevrilmis) {
            secimCeviri = yeni.orijinal
            secimYukleniyor = false
            return
        }

        // Secim ceviri katmanindan geldiyse metin hedef dilde: kartta kaynak
        // dildeki karsiligi gorunsun diye TERS ceviri yapilir. Blok
        // cevrilmemisse metin zaten kaynak dilde, duz ceviri yeterli.
        val hedefDil = if (yeni.cevrilmis) KAYNAK_DIL else hedef
        val kaynakDil = if (yeni.cevrilmis) hedef else "auto"

        secimYukleniyor = true
        kapsam.launch {
            val metin = yeni.kelime
            val ceviri = runCatching { servis.cevir(listOf(metin), hedefDil, kaynakDil) }
                .getOrNull()?.ceviriler?.firstOrNull()
            val alt = if (yeni.tam) emptyList()
            else runCatching { servis.sozluk(metin, hedefDil, kaynakDil) }.getOrDefault(emptyList())
            if (jeton != secimJeton) return@launch
            secimCeviri = ceviri
            secimAlt = alt
            secimYukleniyor = false
            onbellekBoyut = onbellek.boyut()
        }
    }

    // --- Arama ------------------------------------------------------------

    val eslesenSayfalar = remember(arama, durumlar.toMap()) {
        if (arama.isBlank()) emptyList()
        else durumlar.entries
            .filter { (_, d) -> d.ceviriler.values.any { it.contains(arama, ignoreCase = true) } }
            .map { it.key }
            .sorted()
    }

    LaunchedEffect(arama) { aramaIndeks = 0 }

    fun aramayaGit(yon: Int) {
        if (eslesenSayfalar.isEmpty()) return
        aramaIndeks = ((aramaIndeks + yon) % eslesenSayfalar.size + eslesenSayfalar.size) % eslesenSayfalar.size
        kapsam.launch { liste.animateScrollToItem(eslesenSayfalar[aramaIndeks]) }
    }

    TransReadTema(tema) {
        // Durum cubugu ikonlari temanin koyuluguna gore secilir: acik temada
        // beyaz ikon beyaz zeminde kayboluyordu.
        val gorunum = LocalView.current
        LaunchedEffect(tema) {
            val pencere = (gorunum.context as? android.app.Activity)?.window ?: return@LaunchedEffect
            androidx.core.view.WindowCompat.getInsetsController(pencere, gorunum).apply {
                isAppearanceLightStatusBars = !palet.karanlik
                isAppearanceLightNavigationBars = !palet.karanlik
            }
        }

        Column(
            Modifier
                .fillMaxSize()
                .background(palet.bg)
                .statusBarsPadding()
                .imePadding(),
        ) {
            UstCubuk(
                palet = palet,
                dosyaAdi = dosyaAdi,
                aramaAcik = aramaAcik,
                arama = arama,
                sonucSayisi = eslesenSayfalar.size,
                sonucIndeks = if (eslesenSayfalar.isEmpty()) 0 else aramaIndeks + 1,
                onAramaAc = {
                    // Arama acilirken secim karti kapanir: kart sayfayi ortuyor
                    // ve eslesme vurgulari altinda kaliyordu.
                    secim = null
                    aramaAcik = true
                },
                onAramaKapat = {
                    aramaAcik = false
                    arama = ""
                    odak.clearFocus()
                },
                onArama = { arama = it },
                onIleri = { aramayaGit(1) },
                onGeri = { aramayaGit(-1) },
                onMenu = { ayarlarAcik = true },
            )

            Box(Modifier.weight(1f)) {
                when {
                    hazirlaniyor -> Ortalanmis("PDF açılıyor…", palet)
                    hata != null -> Ortalanmis(hata ?: "", palet)
                    belge == null -> BosEkran(
                        palet = palet,
                        onAc = { secici.launch(arrayOf("application/pdf")) },
                        onOrnek = { belgeAc { PdfBelgesi.ac(context, "ornek.pdf", "ornek.pdf") } },
                    )
                    else -> {
                        val sayfaSayisi = belge?.sayfaSayisi ?: 0
                        LazyColumn(
                            state = liste,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            items(count = sayfaSayisi) { index ->
                                SayfaOgesi(
                                    index = index,
                                    sayfaSayisi = sayfaSayisi,
                                    durum = durumlar[index] ?: SayfaDurumu(),
                                    palet = palet,
                                    rtl = Diller.rtl(hedef),
                                    vurgu = secim?.takeIf { it.sayfa == index }?.kutu,
                                    arama = if (aramaAcik) arama else "",
                                    onKelime = { secimYap(it) },
                                    onCumle = { secimYap(it) },
                                    onYukle = { sayfa ->
                                        kapsam.launch {
                                            if (durumlar[sayfa] == null) sayfaHazirla(sayfa)
                                            else if (durumlar[sayfa]?.bitmap == null) bitmapYukle(sayfa)
                                        }
                                    },
                                )
                            }
                        }
                    }
                }

                // Ceviri ilerlemesi: herhangi bir sayfa cevriliyorsa ince serit.
                val ceviren = durumlar.values.any { it.ceviriyor }
                if (ceviren) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().height(2.dp).align(Alignment.TopCenter),
                        color = palet.accentText,
                        trackColor = palet.border,
                    )
                }
            }

            AnimatedVisibility(
                visible = secim != null,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
            ) {
                val aktif = secim
                if (aktif != null) {
                    SecimKarti(
                        secim = aktif,
                        karsilik = secimCeviri,
                        alternatifler = secimAlt,
                        yukleniyor = secimYukleniyor,
                        palet = palet,
                        onKapat = { secim = null },
                        modifier = Modifier.navigationBarsPadding(),
                    )
                }
            }
        }

        if (ayarlarAcik) {
            AyarlarPaneli(
                palet = palet,
                tema = tema,
                hedef = hedef,
                onbellekBoyut = onbellekBoyut,
                onTema = {
                    tema = it
                    ayar.edit().putString("tema", it.anahtar).apply()
                },
                onHedef = {
                    hedef = it
                    ayar.edit().putString("hedef", it).apply()
                    // Yeni dilde sayfalar bastan cevrilir.
                    durumlar.keys.toList().forEach { i ->
                        val d = durumlar[i] ?: return@forEach
                        durumlar[i] = d.copy(ceviriler = emptyMap(), ceviriyor = d.bloklar.isNotEmpty())
                        kapsam.launch { sayfaHazirla(i) }
                    }
                },
                onOnbellekTemizle = {
                    onbellek.temizle()
                    onbellekBoyut = 0
                },
                onKapat = { ayarlarAcik = false },
            )
        }
    }
}

@Composable
private fun UstCubuk(
    palet: Palet,
    dosyaAdi: String?,
    aramaAcik: Boolean,
    arama: String,
    sonucSayisi: Int,
    sonucIndeks: Int,
    onAramaAc: () -> Unit,
    onAramaKapat: () -> Unit,
    onArama: (String) -> Unit,
    onIleri: () -> Unit,
    onGeri: () -> Unit,
    onMenu: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(palet.panel)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (aramaAcik) {
            IconButton(onClick = onAramaKapat, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Filled.ArrowBack, "Aramayı kapat", tint = palet.muted)
            }
            Box(
                Modifier
                    .weight(1f)
                    .background(palet.surface, RoundedCornerShape(9.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
            ) {
                if (arama.isEmpty()) {
                    Text("Çeviride ara", color = palet.muted, fontSize = 13.5.sp)
                }
                BasicTextField(
                    value = arama,
                    onValueChange = onArama,
                    singleLine = true,
                    textStyle = TextStyle(color = palet.text, fontSize = 13.5.sp),
                    cursorBrush = SolidColor(palet.accentText),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onIleri() }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (arama.isNotBlank()) {
                Text(
                    if (sonucSayisi == 0) "0" else "$sonucIndeks/$sonucSayisi",
                    color = palet.muted,
                    fontSize = 11.5.sp,
                    modifier = Modifier.padding(horizontal = 6.dp),
                )
            }
            IconButton(onClick = onGeri, enabled = sonucSayisi > 0, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Filled.KeyboardArrowUp, "Önceki", tint = if (sonucSayisi > 0) palet.text else palet.border)
            }
            IconButton(onClick = onIleri, enabled = sonucSayisi > 0, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Filled.KeyboardArrowDown, "Sonraki", tint = if (sonucSayisi > 0) palet.text else palet.border)
            }
            return@Row
        }

        Column(Modifier.weight(1f).padding(start = 10.dp)) {
            Text("TransRead", color = palet.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(
                dosyaAdi ?: "PDF çevirici",
                color = palet.muted,
                fontSize = 10.5.sp,
                maxLines = 1,
            )
        }
        IconButton(onClick = onAramaAc, modifier = Modifier.size(40.dp)) {
            Icon(Icons.Filled.Search, "Ara", tint = palet.muted)
        }
        IconButton(onClick = onMenu, modifier = Modifier.size(40.dp)) {
            Icon(Icons.Filled.Menu, "Ayarlar", tint = palet.muted)
        }
    }
}

@Composable
private fun SayfaOgesi(
    index: Int,
    sayfaSayisi: Int,
    durum: SayfaDurumu,
    palet: Palet,
    rtl: Boolean,
    vurgu: androidx.compose.ui.geometry.Rect?,
    arama: String,
    onKelime: (KelimeSecimi) -> Unit,
    onCumle: (KelimeSecimi) -> Unit,
    onYukle: (Int) -> Unit,
) {
    LaunchedEffect(index, durum.bitmap == null) { onYukle(index) }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(durum.oran)
                .background(palet.kagit, RoundedCornerShape(3.dp)),
        ) {
            SayfaGorunumu(
                sayfa = index,
                durum = durum,
                palet = palet,
                rtl = rtl,
                vurgu = vurgu,
                arama = arama,
                onKelime = onKelime,
                onCumle = onCumle,
            )
            if (durum.yukleniyor) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center).size(26.dp),
                    color = palet.accent,
                    strokeWidth = 2.dp,
                )
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = buildString {
                append("${index + 1} / $sayfaSayisi")
                if (durum.ceviriyor) append("  ·  çevriliyor…")
                if (durum.hata) append("  ·  bazı bloklar çevrilemedi")
                if (!durum.yukleniyor && durum.bloklar.isEmpty()) append("  ·  metin katmanı yok")
            },
            color = palet.muted,
            fontSize = 10.sp,
        )
    }
}

@Composable
private fun BosEkran(palet: Palet, onAc: () -> Unit, onOrnek: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("PDF'i çevir, çeviri sayfanın üzerine otursun", color = palet.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text(
            "PDF cihazdan çıkmaz; yalnızca metin parçaları çeviri servisine gider.",
            color = palet.muted,
            fontSize = 12.5.sp,
        )
        Spacer(Modifier.height(26.dp))
        Dugme("PDF aç", palet.accent, palet.onAccent, onAc)
        Spacer(Modifier.height(10.dp))
        Dugme("Örnek belge", palet.surface, palet.text, onOrnek)
    }
}

@Composable
private fun Dugme(metin: String, arka: androidx.compose.ui.graphics.Color, yazi: androidx.compose.ui.graphics.Color, tikla: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .background(arka, RoundedCornerShape(11.dp))
            .clickable(onClick = tikla)
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(metin, color = yazi, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun Ortalanmis(metin: String, palet: Palet) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(metin, color = palet.muted, fontSize = 13.sp, modifier = Modifier.padding(24.dp))
    }
}
