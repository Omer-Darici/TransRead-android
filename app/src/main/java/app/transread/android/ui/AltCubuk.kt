package app.transread.android.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/**
 * Alt cubuk: sayfa gezinme ve yakinlastirma.
 *
 * Okundugu yeri kaybetmemek icin sayfa numarasi hep gorunur; dokununca
 * "sayfaya git" penceresi acilir.
 */
@Composable
fun AltCubuk(
    palet: Palet,
    sayfa: Int,
    sayfaSayisi: Int,
    zoom: Float,
    onOnceki: () -> Unit,
    onSonraki: () -> Unit,
    onGit: () -> Unit,
    onZoom: (Float) -> Unit,
) {
    Column(Modifier.fillMaxWidth().background(palet.panel)) {
        HorizontalDivider(color = palet.border)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onOnceki,
                enabled = sayfa > 0,
                modifier = Modifier.size(36.dp),
            ) {
                Icon(
                    Icons.Filled.KeyboardArrowLeft, "Önceki sayfa",
                    tint = if (sayfa > 0) palet.text else palet.border,
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .background(palet.surface)
                    .border(1.dp, palet.border, RoundedCornerShape(9.dp))
                    .clickable(onClick = onGit)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(
                    "${sayfa + 1} / $sayfaSayisi",
                    color = palet.text,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                )
            }

            IconButton(
                onClick = onSonraki,
                enabled = sayfa < sayfaSayisi - 1,
                modifier = Modifier.size(36.dp),
            ) {
                Icon(
                    Icons.Filled.KeyboardArrowRight, "Sonraki sayfa",
                    tint = if (sayfa < sayfaSayisi - 1) palet.text else palet.border,
                )
            }

            Box(Modifier.weight(1f))

            ZoomDugmesi("−", palet, aktif = zoom > 0.76f) { onZoom((zoom / 1.25f).coerceAtLeast(0.75f)) }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(7.dp))
                    .clickable { onZoom(1f) }
                    .padding(horizontal = 7.dp, vertical = 5.dp),
            ) {
                Text(
                    "${(zoom * 100).roundToInt()}%",
                    color = palet.muted,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
            ZoomDugmesi("+", palet, aktif = zoom < 2.99f) { onZoom((zoom * 1.25f).coerceAtMost(3f)) }
        }
    }
}

@Composable
private fun ZoomDugmesi(metin: String, palet: Palet, aktif: Boolean, tikla: () -> Unit) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(enabled = aktif, onClick = tikla),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            metin,
            color = if (aktif) palet.text else palet.border,
            fontSize = 17.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

/** Sayfaya git penceresi icin kisa liste. */
@Composable
fun GitPenceresi(
    palet: Palet,
    sayfaSayisi: Int,
    mevcut: Int,
    onGit: (Int) -> Unit,
    onKapat: () -> Unit,
) {
    var secili by remember { mutableIntStateOf(mevcut) }

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onKapat,
        containerColor = palet.surface,
        titleContentColor = palet.text,
        textContentColor = palet.muted,
        title = { Text("Sayfaya git", fontSize = 16.sp, fontWeight = FontWeight.SemiBold) },
        text = {
            Column {
                Text(
                    "1 - $sayfaSayisi arası bir sayfa seçin",
                    fontSize = 12.sp,
                    color = palet.muted,
                )
                androidx.compose.foundation.layout.Spacer(Modifier.height(14.dp))
                androidx.compose.material3.Slider(
                    value = secili.toFloat(),
                    onValueChange = { secili = it.roundToInt() },
                    valueRange = 1f..sayfaSayisi.coerceAtLeast(1).toFloat(),
                    colors = androidx.compose.material3.SliderDefaults.colors(
                        thumbColor = palet.accentText,
                        activeTrackColor = palet.accent,
                        inactiveTrackColor = palet.hover,
                    ),
                )
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("1", fontSize = 10.sp, color = palet.muted)
                    Text("$sayfaSayisi", fontSize = 10.sp, color = palet.muted)
                }
                androidx.compose.foundation.layout.Spacer(Modifier.height(8.dp))
                Text(
                    "Sayfa $secili",
                    color = palet.text,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = { onGit(secili) }) {
                Text("Git", color = palet.accentText, fontWeight = FontWeight.Medium)
            }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = onKapat) {
                Text("Vazgeç", color = palet.muted)
            }
        },
    )
}

/** Disa aktarma ilerlemesi icin sade katman. */
@Composable
fun IslemKatmani(palet: Palet, baslik: String, oran: Float?, altYazi: String) {
    Box(
        Modifier
            .fillMaxWidth()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(palet.surface)
                .border(1.dp, palet.border, RoundedCornerShape(16.dp))
                .padding(horizontal = 22.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(baslik, color = palet.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            androidx.compose.foundation.layout.Spacer(Modifier.height(10.dp))
            if (oran == null) {
                androidx.compose.material3.CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = palet.accentText,
                    strokeWidth = 2.dp,
                )
            } else {
                androidx.compose.material3.LinearProgressIndicator(
                    progress = { oran },
                    modifier = Modifier.fillMaxWidth().height(4.dp),
                    color = palet.accentText,
                    trackColor = palet.hover,
                )
            }
            if (altYazi.isNotBlank()) {
                androidx.compose.foundation.layout.Spacer(Modifier.height(8.dp))
                Text(altYazi, color = palet.muted, fontSize = 11.sp)
            }
        }
    }
}
