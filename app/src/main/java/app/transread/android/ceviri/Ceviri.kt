package app.transread.android.ceviri

import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

/**
 * Ceviri URL'leri ve yanit ayristirma.
 *
 * `web/js/translate.js` ile ayni uc nokta ve ayni bicim: Google'in ucretsiz
 * `gtx` uc noktasi tek istekte "\n" ile ayrilmis metinleri kabul eder ve
 * satir sayisini korur. Sayi tutmazsa grup tek tek yeniden denenir; bozuk
 * tek bir birlesme butun sayfayi dusurmez.
 *
 * Bu dosya saf: ag yok, Android yok — JVM testleriyle dogrulanir.
 */
object Ceviri {

    const val GOOGLE = "https://translate.googleapis.com/translate_a/single"
    const val MYMEMORY = "https://api.mymemory.translated.net/get"

    /** Istek basina URL-kodlanmis azami boy (Google siniri ~1400). */
    const val GOOGLE_BATCH_CHARS = 1400
    const val MYMEMORY_BATCH_CHARS = 450

    private fun kodla(deger: String): String = URLEncoder.encode(deger, "UTF-8")

    fun url(q: String, source: String = "auto", target: String = "tr"): String =
        "$GOOGLE?client=gtx&sl=${kodla(source)}&tl=${kodla(target)}&dt=t&q=${kodla(q)}"

    /**
     * Sozluk sorgusu (`dt=bd`).
     *
     * `dt=t` ceviriyi, `dt=bd` sozluk girdilerini ister. Sozluk, tek kelimenin
     * BAGLAMDAN bagimsiz karsiliklarini verir: cumle icinde "resilience" ->
     * "dayaniklilik" iken tek basina "resistance" cikabiliyor; alternatifleri
     * gostermek bu tutarsizligi kullaniciya acikliyor.
     */
    fun sozlukUrl(q: String, source: String = "auto", target: String = "tr"): String =
        "$GOOGLE?client=gtx&sl=${kodla(source)}&tl=${kodla(target)}&dt=t&dt=bd&q=${kodla(q)}"

    fun myMemoryUrl(q: String, source: String, target: String): String =
        "$MYMEMORY?q=${kodla(q)}&langpair=${kodla("${source.ifEmpty { "en" }}|$target")}"

    /** Google yaniti: `[[["ceviri","kaynak",...],...],...]` */
    fun ayikla(json: String): String {
        val dizi = runCatching { JSONArray(json) }.getOrNull() ?: return ""
        val parcalar = dizi.optJSONArray(0) ?: return ""
        val metin = StringBuilder()
        for (i in 0 until parcalar.length()) {
            val parca = parcalar.optJSONArray(i) ?: continue
            metin.append(parca.optString(0, ""))
        }
        return metin.toString().trim()
    }

    data class Grup(val tur: String, val terimler: List<String>)

    /** Google sozluk yaniti: `json[1] = [[pos, [terim...], ..., kaynak, n], ...]` */
    fun sozlukAyikla(json: String): List<Grup> {
        val kok = runCatching { JSONArray(json) }.getOrNull() ?: return emptyList()
        val gruplar = kok.optJSONArray(1) ?: return emptyList()
        val cikti = mutableListOf<Grup>()
        for (i in 0 until gruplar.length()) {
            val grup = gruplar.optJSONArray(i) ?: continue
            val tur = grup.optString(0, "").trim()
            val ham = grup.optJSONArray(1) ?: continue
            val terimler = (0 until ham.length())
                .map { ham.optString(it, "").trim() }
                .filter { it.isNotEmpty() }
            if (terimler.isNotEmpty()) cikti.add(Grup(tur, terimler))
        }
        return cikti
    }

    /** Sozluk gruplarini tek satirlik alternatif listesine indirger. */
    fun terimler(gruplar: List<Grup>, haric: String = "", limit: Int = 5): List<String> {
        val atla = haric.trim().lowercase()
        val gorulen = mutableSetOf<String>()
        val cikti = mutableListOf<String>()
        for (grup in gruplar) {
            for (terim in grup.terimler) {
                val anahtar = terim.lowercase()
                if (anahtar == atla || !gorulen.add(anahtar)) continue
                cikti.add(terim)
                if (cikti.size >= limit) return cikti
            }
        }
        return cikti
    }

    fun myMemoryAyikla(json: String): String {
        val kok = runCatching { JSONObject(json) }.getOrNull() ?: return ""
        val veri = kok.optJSONObject("responseData") ?: return ""
        return veri.optString("translatedText", "").trim()
    }

    /** URL-kodlanmis uzunluk: Google'in sinirini dogru olcmek icin. */
    fun kodlanmisUzunluk(metin: String): Int = kodla(metin).length

    /**
     * Metinleri, saglayicinin istek sinirina gore indeks gruplarina boler.
     * `uzunluk` olcu birimini degistirir (Google icin URL-kodlanmis boy).
     */
    fun grupla(
        metinler: List<String>,
        azami: Int,
        uzunluk: (String) -> Int = { it.length },
    ): List<List<Int>> {
        val gruplar = mutableListOf<List<Int>>()
        var mevcut = mutableListOf<Int>()
        var boyut = 0
        for (i in metinler.indices) {
            val uzun = uzunluk(metinler[i]) + 1
            if (mevcut.isNotEmpty() && boyut + uzun > azami) {
                gruplar.add(mevcut)
                mevcut = mutableListOf()
                boyut = 0
            }
            mevcut.add(i)
            boyut += uzun
        }
        if (mevcut.isNotEmpty()) gruplar.add(mevcut)
        return gruplar
    }

    /** Birlestirilmis cevabi satirlara geri boler; sayi tutmazsa `null`. */
    fun satirlaraBol(birlesik: String, adet: Int): List<String>? {
        if (adet <= 1) {
            val tek = birlesik.trim()
            return if (tek.isEmpty()) null else listOf(tek)
        }
        val parcalar = birlesik.split(Regex("\\r?\\n")).map { it.trim() }.filter { it.isNotEmpty() }
        return if (parcalar.size == adet) parcalar else null
    }

    /** FNV-1a 32 bit — `translate.js` ile ayni onbellek anahtarini uretir. */
    fun hash(metin: String): String {
        var h = 0x811c9dc5.toInt()
        for (ch in metin) {
            h = h xor ch.code
            h *= 0x01000193
        }
        return Integer.toUnsignedString(h, 36)
    }

    fun onbellekAnahtari(saglayici: String, kaynak: String, hedef: String, metin: String): String =
        "$saglayici|$kaynak|$hedef|${metin.length}|${hash(metin)}"
}
