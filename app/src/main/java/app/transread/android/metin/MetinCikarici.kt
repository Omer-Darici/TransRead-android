package app.transread.android.metin

import java.text.Normalizer
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Konumlu metin parcaciklarini paragraf bloklarina cevirir.
 *
 * `web/js/blocks.js` ve `core/pdf_engine.py` ile AYNI esikler kullanilir;
 * uc surumun ayni PDF'te ayni bloklari uretmesi korpus testiyle dogrulanir.
 *
 * Neden satir satir birlestiriyoruz: PDF metni kelime kelime ayri
 * parcaciklar halinde gelir. Dogrudan ceviriye gondermek hem yuzlerce istek
 * demek hem de cumle baglamini kaybettirir.
 */
object MetinCikarici {

    const val VERTICAL_GAP_RATIO = 0.7f
    const val MAX_OVERLAP_RATIO = 2.0f
    const val MIN_BLOCK_WIDTH = 4f
    const val MIN_BLOCK_HEIGHT = 3f
    const val MAX_BLOCK_CHARS = 1200

    /* Ayni kelimenin iki parcasi arasindaki en buyuk yatay bosluk (em).
     *
     * PDF ureticileri ayni kelimeyi kerning/farkli font yuzunden boler ve
     * arada ya hic bosluk olmaz ya da ihmal edilecek kadar az olur. Geometri
     * yok sayilinca "DİRENCİ" gibi tek kelime "DİRE NCİ" oluyor, cevirisi de
     * "DİRE" -> "direct" gibi anlamsiz cikiyordu. */
    const val WORD_GAP_RATIO = 0.08f

    /* CJK'de kelimeler boslukla ayrilmaz; satir sonu da kelime siniri
     * degildir. Noktalama da kumeye dahil: "洪水。" icindeki "。" U+3002'dir,
     * yalnizca ideograflari kapsayan bir sinif onu kacirir. */
    private val CJK = Regex(
        "[\\u3000-\\u303f\\u3040-\\u30ff\\u3400-\\u4dbf\\u4e00-\\u9fff" +
            "\\uac00-\\ud7af\\uf900-\\ufaff\\uff00-\\uffef]"
    )
    private val SPACE_END = Regex("\\s$")
    private val SPACE_START = Regex("^\\s")

    /* Satir sonunda bolunmus kelime: "Restora-" + "tion". Son kelimenin
     * ICINDE tire varsa bilesiktir ("state-of-the-" + "art"), tire korunur. */
    private val SON_KELIME = Regex("([\\p{L}\\-\\u2010]*\\p{L})[\\-\\u2010]$")
    private val IC_TIRE = Regex("[\\-\\u2010]")
    private val HARF_BASI = Regex("^\\p{L}")
    private val YUMUSAK_TIRE = Regex("\\u00AD")
    private val BOSLUK = Regex("\\s+")

    /** Iki parcacigi, arada gerekiyorsa bosluk birakarak birlestirir. */
    fun joinText(
        left: String,
        right: String,
        gap: Float = Float.POSITIVE_INFINITY,
        punto: Float = 10f,
    ): String {
        if (left.isEmpty()) return right
        if (right.isEmpty()) return left
        if (SPACE_END.containsMatchIn(left) || SPACE_START.containsMatchIn(right)) return left + right
        if (CJK.containsMatchIn(left.takeLast(1)) || CJK.containsMatchIn(right.take(1))) return left + right
        if (gap.isFinite() && gap <= max(0.25f, punto * WORD_GAP_RATIO)) return left + right
        return "$left $right"
    }

    /** Iki satiri birlestirir; satir sonundaki tire varsa kelimeyi tamamlar. */
    fun joinLines(left: String, right: String): String {
        if (left.isEmpty()) return right
        if (right.isEmpty()) return left

        val son = SON_KELIME.find(left)
        if (son != null && HARF_BASI.containsMatchIn(right.take(1))) {
            val kelime = son.groupValues[1]
            return if (IC_TIRE.containsMatchIn(kelime)) left + right else left.dropLast(1) + right
        }
        if (CJK.containsMatchIn(left.takeLast(1)) && CJK.containsMatchIn(right.take(1))) return left + right
        return "$left $right"
    }

    // --- Satir kurma ------------------------------------------------------

    private class HamSatir(
        var capa: Float,
        var metin: String,
        var x0: Float,
        var y0: Float,
        var x1: Float,
        var y1: Float,
        var sonX1: Float,
        var punto: Float,
    )

    /** Ayni taban cizgisindeki parcaciklari satira toplar. */
    fun satirlar(parcaciklar: List<Parcacik>): List<Satir> {
        if (parcaciklar.isEmpty()) return emptyList()

        val sirali = parcaciklar.sortedWith(compareBy({ it.y }, { it.x }))
        val cikti = mutableListOf<HamSatir>()
        var mevcut: HamSatir? = null

        for (p in sirali) {
            val tolerans = max(1.5f, p.h * 0.45f)
            /* Ayni satirdaki parcaciklar arasi en buyuk bosluk: 1.2em.
             * Iki sutunlu sayfalarda sutun boslugu (~1.8em) bu esigin
             * ustunde kaldigi icin sol ve sag sutun ayni satir sayilmaz. */
            val enBosluk = max(6f, p.h * 1.2f)

            val m = mevcut
            val ayniSatir = m != null && abs(p.y - m.capa) <= tolerans && p.x <= m.sonX1 + enBosluk

            if (ayniSatir && m != null) {
                val gap = p.x - m.sonX1
                m.metin = joinText(m.metin, p.metin, gap, if (p.h > 0f) p.h else 10f)
                m.x0 = min(m.x0, p.x)
                m.y0 = min(m.y0, p.y)
                m.x1 = max(m.x1, p.x + p.w)
                m.y1 = max(m.y1, p.y + p.h)
                m.sonX1 = p.x + p.w
                m.punto = max(m.punto, p.h)
                continue
            }

            val yeni = HamSatir(
                capa = p.y,
                metin = p.metin,
                x0 = p.x,
                y0 = p.y,
                x1 = p.x + p.w,
                y1 = p.y + p.h,
                sonX1 = p.x + p.w,
                punto = p.h,
            )
            cikti.add(yeni)
            mevcut = yeni
        }

        return cikti.map { Satir(it.metin, it.x0, it.y0, it.x1, it.y1, it.punto) }
    }

    // --- Okuma sirasi -----------------------------------------------------

    /**
     * Sayfadaki sutun boslugunu bulur.
     *
     * Iki sutunlu sayfalarda satirlar yalnizca `y`'ye gore dizilince okuma
     * sirasi satir satir atlar (sol 1, sag 1, sol 2...) ve her satir ayri
     * blok olur; ceviri cumle baglamini kaybeder.
     */
    fun sutunBoslugu(satirlar: List<Satir>): Pair<Float, Float>? {
        if (satirlar.size < 4) return null

        val minX = satirlar.minOf { it.x0 }
        val maxX = satirlar.maxOf { it.x1 }
        val aralik = maxX - minX
        if (!(aralik > 20f)) return null

        /* Tam genislikli satirlar (baslik, tek sutuna yayilan paragraf)
         * boslugu bastan sona kapsar; profil onlarla kurulursa bosluk
         * gorunmez olur. Bosluk yalnizca DAR satirlardan hesaplanir. */
        val dar = satirlar.filter { it.x1 - it.x0 <= aralik * 0.85f }
        if (dar.size < 4) return null

        val noktalar = sortedSetOf(minX, maxX)
        for (s in dar) {
            noktalar.add(s.x0)
            noktalar.add(s.x1)
        }
        val xs = noktalar.toList()

        // Ardisik bos araliklari birlestir: gercek bosluk birden cok dilimi kapsar.
        val bosluklar = mutableListOf<Pair<Float, Float>>()
        var acik: Pair<Float, Float>? = null
        for (i in 0 until xs.size - 1) {
            val a = xs[i]
            val b = xs[i + 1]
            val orta = (a + b) / 2f
            val kapali = dar.any { it.x0 < orta && it.x1 > orta }
            if (!kapali) {
                acik = if (acik == null) Pair(a, b) else Pair(acik.first, b)
            } else if (acik != null) {
                bosluklar.add(acik)
                acik = null
            }
        }
        acik?.let { bosluklar.add(it) }

        val esik = max(6f, aralik * 0.03f)
        var en: Pair<Float, Float>? = null
        for (b in bosluklar) {
            if (b.second - b.first < esik) continue
            val sol = dar.count { it.x1 <= b.first + 0.5f }
            val sag = dar.count { it.x0 >= b.second - 0.5f }
            if (sol < 2 || sag < 2) continue
            if (sol + sag < dar.size * 0.6f) continue
            if (en == null || (b.second - b.first) > (en.second - en.first)) en = b
        }
        return en
    }

    /**
     * Satirlari okuma sirasina dizer: her bolumde once sol sutun, sonra sag.
     * Tam genislikli satirlar bolum siniri sayilir.
     */
    fun okumaSirasi(satirlar: List<Satir>): List<Satir> {
        if (satirlar.isEmpty()) return emptyList()

        val sirali = satirlar.sortedWith(compareBy({ it.y0 }, { it.x0 }))
        val bosluk = sutunBoslugu(sirali) ?: return sirali

        val cikti = mutableListOf<Satir>()
        var sol = mutableListOf<Satir>()
        var sag = mutableListOf<Satir>()

        fun bosalt() {
            cikti.addAll(sol)
            cikti.addAll(sag)
            sol = mutableListOf()
            sag = mutableListOf()
        }

        for (s in sirali) {
            when {
                s.x1 <= bosluk.first + 0.5f -> sol.add(s)
                s.x0 >= bosluk.second - 0.5f -> sag.add(s)
                else -> {
                    bosalt()
                    cikti.add(s)
                }
            }
        }
        bosalt()
        return cikti
    }

    // --- Blok kurma -------------------------------------------------------

    /** Satirlari paragraf bloklarina birlestirir. */
    fun birlestir(satirlar: List<Satir>, maxChars: Int = MAX_BLOCK_CHARS): List<Blok> {
        if (satirlar.isEmpty()) return emptyList()

        class Birikim(
            var metin: String,
            var x0: Float,
            var y0: Float,
            var x1: Float,
            var y1: Float,
            var punto: Float,
            val satirlar: MutableList<Satir>,
        )

        val birikimler = mutableListOf<Birikim>()
        val ilk = satirlar.first()
        birikimler.add(Birikim(ilk.metin, ilk.x0, ilk.y0, ilk.x1, ilk.y1, ilk.punto, mutableListOf(ilk)))

        for (i in 1 until satirlar.size) {
            val s = satirlar[i]
            val son = birikimler.last()

            val dikeyBosluk = s.y0 - son.y1
            val satirYuksekligi = max(s.y1 - s.y0, 1f)
            val ortusme = min(son.x1, s.x1) - max(son.x0, s.x0)
            val tasar = son.metin.length + s.metin.length + 1 > maxChars

            val yakin = !tasar &&
                dikeyBosluk <= satirYuksekligi * VERTICAL_GAP_RATIO &&
                dikeyBosluk >= -(satirYuksekligi * MAX_OVERLAP_RATIO) &&
                ortusme > 0f

            if (yakin) {
                son.x0 = min(son.x0, s.x0)
                son.y0 = min(son.y0, s.y0)
                son.x1 = max(son.x1, s.x1)
                son.y1 = max(son.y1, s.y1)
                son.metin = joinLines(son.metin, s.metin)
                son.punto = max(son.punto, s.punto)
                son.satirlar.add(s)
                continue
            }

            birikimler.add(Birikim(s.metin, s.x0, s.y0, s.x1, s.y1, s.punto, mutableListOf(s)))
        }

        return birikimler.mapNotNull { b ->
            val metin = b.metin.replace(YUMUSAK_TIRE, "").replace(BOSLUK, " ").trim()
            if (metin.isEmpty()) return@mapNotNull null
            if (b.x1 - b.x0 < MIN_BLOCK_WIDTH) return@mapNotNull null
            if (b.y1 - b.y0 < MIN_BLOCK_HEIGHT) return@mapNotNull null
            Blok(metin, b.x0, b.y0, b.x1, b.y1, b.punto, b.satirlar.toList())
        }
    }

    /** Tum boru hatti: parcaciklar -> paragraf bloklari. */
    fun bloklar(parcaciklar: List<Parcacik>, maxChars: Int = MAX_BLOCK_CHARS): List<Blok> =
        birlestir(okumaSirasi(satirlar(parcaciklar)), maxChars)

    /** Arama icin metni kucuk harfe indirger (Turkce farkindalikli). */
    fun aramaNormal(metin: String): String {
        val kucuk = metin.lowercase(Locale("tr", "TR")).replace('ı', 'i').replace('İ', 'i')
        val ayrilmis = Normalizer.normalize(kucuk, Normalizer.Form.NFD)
        return ayrilmis.replace(Regex("[\\u0300-\\u036f]"), "")
    }

    /**
     * Kelimenin gectigi cumleyi cikarir.
     *
     * Cumle cok uzunsa kelimenin cevresinde kirpilir: secim karti ekranin
     * altinda kucuk bir alan, tum paragrafi sigdirmaya calismak kelimeyi
     * kartin disina tasiriyordu.
     */
    fun cumleBul(metin: String, kelime: String, sinir: Int = 180): String {
        val duz = metin.replace(BOSLUK, " ").trim()
        if (duz.isEmpty()) return ""

        val yer = duz.indexOf(kelime, ignoreCase = true)
        if (yer < 0) return duz.take(sinir) + if (duz.length > sinir) "…" else ""

        val noktalar = charArrayOf('.', '!', '?', '…')
        var bas = yer
        while (bas > 0 && duz[bas - 1] !in noktalar) bas -= 1
        var son = yer + kelime.length
        while (son < duz.length && duz[son] !in noktalar) son += 1
        if (son < duz.length) son += 1

        var cumle = duz.substring(bas, son).trim()
        if (cumle.length > sinir) {
            val kelimeBas = cumle.indexOf(kelime, ignoreCase = true).coerceAtLeast(0)
            val kirp = (kelimeBas - sinir / 3).coerceAtLeast(0)
            val sonu = min(cumle.length, kirp + sinir)
            cumle = (if (kirp > 0) "…" else "") + cumle.substring(kirp, sonu).trim() +
                (if (sonu < cumle.length) "…" else "")
        }
        return cumle
    }
}
