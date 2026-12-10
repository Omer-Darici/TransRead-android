package app.transread.android.pdf

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import app.transread.android.metin.Blok
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.coroutineContext

/**
 * Cevrilmis belgeyi PDF olarak disa aktarir.
 *
 * Sayfa goruntusu yuksek cozunurlukte yeniden cizilir, ustune ceviri
 * yerlesir; cikti baska bir uygulamada acilabilen gercek bir PDF'tir.
 *
 * Yerlesim `android.text.StaticLayout` ile yapilir: Compose'un
 * `TextLayoutResult`'i yalnizca Compose tuvaline cizebildigi icin
 * `android.graphics.Canvas`'a yazilamaz.
 */
object DisaAktar {

    /** Sayfa basina render genisligi: 2x punto = ~144 dpi. */
    private const val RENDER_OLCEK = 2f

    private val kagit = Paint().apply { color = Color.WHITE }
    private val resimBoya = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)

    suspend fun pdf(
        belge: PdfBelgesi,
        ceviriAl: suspend (List<String>) -> List<String>,
        hedef: File,
        ilerleme: (Int, Int) -> Unit = { _, _ -> },
    ) = withContext(Dispatchers.IO) {
        val cikti = PdfDocument()
        try {
            for (i in 0 until belge.sayfaSayisi) {
                coroutineContext.ensureActive()
                ilerleme(i, belge.sayfaSayisi)

                val (wPt, hPt) = belge.sayfaBoyutu(i)
                val genislik = wPt.toInt().coerceAtLeast(1)
                val yukseklik = hPt.toInt().coerceAtLeast(1)

                val sayfa = cikti.startPage(
                    PdfDocument.PageInfo.Builder(genislik, yukseklik, i + 1).create()
                )
                val tuval = sayfa.canvas

                val bitmap = runCatching {
                    belge.render(i, (wPt * RENDER_OLCEK).toInt().coerceIn(600, 3000))
                }.getOrNull()

                if (bitmap != null) {
                    tuval.drawBitmap(
                        bitmap, null,
                        RectF(0f, 0f, genislik.toFloat(), yukseklik.toFloat()),
                        resimBoya,
                    )
                    bitmap.recycle()
                }

                val bloklar = runCatching { belge.bloklar(i) }.getOrDefault(emptyList())
                if (bloklar.isNotEmpty()) {
                    val ceviriler = runCatching { ceviriAl(bloklar.map { it.metin }) }
                        .getOrDefault(emptyList())
                    for ((k, blok) in bloklar.withIndex()) {
                        val metin = ceviriler.getOrNull(k)?.takeIf { it.isNotBlank() } ?: continue
                        yaz(tuval, metin, blok)
                    }
                }

                cikti.finishPage(sayfa)
            }

            hedef.parentFile?.mkdirs()
            hedef.outputStream().use { cikti.writeTo(it) }
        } finally {
            runCatching { cikti.close() }
        }
        ilerleme(belge.sayfaSayisi, belge.sayfaSayisi)
        hedef
    }

    /** Ceviriyi blok kutusuna sigdirip yazar. */
    private fun yaz(tuval: Canvas, metin: String, blok: Blok) {
        val genislik = (blok.x1 - blok.x0).toInt().coerceAtLeast(1)
        val yukseklik = (blok.y1 - blok.y0).coerceAtLeast(1f)

        val boya = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(20, 24, 28)
            textSize = blok.punto.coerceIn(3.5f, 48f)
        }

        var duzen = olc(metin, boya, genislik)
        var tur = 0
        // Kutuya sigana kadar kucult; en kucuk punto 3.5.
        while (duzen.height > yukseklik && boya.textSize > 3.5f && tur < 16) {
            boya.textSize *= 0.9f
            duzen = olc(metin, boya, genislik)
            tur += 1
        }

        tuval.drawRect(blok.x0, blok.y0, blok.x1, blok.y1, kagit)
        tuval.save()
        tuval.translate(blok.x0, blok.y0)
        duzen.draw(tuval)
        tuval.restore()
    }

    private fun olc(metin: String, boya: TextPaint, genislik: Int): StaticLayout =
        StaticLayout.Builder.obtain(metin, 0, metin.length, boya, genislik)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(0f, 1f)
            .setIncludePad(false)
            .build()

    /** Paylasim icin gecici dosya adi. */
    fun hedefDosya(dizin: File, ad: String): File {
        val temiz = ad.removeSuffix(".pdf").replace(Regex("[^\\p{L}\\p{N}._-]+"), "-").take(60)
        return File(dizin, "$temiz-ceviri.pdf")
    }
}
