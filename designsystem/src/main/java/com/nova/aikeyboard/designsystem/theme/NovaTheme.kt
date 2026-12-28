package com.nova.aikeyboard.designsystem.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Keyboard colour themes. The default is NOVA DARK: a deep AMOLED black
 * background with subtle glass-like surfaces and a violet-to-blue accent.
 */
enum class KeyboardTheme(val label: String) {
    NOVA_DARK("NOVA Dark"),
    PURE_BLACK("Pure Black"),
    MIDNIGHT_PURPLE("Midnight Purple"),
    OCEAN_BLUE("Ocean Blue"),
    MINIMAL_GREY("Minimal Grey"),
    TYPEWRITER("Typewriter"),
    FROSTED_GLASS("Frosted Glass"),
    LIQUID_GLASS("Liquid Glass")
}

/** Colour sets for the Liquid Glass moving fluid background. */
enum class FluidColor(val label: String) {
    AURORA("Aurora"),
    OCEAN("Ocean"),
    SUNSET("Sunset"),
    CANDY("Candy")
}

/** Colours used by the fluid background and the Liquid Glass accents. */
data class FluidPalette(
    val background: Color,
    val blobs: List<Color>,
    val accent: Color,
    val accentBlue: Color,
    val accentLight: Color
)

object FluidPalettes {
    private val Aurora = FluidPalette(
        background = Color(0xFF070B1A),
        blobs = listOf(Color(0xFF7C5CFF), Color(0xFF25D0FF), Color(0xFFFF4D8D), Color(0xFF3ED598)),
        accent = Color(0xFF8B7CFF),
        accentBlue = Color(0xFF4FC3FF),
        accentLight = Color(0xFFC9B8FF)
    )

    private val Ocean = FluidPalette(
        background = Color(0xFF031326),
        blobs = listOf(Color(0xFF0A84FF), Color(0xFF00E5FF), Color(0xFF6C4DFF), Color(0xFF00B3A4)),
        accent = Color(0xFF33A1FF),
        accentBlue = Color(0xFF0A6CFF),
        accentLight = Color(0xFF8FD0FF)
    )

    private val Sunset = FluidPalette(
        background = Color(0xFF1B0A1E),
        blobs = listOf(Color(0xFFFF7A3D), Color(0xFFFF4D8D), Color(0xFFFFC53D), Color(0xFF8B5CF6)),
        accent = Color(0xFFFF7A59),
        accentBlue = Color(0xFFC44DFF),
        accentLight = Color(0xFFFFC2A8)
    )

    private val Candy = FluidPalette(
        background = Color(0xFF160A2E),
        blobs = listOf(Color(0xFFFF5CC8), Color(0xFFFFD93D), Color(0xFF6C5CE7), Color(0xFF38E8C6)),
        accent = Color(0xFFFF6BD6),
        accentBlue = Color(0xFF7C6CFF),
        accentLight = Color(0xFFFFC2F0)
    )

    fun of(color: FluidColor): FluidPalette = when (color) {
        FluidColor.AURORA -> Aurora
        FluidColor.OCEAN -> Ocean
        FluidColor.SUNSET -> Sunset
        FluidColor.CANDY -> Candy
    }
}

/** Complete colour set used by the keyboard and the app. */
data class NovaPalette(
    val background: Color,
    val surface: Color,
    val keyCap: Color,
    val keyCapSpecial: Color,
    val keyPressed: Color,
    val keyBorder: Color,
    val keyText: Color,
    val muted: Color,
    val accent: Color,
    val accentBlue: Color,
    val accentLight: Color,
    val shiftActive: Color,
    val error: Color,
    val success: Color
)

/** Default NOVA DARK values. Kept for simple references. */
object NovaColors {
    val Background = Color(0xFF000000)
    val Surface = Color(0xFF141416)
    val KeyCap = Color(0xFF1C1C1E)
    val KeyCapSpecial = Color(0xFF2C2C2E)
    val KeyPressed = Color(0xFF48484A)
    val KeyBorder = Color(0x1FFFFFFF)
    val KeyText = Color(0xFFFFFFFF)
    val Muted = Color(0xFF9B9B9F)
    val Accent = Color(0xFF6A5AE0)
    val AccentBlue = Color(0xFF5B6CFF)
    val AccentLight = Color(0xFFA79BFF)
    val ShiftActive = Color(0xFF3A2F8F)
    val Error = Color(0xFFFF5C6C)
    val Success = Color(0xFF3ED598)
}

object NovaPalettes {

    private val NovaDark = NovaPalette(
        background = Color(0xFF000000),
        surface = Color(0xFF141416),
        keyCap = Color(0xFF1C1C1E),
        keyCapSpecial = Color(0xFF2C2C2E),
        keyPressed = Color(0xFF48484A),
        keyBorder = Color(0x1FFFFFFF),
        keyText = Color(0xFFFFFFFF),
        muted = Color(0xFF9B9B9F),
        accent = Color(0xFF6A5AE0),
        accentBlue = Color(0xFF5B6CFF),
        accentLight = Color(0xFFA79BFF),
        shiftActive = Color(0xFF3A2F8F),
        error = Color(0xFFFF5C6C),
        success = Color(0xFF3ED598)
    )

    private val PureBlack = NovaPalette(
        background = Color(0xFF000000),
        surface = Color(0xFF0A0A0B),
        keyCap = Color(0xFF151517),
        keyCapSpecial = Color(0xFF222226),
        keyPressed = Color(0xFF3C3C42),
        keyBorder = Color(0x24FFFFFF),
        keyText = Color(0xFFFFFFFF),
        muted = Color(0xFF98989F),
        accent = Color(0xFF5E5CE6),
        accentBlue = Color(0xFF0A84FF),
        accentLight = Color(0xFFA9A8FF),
        shiftActive = Color(0xFF2A2A5A),
        error = Color(0xFFFF453A),
        success = Color(0xFF32D74B)
    )

    private val MidnightPurple = NovaPalette(
        background = Color(0xFF0B0614),
        surface = Color(0xFF150C26),
        keyCap = Color(0xFF24153D),
        keyCapSpecial = Color(0xFF2F1C50),
        keyPressed = Color(0xFF4A2E78),
        keyBorder = Color(0x33B388FF),
        keyText = Color(0xFFF5EEFF),
        muted = Color(0xFFB7A6D9),
        accent = Color(0xFFB388FF),
        accentBlue = Color(0xFF6C4DFF),
        accentLight = Color(0xFFD6BFFF),
        shiftActive = Color(0xFF3B1F66),
        error = Color(0xFFFF6B81),
        success = Color(0xFF57E0A6)
    )

    private val OceanBlue = NovaPalette(
        background = Color(0xFF03121F),
        surface = Color(0xFF062033),
        keyCap = Color(0xFF0C2D45),
        keyCapSpecial = Color(0xFF123B58),
        keyPressed = Color(0xFF1E587F),
        keyBorder = Color(0x3340A9FF),
        keyText = Color(0xFFEAF6FF),
        muted = Color(0xFF8FB4CC),
        accent = Color(0xFF33A1FF),
        accentBlue = Color(0xFF0A6CFF),
        accentLight = Color(0xFF8FD0FF),
        shiftActive = Color(0xFF0F3F63),
        error = Color(0xFFFF6B6B),
        success = Color(0xFF4ADE9B)
    )

    private val MinimalGrey = NovaPalette(
        background = Color(0xFF121212),
        surface = Color(0xFF1C1C1C),
        keyCap = Color(0xFF2A2A2A),
        keyCapSpecial = Color(0xFF383838),
        keyPressed = Color(0xFF555555),
        keyBorder = Color(0x2EFFFFFF),
        keyText = Color(0xFFF2F2F2),
        muted = Color(0xFFA0A0A0),
        accent = Color(0xFF8E8E93),
        accentBlue = Color(0xFFC7C7CC),
        accentLight = Color(0xFFE0E0E0),
        shiftActive = Color(0xFF444444),
        error = Color(0xFFFF6B6B),
        success = Color(0xFF6BD69B)
    )

    private val Typewriter = NovaPalette(
        background = Color(0xFFE8DCC3),
        surface = Color(0xFFF3EAD5),
        keyCap = Color(0xFFF5EDDA),
        keyCapSpecial = Color(0xFFE3D5B8),
        keyPressed = Color(0xFFC9B58F),
        keyBorder = Color(0xCC4A3A28),
        keyText = Color(0xFF2A2118),
        muted = Color(0xFF6E5A43),
        accent = Color(0xFF8C2F1E),
        accentBlue = Color(0xFF5B4636),
        accentLight = Color(0xFFB8553E),
        shiftActive = Color(0xFF6E2417),
        error = Color(0xFFB3261E),
        success = Color(0xFF3F6B3A)
    )

    private val FrostedGlass = NovaPalette(
        background = Color(0xFFDCE7F6),
        surface = Color(0xCCFFFFFF),
        keyCap = Color(0x8CFFFFFF),
        keyCapSpecial = Color(0x66FFFFFF),
        keyPressed = Color(0xCCFFFFFF),
        keyBorder = Color(0xB3FFFFFF),
        keyText = Color(0xFF1C2433),
        muted = Color(0xFF4F5C73),
        accent = Color(0xFF4F7DFF),
        accentBlue = Color(0xFF7B5CFF),
        accentLight = Color(0xFF3F63E0),
        shiftActive = Color(0xFF3D63D9),
        error = Color(0xFFD9364A),
        success = Color(0xFF1F9D6B)
    )

    private fun liquidGlass(fluid: FluidPalette) = NovaPalette(
        background = fluid.background,
        surface = Color(0xFF141B2E),
        keyCap = Color(0x40FFFFFF),
        keyCapSpecial = Color(0x59FFFFFF),
        keyPressed = Color(0x80FFFFFF),
        keyBorder = Color(0x59FFFFFF),
        keyText = Color(0xFFFFFFFF),
        muted = Color(0xFFB9C4DE),
        accent = fluid.accent,
        accentBlue = fluid.accentBlue,
        accentLight = fluid.accentLight,
        shiftActive = lerp(fluid.accent, Color.Black, 0.3f),
        error = Color(0xFFFF5C6C),
        success = Color(0xFF3ED598)
    )

    /** Returns the palette for [theme], with optional custom accent, key opacity and fluid colour set. */
    fun of(
        theme: KeyboardTheme,
        customAccent: Long? = null,
        keyOpacity: Float = 1f,
        fluidColor: FluidColor = FluidColor.AURORA
    ): NovaPalette {
        val base = when (theme) {
            KeyboardTheme.NOVA_DARK -> NovaDark
            KeyboardTheme.PURE_BLACK -> PureBlack
            KeyboardTheme.MIDNIGHT_PURPLE -> MidnightPurple
            KeyboardTheme.OCEAN_BLUE -> OceanBlue
            KeyboardTheme.MINIMAL_GREY -> MinimalGrey
            KeyboardTheme.TYPEWRITER -> Typewriter
            KeyboardTheme.FROSTED_GLASS -> FrostedGlass
            KeyboardTheme.LIQUID_GLASS -> liquidGlass(FluidPalettes.of(fluidColor))
        }
        val withAccent = if (customAccent != null) {
            val accent = Color(customAccent)
            base.copy(
                accent = accent,
                accentBlue = lerp(accent, Color(0xFF3D7BFF), 0.55f),
                accentLight = lerp(accent, Color.White, 0.4f)
            )
        } else {
            base
        }
        val opacity = keyOpacity.coerceIn(0.4f, 1f)
        if (opacity >= 1f) return withAccent
        return withAccent.copy(
            keyCap = withAccent.keyCap.copy(alpha = opacity),
            keyCapSpecial = withAccent.keyCapSpecial.copy(alpha = opacity),
            keyPressed = withAccent.keyPressed.copy(alpha = opacity)
        )
    }
}

val LocalNovaPalette = staticCompositionLocalOf { NovaPalettes.of(KeyboardTheme.NOVA_DARK) }

/** The keyboard theme in use, for theme-specific effects (typewriter keys, glass keys, fluid background). */
val LocalKeyboardTheme = staticCompositionLocalOf { KeyboardTheme.NOVA_DARK }

private fun NovaPalette.toColorScheme() = darkColorScheme(
    primary = accent,
    onPrimary = Color.White,
    primaryContainer = accent,
    onPrimaryContainer = Color.White,
    secondary = accentBlue,
    onSecondary = Color.White,
    background = background,
    onBackground = keyText,
    surface = surface,
    onSurface = keyText,
    surfaceVariant = keyCap,
    onSurfaceVariant = muted,
    outline = keyPressed,
    error = error,
    onError = Color.White
)

private val NovaTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        letterSpacing = 1.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        letterSpacing = 0.2.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 1.6.sp
    )
)

@Composable
fun NovaTheme(
    palette: NovaPalette = NovaPalettes.of(KeyboardTheme.NOVA_DARK),
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalNovaPalette provides palette) {
        MaterialTheme(
            colorScheme = palette.toColorScheme(),
            typography = NovaTypography,
            content = content
        )
    }
}
