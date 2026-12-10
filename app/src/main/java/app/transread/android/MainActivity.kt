package app.transread.android

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.widget.Toast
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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import app.transread.android.ceviri.CeviriServisi
import app.transread.android.ceviri.Onbellek
import app.transread.android.metin.Diller
import app.transread.android.pdf.Baslik
import app.transread.android.pdf.DisaAktar
import app.transread.android.pdf.PdfBelgesi
import app.transread.android.ui.AltCubuk
import app.transread.android.ui.AyarlarPaneli
import app.transread.android.ui.BosEkran
import app.transread.android.ui.DilSecici
import app.transread.android.ui.Sozluk
import app.transread.android.ui.UiDil
import app.transread.android.ui.YerelSozluk
import app.transread.android.ui.GitPenceresi
import app.transread.android.ui.IcindekilerPaneli
import app.transread.android.ui.IslemKatmani
import app.transread.android.ui.KelimeSecimi
import app.transread.android.ui.Palet
import app.transread.android.ui.SayfaDurumu
import app.transread.android.ui.SayfaOgesi
import app.transread.android.ui.SecimKarti
import app.transread.android.ui.Tema
import app.transread.android.ui.TransReadTema
import app.transread.android.ui.UstCubuk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.abs

/**
 * Belgelerin varsayilan kaynak dili. Secim kartinda "Cumlede" satiri ve ters
 * ceviri bu dile gore yapilir (web surumundeki `sourceLang` yedegi ile ayni).
 */
private const val KAYNAK_DIL = "en"

/** Yakinlastirma sinirlari. */
private const val EN_AZ_ZOOM = 0.75f
private const val EN_COK_ZOOM = 3f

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

/** Disa aktarma ilerlemesi. */
private data class Islem(val baslik: String, val oran: Float?, val altYazi: String)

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
    val konusucu = remember { Konusucu(context) }

    DisposableEffect(Unit) { onDispose { konusucu.birak() } }

    var arayuz by remember {
        mutableStateOf(UiDil.bul(ayar.getString("arayuz", UiDil.sistem().kod)))
    }
    // Metinler tek yerden: secim degisince CompositionLocal tum ekranlari
    // yeniden cizer, Activity yeniden olusturulmaz.
    val ui = Sozluk(arayuz)

    var tema by remember { mutableStateOf(Tema.bul(ayar.getString("tema", "dark"))) }
    // Ilk acilista hedef dil arayuz diliyle ayni olsun: Almanca arayuz acan
    // kullanici Almanca ceviri bekler. Sonra degistirilebilir.
    var hedef by remember {
        mutableStateOf(ayar.getString("hedef", null) ?: arayuz.kod)
    }
    var gece by remember { mutableStateOf(ayar.getBoolean("gece", false)) }
    var puntoOlcek by remember { mutableFloatStateOf(ayar.getFloat("punto", 1f)) }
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
    var dilAcik by remember { mutableStateOf(false) }
    var gitAcik by remember { mutableStateOf(false) }
    var icindekilerAcik by remember { mutableStateOf(false) }
    var icindekiler by remember { mutableStateOf<List<Baslik>>(emptyList()) }
    var islem by remember { mutableStateOf<Islem?>(null) }

    var zoom by remember { mutableFloatStateOf(1f) }
    var mevcutSayfa by remember { mutableIntStateOf(0) }
    var sonUri by remember { mutableStateOf(ayar.getString("sonUri", null)) }
    var sonAd by remember { mutableStateOf(ayar.getString("sonAd", null)) }

    val liste = rememberLazyListState()
    val yatay = rememberScrollState()
    val odak = LocalFocusManager.current
    val ekranGenislikDp = LocalConfiguration.current.screenWidthDp

    val palet = tema.palet

    // --- Belge acma -------------------------------------------------------

    fun belgeAc(uri: Uri? = null, baslangicSayfa: Int = 0, ac: () -> PdfBelgesi) {
        kapsam.launch {
            hazirlaniyor = true
            hata = null
            secim = null
            val yeni = withContext(Dispatchers.IO) { runCatching { ac() }.getOrElse { null } }
            if (yeni == null) {
                hata = ui["toast.openFailed"]
                hazirlaniyor = false
                return@launch
            }
            runCatching { belge?.close() }
            durumlar.clear()
            icindekiler = emptyList()
            zoom = 1f
            belge = yeni
            dosyaAdi = yeni.ad
            hazirlaniyor = false

            if (uri != null) {
                // Yalnizca izin KALICI olarak alinabildiyse kaydet: "Birlikte
                // ac" ile gelen gecici izin sonraki acilista gecersiz olur ve
                // "devam et" satiri kirik bir baglantiya donusurdu.
                val kalici = runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    )
                    true
                }.getOrDefault(false)

                if (kalici) {
                    sonUri = uri.toString()
                    sonAd = yeni.ad
                    ayar.edit()
                        .putString("sonUri", uri.toString())
                        .putString("sonAd", yeni.ad)
                        .putInt("sonSayfa", baslangicSayfa)
                        .apply()
                }
            }

            val hedefSayfa = baslangicSayfa.coerceIn(0, (yeni.sayfaSayisi - 1).coerceAtLeast(0))
            mevcutSayfa = hedefSayfa
            liste.scrollToItem(hedefSayfa)
        }
    }

    val secici = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) belgeAc(uri) { PdfBelgesi.ac(context, uri) }
    }

    fun belgeKapat() {
        runCatching { belge?.close() }
        belge = null
        dosyaAdi = null
        durumlar.clear()
        icindekiler = emptyList()
        secim = null
        arama = ""
        aramaAcik = false
        mevcutSayfa = 0
        zoom = 1f
        hata = null
    }

    // "Birlikte ac" ile gelen belge: uygulama zaten acikken yeni bir PDF
    // gonderilirse belge degismeli. Yalnizca ilk acilista calisan bir
    // `belge == null` kontrolu ikinci dosyayi sessizce yutuyordu.
    var islenenUri by remember { mutableStateOf<Uri?>(null) }

    LaunchedEffect(baslangicUri) {
        val uri = baslangicUri ?: return@LaunchedEffect
        if (uri == islenenUri) return@LaunchedEffect
        islenenUri = uri
        belgeAc(uri) { PdfBelgesi.ac(context, uri) }
    }

    // --- Sayfa hazirlama --------------------------------------------------

    suspend fun bitmapYukle(index: Int) {
        val belgeAnlik = belge ?: return
        // Yakinlastirmada bulaniklasmasin: taban cozunurluk genis tutulur.
        val genislikPx = (ekranGenislikDp * 2.8f).toInt().coerceIn(700, 2600)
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
            metinHazir = true,
            ceviriyor = bloklar.isNotEmpty(),
            hata = false,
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
                val yeniSayfa = gorunen.min()
                if (yeniSayfa != mevcutSayfa) {
                    mevcutSayfa = yeniSayfa
                    // Kaldigi yer: yalnizca dosyadan acilan belgeler icin.
                    if (sonUri != null) ayar.edit().putInt("sonSayfa", yeniSayfa).apply()
                }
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

    fun sayfayaGit(hedefSayfa: Int) {
        val son = (belge?.sayfaSayisi ?: 1) - 1
        kapsam.launch { liste.animateScrollToItem(hedefSayfa.coerceIn(0, son.coerceAtLeast(0))) }
    }

    fun aramayaGit(yon: Int) {
        if (eslesenSayfalar.isEmpty()) return
        aramaIndeks = ((aramaIndeks + yon) % eslesenSayfalar.size + eslesenSayfalar.size) % eslesenSayfalar.size
        kapsam.launch { liste.animateScrollToItem(eslesenSayfalar[aramaIndeks]) }
    }

    // --- Paylas -----------------------------------------------------------

    fun paylas() {
        val belgeAnlik = belge ?: return
        val sayfaSayisi = belgeAnlik.sayfaSayisi
        islem = Islem(ui["exp.title"], 0f, "${ui["common.page"]} 0 / $sayfaSayisi")

        kapsam.launch {
            val dosya = DisaAktar.hedefDosya(
                File(context.cacheDir, "paylasim"),
                dosyaAdi ?: "belge.pdf",
            )
            val sonuc = runCatching {
                DisaAktar.pdf(
                    belge = belgeAnlik,
                    ceviriAl = { metinler -> servis.cevir(metinler, hedef).ceviriler },
                    hedef = dosya,
                ) { i, toplam ->
                    islem = Islem(
                        ui["exp.title"],
                        if (toplam > 0) i.toFloat() / toplam else null,
                        "${ui["common.page"]} ${(i + 1).coerceAtMost(toplam)} / $toplam",
                    )
                }
            }
            islem = null
            sonuc.onSuccess { paylasDosya(context, it, ui["exp.share"], ui["toast.shareFailed"]) }
                .onFailure {
                    Toast.makeText(context, ui["toast.pdfFailed"], Toast.LENGTH_LONG).show()
                }
        }
    }

    CompositionLocalProvider(YerelSozluk provides ui) {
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

            Box(Modifier.fillMaxSize().background(palet.panel)) {
                Column(Modifier.fillMaxSize().statusBarsPadding().imePadding()) {
                    val altBilgi = when {
                        belge == null -> "${ui["app.subtitle"]} · ${ui.dilAdi(hedef)}"
                        hazirlaniyor -> "PDF açılıyor"
                        else -> buildString {
                            append("${ui["common.page"]} ${mevcutSayfa + 1} / ${belge?.sayfaSayisi ?: 0}")
                            if (durumlar.values.any { it.ceviriyor }) append(" · ${ui["common.translating"]}")
                            append(" · ${ui.dilAdi(hedef)}")
                        }
                    }

                    UstCubuk(
                        palet = palet,
                        dosyaAdi = dosyaAdi,
                        altBilgi = altBilgi,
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
                        onAyarlar = { ayarlarAcik = true },
                        onIcindekiler = {
                            icindekilerAcik = true
                            if (icindekiler.isEmpty()) {
                                val belgeAnlik = belge ?: return@UstCubuk
                                kapsam.launch {
                                    icindekiler = withContext(Dispatchers.IO) {
                                        runCatching { belgeAnlik.icindekiler() }.getOrDefault(emptyList())
                                    }
                                }
                            }
                        },
                        onSayfayaGit = { gitAcik = true },
                        onPaylas = { paylas() },
                        belgeVar = belge != null,
                        onBelgeAc = { secici.launch(arrayOf("application/pdf")) },
                        onBelgeKapat = { belgeKapat() },
                    )

                    Box(Modifier.weight(1f).background(palet.bg)) {
                        when {
                            hazirlaniyor -> Ortalanmis(ui["app.opening"], palet)
                            hata != null -> Ortalanmis(hata ?: "", palet)
                            belge == null -> BosEkran(
                                palet = palet,
                                sonBelge = sonAd?.takeIf { sonUri != null },
                                dilAdi = ui.dilAdi(hedef),
                                temaAdi = ui.tema(tema.anahtar),
                                onDil = { dilAcik = true },
                                onTema = { ayarlarAcik = true },
                                onDevam = {
                                    val uri = sonUri?.let { runCatching { Uri.parse(it) }.getOrNull() }
                                    if (uri == null) {
                                        Toast.makeText(context, ui["toast.noDoc"], Toast.LENGTH_SHORT).show()
                                    } else {
                                        belgeAc(uri, ayar.getInt("sonSayfa", 0)) { PdfBelgesi.ac(context, uri) }
                                    }
                                },
                                onAc = { secici.launch(arrayOf("application/pdf")) },
                                onOrnek = { belgeAc { PdfBelgesi.ac(context, "ornek.pdf", "ornek.pdf") } },
                            )
                            else -> {
                                val sayfaSayisi = belge?.sayfaSayisi ?: 0
                                BoxWithConstraints(Modifier.fillMaxSize()) {
                                    val icerikGenislik = maxWidth * zoom
                                    Box(
                                        Modifier
                                            .fillMaxSize()
                                            // Iki parmak yakinlastirma. Tek parmak
                                            // kaydirmayi engellememek icin yalnizca
                                            // iki+ parmak varken tuketilir.
                                            .pointerInput(Unit) {
                                                awaitEachGesture {
                                                    awaitFirstDown(requireUnconsumed = false)
                                                    do {
                                                        val olay = awaitPointerEvent()
                                                        if (olay.changes.count { it.pressed } >= 2) {
                                                            val z = olay.calculateZoom()
                                                            if (z.isFinite() && z != 1f) {
                                                                zoom = (zoom * z)
                                                                    .coerceIn(EN_AZ_ZOOM, EN_COK_ZOOM)
                                                            }
                                                            olay.changes.forEach { it.consume() }
                                                        }
                                                    } while (olay.changes.any { it.pressed })
                                                }
                                            },
                                    ) {
                                        Box(Modifier.fillMaxSize().horizontalScroll(yatay)) {
                                            LazyColumn(
                                                state = liste,
                                                modifier = Modifier
                                                    .width(icerikGenislik)
                                                    .fillMaxHeight(),
                                                contentPadding = PaddingValues(horizontal = 11.dp, vertical = 12.dp),
                                                verticalArrangement = Arrangement.spacedBy(16.dp),
                                            ) {
                                                items(count = sayfaSayisi) { index ->
                                                    SayfaOgesi(
                                                        index = index,
                                                        sayfaSayisi = sayfaSayisi,
                                                        durum = durumlar[index] ?: SayfaDurumu(),
                                                        palet = palet,
                                                        rtl = Diller.rtl(hedef),
                                                        gece = gece,
                                                        puntoOlcek = puntoOlcek,
                                                        vurgu = secim?.takeIf { it.sayfa == index }?.kutu,
                                                        arama = if (aramaAcik) arama else "",
                                                        onKelime = { secimYap(it) },
                                                        onCumle = { secimYap(it) },
                                                        onBosTik = { secim = null },
                                                        onYukle = { sayfa ->
                                                            kapsam.launch {
                                                                if (durumlar[sayfa] == null) sayfaHazirla(sayfa)
                                                                else if (durumlar[sayfa]?.bitmap == null) bitmapYukle(sayfa)
                                                            }
                                                        },
                                                        onYenidenDene = { sayfa ->
                                                            kapsam.launch { sayfaHazirla(sayfa) }
                                                        },
                                                    )
                                                }
                                            }
                                        }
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
                                onKopyala = {
                                    val pano = context.getSystemService(ClipboardManager::class.java)
                                    pano?.setPrimaryClip(ClipData.newPlainText("TransRead", aktif.kelime))
                                    Toast.makeText(context, ui["toast.copied"], Toast.LENGTH_SHORT).show()
                                },
                                onSeslendir = {
                                    val okundu = konusucu.konus(aktif.kelime, hedef)
                                    if (!okundu) {
                                        Toast.makeText(
                                            context,
                                            ui["toast.ttsMissing"],
                                            Toast.LENGTH_LONG,
                                        ).show()
                                    }
                                },
                            )
                        }
                    }

                    if (belge != null && !hazirlaniyor) {
                        AltCubuk(
                            palet = palet,
                            sayfa = mevcutSayfa.coerceAtMost((belge?.sayfaSayisi ?: 1) - 1),
                            sayfaSayisi = belge?.sayfaSayisi ?: 0,
                            zoom = zoom,
                            onOnceki = { sayfayaGit(mevcutSayfa - 1) },
                            onSonraki = { sayfayaGit(mevcutSayfa + 1) },
                            onGit = { gitAcik = true },
                            onZoom = { zoom = it.coerceIn(EN_AZ_ZOOM, EN_COK_ZOOM) },
                        )
                    }
                }

                val anlikIslem = islem
                if (anlikIslem != null) {
                    IslemKatmani(
                        palet = palet,
                        baslik = anlikIslem.baslik,
                        oran = anlikIslem.oran,
                        altYazi = anlikIslem.altYazi,
                    )
                }
            }

            if (ayarlarAcik) {
                AyarlarPaneli(
                    palet = palet,
                    tema = tema,
                    arayuz = arayuz,
                    hedef = hedef,
                    onbellekBoyut = onbellekBoyut,
                    gece = gece,
                    puntoOlcek = puntoOlcek,
                    onTema = {
                        tema = it
                        ayar.edit().putString("tema", it.anahtar).apply()
                    },
                    onArayuz = {
                        arayuz = it
                        ayar.edit().putString("arayuz", it.kod).apply()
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
                    onGece = {
                        gece = it
                        ayar.edit().putBoolean("gece", it).apply()
                    },
                    onPuntoOlcek = {
                        puntoOlcek = it
                        ayar.edit().putFloat("punto", it).apply()
                    },
                    onOnbellekTemizle = {
                        onbellek.temizle()
                        onbellekBoyut = 0
                    },
                    onKapat = { ayarlarAcik = false },
                )
            }

            if (dilAcik) {
                DilSecici(
                    palet = palet,
                    hedef = hedef,
                    onHedef = {
                        hedef = it
                        ayar.edit().putString("hedef", it).apply()
                        durumlar.keys.toList().forEach { i ->
                            val d = durumlar[i] ?: return@forEach
                            durumlar[i] = d.copy(ceviriler = emptyMap(), ceviriyor = d.bloklar.isNotEmpty())
                            kapsam.launch { sayfaHazirla(i) }
                        }
                    },
                    onKapat = { dilAcik = false },
                )
            }

            if (gitAcik) {
                GitPenceresi(
                    palet = palet,
                    sayfaSayisi = belge?.sayfaSayisi ?: 1,
                    mevcut = mevcutSayfa + 1,
                    onGit = {
                        gitAcik = false
                        sayfayaGit(it - 1)
                    },
                    onKapat = { gitAcik = false },
                )
            }

            if (icindekilerAcik) {
                IcindekilerPaneli(
                    palet = palet,
                    basliklar = icindekiler,
                    onGit = {
                        icindekilerAcik = false
                        sayfayaGit(it)
                    },
                    onKapat = { icindekilerAcik = false },
                )
            }
        }
    }
}

/** Cevrilmis PDF'i sistem paylasim sayfasiyla gonderir. */
private fun paylasDosya(context: Context, dosya: File, baslik: String, hata: String) {
    runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.dosya", dosya)
        val niyet = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, dosya.name)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(niyet, baslik))
    }.onFailure {
        Toast.makeText(context, hata, Toast.LENGTH_LONG).show()
    }
}

/** Metin okuma (TTS). Motor ilk kullanimda hazirlanir. */
private class Konusucu(context: Context) {
    private var hazir = false

    private val motor = TextToSpeech(context.applicationContext) { durum ->
        hazir = durum == TextToSpeech.SUCCESS
    }

    fun konus(metin: String, dil: String): Boolean {
        if (!hazir || metin.isBlank()) return false
        val yerel = runCatching { Locale.forLanguageTag(dil) }.getOrDefault(Locale.ENGLISH)
        val sonuc = runCatching { motor.setLanguage(yerel) }.getOrDefault(-1)
        if (sonuc == TextToSpeech.LANG_MISSING_DATA || sonuc == TextToSpeech.LANG_NOT_SUPPORTED) {
            return false
        }
        return runCatching {
            motor.speak(metin, TextToSpeech.QUEUE_FLUSH, null, "transread")
            true
        }.getOrDefault(false)
    }

    fun birak() {
        runCatching { motor.stop() }
        runCatching { motor.shutdown() }
    }
}

@Composable
private fun Ortalanmis(metin: String, palet: Palet) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(metin, color = palet.muted, fontSize = 13.sp, modifier = Modifier.padding(24.dp))
    }
}
