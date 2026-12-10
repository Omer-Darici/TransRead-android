package app.transread.android.ceviri

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicInteger

/**
 * Ceviri servisi.
 *
 * Saglayici zinciri web surumuyle ayni: once Google `gtx`, olmazsa MyMemory
 * (yalnizca kaynak dil belliyse; MyMemory "auto" kabul etmiyor). Toplu istek
 * basarisiz olursa o grup tek tek yeniden denenir.
 */
class CeviriServisi(private val onbellek: Onbellek) {

    data class Sonuc(
        val ceviriler: List<String>,
        val basarisiz: Set<Int> = emptySet(),
    ) {
        val tamam: Boolean get() = basarisiz.isEmpty()
    }

    suspend fun cevir(
        metinler: List<String>,
        hedef: String,
        kaynak: String = "auto",
        ilerleme: (Int, Int) -> Unit = { _, _ -> },
    ): Sonuc = withContext(Dispatchers.IO) {
        if (metinler.isEmpty()) return@withContext Sonuc(emptyList())

        val sonuclar = arrayOfNulls<String>(metinler.size)
        val bekleyen = mutableListOf<Int>()

        for (i in metinler.indices) {
            val anahtar = Ceviri.onbellekAnahtari("auto", kaynak, hedef, metinler[i])
            val hazir = onbellek.al(anahtar)
            if (!hazir.isNullOrBlank()) sonuclar[i] = hazir else bekleyen.add(i)
        }

        val bitti = AtomicInteger(metinler.size - bekleyen.size)
        ilerleme(bitti.get(), metinler.size)
        if (bekleyen.isEmpty()) return@withContext Sonuc(sonuclar.map { it ?: "" })

        val gruplar = Ceviri.grupla(
            bekleyen.map { metinler[it] },
            Ceviri.GOOGLE_BATCH_CHARS,
            Ceviri::kodlanmisUzunluk,
        ).map { yerel -> yerel.map { bekleyen[it] } }

        val basarisiz = java.util.Collections.synchronizedSet(mutableSetOf<Int>())
        val kuyruk = java.util.Collections.synchronizedList(gruplar.toMutableList())

        fun yaz(index: Int, metin: String) {
            sonuclar[index] = metin
            onbellek.koy(Ceviri.onbellekAnahtari("auto", kaynak, hedef, metinler[index]), metin)
        }

        coroutineScope {
            val isciler = (0 until minOf(3, kuyruk.size)).map {
                async {
                    while (true) {
                        val grup = synchronized(kuyruk) { if (kuyruk.isEmpty()) null else kuyruk.removeAt(0) }
                            ?: break
                        val parcalar = grup.map { metinler[it] }

                        var grupBasarili = false
                        val toplu = runCatching { topluCevir(parcalar, kaynak, hedef) }.getOrNull()
                        if (toplu != null && toplu.size == parcalar.size) {
                            for (k in grup.indices) yaz(grup[k], toplu[k])
                            grupBasarili = true
                        }

                        if (!grupBasarili) {
                            // Grup basarisiz: tek tek dene, tek bir bozuk birlesme
                            // butun sayfayi dusurmesin.
                            for (index in grup) {
                                val tek = runCatching { tekCevir(metinler[index], kaynak, hedef) }.getOrNull()
                                if (!tek.isNullOrBlank()) {
                                    yaz(index, tek)
                                } else {
                                    basarisiz.add(index)
                                    sonuclar[index] = metinler[index]
                                }
                                ilerleme(bitti.incrementAndGet(), metinler.size)
                            }
                            continue
                        }
                        ilerleme(bitti.addAndGet(grup.size), metinler.size)
                    }
                }
            }
            isciler.awaitAll()
        }

        Sonuc(sonuclar.mapIndexed { i, s -> s ?: metinler[i] }, basarisiz.toSet())
    }

    /** Tek kelime icin sozluk karsiliklari (yalnizca Google saglar). */
    suspend fun sozluk(kelime: String, hedef: String, kaynak: String = "auto"): List<String> =
        withContext(Dispatchers.IO) {
            val temiz = kelime.trim()
            if (temiz.isEmpty() || temiz.split(Regex("\\s+")).size > 3) return@withContext emptyList()

            val anahtar = "dict|$kaynak|$hedef|${temiz.lowercase()}"
            val hazir = onbellek.al(anahtar)
            if (hazir != null) {
                val dizi = runCatching { JSONObject(hazir).optJSONArray("terms") }.getOrNull()
                if (dizi != null) {
                    return@withContext (0 until dizi.length()).map { dizi.optString(it) }
                }
            }

            val json = runCatching { jsonAl(Ceviri.sozlukUrl(temiz, kaynak, hedef)) }.getOrNull()
                ?: return@withContext emptyList()
            val gruplar = Ceviri.sozlukAyikla(json)
            val birincil = Ceviri.ayikla(json)
            val terimler = Ceviri.terimler(gruplar, birincil, 5)

            val kayit = JSONObject().put("terms", JSONArray(terimler))
            onbellek.koy(anahtar, kayit.toString())
            terimler
        }

    // --- ag ---------------------------------------------------------------

    private fun topluCevir(parcalar: List<String>, kaynak: String, hedef: String): List<String>? {
        if (parcalar.size == 1) return tekCevir(parcalar[0], kaynak, hedef)?.let { listOf(it) }

        val birlesik = parcalar.joinToString("\n")
        val metin = Ceviri.ayikla(jsonAl(Ceviri.url(birlesik, kaynak, hedef)))
        if (metin.isEmpty()) return null
        return Ceviri.satirlaraBol(metin, parcalar.size)
    }

    private fun tekCevir(metin: String, kaynak: String, hedef: String): String? {
        val google = runCatching { Ceviri.ayikla(jsonAl(Ceviri.url(metin, kaynak, hedef))) }.getOrNull()
        if (!google.isNullOrBlank()) return google
        // MyMemory "auto" kaynak dilini kabul etmiyor.
        if (kaynak.isNotEmpty() && kaynak != "auto") {
            val yedek = runCatching {
                Ceviri.myMemoryAyikla(jsonAl(Ceviri.myMemoryUrl(metin, kaynak, hedef)))
            }.getOrNull()
            if (!yedek.isNullOrBlank()) return yedek
        }
        return null
    }

    private fun jsonAl(url: String): String {
        val baglanti = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 30_000
            setRequestProperty("User-Agent", "TransRead/1.0 (Android)")
            setRequestProperty("Accept", "application/json")
        }
        try {
            val kod = baglanti.responseCode
            if (kod !in 200..299) throw IOException("HTTP $kod")
            return baglanti.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            baglanti.disconnect()
        }
    }
}
