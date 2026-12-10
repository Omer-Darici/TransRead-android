package app.transread.android.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Bos ekran.
 *
 * Uygulama ilk acildiginda ne yaptigini bir bakista anlatmali: buyuk isaret,
 * tek cumlelik aciklama, tek birincil eylem ve ornek belge.
 */
@Composable
fun BosEkran(
    palet: Palet,
    sonBelge: String?,
    onDevam: () -> Unit,
    onAc: () -> Unit,
    onOrnek: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 26.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(width = 156.dp, height = 110.dp),
            contentAlignment = Alignment.Center,
        ) {
            CeviriGorseli(palet)
        }

        Spacer(Modifier.height(20.dp))

        Text(
            "Çeviri sayfanın üzerine otursun",
            color = palet.text,
            fontSize = 19.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "İngilizce bir PDF açın. Punto, satır aralığı ve hizalama yerinde kalır; " +
                "çeviri orijinal metnin tam üstüne yazılır.",
            color = palet.muted,
            fontSize = 12.5.sp,
            lineHeight = 18.sp,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(28.dp))

        BirincilDugme("PDF aç", palet, onAc)
        Spacer(Modifier.height(10.dp))
        IkincilDugme("Örnek belgeyi dene", palet, onOrnek)

        if (sonBelge != null) {
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onDevam)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Kaldığın yerden devam et", color = palet.accentText, fontSize = 12.sp)
                    Text(
                        sonBelge,
                        color = palet.muted,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    Icons.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = palet.muted,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        Spacer(Modifier.height(22.dp))

        Text(
            "PDF cihazdan çıkmaz; yalnızca metin parçaları çeviri servisine gider.",
            color = palet.muted,
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Bos ekran gorseli: kagit + uzerine oturmus ceviri seridi.
 *
 * Buyuk harf logosu yerine urunun ne yaptigini gosterir. Cizim, uygulamanin
 * gercek davranisini taklit eder: satirlarin bir bolumu kapatilip uzerine
 * vurgu renginde metin yazilir.
 */
@Composable
private fun CeviriGorseli(palet: Palet) {
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val kose = CornerRadius(10.dp.toPx(), 10.dp.toPx())
        val kenar = 1.2.dp.toPx()

        drawRoundRect(color = palet.surface, size = Size(w, h), cornerRadius = kose)
        drawRoundRect(
            color = palet.border,
            size = Size(w, h),
            cornerRadius = kose,
            style = Stroke(kenar),
        )

        val sol = 15.dp.toPx()
        val ic = w - sol * 2
        val satir = 3.dp.toPx()
        val bosluk = 9.dp.toPx()
        val oranlar = listOf(0.62f, 0.9f, 0.78f, 0.94f, 0.55f)
        var y = 16.dp.toPx()

        oranlar.forEachIndexed { i, oran ->
            if (i == 2 || i == 3) {
                y += satir + bosluk
                return@forEachIndexed
            }
            drawRoundRect(
                color = palet.muted.copy(alpha = 0.34f),
                topLeft = Offset(sol, y),
                size = Size(ic * oran, satir),
                cornerRadius = CornerRadius(satir / 2, satir / 2),
            )
            y += satir + bosluk
        }

        // Ceviri seridi: kapatilmis iki satirin uzerinde.
        val seritUst = 16.dp.toPx() + (satir + bosluk) * 2 - 4.dp.toPx()
        val seritYuk = (satir + bosluk) * 2 - 4.dp.toPx()
        drawRoundRect(
            color = palet.accent.copy(alpha = 0.13f),
            topLeft = Offset(sol - 6.dp.toPx(), seritUst),
            size = Size(ic + 12.dp.toPx(), seritYuk),
            cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
        )
        listOf(0.86f, 0.64f).forEachIndexed { i, oran ->
            drawRoundRect(
                color = palet.accentText.copy(alpha = 0.85f),
                topLeft = Offset(sol, seritUst + 8.dp.toPx() + i * (satir + 5.dp.toPx())),
                size = Size(ic * oran, satir),
                cornerRadius = CornerRadius(satir / 2, satir / 2),
            )
        }
    }
}

@Composable
private fun BirincilDugme(metin: String, palet: Palet, tikla: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(palet.accent)
            .clickable(onClick = tikla)
            .padding(vertical = 15.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(metin, color = palet.onAccent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun IkincilDugme(metin: String, palet: Palet, tikla: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(palet.surface)
            .border(1.dp, palet.border, RoundedCornerShape(12.dp))
            .clickable(onClick = tikla)
            .padding(vertical = 15.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(metin, color = palet.text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}
