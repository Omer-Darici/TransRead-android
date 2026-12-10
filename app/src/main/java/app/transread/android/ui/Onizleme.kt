package app.transread.android.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

/**
 * Tasarim onizlemeleri.
 *
 * Compose'da `res/layout/activity_main.xml` yoktur: ekranlar Kotlin ile
 * yazilir. Android Studio'daki karsiligi bu dosyadir — sag ustteki
 * **Design / Split** sekmesi bu fonksiyonlari cizer, cihaz olmadan tasarim
 * gorulur. Yeni bir ekran eklerken buraya bir `@Preview` kopyasi eklemek
 * yeterli.
 *
 * Onizlemeler uygulama derlemesine girmez; `ui-tooling-preview` yalnizca
 * tasarim zamani icin bagimlilik.
 */

@Composable
private fun OnizlemeKabugu(tema: Tema, dil: UiDil, icerik: @Composable () -> Unit) {
    val palet = tema.palet
    TransReadTema(tema) {
        CompositionLocalProvider(YerelSozluk provides Sozluk(dil)) {
            Box(Modifier.fillMaxSize().background(palet.bg)) { icerik() }
        }
    }
}

/** Bos ekran — koyu tema. */
@Preview(name = "Boş ekran · Koyu", widthDp = 360, heightDp = 640, showBackground = true)
@Composable
private fun BosEkranKoyu() {
    OnizlemeKabugu(Tema.KOYU, UiDil.TR) {
        BosEkran(
            palet = Tema.KOYU.palet,
            sonBelge = "rapor.pdf",
            dilAdi = "Türkçe",
            temaAdi = "Koyu",
            onDevam = {},
            onAc = {},
            onOrnek = {},
            onDil = {},
            onTema = {},
        )
    }
}

/** Bos ekran — acik tema, Ingilizce arayuz. */
@Preview(name = "Boş ekran · Açık · EN", widthDp = 360, heightDp = 640, showBackground = true)
@Composable
private fun BosEkranAcik() {
    OnizlemeKabugu(Tema.ACIK, UiDil.EN) {
        BosEkran(
            palet = Tema.ACIK.palet,
            sonBelge = null,
            dilAdi = "Turkish",
            temaAdi = "Light",
            onDevam = {},
            onAc = {},
            onOrnek = {},
            onDil = {},
            onTema = {},
        )
    }
}

/** Secim karti: kelime, karsiligi, diger anlamlari ve cumledeki yeri. */
@Preview(name = "Seçim kartı", widthDp = 360, showBackground = true)
@Composable
private fun SecimKartiOnizleme() {
    OnizlemeKabugu(Tema.KOYU, UiDil.TR) {
        Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = androidx.compose.ui.Alignment.BottomCenter) {
            SecimKarti(
                secim = KelimeSecimi(
                    sayfa = 0,
                    kelime = "kıyı",
                    kutu = Rect(0f, 0f, 10f, 10f),
                    orijinal = "Coastal wetlands along the northern shoreline absorb wave energy.",
                    tam = false,
                    cevrilmis = true,
                ),
                karsilik = "coast",
                alternatifler = listOf("shore", "bank", "edge", "littoral"),
                yukleniyor = false,
                palet = Tema.KOYU.palet,
                onKapat = {},
                onKopyala = {},
                onSeslendir = {},
            )
        }
    }
}

/** Sayfa karti: hazirlanma ve "metin katmani yok" durumlari. */
@Preview(name = "Sayfa · durumlar", widthDp = 360, heightDp = 560, showBackground = true)
@Composable
private fun SayfaDurumlariOnizleme() {
    OnizlemeKabugu(Tema.KOYU, UiDil.TR) {
        Column(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SayfaOgesi(
                index = 0,
                sayfaSayisi = 2,
                durum = SayfaDurumu(yukleniyor = true),
                palet = Tema.KOYU.palet,
                rtl = false,
                gece = false,
                puntoOlcek = 1f,
                vurgu = null,
                arama = "",
                onKelime = {},
                onCumle = {},
                onYukle = {},
                onYenidenDene = {},
            )
            SayfaOgesi(
                index = 1,
                sayfaSayisi = 2,
                durum = SayfaDurumu(yukleniyor = false, metinHazir = true),
                palet = Tema.KOYU.palet,
                rtl = false,
                gece = false,
                puntoOlcek = 1f,
                vurgu = null,
                arama = "",
                onKelime = {},
                onCumle = {},
                onYukle = {},
                onYenidenDene = {},
            )
        }
    }
}
