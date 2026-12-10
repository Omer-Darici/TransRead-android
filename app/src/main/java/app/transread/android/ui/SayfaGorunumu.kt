package app.transread.android.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import app.transread.android.metin.Blok
import app.transread.android.metin.Satir
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Bir sayfanin ekran durumu. */
data class SayfaDurumu(
    val genislikPt: Float = 595f,
    val yukseklikPt: Float = 842f,
    val bitmap: Bitmap? = null,
    val bloklar: List<Blok> = emptyList(),
    val ceviriler: Map<Int, String> = emptyMap(),
    val ceviriyor: Boolean = false,
    val hata: Boolean = false,
    val yukleniyor: Boolean = true,
    /** Metin cikarma bitti mi? Bitmeden `bloklar` bos gorunur. */
    val metinHazir: Boolean = false,
) {
    /**
     * Compose'un `aspectRatio` olcusu EN/BOY'dur. Ters yazilinca sayfa
     * dikeyde sikisiyor, ceviri katmani da goruntuden ayri kayiyordu.
     */
    val oran: Float get() = if (yukseklikPt > 0f) genislikPt / yukseklikPt else 0.707f
}

/**
 * Kullanicinin sectigi kelime/cumle.
 *
 * `kelime` sayfada GORUNEN dildedir (yani ceviri). Secim, cizilmis ceviri
 * duzeni uzerinde kuruldugu icin vurgu gliflerle birebir hizalanir. Ozgun
 * metin ikinci satirda gosterilir: `orijinal`.
 */
data class KelimeSecimi(
    val sayfa: Int,
    /** Sayfada gorunen metinden secilen parca (ceviri dili). */
    val kelime: String,
    /** Vurgu kutusu — sayfa koordinatinda. */
    val kutu: Rect,
    /** Blokun kaynak dildeki tam metni. */
    val orijinal: String,
    /** Secim blokun tamamini mi kapliyor (uzun basma)? */
    val tam: Boolean,
    /** Secim ceviri katmanindan mi geldi (yani gorunen metin ceviri mi)? */
    val cevrilmis: Boolean,
)

private data class Cizim(
    val blok: Blok,
    val kutu: Rect,
    val duzen: TextLayoutResult,
)

/**
 * Sayfa goruntusunu ters cevirir (gece okuma).
 *
 * Saf ters cevirme beyazi tam siyaha tasir; kapak dikdortgenleri sayfada
 * hafif acik kutular olarak gorunuyordu. Bu yuzden cikis araligi
 * [14, 254]'e sikistirilir: ters cevrilmis kagit `Palet.geceKagit` ile
 * birebir ayni tona duser ve kapak gorunmez olur.
 *
 * out = -0.94 * in + 254
 */
private val TERS_RENK: ColorFilter = ColorFilter.colorMatrix(
    ColorMatrix().apply {
        setToScale(-0.94f, -0.94f, -0.94f, 1f)
        // 5. kolon kanal ofsetidir (0..255 olcegi).
        values[4] = 254f
        values[9] = 254f
        values[14] = 254f
    }
)

/**
 * Sayfa: PDF goruntusu + ceviri katmani.
 *
 * Cevrilen her blok icin once kagıt rengiyle bir kapak cizilir (orijinal
 * metni gizler), sonra ceviri o kutunun icine sigdirilarak yazilir. Yazinin
 * kutuya sigmasi icin punto kademeli kucultulur.
 */
@Composable
fun SayfaGorunumu(
    sayfa: Int,
    durum: SayfaDurumu,
    palet: Palet,
    rtl: Boolean,
    vurgu: Rect?,
    arama: String,
    onKelime: (KelimeSecimi) -> Unit,
    onCumle: (KelimeSecimi) -> Unit,
    modifier: Modifier = Modifier,
    gece: Boolean = false,
    puntoOlcek: Float = 1f,
    /** Metne denk gelmeyen dokunus: acik secim karti kapatilir. */
    onBosTik: () -> Unit = {},
) {
    val yogunluk = LocalDensity.current
    val olcer = rememberTextMeasurer(cacheSize = 64)

    val kagitRengi = if (gece) palet.geceKagit else palet.kagit
    val murekkepRengi = if (gece) palet.geceMurekkep else palet.murekkep

    BoxWithConstraints(modifier.fillMaxSize()) {
        val genislikPx = constraints.maxWidth.toFloat()
        val olcek = if (durum.genislikPt > 0f) genislikPx / durum.genislikPt else 1f

        val cizimler = remember(durum.ceviriler, durum.bloklar, olcek, rtl, palet, gece, puntoOlcek) {
            durum.bloklar.mapIndexedNotNull { i, blok ->
                val ceviri = durum.ceviriler[i]?.takeIf { it.isNotBlank() } ?: return@mapIndexedNotNull null
                val kutu = Rect(
                    blok.x0 * olcek,
                    blok.y0 * olcek,
                    blok.x1 * olcek,
                    blok.y1 * olcek,
                )
                if (kutu.width < 4f || kutu.height < 4f) return@mapIndexedNotNull null
                Cizim(blok, kutu, sigdir(olcer, ceviri, murekkepRengi, kutu, blok, olcek, yogunluk, rtl, puntoOlcek))
            }
        }

        val eslesmeler = remember(arama, cizimler) {
            if (arama.isBlank()) emptyList() else eslesmeKutulari(arama, cizimler)
        }

        Canvas(
            Modifier
                .fillMaxSize()
                // Secim cizilmis ceviri duzeninden hesaplandigi icin `cizimler`
                // de anahtar: dil degisince dokunma alani tazelenmeli.
                .pointerInput(cizimler, durum.bloklar, olcek, genislikPx, onBosTik) {
                    detectTapGestures(
                        onTap = { nokta ->
                            val secilen = secimBul(
                                olcer, cizimler, durum.bloklar, nokta, olcek, yogunluk, sayfa,
                                tamBlok = false,
                            )
                            if (secilen != null) onKelime(secilen) else onBosTik()
                        },
                        onLongPress = { nokta ->
                            secimBul(olcer, cizimler, durum.bloklar, nokta, olcek, yogunluk, sayfa, tamBlok = true)
                                ?.let(onCumle)
                        },
                    )
                }
        ) {
            durum.bitmap?.let { resim ->
                drawImage(
                    image = resim.asImageBitmap(),
                    dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                    colorFilter = if (gece) TERS_RENK else null,
                )
            }

            for (cizim in cizimler) {
                val kutu = cizim.kutu
                // Kapak: orijinal metni gizle. 1px tasma kenar bosluklarini kapatir.
                drawRect(
                    color = kagitRengi,
                    topLeft = Offset(kutu.left - 1f, kutu.top - 1f),
                    size = androidx.compose.ui.geometry.Size(kutu.width + 2f, kutu.height + 2f),
                )
                drawText(cizim.duzen, topLeft = kutu.topLeft)
            }

            // Arama eslesmeleri: ceviri metninin uzerine yari saydam isaret.
            for (kutu in eslesmeler) {
                drawRect(Color(0x33F9C74F), topLeft = kutu.topLeft, size = kutu.size)
                drawRect(Color(0xFFF9C74F), topLeft = kutu.topLeft, size = kutu.size, style = Stroke(1.5f))
            }

            // Secili kelime: yalnizca cerceve — yaziyi kapatmasin.
            if (vurgu != null) {
                drawRect(
                    color = palet.accentText,
                    topLeft = vurgu.topLeft,
                    size = vurgu.size,
                    style = Stroke(2f),
                )
            }
        }
    }
}

/**
 * Ceviriyi blok kutusuna sigdirir.
 *
 * Once orijinal puntoda olculur; tasarsa alan oranindan tek adimda tahmin
 * edilip iki-uc kesinlestirme yapilir. Her kucuk adimda yeniden olcmek
 * sayfa basina yuzlerce duzen hesabi demek olurdu.
 */
private fun sigdir(
    olcer: TextMeasurer,
    metin: String,
    murekkep: Color,
    kutu: Rect,
    blok: Blok,
    olcek: Float,
    yogunluk: Density,
    rtl: Boolean,
    puntoOlcek: Float,
): TextLayoutResult {
    val genislik = max(1, (kutu.width - 2f).roundToInt())
    val yukseklik = kutu.height - 1f
    val temel = TextStyle(color = murekkep)
    val enKucuk = 4.5f

    fun olc(sp: Float): TextLayoutResult = olcer.measure(
        text = AnnotatedString(metin),
        style = temel.copy(fontSize = sp.sp),
        constraints = Constraints(maxWidth = genislik),
        softWrap = true,
        maxLines = Int.MAX_VALUE,
    )

    // Orijinal punto: PDF puntosu -> px -> dp (sp), kullanicinin yazi olcegiyle.
    var sp = (blok.punto * olcek / yogunluk.density * puntoOlcek).coerceIn(enKucuk, 48f)
    var duzen = olc(sp)

    if (duzen.size.height > yukseklik || duzen.size.width > genislik) {
        val alanOrani = sqrt(
            (genislik.toDouble() * yukseklik) / (duzen.size.width * duzen.size.height).toDouble()
        ).toFloat()
        sp = (sp * alanOrani * 0.96f).coerceIn(enKucuk, sp)
        duzen = olc(sp)
        var tur = 0
        while (duzen.size.height > yukseklik && sp > enKucuk && tur < 10) {
            sp = (sp * 0.92f).coerceAtLeast(enKucuk)
            duzen = olc(sp)
            tur += 1
        }
    }
    return duzen
}

/** Dokunulan noktadaki secimi uretir. */
private fun secimBul(
    olcer: TextMeasurer,
    cizimler: List<Cizim>,
    bloklar: List<Blok>,
    nokta: Offset,
    olcek: Float,
    yogunluk: Density,
    sayfa: Int,
    tamBlok: Boolean,
): KelimeSecimi? {
    val cizim = cizimler.firstOrNull { c ->
        nokta.x >= c.kutu.left - 4f && nokta.x <= c.kutu.right + 4f &&
            nokta.y >= c.kutu.top - 4f && nokta.y <= c.kutu.bottom + 4f
    }

    if (cizim != null) {
        val metin = cizim.duzen.layoutInput.text.text
        if (metin.isNotBlank()) {
            if (tamBlok) {
                return KelimeSecimi(sayfa, metin, cizim.kutu, cizim.blok.metin, tam = true, cevrilmis = true)
            }
            val aralik = kelimeAraligi(cizim.duzen, nokta - cizim.kutu.topLeft)
            if (aralik != null) {
                val kelime = metin.substring(aralik.start, aralik.end).trim(*KIRPILAN)
                if (kelime.isNotEmpty()) {
                    val kutu = cizim.duzen.aralikKutusu(aralik.start, aralik.end)
                        .translate(cizim.kutu.left, cizim.kutu.top)
                    return KelimeSecimi(sayfa, kelime, kutu, cizim.blok.metin, tam = false, cevrilmis = true)
                }
            }
        }
    }

    // Blok cevrilmediyse (saglayici hatasi) sayfada kaynak metin duruyor:
    // o zaman gorunen metin de kaynak dildir.
    return kaynakSecim(olcer, bloklar, nokta, olcek, yogunluk, sayfa, tamBlok)
}

private val KIRPILAN = charArrayOf(
    '.', ',', ';', ':', '!', '?', '"', '\'', '(', ')', '[', ']', '«', '»', '“', '”', '…', '-',
)

/**
 * Noktadaki kelimenin araligi.
 *
 * Imlec bir glifin ortasina ya da iki kelime arasindaki bosluga dustugunde
 * `getWordBoundary` bos aralik donduruyordu; komsu karakterler de denenir.
 */
private fun kelimeAraligi(duzen: TextLayoutResult, yerel: Offset): TextRange? {
    val metin = duzen.layoutInput.text.text
    if (metin.isEmpty()) return null
    val ham = duzen.getOffsetForPosition(yerel)
    for (aday in intArrayOf(ham, ham - 1, ham + 1)) {
        if (aday < 0 || aday > metin.length) continue
        val aralik = duzen.getWordBoundary(aday.coerceIn(0, metin.length - 1))
        if (aralik.end > aralik.start &&
            metin.substring(aralik.start, aralik.end).any { it.isLetterOrDigit() }
        ) {
            return aralik
        }
    }
    return null
}

/** Ceviri katmani olmayan bloklarda eski yol: PDF'in satir geometrisi. */
private fun kaynakSecim(
    olcer: TextMeasurer,
    bloklar: List<Blok>,
    nokta: Offset,
    olcek: Float,
    yogunluk: Density,
    sayfa: Int,
    tamBlok: Boolean,
): KelimeSecimi? {
    val blok = bloklar.firstOrNull { b ->
        nokta.x >= b.x0 * olcek - 4f && nokta.x <= b.x1 * olcek + 4f &&
            nokta.y >= b.y0 * olcek - 4f && nokta.y <= b.y1 * olcek + 4f
    } ?: return null

    if (tamBlok) {
        val kutu = Rect(blok.x0 * olcek, blok.y0 * olcek, blok.x1 * olcek, blok.y1 * olcek)
        return KelimeSecimi(sayfa, blok.metin, kutu, blok.metin, tam = true, cevrilmis = false)
    }

    val satirlar = blok.satirlar.ifEmpty {
        listOf(Satir(blok.metin, blok.x0, blok.y0, blok.x1, blok.y1, blok.punto))
    }

    // Dikey olarak en yakin satir: parmak izi kutusun kenarina tasabilir.
    val satir = satirlar.minByOrNull { s ->
        val ust = s.y0 * olcek
        val alt = s.y1 * olcek
        when {
            nokta.y < ust -> ust - nokta.y
            nokta.y > alt -> nokta.y - alt
            else -> 0f
        }
    } ?: return null

    val sp = (satir.punto * olcek / yogunluk.density).coerceIn(6f, 60f)
    val duzen = olcer.measure(
        text = AnnotatedString(satir.metin),
        style = TextStyle(fontSize = sp.sp),
        softWrap = false,
        maxLines = 1,
    )

    val yerel = Offset(
        (nokta.x - satir.x0 * olcek).coerceIn(0f, duzen.size.width.toFloat()),
        duzen.size.height / 2f,
    )
    val aralik = duzen.getWordBoundary(duzen.getOffsetForPosition(yerel))
    val bas = aralik.start.coerceIn(0, satir.metin.length)
    val son = aralik.end.coerceIn(0, satir.metin.length)
    if (son <= bas) return null

    val kelime = satir.metin.substring(bas, son).trim('.', ',', ';', ':', '!', '?', '"', '\'', '(', ')')
    if (kelime.isEmpty()) return null

    val kutu = duzen.aralikKutusu(bas, son)
        .translate(satir.x0 * olcek, satir.y0 * olcek)

    return KelimeSecimi(sayfa, kelime, kutu, blok.metin, tam = false, cevrilmis = false)
}

/**
 * Bir karakter araliginin kutusu.
 *
 * Compose `getBoundingBox(start, end)` vermiyor (yalnizca tek karakter);
 * ilk ve son karakterin kutulari birlestirilir. Kelime tek satirdaysa
 * sonuc tam, satira bolunmussa iki satiri kapsayan kaba bir kutu olur.
 */
private fun TextLayoutResult.aralikKutusu(bas: Int, son: Int): Rect {
    val uzunluk = layoutInput.text.length
    if (uzunluk <= 0) return Rect.Zero
    val ilk = getBoundingBox(bas.coerceIn(0, uzunluk - 1))
    val sonKutu = getBoundingBox((son - 1).coerceIn(0, uzunluk - 1))
    return Rect(
        min(ilk.left, sonKutu.left),
        min(ilk.top, sonKutu.top),
        max(ilk.right, sonKutu.right),
        max(ilk.bottom, sonKutu.bottom),
    )
}

/** Ceviri metninde gecen aramayi, cizilmis duzeni kullanarak kutulara cevirir. */
private fun eslesmeKutulari(arama: String, cizimler: List<Cizim>): List<Rect> {
    val kutular = mutableListOf<Rect>()
    val aranan = arama.lowercase()
    for (cizim in cizimler) {
        val metin = cizim.duzen.layoutInput.text.text.lowercase()
        var bas = metin.indexOf(aranan)
        var sayac = 0
        while (bas >= 0 && sayac < 40) {
            val son = bas + aranan.length
            runCatching {
                val kutu = cizim.duzen.aralikKutusu(bas, son)
                    .translate(cizim.kutu.left, cizim.kutu.top)
                kutular.add(kutu)
            }
            bas = metin.indexOf(aranan, son)
            sayac += 1
        }
    }
    return kutular
}
