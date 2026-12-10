package app.transread.android.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Ust cubuk.
 *
 * Sol tarafta marka isareti ve belge adi, altinda tek satirlik durum
 * ("sayfa 3 / 12 · çevriliyor"). Sagda arama ve tasma menusu.
 */
@Composable
fun UstCubuk(
    palet: Palet,
    dosyaAdi: String?,
    altBilgi: String,
    aramaAcik: Boolean,
    arama: String,
    sonucSayisi: Int,
    sonucIndeks: Int,
    onAramaAc: () -> Unit,
    onAramaKapat: () -> Unit,
    onArama: (String) -> Unit,
    onIleri: () -> Unit,
    onGeri: () -> Unit,
    onAyarlar: () -> Unit,
    onIcindekiler: () -> Unit,
    onSayfayaGit: () -> Unit,
    onPaylas: () -> Unit,
    belgeVar: Boolean,
    onBelgeAc: () -> Unit,
    onBelgeKapat: () -> Unit,
) {
    val ui = YerelSozluk.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(palet.panel)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (aramaAcik) {
            // Arama acilir acilmaz odak ve klavye: aksi halde kullanici once
            // alana dokunmak zorunda kaliyordu.
            val odak = remember { FocusRequester() }
            val klavye = LocalSoftwareKeyboardController.current
            LaunchedEffect(Unit) {
                runCatching { odak.requestFocus() }
                klavye?.show()
            }
            IconButton(onClick = onAramaKapat, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Filled.ArrowBack, ui["bar.searchClose"], tint = palet.muted)
            }
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palet.surface)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                if (arama.isEmpty()) {
                    Text(ui["bar.searchHint"], color = palet.muted, fontSize = 13.5.sp)
                }
                BasicTextField(
                    value = arama,
                    onValueChange = onArama,
                    singleLine = true,
                    textStyle = TextStyle(color = palet.text, fontSize = 13.5.sp),
                    cursorBrush = SolidColor(palet.accentText),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onIleri() }),
                    modifier = Modifier.fillMaxWidth().focusRequester(odak),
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
                Icon(
                    Icons.Filled.KeyboardArrowUp, ui["bar.prev"],
                    tint = if (sonucSayisi > 0) palet.text else palet.border,
                )
            }
            IconButton(onClick = onIleri, enabled = sonucSayisi > 0, modifier = Modifier.size(36.dp)) {
                Icon(
                    Icons.Filled.KeyboardArrowDown, ui["bar.next"],
                    tint = if (sonucSayisi > 0) palet.text else palet.border,
                )
            }
            return@Row
        }

        Marka(palet)

        Column(Modifier.weight(1f).padding(start = 9.dp, end = 4.dp)) {
            Text(
                text = dosyaAdi ?: ui["app.title"],
                color = palet.text,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = altBilgi,
                color = palet.muted,
                fontSize = 10.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Ayarlar her zaman gorunur: tema, dil ve punto menusuz ulasilabilmeli.
        IconButton(onClick = onAyarlar, modifier = Modifier.size(40.dp)) {
            Icon(Icons.Filled.Settings, ui["bar.settings"], tint = palet.muted)
        }

        if (belgeVar) {
            IconButton(onClick = onAramaAc, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Filled.Search, ui["bar.search"], tint = palet.muted)
            }
        }

        var menuAcik by remember { mutableStateOf(false) }
        Box {
            IconButton(onClick = { menuAcik = true }, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Filled.MoreVert, ui["bar.menu"], tint = palet.muted)
            }
            DropdownMenu(
                expanded = menuAcik,
                onDismissRequest = { menuAcik = false },
                containerColor = palet.surface,
            ) {
                Oge(ui["menu.open"], palet) { menuAcik = false; onBelgeAc() }
                if (belgeVar) {
                    Oge(ui["menu.close"], palet) { menuAcik = false; onBelgeKapat() }
                    HorizontalDivider(color = palet.border)
                    Oge(ui["menu.toc"], palet) { menuAcik = false; onIcindekiler() }
                    Oge(ui["menu.goto"], palet) { menuAcik = false; onSayfayaGit() }
                    Oge(ui["menu.share"], palet) { menuAcik = false; onPaylas() }
                }
                HorizontalDivider(color = palet.border)
                Oge(ui["bar.settings"], palet) { menuAcik = false; onAyarlar() }
            }
        }
    }
}

@Composable
private fun Oge(metin: String, palet: Palet, tikla: () -> Unit) {
    DropdownMenuItem(
        text = { Text(metin, color = palet.text, fontSize = 13.5.sp) },
        onClick = tikla,
    )
}

/** Marka isareti: "A" bandi yerine sade, temaya uyan bir harf kutusu. */
@Composable
private fun Marka(palet: Palet) {
    Box(
        modifier = Modifier
            .padding(start = 6.dp)
            .size(28.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(palet.accent),
        contentAlignment = Alignment.Center,
    ) {
        Text("T", color = palet.onAccent, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}
