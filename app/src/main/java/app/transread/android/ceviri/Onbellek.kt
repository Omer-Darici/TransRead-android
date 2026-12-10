package app.transread.android.ceviri

import org.json.JSONObject
import java.io.File

/**
 * Ceviri onbellegi: ayni metin ikinci kez cevrilmesin.
 *
 * Disk uzerinde tek bir JSON nesnesi tutulur. Yazma seyrek yapilir (en fazla
 * 3 saniyede bir) cunku her blokta tum dosyayi yeniden yazmak gereksiz;
 * uygulama arka plana gecerken `kaydet()` ile son hali diske indirilir.
 */
class Onbellek(private val dosya: File) {

    private val harita = LinkedHashMap<String, String>()
    private val kilit = Any()
    private var sonYazma = 0L

    init {
        yukle()
    }

    fun al(anahtar: String): String? = synchronized(kilit) { harita[anahtar] }

    fun koy(anahtar: String, deger: String) {
        synchronized(kilit) {
            harita.remove(anahtar)
            harita[anahtar] = deger
            // Sinir asilirsa en eski kayitlar duser (LRU degil, giris sirasi).
            while (harita.size > SINIR) {
                val ilk = harita.keys.firstOrNull() ?: break
                harita.remove(ilk)
            }
            val simdi = System.currentTimeMillis()
            if (simdi - sonYazma > 3000) yaz()
        }
    }

    fun boyut(): Int = synchronized(kilit) { harita.size }

    fun temizle() {
        synchronized(kilit) {
            harita.clear()
            runCatching { dosya.delete() }
        }
    }

    fun kaydet() {
        synchronized(kilit) { yaz() }
    }

    private fun yukle() {
        if (!dosya.exists()) return
        runCatching {
            val kok = JSONObject(dosya.readText(Charsets.UTF_8))
            for (anahtar in kok.keys()) {
                harita[anahtar] = kok.optString(anahtar, "")
            }
        }
    }

    private fun yaz() {
        runCatching {
            dosya.parentFile?.mkdirs()
            val kok = JSONObject()
            for ((anahtar, deger) in harita) kok.put(anahtar, deger)
            // Once gecici dosyaya yaz: yazma yarida kesilirse onbellek bozulmaz.
            val gecici = File(dosya.parentFile, dosya.name + ".tmp")
            gecici.writeText(kok.toString(), Charsets.UTF_8)
            if (dosya.exists()) dosya.delete()
            gecici.renameTo(dosya)
            sonYazma = System.currentTimeMillis()
        }
    }

    private companion object {
        const val SINIR = 4000
    }
}
