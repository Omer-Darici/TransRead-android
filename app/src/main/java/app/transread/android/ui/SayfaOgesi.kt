package app.transread.android.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Tek bir sayfa: kagit karti + ceviri katmani + durum satiri.
 *
 * Durum satiri, sayfanin altinda kucuk etiketler halinde durur. Once bunlar
 * 10sp'lik gri bir yazidir; "metin katmani yok" uyarisi gozden kaciyordu.
 */
@Composable
fun SayfaOgesi(
    index: Int,
    sayfaSayisi: Int,
    durum: SayfaDurumu,
    palet: Palet,
    rtl: Boolean,
    gece: Boolean,
    puntoOlcek: Float,
    vurgu: Rect?,
    arama: String,
    onKelime: (KelimeSecimi) -> Unit,
    onCumle: (KelimeSecimi) -> Unit,
    onYukle: (Int) -> Unit,
    onYenidenDene: (Int) -> Unit,
    onBosTik: () -> Unit = {},
) {
    val ui = YerelSozluk.current

    LaunchedEffect(index, durum.bitmap == null) { onYukle(index) }

    val sekil = RoundedCornerShape(12.dp)
    val metinYok = durum.metinHazir && durum.bloklar.isEmpty()

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(durum.oran)
                .semantics { contentDescription = "Sayfa ${index + 1} / $sayfaSayisi" }
                .shadow(elevation = 10.dp, shape = sekil)
                .clip(sekil)
                .background(if (gece) palet.geceKagit else palet.kagit)
                .border(1.dp, palet.border.copy(alpha = 0.4f), sekil),
        ) {
            if (durum.bitmap != null) {
                SayfaGorunumu(
                    sayfa = index,
                    durum = durum,
                    palet = palet,
                    rtl = rtl,
                    vurgu = vurgu,
                    arama = arama,
                    onKelime = onKelime,
                    onCumle = onCumle,
                    gece = gece,
                    puntoOlcek = puntoOlcek,
                    onBosTik = onBosTik,
                )
            }

            if (durum.yukleniyor) {
                Iskelet(palet)
            }

            if (metinYok) {
                MetinYokNotu(palet)
            }
        }

        Spacer(Modifier.height(7.dp))

        // Sayfa numarasi alt cubukta zaten var; burada yalnizca DURUM yazar.
        val durumVar = durum.ceviriyor || (durum.hata && !durum.ceviriyor) || metinYok
        if (durumVar) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (durum.ceviriyor) {
                    Etiket(ui["common.translating"], palet.warn, palet.surface, palet.warn.copy(alpha = 0.45f))
                }
                if (durum.hata && !durum.ceviriyor) {
                    Etiket(
                        metin = ui["page.partial"],
                        renk = palet.err,
                        arka = palet.surface,
                        kenar = palet.err.copy(alpha = 0.45f),
                        ikon = true,
                        tikla = { onYenidenDene(index) },
                    )
                }
                if (metinYok) {
                    Etiket(ui["page.noText"], palet.err, palet.surface, palet.err.copy(alpha = 0.45f))
                }
            }
        }
    }
}

/** Kucuk durum etiketi (pill). */
@Composable
fun Etiket(
    metin: String,
    renk: Color,
    arka: Color,
    kenar: Color,
    ikon: Boolean = false,
    tikla: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(arka)
            .border(1.dp, kenar, RoundedCornerShape(999.dp))
            .then(if (tikla != null) Modifier.clickable(onClick = tikla) else Modifier)
            .padding(horizontal = 9.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (ikon) {
            Icon(Icons.Filled.Refresh, contentDescription = null, tint = renk, modifier = Modifier.size(11.dp))
        }
        Text(metin, color = renk, fontSize = 10.5.sp, fontWeight = FontWeight.Medium)
    }
}

/**
 * Sayfa hazirlanirken.
 *
 * Sahte metin satirlari cizilmez: iskelet yalnizca "kagit hazirlaniyor"
 * der. Uydurma satir dizileri gercek icerik gibi okunup yaniltiyordu.
 */
@Composable
private fun Iskelet(palet: Palet) {
    val gecis = rememberInfiniteTransition(label = "iskelet")
    val alfa by gecis.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(tween(1000), RepeatMode.Reverse),
        label = "iskelet-alfa",
    )
    Box(
        Modifier.fillMaxSize().background(palet.surface.copy(alpha = alfa)),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = palet.accent,
                strokeWidth = 2.dp,
            )
            Spacer(Modifier.height(10.dp))
            Text(YerelSozluk.current["page.preparing"], color = palet.muted, fontSize = 11.sp)
        }
    }
}

/** Taranmis PDF: sayfada metin katmani yok, ceviri yapilamaz. */
@Composable
private fun MetinYokNotu(palet: Palet) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier
                .padding(22.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(palet.surface.copy(alpha = 0.96f))
                .border(1.dp, palet.border, RoundedCornerShape(14.dp))
                .padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(Icons.Filled.Warning, contentDescription = null, tint = palet.muted, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(8.dp))
            Text(
                YerelSozluk.current["page.noTextTitle"],
                color = palet.text,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                YerelSozluk.current["page.noTextBody"],
                color = palet.muted,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}
