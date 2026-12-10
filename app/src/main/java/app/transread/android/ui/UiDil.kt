package app.transread.android.ui

import androidx.compose.runtime.staticCompositionLocalOf
import java.util.Locale

/**
 * Arayuz dili.
 *
 * Yalnizca mobil surumde var: masaustu ve web tek dilli kalir. Secim
 * `SharedPreferences`'ta `arayuz` anahtarinda tutulur; degisince tum ekran
 * yeniden cizilir (Activity yeniden olusturulmaz).
 */
enum class UiDil(val kod: String, val etiket: String) {
    TR("tr", "Türkçe"),
    EN("en", "English"),
    DE("de", "Deutsch"),
    ES("es", "Español"),
    ;

    companion object {
        fun bul(kod: String?): UiDil = entries.firstOrNull { it.kod == kod } ?: TR

        /** Ilk acilista sistem dilini kullan; dort dilin disindaysa Turkce. */
        fun sistem(): UiDil {
            val kod = Locale.getDefault().language
            return entries.firstOrNull { it.kod == kod } ?: TR
        }
    }
}

/**
 * Ceviri tablosu: anahtar -> [TR, EN, DE, ES].
 *
 * Tek yerde durmasi eksik ceviriyi gorunur kilar: `Sozluk` eksik anahtarda
 * Turkce'ye duser, yani arayuz asla bos metin gostermez.
 */
private val METINLER: Map<String, List<String>> = mapOf(
    // --- genel ---
    // Marka adi cevrilmez.
    "app.title" to listOf("TransRead", "TransRead", "TransRead", "TransRead"),
    "app.opening" to listOf("PDF açılıyor…", "Opening PDF…", "PDF wird geöffnet…", "Abriendo PDF…"),
    "app.subtitle" to listOf(
        "PDF'i telefonda oku", "Read PDFs on your phone",
        "PDFs auf dem Handy lesen", "Lee PDF en tu teléfono",
    ),
    "common.close" to listOf("Kapat", "Close", "Schließen", "Cerrar"),
    "common.page" to listOf("sayfa", "page", "Seite", "página"),
    "common.translating" to listOf("çevriliyor", "translating", "wird übersetzt", "traduciendo"),

    // --- ust cubuk ---
    "bar.search" to listOf("Ara", "Search", "Suchen", "Buscar"),
    "bar.searchClose" to listOf("Aramayı kapat", "Close search", "Suche schließen", "Cerrar búsqueda"),
    "bar.searchHint" to listOf("Çeviride ara", "Search the translation", "In Übersetzung suchen", "Buscar en la traducción"),
    "bar.prev" to listOf("Önceki", "Previous", "Zurück", "Anterior"),
    "bar.next" to listOf("Sonraki", "Next", "Weiter", "Siguiente"),
    "bar.menu" to listOf("Menü", "Menu", "Menü", "Menú"),
    "bar.settings" to listOf("Ayarlar", "Settings", "Einstellungen", "Ajustes"),
    "menu.open" to listOf("Belge aç", "Open document", "Dokument öffnen", "Abrir documento"),
    "menu.close" to listOf("Belgeyi kapat", "Close document", "Dokument schließen", "Cerrar documento"),
    "menu.toc" to listOf("İçindekiler", "Contents", "Inhalt", "Índice"),
    "menu.goto" to listOf("Sayfaya git", "Go to page", "Gehe zu Seite", "Ir a la página"),
    "menu.share" to listOf("Paylaş", "Share", "Teilen", "Compartir"),

    // --- alt cubuk / sayfaya git ---
    "nav.prev" to listOf("Önceki sayfa", "Previous page", "Vorherige Seite", "Página anterior"),
    "nav.next" to listOf("Sonraki sayfa", "Next page", "Nächste Seite", "Página siguiente"),
    "goto.page" to listOf("Sayfa", "Page", "Seite", "Página"),
    "goto.ok" to listOf("Git", "Go", "Los", "Ir"),
    "goto.cancel" to listOf("İptal", "Cancel", "Abbrechen", "Cancelar"),
    "zoom.out" to listOf("Uzaklaştır", "Zoom out", "Verkleinern", "Alejar"),
    "zoom.in" to listOf("Yakınlaştır", "Zoom in", "Vergrößern", "Acercar"),

    // --- bos ekran ---
    "empty.headline" to listOf(
        "Çeviri sayfanın üzerine otursun",
        "Let the translation sit on the page",
        "Die Übersetzung liegt auf der Seite",
        "La traducción sobre la página",
    ),
    "empty.body" to listOf(
        "İngilizce bir PDF açın. Punto, satır aralığı ve hizalama yerinde kalır; " +
            "çeviri orijinal metnin tam üstüne yazılır.",
        "Open an English PDF. Type size, line spacing and alignment stay where they " +
            "were; the translation is drawn over the original text.",
        "Öffnen Sie ein englisches PDF. Schriftgröße, Zeilenabstand und Ausrichtung " +
            "bleiben erhalten; die Übersetzung liegt über dem Originaltext.",
        "Abre un PDF en inglés. El tamaño, el interlineado y la alineación no cambian; " +
            "la traducción se escribe sobre el texto original.",
    ),
    "empty.open" to listOf("PDF aç", "Open PDF", "PDF öffnen", "Abrir PDF"),
    "empty.sample" to listOf(
        "Örnek belgeyi dene", "Try the sample document",
        "Beispieldokument testen", "Probar el documento de ejemplo",
    ),
    "empty.lang" to listOf("Çeviri dili", "Translation language", "Übersetzungssprache", "Idioma de traducción"),
    "empty.theme" to listOf("Tema", "Theme", "Design", "Tema"),
    "empty.resume" to listOf(
        "Kaldığın yerden devam et", "Continue where you left off",
        "Weiterlesen", "Continuar donde lo dejaste",
    ),
    "empty.privacy" to listOf(
        "PDF cihazdan çıkmaz, yalnızca metin parçaları gider.",
        "The PDF stays on your device; only text fragments are sent.",
        "Das PDF bleibt auf dem Gerät, nur Textfragmente werden gesendet.",
        "El PDF no sale del dispositivo; solo se envían fragmentos de texto.",
    ),

    // --- sayfa durumlari ---
    "page.preparing" to listOf("sayfa hazırlanıyor", "preparing page", "Seite wird vorbereitet", "preparando página"),
    "page.partial" to listOf(
        "eksik çeviri · yeniden dene", "partial translation · retry",
        "unvollständig · erneut versuchen", "traducción parcial · reintentar",
    ),
    "page.noText" to listOf("metin katmanı yok", "no text layer", "keine Textebene", "sin capa de texto"),
    "page.noTextTitle" to listOf("Metin katmanı yok", "No text layer", "Keine Textebene", "Sin capa de texto"),
    "page.noTextBody" to listOf(
        "Bu sayfa taranmış bir görüntü. Çeviri için PDF'te seçilebilir metin olmalı.",
        "This page is a scanned image. The PDF needs selectable text to be translated.",
        "Diese Seite ist ein gescanntes Bild. Das PDF braucht wählbaren Text.",
        "Esta página es una imagen escaneada. El PDF necesita texto seleccionable.",
    ),

    // --- secim karti ---
    "sel.words" to listOf("kelime", "words", "Wörter", "palabras"),
    "sel.copy" to listOf("Kopyala", "Copy", "Kopieren", "Copiar"),
    "sel.speak" to listOf("Seslendir", "Speak", "Vorlesen", "Leer"),
    "sel.translating" to listOf("çevriliyor…", "translating…", "wird übersetzt…", "traduciendo…"),
    "sel.notFound" to listOf("karşılık bulunamadı", "no match found", "keine Entsprechung", "sin coincidencia"),
    "sel.inSentence" to listOf("Cümlede", "In sentence", "Im Satz", "En la frase"),
    "sel.original" to listOf("Orijinal", "Original", "Original", "Original"),

    // --- ayarlar ---
    "set.title" to listOf("Ayarlar", "Settings", "Einstellungen", "Ajustes"),
    "set.uiLang" to listOf("Arayüz dili", "Interface language", "Sprache der Oberfläche", "Idioma de la interfaz"),
    "set.targetLang" to listOf("Hedef dil", "Target language", "Zielsprache", "Idioma de destino"),
    "set.change" to listOf("değiştir", "change", "ändern", "cambiar"),
    "set.theme" to listOf("Tema", "Theme", "Design", "Tema"),
    "set.pageView" to listOf("Sayfa görünümü", "Page view", "Seitenansicht", "Vista de página"),
    "set.normal" to listOf("Normal", "Normal", "Normal", "Normal"),
    "set.night" to listOf("Gece (ters)", "Night (inverted)", "Nacht (invertiert)", "Noche (invertida)"),
    "set.fontSize" to listOf("Çeviri yazı boyutu", "Translation text size", "Schriftgröße der Übersetzung", "Tamaño del texto traducido"),
    "set.fontSizeSub" to listOf(
        "Sayfadaki çevirinin puntosu", "Point size on the page",
        "Schriftgrad auf der Seite", "Tamaño en la página",
    ),
    "set.cache" to listOf("Çeviri önbelleği", "Translation cache", "Übersetzungs-Cache", "Caché de traducción"),
    "set.cacheSub" to listOf(
        "kayıt · aynı metin tekrar çevrilmez", "entries · identical text is not translated twice",
        "Einträge · gleicher Text wird nicht doppelt übersetzt", "entradas · el mismo texto no se traduce dos veces",
    ),
    "set.clear" to listOf("Temizle", "Clear", "Leeren", "Borrar"),
    "set.privacy" to listOf(
        "Çeviri Google'ın ücretsiz uç noktasına gider; olmazsa MyMemory denenir. " +
            "PDF cihazdan çıkmaz, yalnızca metin parçaları gönderilir.",
        "Translation uses Google's free endpoint, with MyMemory as fallback. " +
            "The PDF never leaves the device; only text fragments are sent.",
        "Die Übersetzung nutzt Googles kostenlosen Endpunkt, sonst MyMemory. " +
            "Das PDF verlässt das Gerät nicht, nur Textfragmente werden gesendet.",
        "La traducción usa el punto gratuito de Google y, si falla, MyMemory. " +
            "El PDF no sale del dispositivo; solo se envían fragmentos de texto.",
    ),

    // --- tema adlari ---
    "theme.dark" to listOf("Koyu", "Dark", "Dunkel", "Oscuro"),
    "theme.midnight" to listOf("Gece", "Midnight", "Nacht", "Noche"),
    "theme.graphite" to listOf("Grafit", "Graphite", "Graphit", "Grafito"),
    "theme.contrast" to listOf("Kontrast", "Contrast", "Kontrast", "Contraste"),
    "theme.light" to listOf("Açık", "Light", "Hell", "Claro"),

    // --- icindekiler ---
    "toc.title" to listOf("İçindekiler", "Contents", "Inhalt", "Índice"),
    "toc.empty" to listOf(
        "Bu belgede yer imi yok", "This document has no bookmarks",
        "Dieses Dokument hat keine Lesezeichen", "Este documento no tiene marcadores",
    ),

    // --- iletiler ---
    "toast.copied" to listOf("Kopyalandı", "Copied", "Kopiert", "Copiado"),
    "toast.noDoc" to listOf("Belge bulunamadı", "Document not found", "Dokument nicht gefunden", "Documento no encontrado"),
    "toast.pdfFailed" to listOf(
        "PDF oluşturulamadı", "Could not create the PDF",
        "PDF konnte nicht erstellt werden", "No se pudo crear el PDF",
    ),
    "toast.shareFailed" to listOf("Paylaşım açılamadı", "Sharing failed", "Teilen fehlgeschlagen", "No se pudo compartir"),
    "toast.ttsMissing" to listOf(
        "Bu dil için ses paketi yok. Ayarlar → Dil ve giriş → Metin okuma.",
        "No voice data for this language. Settings → Language & input → Text-to-speech.",
        "Keine Sprachdaten für diese Sprache. Einstellungen → Sprache & Eingabe → Text-to-Speech.",
        "No hay datos de voz para este idioma. Ajustes → Idioma → Texto a voz.",
    ),
    "toast.openFailed" to listOf(
        "PDF açılamadı. Dosya bozuk veya şifreli olabilir.",
        "Could not open the PDF. The file may be damaged or encrypted.",
        "PDF konnte nicht geöffnet werden. Datei evtl. beschädigt oder verschlüsselt.",
        "No se pudo abrir el PDF. El archivo puede estar dañado o cifrado.",
    ),
    "exp.title" to listOf(
        "Çevrilmiş PDF hazırlanıyor", "Preparing translated PDF",
        "Übersetztes PDF wird erstellt", "Preparando el PDF traducido",
    ),
    "exp.share" to listOf(
        "Çevrilmiş PDF'i paylaş", "Share translated PDF",
        "Übersetztes PDF teilen", "Compartir PDF traducido",
    ),

    // --- dil listesi ---
    "lang.auto" to listOf("Otomatik", "Automatic", "Automatisch", "Automático"),
)

/** Tek bir arayuz dili icin metin erisimi. */
class Sozluk(private val dil: UiDil) {

    /** [anahtar] yoksa Turkce metne duser; o da yoksa anahtari dondurur. */
    operator fun get(anahtar: String): String {
        val satir = METINLER[anahtar] ?: return anahtar
        return satir.getOrNull(dil.ordinal) ?: satir.first()
    }

    /** Tema adi: `Tema.anahtar` ile ayni son eki kullanir. */
    fun tema(anahtar: String): String = get("theme.$anahtar")

    /** Dil adi, arayuz dilinde: `de` -> "Almanca" / "German" / "Deutsch" / "alemán". */
    fun dilAdi(kod: String): String {
        if (kod == "auto") return get("lang.auto")
        val hedef = when (kod) {
            "zh-CN" -> "zh-Hans-CN"
            "zh-TW" -> "zh-Hant-TW"
            else -> kod
        }
        val ad = runCatching {
            Locale.forLanguageTag(hedef).getDisplayName(Locale.forLanguageTag(dil.kod))
        }.getOrNull().orEmpty()
        if (ad.isBlank()) return kod.uppercase()
        return ad.replaceFirstChar { it.uppercase(Locale.forLanguageTag(dil.kod)) }
    }
}

/** Bilesenler metni buradan okur; deger degisince hepsi yeniden cizilir. */
val YerelSozluk = staticCompositionLocalOf { Sozluk(UiDil.TR) }
