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
    modifier: Modifier = Modifier,
) {
    val baslik = remember(secim) {
        if (secim.tam) {
            val adet = secim.kelime.split(Regex("\\s+")).count { it.isNotBlank() }
            "$adet kelime"
        } else {
            secim.kelime
        }
    }

    // "Cumlede" satiri kaynak dilde yazilir: cevrilmis bir kelimenin karsiligi
    // ancak ozgun cumlede anlam kazanir.
    val (cumle, cumleVurgu) = remember(secim, karsilik) { cumleVeVurgu(secim, karsilik) }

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
                IconButton(onClick = onKapat, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Kapat", tint = palet.muted)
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
                    Text("çevriliyor…", color = palet.muted, fontSize = 12.sp)
                }
                !karsilik.isNullOrBlank() -> {
                    Text(
                        text = karsilik,
                        style = androidx.compose.material3.MaterialTheme.typography.bodyLarge,
                        color = palet.accentText,
                    )
                }
                else -> {
                    Text("karşılık bulunamadı", color = palet.muted, fontSize = 12.sp)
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

            if (cumle.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.Top) {
                    Text("Cümlede", color = palet.muted, fontSize = 11.sp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = vurgula(cumle, cumleVurgu, palet),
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

/**
 * "Cumlede" satirini ve isaretlenecek kelimeyi sec.
 *
 * Ters ceviri tek kelime yerine bir deyim dondurebilir ("duvarina" -> "on the
 * wall"); deyim ozgun metinde birebir gecmese de icindeki kelimelerden biri
 * gecebilir. Once deyimin tamami, sonra en uzun kelimeleri denenir — kisa
 * edatlar yanlis yeri isaretler. Hicbiri bulunamazsa satir gizlenir:
 * kelimeyi icermeyen bir paragraf basi gostermek yaniltiyordu.
 */
private fun cumleVeVurgu(secim: KelimeSecimi, karsilik: String?): Pair<String, String> {
    if (secim.tam) return "" to ""
    val orijinal = secim.orijinal
    if (orijinal.isBlank()) return "" to ""

    // Blok cevrilmemis: secilen kelime zaten kaynak dilde.
    if (!secim.cevrilmis) {
        return MetinCikarici.cumleBul(orijinal, secim.kelime) to secim.kelime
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
            return MetinCikarici.cumleBul(orijinal, aday) to aday
        }
    }
    // Sinir gozetmeyen eslesme yalnizca cumleyi BULMAK icin kullanilir;
    // vurgu yapilmaz ("wall" -> "seawall" icinde isaretlenmemeli).
    for (aday in adaylar) {
        if (orijinal.contains(aday, ignoreCase = true)) {
            return MetinCikarici.cumleBul(orijinal, aday) to ""
        }
    }
    return "" to ""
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
