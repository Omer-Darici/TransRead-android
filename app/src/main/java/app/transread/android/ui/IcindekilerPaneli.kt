package app.transread.android.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.transread.android.pdf.Baslik

/** PDF'in kendi yer imi agacindan icindekiler. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IcindekilerPaneli(
    palet: Palet,
    basliklar: List<Baslik>,
    onGit: (Int) -> Unit,
    onKapat: () -> Unit,
) {
    val durum = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val ui = YerelSozluk.current

    ModalBottomSheet(
        onDismissRequest = onKapat,
        sheetState = durum,
        containerColor = palet.surface,
        contentColor = palet.text,
        scrimColor = palet.bg.copy(alpha = 0.6f),
    ) {
        Column(Modifier.padding(start = 18.dp, end = 18.dp, bottom = 26.dp)) {
            Text(ui["toc.title"], fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = palet.text)
            Spacer(Modifier.height(4.dp))
            Text(
                if (basliklar.isEmpty()) ui["toc.empty"] else "${basliklar.size}",
                color = palet.muted,
                fontSize = 11.5.sp,
            )
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = palet.border)

            if (basliklar.isNotEmpty()) {
                LazyColumn(Modifier.heightIn(max = 460.dp)) {
                    itemsIndexed(basliklar) { _, baslik ->
                        val gidilebilir = baslik.sayfa >= 0
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = gidilebilir) { onGit(baslik.sayfa) }
                                .padding(
                                    start = 4.dp + (baslik.derinlik * 14).dp,
                                    top = 11.dp,
                                    bottom = 11.dp,
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                baslik.metin,
                                color = if (gidilebilir) palet.text else palet.muted,
                                fontSize = if (baslik.derinlik == 0) 13.5.sp else 12.5.sp,
                                fontWeight = if (baslik.derinlik == 0) FontWeight.Medium else FontWeight.Normal,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (gidilebilir) {
                                Box(
                                    Modifier
                                        .padding(start = 10.dp)
                                        .background(palet.panel, androidx.compose.foundation.shape.RoundedCornerShape(7.dp))
                                        .padding(horizontal = 7.dp, vertical = 2.dp),
                                ) {
                                    Text("${baslik.sayfa + 1}", color = palet.muted, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
