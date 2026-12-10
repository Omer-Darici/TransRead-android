package app.transread.android.metin

/**
 * Dil tablosu — `web/js/lang.js` ve masaustundeki `config/constants.py` ile
 * ayni liste ve ayni sira.
 */
object Diller {
    data class Dil(val kod: String, val ad: String)

    val LISTE = listOf(
        Dil("auto", "Otomatik"),
        Dil("tr", "Türkçe"),
        Dil("en", "İngilizce"),
        Dil("de", "Almanca"),
        Dil("fr", "Fransızca"),
        Dil("es", "İspanyolca"),
        Dil("it", "İtalyanca"),
        Dil("pt", "Portekizce"),
        Dil("ru", "Rusça"),
        Dil("uk", "Ukraynaca"),
        Dil("ar", "Arapça"),
        Dil("fa", "Farsça"),
        Dil("he", "İbranice"),
        Dil("el", "Yunanca"),
        Dil("hi", "Hintçe"),
        Dil("ja", "Japonca"),
        Dil("ko", "Korece"),
        Dil("zh-CN", "Çince (Basit)"),
        Dil("zh-TW", "Çince (Geleneksel)"),
        Dil("nl", "Felemenkçe"),
        Dil("pl", "Lehçe"),
        Dil("sv", "İsveççe"),
        Dil("cs", "Çekçe"),
        Dil("ro", "Romence"),
        Dil("hu", "Macarca"),
        Dil("id", "Endonezce"),
        Dil("vi", "Vietnamca"),
        Dil("th", "Tayca"),
    )

    /** Sagdan sola yazilan diller; ceviri metninin yonu icin. */
    private val RTL = setOf("ar", "fa", "he", "ur")

    fun ad(kod: String): String = LISTE.firstOrNull { it.kod == kod }?.ad ?: kod.uppercase()

    fun rtl(kod: String): Boolean = kod.substringBefore("-").lowercase() in RTL
}
