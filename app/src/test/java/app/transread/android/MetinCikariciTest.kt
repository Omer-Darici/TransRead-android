package app.transread.android

import app.transread.android.metin.Blok
import app.transread.android.metin.MetinCikarici
import app.transread.android.metin.Parcacik
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Metin cikarma kurallari.
 *
 * Ayni kurallar `web/js/blocks.js` ve `core/pdf_engine.py` icinde de var;
 * buradaki testler uc surumun ayni davrandigini garanti eder.
 */
class MetinCikariciTest {

    // --- parcacik birlestirme --------------------------------------------

    @Test
    fun `ayni kelimenin parcalari bosluksuz birlesir`() {
        // "DİRENCİ" iki parcacik halinde gelirse araya bosluk girmemeli.
        assertEquals("DİRENCİ", MetinCikarici.joinText("DİRE", "NCİ", gap = 0f, punto = 14f))
    }

    @Test
    fun `gercek kelime boslugu korunur`() {
        // 14 puntoda 3 birimlik bosluk kelime siniridir (esik ~1.1).
        assertEquals("Kıyı sulak", MetinCikarici.joinText("Kıyı", "sulak", gap = 3f, punto = 14f))
    }

    @Test
    fun `kerning boslugu kelimeyi bolmez`() {
        assertEquals("Kıyısulak", MetinCikarici.joinText("Kıyı", "sulak", gap = 0.4f, punto = 14f))
    }

    @Test
    fun `cjk sinirinda bosluk yok`() {
        assertEquals(
            "沿海湿地吸收波浪能量并减少洪水。测量",
            MetinCikarici.joinText("沿海湿地吸收波浪能量并减少洪水。", "测量", gap = 20f, punto = 10f),
        )
    }

    // --- satir birlestirme ------------------------------------------------

    @Test
    fun `satir sonundaki tire kelimeyi tamamlar`() {
        assertEquals("Restoration costs", MetinCikarici.joinLines("Restora-", "tion costs"))
    }

    @Test
    fun `bilesik kelimede tire korunur`() {
        assertEquals("state-of-the-art", MetinCikarici.joinLines("state-of-the-", "art"))
    }

    @Test
    fun `bosluklu tire bolunme degildir`() {
        assertEquals("1990 - 1995", MetinCikarici.joinLines("1990 -", "1995"))
    }

    @Test
    fun `cjk satirlari bosluksuz birlesir`() {
        assertEquals(
            "沿海湿地吸收波浪能量并减少洪水。测量工作持续了六年。",
            MetinCikarici.joinLines("沿海湿地吸收波浪能量并减少洪水。", "测量工作持续了六年。"),
        )
    }

    // --- blok kurma -------------------------------------------------------

    @Test
    fun `ayni satirdaki parcaciklar tek satir olur`() {
        val satirlar = MetinCikarici.satirlar(
            listOf(
                Parcacik("Coastal", 50f, 100f, 40f, 11f),
                Parcacik("wetlands", 95f, 100f, 45f, 11f),
            )
        )
        assertEquals(1, satirlar.size)
        assertEquals("Coastal wetlands", satirlar[0].metin)
    }

    @Test
    fun `yakin satirlar tek blok olur`() {
        val bloklar = MetinCikarici.bloklar(
            listOf(
                Parcacik("Coastal wetlands absorb wave energy.", 50f, 100f, 250f, 11f),
                Parcacik("Measurements were collected over six years.", 50f, 113f, 260f, 11f),
            )
        )
        assertEquals(1, bloklar.size)
        assertEquals(
            "Coastal wetlands absorb wave energy. Measurements were collected over six years.",
            bloklar[0].metin,
        )
    }

    @Test
    fun `uzak satirlar ayri blok olur`() {
        // Dipnot govdeden 400 punto asagida: ayni bloga katilmamali.
        val bloklar = MetinCikarici.bloklar(
            listOf(
                Parcacik("Wave height was recorded by three sensors.", 50f, 100f, 250f, 11f),
                Parcacik("1 Sensors were calibrated in March.", 50f, 500f, 200f, 8f),
            )
        )
        assertEquals(2, bloklar.size)
    }

    @Test
    fun `iki sutunlu sayfada okuma sirasi sutun oncelikli`() {
        val parcaciklar = mutableListOf<Parcacik>()
        val sol = listOf(
            "Left column line one carries the opening argument.",
            "Left column line two continues the same paragraph.",
            "Left column line three closes the paragraph.",
        )
        val sag = listOf(
            "Right column line one picks up after the gutter.",
            "Right column line two keeps the same idea going.",
            "Right column line three ends the section.",
        )
        sol.forEachIndexed { i, metin ->
            parcaciklar.add(Parcacik(metin, 50f, 120f + i * 13f, 230f, 10f))
        }
        sag.forEachIndexed { i, metin ->
            parcaciklar.add(Parcacik(metin, 320f, 120f + i * 13f, 230f, 10f))
        }

        val bloklar = MetinCikarici.bloklar(parcaciklar)
        assertEquals(2, bloklar.size)
        assertTrue("once sol sutun gelmeli", bloklar[0].metin.startsWith("Left column line one"))
        assertTrue("sonra sag sutun gelmeli", bloklar[1].metin.startsWith("Right column line one"))
    }

    @Test
    fun `blok kutulari metni kapsar`() {
        val bloklar = MetinCikarici.bloklar(
            listOf(Parcacik("Coastal", 50f, 100f, 40f, 11f), Parcacik("wetlands", 95f, 100f, 45f, 11f))
        )
        val blok = bloklar.single()
        assertEquals(50f, blok.x0, 0.01f)
        assertEquals(140f, blok.x1, 0.01f)
    }

    @Test
    fun `arama normali turkce karakterleri sadelestirir`() {
        assertEquals("kiyi sulak", MetinCikarici.aramaNormal("Kıyı Sulak"))
        assertEquals("direnci", MetinCikarici.aramaNormal("DİRENCİ"))
    }

    // --- cumle bulma ------------------------------------------------------

    @Test
    fun `kelimenin gectigi cumle bulunur`() {
        val metin = "Coastal wetlands absorb wave energy. Measurements were collected over six years."
        val cumle = MetinCikarici.cumleBul(metin, "wave")
        assertEquals("Coastal wetlands absorb wave energy.", cumle)
    }

    @Test
    fun `uzun cumle kelime cevresinde kirpilir`() {
        val metin = "a ".repeat(200) + "wave " + "b ".repeat(200)
        val cumle = MetinCikarici.cumleBul(metin, "wave", sinir = 60)
        assertTrue("kirpilmali", cumle.length <= 63)
        assertTrue("kelime korunmali", cumle.contains("wave"))
    }

    @Test
    fun `blok metni bos degil`() {
        val blok: Blok = MetinCikarici.bloklar(listOf(Parcacik("x", 10f, 10f, 5f, 8f))).single()
        assertTrue(blok.metin.isNotEmpty())
    }
}
