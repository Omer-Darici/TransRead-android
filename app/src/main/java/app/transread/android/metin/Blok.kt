package app.transread.android.metin

/**
 * PDF metninin konumlu parcalari ve bunlardan kurulan bloklar.
 *
 * Koordinatlar PDF noktasidir (72 dpi) ve sol-ust kokenlidir: `y` kutunun
 * UST kenaridir. Ekrana cizerken tek bir olcek uygulanir.
 */

/** PDFBox'un verdigi tek bir metin parcacigi. */
data class Parcacik(
    val metin: String,
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
)

/** Bir satir; blok icinde secim geometrisi icin saklanir. */
data class Satir(
    val metin: String,
    val x0: Float,
    val y0: Float,
    val x1: Float,
    val y1: Float,
    val punto: Float,
)

/** Ceviri birimi: paragraf. */
data class Blok(
    val metin: String,
    val x0: Float,
    val y0: Float,
    val x1: Float,
    val y1: Float,
    val punto: Float,
    val satirlar: List<Satir> = emptyList(),
) {
    val genislik: Float get() = x1 - x0
    val yukseklik: Float get() = y1 - y0
}
