package app.transread.android.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.transread.android.metin.MetinCikarici
import app.transread.android.R

/**
 * Secim karti: secilen kelime, ozgun dildeki karsiligi, diger anlamlari ve
 * kelimenin ozgun cumle icindeki yeri.
 *
 * Kart, secimin YAPILDIGI dildeki metni baslik olarak gosterir. Sayfada
 * gorunen metin ceviri oldugu icin baslik ceviridir, altindaki satir ise
 * kaynak dildeki karsiligidir — kullanici "bu kelime ozunde neydi" sorusunun
 * cevabini gorur.
 */
@Composable
fun SecimKarti(
    secim: KelimeSecimi,
    karsilik: String?,
    alternatifler: List<String>,
    yukleniyor: Boolean,
    palet: Palet,
    onKapat: () -> Unit,
    onKopyala: () -> Unit,
    onSeslendir: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ui = YerelSozluk.current

    val baslik = remember(secim, ui) {
        if (secim.tam) {
            val adet = secim.kelime.split(Regex("\\s+")).count { it.isNotBlank() }
            "$adet ${ui["sel.words"]}"
        } else {
            secim.kelime
        }
    }

    // "Cumlede" satiri kaynak dilde yazilir: cevrilmis bir kelimenin karsiligi
    // ancak ozgun cumlede anlam kazanir.
    val satir = remember(secim, karsilik, ui) {
        cumleVeVurgu(secim, karsilik, ui["sel.inSentence"], ui["sel.original"])
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = palet.surface,
        contentColor = palet.text,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
        shadowElevation = 16.dp,
    ) {
        Column(Modifier.padding(start = 18.dp, end = 12.dp, top = 12.dp, bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = baslik,
                    style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
                    color = palet.text,
                    modifier = Modifier.weight(1f),
                )
                KartDugmesi(R.drawable.ic_kopyala, ui["sel.copy"], palet, onKopyala)
                KartDugmesi(R.drawable.ic_seslendir, ui["sel.speak"], palet, onSeslendir)
                IconButton(onClick = onKapat, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = ui["common.close"], tint = palet.muted)
                }
            }

            Spacer(Modifier.height(2.dp))

            when {
                yukleniyor -> {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().height(3.dp),
                        color = palet.accentText,
                        trackColor = palet.hover,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(ui["sel.translating"], color = palet.muted, fontSize = 12.sp)
                }
                !karsilik.isNullOrBlank() -> {
                    Text(
                        text = karsilik,
                        style = androidx.compose.material3.MaterialTheme.typography.bodyLarge,
                        color = palet.accentText,
                    )
                }
                else -> {
                    Text(ui["sel.notFound"], color = palet.muted, fontSize = 12.sp)
                }
            }

            if (alternatifler.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.Top) {
                    Text("≈", color = palet.muted, fontSize = 12.sp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = alternatifler.joinToString(" · "),
                        color = palet.muted,
                        fontSize = 12.sp,
                    )
                }
            }

            if (satir.metin.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.Top) {
                    Text(satir.etiket, color = palet.muted, fontSize = 11.sp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = vurgula(satir.metin, satir.vurgu, palet),
                        color = palet.text,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/** Kart ustundeki kucuk simge dugmesi. */
@Composable
private fun KartDugmesi(simge: Int, etiket: String, palet: Palet, tikla: () -> Unit) {
    IconButton(onClick = tikla, modifier = Modifier.size(32.dp)) {
        Icon(
            painter = androidx.compose.ui.res.painterResource(simge),
            contentDescription = etiket,
            tint = palet.muted,
            modifier = Modifier.size(15.dp),
        )
    }
}

/**
 * Kartin alt satiri: etiket + kaynak dildeki metin + isaretlenecek kelime.
 *
 * [vurgu] bos ise metin isaretsiz yazilir (satir yine gosterilir).
 */
private data class CumleSatiri(val etiket: String, val metin: String, val vurgu: String)

/**
 * "Cumlede" satirini ve isaretlenecek kelimeyi sec.
 *
 * Ters ceviri tek kelime yerine bir deyim dondurebilir ("duvarina" -> "on the
 * wall"); deyim ozgun metinde birebir gecmese de icindeki kelimelerden biri
 * gecebilir. Once deyimin tamami, sonra en uzun kelimeleri denenir — kisa
 * edatlar yanlis yeri isaretler.
 *
 * Hicbir aday ozgun metinde gecmiyorsa (ters ceviri baska bir sozcuk secmis
 * olabilir) blok kisa ise oldugu gibi "Orijinal" etiketiyle gosterilir:
 * basligin/alt basligin Ingilizcesi kullanicinin aradigi sey oluyor. Uzun
 * paragraflarda bu satir gizlenir — kelimeyi icermeyen bir parca gostermek
 * yaniltiyordu.
 */
private fun cumleVeVurgu(
    secim: KelimeSecimi,
    karsilik: String?,
    cumleEtiket: String,
    orijinalEtiket: String,
): CumleSatiri {
    if (secim.tam) return CumleSatiri("", "", "")
    val orijinal = secim.orijinal
    if (orijinal.isBlank()) return CumleSatiri("", "", "")

    // Blok cevrilmemis: secilen kelime zaten kaynak dilde.
    if (!secim.cevrilmis) {
        return CumleSatiri(cumleEtiket, MetinCikarici.cumleBul(orijinal, secim.kelime), secim.kelime)
    }

    val adaylar = buildList {
        val tam = karsilik?.trim().orEmpty()
        if (tam.isNotEmpty()) add(tam)
        tam.split(Regex("[^\\p{L}\\p{N}-]+"))
            .filter { it.length >= 4 && it.lowercase() !in DURAK_KELIMELER }
            .sortedByDescending { it.length }
            .forEach { add(it) }
    }

    for (aday in adaylar) {
        if (sinirdaVar(orijinal, aday)) {
            return CumleSatiri(cumleEtiket, MetinCikarici.cumleBul(orijinal, aday), aday)
        }
    }
    // Sinir gozetmeyen eslesme yalnizca cumleyi BULMAK icin kullanilir;
    // vurgu yapilmaz ("wall" -> "seawall" icinde isaretlenmemeli).
    for (aday in adaylar) {
        if (orijinal.contains(aday, ignoreCase = true)) {
            return CumleSatiri(cumleEtiket, MetinCikarici.cumleBul(orijinal, aday), "")
        }
    }
    if (orijinal.length <= 240) {
        return CumleSatiri(orijinalEtiket, orijinal, "")
    }
    return CumleSatiri("", "", "")
}

/**
 * Vurgu seciminde kullanilmayacak Ingilizce islev kelimeleri.
 *
 * Ters ceviri bir deyim dondurebildigi icin ("on the wall") icindeki kelimeler
 * tek tek deneniyor; "the" gibi kelimeler cumlede her yerde gectigi icin
 * yanlis yeri isaretler.
 */
private val DURAK_KELIMELER = setOf(
    "the", "and", "for", "with", "from", "that", "this", "these", "those", "have", "has",
    "had", "was", "were", "are", "but", "not", "you", "your", "his", "her", "its", "our",
    "their", "they", "them", "there", "then", "than", "into", "onto", "over", "under",
    "about", "after", "before", "when", "where", "which", "what", "who", "will", "would",
    "could", "should", "can", "may", "might", "must", "all", "any", "one", "out", "off",
    "own", "same", "some", "such", "only", "also", "more", "most", "very", "just", "like",
    "been", "both", "each", "much", "many", "down", "even", "here", "well",
)

/** Kelime, metinde tam kelime siniriyla geciyor mu? */
private fun sinirdaVar(metin: String, aday: String): Boolean {
    val kucuk = metin.lowercase()
    val aranan = aday.lowercase()
    if (aranan.isEmpty()) return false
    var yer = kucuk.indexOf(aranan)
    while (yer >= 0) {
        val once = yer == 0 || !metin[yer - 1].isLetterOrDigit()
        val sonra = yer + aranan.length >= metin.length ||
            !metin[yer + aranan.length].isLetterOrDigit()
        if (once && sonra) return true
        yer = kucuk.indexOf(aranan, yer + 1)
    }
    return false
}

/** Cumle icinde gecen kelimeyi kalin + isaretli yazar. */
private fun vurgula(cumle: String, kelime: String, palet: Palet): AnnotatedString = buildAnnotatedString {
    if (kelime.isBlank()) {
        append(cumle)
        return@buildAnnotatedString
    }
    val yer = cumle.indexOf(kelime, ignoreCase = true)
    if (yer < 0) {
        append(cumle)
        return@buildAnnotatedString
    }
    append(cumle.substring(0, yer))
    withStyle(
        SpanStyle(
            fontWeight = FontWeight.SemiBold,
            color = palet.accentText,
            background = palet.hover,
        )
    ) {
        append(cumle.substring(yer, yer + kelime.length))
    }
    append(cumle.substring(yer + kelime.length))
}

/** Kartin ekranin altina yaslanmasi icin bosluk birakan sarmalayici. */
@Composable
fun KartYuvasi(icerik: @Composable () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.Bottom,
    ) { icerik() }
}
