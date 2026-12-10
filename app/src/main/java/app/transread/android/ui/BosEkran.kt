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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
    dilAdi: String,
    temaAdi: String,
    onDevam: () -> Unit,
    onAc: () -> Unit,
    onOrnek: () -> Unit,
    onDil: () -> Unit,
    onTema: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            // Kucuk ekranlarda (360x640dp) icerik tasabiliyor: kaydirilabilir
            // olsun, alt satirlar kirpilmasin.
            .verticalScroll(rememberScrollState())
            // Gezinme cubugu altindaki son satir (gizlilik notu) kirpiliyordu.
            .navigationBarsPadding()
            .padding(horizontal = 26.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(width = 132.dp, height = 96.dp),
            contentAlignment = Alignment.Center,
        ) {
            CeviriGorseli(palet)
        }

        Spacer(Modifier.height(14.dp))

        Text(
            "Çeviri sayfanın üzerine otursun",
            color = palet.text,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(7.dp))
        Text(
            "İngilizce bir PDF açın. Punto, satır aralığı ve hizalama yerinde kalır; " +
                "çeviri orijinal metnin tam üstüne yazılır.",
            color = palet.muted,
            fontSize = 12.5.sp,
            lineHeight = 18.sp,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(22.dp))

        BirincilDugme("PDF aç", palet, onAc)
        Spacer(Modifier.height(10.dp))
        IkincilDugme("Örnek belgeyi dene", palet, onOrnek)

        // Uygulama "yalnizca Turkce" gibi durmasin: hedef dil ve tema burada,
        // tek dokunusla. Ayarlar panelinde de var; buradaki kisayol kesif icin.
        Spacer(Modifier.height(14.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(palet.surface)
                .border(1.dp, palet.border, RoundedCornerShape(12.dp)),
        ) {
            AyarSatiri("Çeviri dili", dilAdi, palet, onDil)
            Box(Modifier.fillMaxWidth().height(1.dp).background(palet.border))
            AyarSatiri("Tema", temaAdi, palet, onTema)
        }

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

        // Gizlilik notu ayarlar panelinde tam haliyle duruyor; burada yer
        // kaplamamasi icin tek satirlik kisaltilmis hali veriliyor.
        Spacer(Modifier.height(14.dp))

        Text(
            "PDF cihazdan çıkmaz, yalnızca metin parçaları gider.",
            color = palet.muted,
            fontSize = 10.5.sp,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Bos ekrandaki ayar satiri: solda etiket, sagda secili deger + ok.
 */
@Composable
private fun AyarSatiri(etiket: String, deger: String, palet: Palet, tikla: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = tikla)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(etiket, color = palet.text, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Text(deger, color = palet.accentText, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Icon(
            Icons.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = palet.muted,
            modifier = Modifier.size(17.dp),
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
