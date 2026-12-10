package app.transread.android.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.transread.android.metin.Diller

@Composable
private fun BoyutDugmesi(metin: String, palet: Palet, aktif: Boolean, tikla: () -> Unit) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .background(palet.panel, RoundedCornerShape(8.dp))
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AyarlarPaneli(
    palet: Palet,
    tema: Tema,
    arayuz: UiDil,
    hedef: String,
    onbellekBoyut: Int,
    gece: Boolean,
    puntoOlcek: Float,
    onTema: (Tema) -> Unit,
    onArayuz: (UiDil) -> Unit,
    onHedef: (String) -> Unit,
    onGece: (Boolean) -> Unit,
    onPuntoOlcek: (Float) -> Unit,
    onOnbellekTemizle: () -> Unit,
    onKapat: () -> Unit,
) {
    val durum = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var dilSecici by remember { mutableStateOf(false) }
    val ui = YerelSozluk.current

    ModalBottomSheet(
        onDismissRequest = onKapat,
        sheetState = durum,
        containerColor = palet.surface,
        contentColor = palet.text,
        scrimColor = palet.bg.copy(alpha = 0.6f),
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
        ) {
            Text(ui["set.title"], style = MaterialTheme.typography.titleLarge, color = palet.text)
            Spacer(Modifier.height(18.dp))

            // --- Arayuz dili ---
            Text(ui["set.uiLang"], color = palet.muted, fontSize = 11.sp)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                UiDil.entries.forEach { secenek ->
                    val secili = secenek == arayuz
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(
                                if (secili) palet.accent else palet.panel,
                                RoundedCornerShape(9.dp),
                            )
                            .clickable { onArayuz(secenek) }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            secenek.etiket,
                            color = if (secili) palet.onAccent else palet.muted,
                            fontSize = 11.sp,
                            fontWeight = if (secili) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // --- Hedef dil ---
            Text(ui["set.targetLang"], color = palet.muted, fontSize = 11.sp)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palet.panel, RoundedCornerShape(10.dp))
                    .clickable { dilSecici = true }
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(ui.dilAdi(hedef), color = palet.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
                Text(ui["set.change"], color = palet.accentText, fontSize = 12.sp)
            }

            Spacer(Modifier.height(20.dp))

            // --- Tema ---
            Text(ui["set.theme"], color = palet.muted, fontSize = 11.sp)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Tema.entries.forEach { secenek ->
                    val secili = secenek == tema
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(
                                if (secili) palet.accent else palet.panel,
                                RoundedCornerShape(9.dp),
                            )
                            .clickable { onTema(secenek) }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            ui.tema(secenek.anahtar),
                            color = if (secili) palet.onAccent else palet.muted,
                            fontSize = 11.sp,
                            fontWeight = if (secili) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // --- Sayfa gorunumu ---
            Text(ui["set.pageView"], color = palet.muted, fontSize = 11.sp)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(false to ui["set.normal"], true to ui["set.night"]).forEach { (deger, etiket) ->
                    val secili = gece == deger
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(
                                if (secili) palet.accent else palet.panel,
                                RoundedCornerShape(9.dp),
                            )
                            .clickable { onGece(deger) }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            etiket,
                            color = if (secili) palet.onAccent else palet.muted,
                            fontSize = 11.5.sp,
                            fontWeight = if (secili) FontWeight.SemiBold else FontWeight.Normal,
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // --- Ceviri yazi boyutu ---
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(ui["set.fontSize"], color = palet.text, fontSize = 13.5.sp)
                    Text(
                        ui["set.fontSizeSub"],
                        color = palet.muted,
                        fontSize = 11.5.sp,
                    )
                }
                BoyutDugmesi("−", palet, puntoOlcek > 0.71f) {
                    onPuntoOlcek((puntoOlcek - 0.1f).coerceAtLeast(0.7f))
                }
                Text(
                    "${(puntoOlcek * 100).toInt()}%",
                    color = palet.text,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 6.dp),
                )
                BoyutDugmesi("+", palet, puntoOlcek < 1.79f) {
                    onPuntoOlcek((puntoOlcek + 0.1f).coerceAtMost(1.8f))
                }
            }

            Spacer(Modifier.height(20.dp))

            // --- Onbellek ---
            HorizontalDivider(color = palet.border)
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(ui["set.cache"], color = palet.text, fontSize = 13.5.sp)
                    Text(
                        "$onbellekBoyut ${ui["set.cacheSub"]}",
                        color = palet.muted,
                        fontSize = 11.5.sp,
                    )
                }
                TextButton(onClick = onOnbellekTemizle) {
                    Text(ui["set.clear"], color = palet.err, fontSize = 12.5.sp)
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                ui["set.privacy"],
                color = palet.muted,
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
            )
        }
    }

    if (dilSecici) {
        DilSecici(palet = palet, hedef = hedef, onHedef = onHedef, onKapat = { dilSecici = false })
    }
}

/**
 * Hedef dil secimi.
 *
 * Ayarlar panelinin icinden cikarildi: bos ekrandaki "Ceviri dili" satiri da
 * ayni listeyi acar, boylece dil secimi menude sakli kalmaz.
 */
@Composable
fun DilSecici(
    palet: Palet,
    hedef: String,
    onHedef: (String) -> Unit,
    onKapat: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onKapat,
        containerColor = palet.surface,
        title = { Text(YerelSozluk.current["set.targetLang"], color = palet.text) },
        text = {
            LazyColumn(Modifier.heightIn(max = 420.dp)) {
                items(Diller.LISTE.filter { it.kod != "auto" }) { dil ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onHedef(dil.kod)
                                onKapat()
                            }
                            .padding(vertical = 11.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            YerelSozluk.current.dilAdi(dil.kod),
                            color = if (dil.kod == hedef) palet.accentText else palet.text,
                            fontSize = 14.sp,
                            modifier = Modifier.weight(1f),
                        )
                        if (dil.kod == hedef) {
                            Icon(
                                Icons.Filled.Check,
                                contentDescription = null,
                                tint = palet.accentText,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onKapat) { Text(YerelSozluk.current["common.close"], color = palet.accentText) }
        },
    )
}
