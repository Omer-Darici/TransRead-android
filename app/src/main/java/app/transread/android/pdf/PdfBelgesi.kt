package app.transread.android.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import app.transread.android.metin.Blok
import app.transread.android.metin.MetinCikarici
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.destination.PDPageDestination
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineItem
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
import java.io.Closeable
import java.io.File
import java.io.StringWriter
import kotlin.math.roundToInt

/** Icindekiler satiri. `sayfa` 0 tabanlidir; -1 ise hedef cozulemedi. */
data class Baslik(val metin: String, val sayfa: Int, val derinlik: Int)

/**
 * Acilmis bir PDF.
 *
 * Iki motor birlikte kullanilir:
 *   - `PdfRenderer` sayfayi GORUNTU olarak cizer (hizli, sistem bileseni).
 *   - PDFBox metni KONUMLU cikarir; `PdfRenderer` metin vermez.
 *
 * PDFBox rastgele erisim ister; SAF'in verdigi akis bunu saglamadigi icin
 * icerik once uygulama onbellek dizinine kopyalanir. Kopya sayesinde buyuk
 * dosya bellekte tamamen tutulmaz.
 */
class PdfBelgesi private constructor(
    private val gecici: File,
    private val pfd: ParcelFileDescriptor,
    val ad: String,
    private val temizle: Boolean,
) : Closeable {

    private val renderer = PdfRenderer(pfd)
    private val belge = PDDocument.load(gecici)
    private val boyutlar = HashMap<Int, Pair<Float, Float>>()

    val sayfaSayisi: Int = renderer.pageCount

    /** Sayfa olcusu, PDF noktasi (72 dpi). */
    @Synchronized
    fun sayfaBoyutu(index: Int): Pair<Float, Float> {
        boyutlar[index]?.let { return it }
        val sayfa = renderer.openPage(index)
        val olcu = Pair(sayfa.width.toFloat(), sayfa.height.toFloat())
        sayfa.close()
        boyutlar[index] = olcu
        return olcu
    }

    /** Sayfayi verilen genislikte (piksel) cizer. Kagit her zaman beyaz. */
    @Synchronized
    fun render(index: Int, hedefGenislik: Int): Bitmap {
        val sayfa = renderer.openPage(index)
        try {
            val olcek = hedefGenislik.toFloat() / sayfa.width
            val yukseklik = (sayfa.height * olcek).roundToInt().coerceAtLeast(1)
            val bitmap = Bitmap.createBitmap(hedefGenislik, yukseklik, Bitmap.Config.ARGB_8888)
            // PDFRenderer sayfayi saydam birakir; arkasina beyaz kagit gerekir.
            bitmap.eraseColor(Color.WHITE)
            sayfa.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            return bitmap
        } finally {
            sayfa.close()
        }
    }

    /** Sayfanin metnini konumlu parcaciklardan paragraf bloklarina cevirir. */
    @Synchronized
    fun bloklar(index: Int): List<Blok> = MetinCikarici.bloklar(parcaciklar(index))

    /**
     * PDF'in yer imi agaci (varsa).
     *
     * `sayfa` 0 tabanlidir; hedefi cozulemeyen baslikler -1 alir ve listede
     * tiklanamaz olur. Derinlik 3 ile sinirli: bazi belgelerde agac cok derin.
     */
    @Synchronized
    fun icindekiler(): List<Baslik> {
        val kok = runCatching { belge.documentCatalog.documentOutline }.getOrNull()
            ?: return emptyList()
        val liste = mutableListOf<Baslik>()

        fun gez(ilk: PDOutlineItem?, derinlik: Int) {
            var oge = ilk
            var sayac = 0
            while (oge != null && sayac < 500) {
                val metin = runCatching { oge!!.title }.getOrNull()?.trim().orEmpty()
                val sayfa = runCatching {
                    (oge!!.destination as? PDPageDestination)?.pageNumber?.minus(1) ?: -1
                }.getOrDefault(-1)
                if (metin.isNotEmpty()) liste.add(Baslik(metin, sayfa, derinlik))
                if (derinlik < 3) runCatching { gez(oge!!.firstChild, derinlik + 1) }
                oge = runCatching { oge!!.nextSibling }.getOrNull()
                sayac++
            }
        }

        runCatching { gez(kok.firstChild, 0) }
        return liste
    }

    @Synchronized
    fun parcaciklar(index: Int): List<app.transread.android.metin.Parcacik> {
        if (index < 0 || index >= sayfaSayisi) return emptyList()
        val toplayici = KonumluStripper()
        toplayici.startPage = index + 1
        toplayici.endPage = index + 1
        toplayici.writeText(belge, StringWriter())
        return toplayici.parcaciklar
    }

    override fun close() {
        runCatching { renderer.close() }
        runCatching { belge.close() }
        runCatching { pfd.close() }
        if (temizle) runCatching { gecici.delete() }
    }

    /**
     * PDFBox metni karakter karakter verir; her karakteri konumuyla toplar.
     *
     * `yDirAdj` taban cizgisidir; kutunun ustu icin font yuksekliginin ~%82'si
     * kadar yukari cikilir (web ve masaustu surumleriyle ayni varsayim).
     */
    private class KonumluStripper : PDFTextStripper() {
        val parcaciklar = mutableListOf<app.transread.android.metin.Parcacik>()

        override fun writeString(metin: String, konumlar: MutableList<TextPosition>) {
            for (tp in konumlar) {
                val parca = tp.unicode ?: continue
                if (parca.isBlank()) continue
                // `heightDir` gercek punto DEGIL (font em kutusunun bir
                // olcusu): baslik 24 puntoyken 13 donuyordu ve satirlar
                // birlesmeyip her satir ayri blok oluyordu. `fontSizeInPt`
                // metin matrisiyle olceklenmis gercek puntodur.
                val yukseklik = tp.fontSizeInPt.takeIf { it > 0.1f } ?: tp.heightDir
                parcaciklar.add(
                    app.transread.android.metin.Parcacik(
                        metin = parca,
                        x = tp.xDirAdj,
                        y = tp.yDirAdj - yukseklik * 0.82f,
                        w = tp.widthDirAdj,
                        h = yukseklik,
                    )
                )
            }
            super.writeString(metin, konumlar)
        }
    }

    companion object {
        /** Dosya yoneticisinden / paylasimdan gelen PDF. */
        fun ac(context: Context, uri: Uri): PdfBelgesi {
            PDFBoxResourceLoader.init(context.applicationContext)

            val ad = context.contentResolver.query(uri, null, null, null, null)?.use { imlec ->
                val sutun = imlec.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (sutun >= 0 && imlec.moveToFirst()) imlec.getString(sutun) else null
            } ?: "belge.pdf"

            val kopya = File.createTempFile("transread-", ".pdf", context.cacheDir)
            context.contentResolver.openInputStream(uri)?.use { giris ->
                kopya.outputStream().use { cikis -> giris.copyTo(cikis, 64 * 1024) }
            } ?: throw IllegalStateException("Dosya açılamadı")

            val pfd = context.contentResolver.openFileDescriptor(uri, "r")
                ?: throw IllegalStateException("Dosya tanıtıcısı alınamadı")

            return PdfBelgesi(kopya, pfd, ad, temizle = true)
        }

        /** Uygulamayla gelen ornek belge (varlik -> onbellek dosyasi). */
        fun ac(context: Context, varlik: String, ad: String): PdfBelgesi {
            PDFBoxResourceLoader.init(context.applicationContext)

            val kopya = File(context.cacheDir, "ornek-$ad")
            if (!kopya.exists()) {
                context.assets.open(varlik).use { giris ->
                    kopya.outputStream().use { cikis -> giris.copyTo(cikis) }
                }
            }
            val pfd = ParcelFileDescriptor.open(kopya, ParcelFileDescriptor.MODE_READ_ONLY)
            return PdfBelgesi(kopya, pfd, ad, temizle = false)
        }
    }
}
