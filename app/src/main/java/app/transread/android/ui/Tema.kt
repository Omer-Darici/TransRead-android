package app.transread.android.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Bes tema — `web/app.css` ve `config/theme.py` ile AYNI palet.
 *
 * Bilesenler kendi rengini yazmaz; yalnizca `Palet` alanlarini kullanir.
 * Boylece tema degisimi tek yerden olur.
 */
enum class Tema(val anahtar: String, val etiket: String) {
    KOYU("dark", "Koyu"),
    GECE("midnight", "Gece"),
    GRAFIT("graphite", "Grafit"),
    KONTRAST("contrast", "Kontrast"),
    ACIK("light", "Açık"),
    ;

    val palet: Palet
        get() = when (this) {
            KOYU -> Palet(
                bg = Color(0xFF0E0F10), panel = Color(0xFF141618), surface = Color(0xFF1C1F22),
                hover = Color(0xFF262A2E), border = Color(0xFF34393E), accent = Color(0xFF2F62A8),
                accentText = Color(0xFF8AB4F8), onAccent = Color.White, text = Color(0xFFE4E7EA),
                muted = Color(0xFFAEB3B8), ok = Color(0xFF3DDC97), warn = Color(0xFFF9C74F),
                err = Color(0xFFFF6B6B), karanlik = true,
            )
            GECE -> Palet(
                bg = Color(0xFF050505), panel = Color(0xFF151515), surface = Color(0xFF202020),
                hover = Color(0xFF2C2C2C), border = Color(0xFF3C3C3C), accent = Color(0xFF2F62A8),
                accentText = Color(0xFF8AB4F8), onAccent = Color.White, text = Color(0xFFE6E6E6),
                muted = Color(0xFFB8B8B8), ok = Color(0xFF3DDC97), warn = Color(0xFFF9C74F),
                err = Color(0xFFFF7B7B), karanlik = true,
            )
            GRAFIT -> Palet(
                bg = Color(0xFF2B2B2B), panel = Color(0xFF333333), surface = Color(0xFF3D3D3D),
                hover = Color(0xFF494949), border = Color(0xFF5A5A5A), accent = Color(0xFF2F62A8),
                accentText = Color(0xFFA8C8FA), onAccent = Color.White, text = Color(0xFFF5F5F5),
                muted = Color(0xFFD8D8D8), ok = Color(0xFF5CE0AA), warn = Color(0xFFFFD166),
                err = Color(0xFFFF8F8F), karanlik = true,
            )
            KONTRAST -> Palet(
                bg = Color.Black, panel = Color(0xFF101010), surface = Color(0xFF1C1C1C),
                hover = Color(0xFF303030), border = Color(0xFF505050), accent = Color(0xFF4D90FF),
                accentText = Color(0xFF9CC6FF), onAccent = Color.Black, text = Color.White,
                muted = Color(0xFFE0E0E0), ok = Color(0xFF00FF9D), warn = Color(0xFFFFD400),
                err = Color(0xFFFF5555), karanlik = true,
            )
            ACIK -> Palet(
                bg = Color(0xFFF5F5F5), panel = Color(0xFFEBEBEB), surface = Color(0xFFFDFDFD),
                hover = Color(0xFFE1E1E1), border = Color(0xFFC9C9C9), accent = Color(0xFF2F62A8),
                accentText = Color(0xFF1D4F8F), onAccent = Color.White, text = Color(0xFF16191C),
                muted = Color(0xFF4C535B), ok = Color(0xFF0B6E49), warn = Color(0xFF855400),
                err = Color(0xFFC02739), karanlik = false,
            )
        }

    companion object {
        fun bul(anahtar: String?): Tema = entries.firstOrNull { it.anahtar == anahtar } ?: KOYU
    }
}

data class Palet(
    val bg: Color,
    val panel: Color,
    val surface: Color,
    val hover: Color,
    val border: Color,
    val accent: Color,
    val accentText: Color,
    val onAccent: Color,
    val text: Color,
    val muted: Color,
    val ok: Color,
    val warn: Color,
    val err: Color,
    val karanlik: Boolean,
) {
    /* Kagit her temada beyazdir: PDF icerigi beyaz varsayar. */
    val kagit: Color get() = Color.White
    val murekkep: Color get() = Color(0xFF14181C)

    /**
     * Gece okuma: sayfa goruntusu ters cevrilir, kapak ve yazi da koyu olur.
     * Beyaz sayfa karanlik odada goz kamastiriyordu.
     *
     * `geceKagit`, ters cevirmede beyazin dustugu tonla AYNI olmali; yoksa
     * ceviri kapaklari sayfada acik dikdortgenler olarak gorunur.
     */
    val geceKagit: Color get() = Color(0xFF0E0E0E)
    val geceMurekkep: Color get() = Color(0xFFE6EAEE)

    /** Vurgu cercevesi ve secim tonlari icin saydam turevler. */
    fun vurgu(alfa: Float): Color = accentText.copy(alpha = alfa)
}

@Composable
fun TransReadTema(tema: Tema, icerik: @Composable () -> Unit) {
    val p = tema.palet
    val sema = if (p.karanlik) {
        darkColorScheme(
            primary = p.accent, onPrimary = p.onAccent,
            secondary = p.accentText, onSecondary = p.bg,
            background = p.bg, onBackground = p.text,
            surface = p.surface, onSurface = p.text,
            surfaceVariant = p.panel, onSurfaceVariant = p.muted,
            outline = p.border, error = p.err,
        )
    } else {
        lightColorScheme(
            primary = p.accent, onPrimary = p.onAccent,
            secondary = p.accentText, onSecondary = p.surface,
            background = p.bg, onBackground = p.text,
            surface = p.surface, onSurface = p.text,
            surfaceVariant = p.panel, onSurfaceVariant = p.muted,
            outline = p.border, error = p.err,
        )
    }

    val tipografi = Typography(
        titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
        titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
        bodyLarge = TextStyle(fontSize = 15.sp),
        bodyMedium = TextStyle(fontSize = 13.5.sp),
        labelLarge = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium),
        labelSmall = TextStyle(fontSize = 11.sp),
    )

    MaterialTheme(colorScheme = sema, typography = tipografi, content = icerik)
}
