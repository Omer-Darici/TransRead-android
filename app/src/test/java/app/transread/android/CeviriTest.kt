package app.transread.android

import app.transread.android.ceviri.Ceviri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Ceviri URL'leri, yanit ayristirma ve onbellek anahtarlari.
 *
 * Hash degerleri `web/js/translate.js` calistirilarak alindi; iki surum ayni
 * metin icin ayni anahtari uretmeli ki ayni onbellek mantigi islesin.
 */
class CeviriTest {

    @Test
    fun `google url'i dogru kurulur`() {
        val url = Ceviri.url("kıyı sulak alan", "auto", "tr")
        assertTrue(url.startsWith("https://translate.googleapis.com/translate_a/single?"))
        assertTrue(url.contains("client=gtx"))
        assertTrue(url.contains("sl=auto"))
        assertTrue(url.contains("tl=tr"))
        assertTrue(url.contains("dt=t"))
        assertTrue(url.contains("q=k%C4%B1y%C4%B1+sulak+alan"))
    }

    @Test
    fun `sozluk url'i dt bd ister`() {
        val url = Ceviri.sozlukUrl("resilience", "auto", "tr")
        assertTrue(url.contains("dt=t"))
        assertTrue(url.contains("dt=bd"))
    }

    @Test
    fun `google yaniti birlestirilir`() {
        val json = """[[["Kıyı sulak alanlar","Coastal wetlands",null,null,10],
            [" dalga enerjisini emer."," absorb wave energy.",null,null,3]],null,"en"]"""
        assertEquals("Kıyı sulak alanlar dalga enerjisini emer.", Ceviri.ayikla(json))
    }

    @Test
    fun `bozuk yanit bos doner`() {
        assertEquals("", Ceviri.ayikla("bozuk"))
        assertEquals("", Ceviri.ayikla("[]"))
    }

    @Test
    fun `sozluk gruplari okunur`() {
        val json = """[null,[["isim",["dayanıklılık","direnç","esneklik"],[], "resilience", 1]]]"""
        val gruplar = Ceviri.sozlukAyikla(json)
        assertEquals(1, gruplar.size)
        assertEquals("isim", gruplar[0].tur)
        assertEquals(listOf("dayanıklılık", "direnç", "esneklik"), gruplar[0].terimler)
    }

    @Test
    fun `sozluk terimleri tekillenir ve birincil anlam dislanir`() {
        val gruplar = listOf(
            Ceviri.Grup("isim", listOf("dayanıklılık", "direnç", "direnç")),
            Ceviri.Grup("sifat", listOf("esnek")),
        )
        assertEquals(
            listOf("direnç", "esnek"),
            Ceviri.terimler(gruplar, haric = "dayanıklılık", limit = 5),
        )
    }

    @Test
    fun `onbellek anahtari js ile ayni`() {
        assertEquals("1ie4py6", Ceviri.hash("Coastal wetlands absorb wave energy."))
        assertEquals("b7akwh", Ceviri.hash("merhaba"))
        assertEquals("1ydh8y3", Ceviri.hash("kıyı sulak alan"))
        assertEquals(
            "auto|auto|tr|7|b7akwh",
            Ceviri.onbellekAnahtari("auto", "auto", "tr", "merhaba"),
        )
    }

    @Test
    fun `metinler boyut sinirina gore gruplanir`() {
        val metinler = listOf("aaaa", "bbbb", "cccc", "dddd")
        val gruplar = Ceviri.grupla(metinler, azami = 12)
        // Her metin 5 birim (4 + ayirici): 12 sinirina iki metin sigar.
        assertEquals(listOf(listOf(0, 1), listOf(2, 3)), gruplar)
    }

    @Test
    fun `tek metin tek grup`() {
        assertEquals(listOf(listOf(0)), Ceviri.grupla(listOf("abc"), azami = 1400))
    }

    @Test
    fun `birlestirilmis cevap satirlara bolunur`() {
        assertEquals(listOf("bir", "iki"), Ceviri.satirlaraBol("bir\niki", 2))
    }

    @Test
    fun `satir sayisi tutmazsa null`() {
        assertNull(Ceviri.satirlaraBol("bir\niki\nuc", 2))
        assertNull(Ceviri.satirlaraBol("", 2))
    }

    @Test
    fun `tek oge icin bos cevap null`() {
        assertNull(Ceviri.satirlaraBol("   ", 1))
        assertEquals(listOf("bir"), Ceviri.satirlaraBol(" bir ", 1))
    }

    @Test
    fun `mymemory yaniti okunur`() {
        val json = """{"responseData":{"translatedText":"kıyı sulak alan"}}"""
        assertEquals("kıyı sulak alan", Ceviri.myMemoryAyikla(json))
    }
}
