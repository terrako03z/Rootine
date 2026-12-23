package com.rootine.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

val PlusJakartaSansFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val JetBrainsMonoFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)

val RootineTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 40.sp,
        lineHeight = 46.sp,
        letterSpacing = (-1.0).sp
    ),
    displayMedium = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.3).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleLarge = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.sp
    ),
    labelLarge = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = JetBrainsMonoFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

val RootineShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

enum class RootinePalette(val key: String, val labelFr: String, val labelEn: String, val previewColor: Color) {
    SAGE("sage", "Sauge", "Sage", Color(0xFF3D6B59)),
    OCEAN("ocean", "Océan", "Ocean", Color(0xFF1E607A)),
    FOREST("forest", "Forêt", "Forest", Color(0xFF2B5B3F)),
    SLATE("slate", "Ardoise", "Slate", Color(0xFF42526B)),
    AMBER("amber", "Ambre", "Amber", Color(0xFF9E5B12)),
    PLUM("plum", "Prune", "Plum", Color(0xFF6A3D6E))
}

private fun lightSchemeFor(palette: RootinePalette): ColorScheme {
    val bg = Color(0xFFF6F7F4)
    val surf = Color(0xFFFCFDFB)
    val surfVar = Color(0xFFEAECE7)
    val surfCont = Color(0xFFF0F2ED)
    val surfContHigh = Color(0xFFE6EAE3)
    val outline = Color(0xFF727973)
    val outlineVar = Color(0xFFC5CBC4)
    return when (palette) {
        RootinePalette.SAGE -> lightColorScheme(
            primary = Color(0xFF355E4E),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFD5EDE1),
            onPrimaryContainer = Color(0xFF0E3024),
            secondary = Color(0xFF4F6358),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFD2E8DC),
            onSecondaryContainer = Color(0xFF0E2017),
            tertiary = Color(0xFF5F6B3D),
            tertiaryContainer = Color(0xFFE4F0C3),
            background = bg,
            surface = surf,
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color(0xFFF2F4F0),
            surfaceContainer = surfCont,
            surfaceContainerHigh = surfContHigh,
            surfaceVariant = surfVar,
            onBackground = Color(0xFF181D1A),
            onSurface = Color(0xFF181D1A),
            onSurfaceVariant = Color(0xFF434A45),
            outline = outline,
            outlineVariant = outlineVar
        )
        RootinePalette.OCEAN -> lightColorScheme(
            primary = Color(0xFF1B5D78),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFCBE9F6),
            onPrimaryContainer = Color(0xFF072B3B),
            secondary = Color(0xFF48626E),
            secondaryContainer = Color(0xFFCCE6F2),
            tertiary = Color(0xFF595D7E),
            background = Color(0xFFF5F8FA),
            surface = Color(0xFFFBFCFD),
            surfaceContainerLow = Color(0xFFF0F5F8),
            surfaceContainer = Color(0xFFEAF1F5),
            surfaceContainerHigh = Color(0xFFE0E9EE),
            onBackground = Color(0xFF161C1F),
            onSurface = Color(0xFF161C1F),
            onSurfaceVariant = Color(0xFF41494E),
            outline = Color(0xFF6F7A80),
            outlineVariant = Color(0xFFC2CDD3)
        )
        RootinePalette.FOREST -> lightColorScheme(
            primary = Color(0xFF28583B),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFC7E9D2),
            onPrimaryContainer = Color(0xFF082917),
            secondary = Color(0xFF4B6352),
            secondaryContainer = Color(0xFFCEE8D5),
            tertiary = Color(0xFF6E5C34),
            background = Color(0xFFF5F8F5),
            surface = Color(0xFFFAFDFB),
            surfaceContainerLow = Color(0xFFF0F5F1),
            surfaceContainer = Color(0xFFEAF0EB),
            surfaceContainerHigh = Color(0xFFE0E8E2),
            onBackground = Color(0xFF171D18),
            onSurface = Color(0xFF171D18),
            onSurfaceVariant = Color(0xFF424A43),
            outline = Color(0xFF707A72),
            outlineVariant = Color(0xFFC3CCC5)
        )
        RootinePalette.SLATE -> lightColorScheme(
            primary = Color(0xFF3E4F69),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFD8E3F4),
            onPrimaryContainer = Color(0xFF132238),
            secondary = Color(0xFF535E70),
            secondaryContainer = Color(0xFFD8E2F0),
            tertiary = Color(0xFF6B566E),
            background = Color(0xFFF6F7FA),
            surface = Color(0xFFFCFCFE),
            surfaceContainerLow = Color(0xFFF1F3F7),
            surfaceContainer = Color(0xFFECEFF4),
            surfaceContainerHigh = Color(0xFFE2E6EE),
            onBackground = Color(0xFF191C21),
            onSurface = Color(0xFF191C21),
            onSurfaceVariant = Color(0xFF454952),
            outline = Color(0xFF737882),
            outlineVariant = Color(0xFFC6CBD4)
        )
        RootinePalette.AMBER -> lightColorScheme(
            primary = Color(0xFF945510),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFFBE1C0),
            onPrimaryContainer = Color(0xFF361C00),
            secondary = Color(0xFF6E5B46),
            secondaryContainer = Color(0xFFF5E0C9),
            tertiary = Color(0xFF53663B),
            background = Color(0xFFFAF7F2),
            surface = Color(0xFFFFFCF7),
            surfaceContainerLow = Color(0xFFF5F1EA),
            surfaceContainer = Color(0xFFEFEAE2),
            surfaceContainerHigh = Color(0xFFE7E0D6),
            onBackground = Color(0xFF201B16),
            onSurface = Color(0xFF201B16),
            onSurfaceVariant = Color(0xFF4F463D),
            outline = Color(0xFF7F756B),
            outlineVariant = Color(0xFFD1C6BA)
        )
        RootinePalette.PLUM -> lightColorScheme(
            primary = Color(0xFF683B6C),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFF2DBF3),
            onPrimaryContainer = Color(0xFF2C1030),
            secondary = Color(0xFF665668),
            secondaryContainer = Color(0xFFEDDCEE),
            tertiary = Color(0xFF7A534C),
            background = Color(0xFFF9F6F9),
            surface = Color(0xFFFEFCFE),
            surfaceContainerLow = Color(0xFFF4EFF5),
            surfaceContainer = Color(0xFFEEE9F0),
            surfaceContainerHigh = Color(0xFFE6DFE8),
            onBackground = Color(0xFF1F1920),
            onSurface = Color(0xFF1F1920),
            onSurfaceVariant = Color(0xFF4D444E),
            outline = Color(0xFF7D737E),
            outlineVariant = Color(0xFFCFC4D0)
        )
    }
}

private fun darkSchemeFor(palette: RootinePalette): ColorScheme {
    return when (palette) {
        RootinePalette.SAGE -> darkColorScheme(
            primary = Color(0xFF93D1B5),
            onPrimary = Color(0xFF063827),
            primaryContainer = Color(0xFF1E4C3B),
            onPrimaryContainer = Color(0xFFD5EDE1),
            secondary = Color(0xFFB3CBBF),
            secondaryContainer = Color(0xFF354A40),
            tertiary = Color(0xFFC2D492),
            background = Color(0xFF101412),
            surface = Color(0xFF141916),
            surfaceContainerLowest = Color(0xFF0C100E),
            surfaceContainerLow = Color(0xFF191F1C),
            surfaceContainer = Color(0xFF1E2521),
            surfaceContainerHigh = Color(0xFF28302B),
            onBackground = Color(0xFFE1E6E2),
            onSurface = Color(0xFFE1E6E2),
            onSurfaceVariant = Color(0xFFB9C2BC),
            outline = Color(0xFF838D86),
            outlineVariant = Color(0xFF3B433E)
        )
        RootinePalette.OCEAN -> darkColorScheme(
            primary = Color(0xFF8DCDE8),
            onPrimary = Color(0xFF003547),
            primaryContainer = Color(0xFF0C4860),
            onPrimaryContainer = Color(0xFFCBE9F6),
            secondary = Color(0xFFB1C9D6),
            secondaryContainer = Color(0xFF314955),
            background = Color(0xFF0F1417),
            surface = Color(0xFF13191D),
            surfaceContainerLow = Color(0xFF182025),
            surfaceContainer = Color(0xFF1D262C),
            surfaceContainerHigh = Color(0xFF263138),
            onBackground = Color(0xFFE0E6EA),
            onSurface = Color(0xFFE0E6EA),
            onSurfaceVariant = Color(0xFFB7C2C8),
            outline = Color(0xFF808C93),
            outlineVariant = Color(0xFF3A454B)
        )
        RootinePalette.FOREST -> darkColorScheme(
            primary = Color(0xFF8ED3A6),
            onPrimary = Color(0xFF00381C),
            primaryContainer = Color(0xFF154E2E),
            onPrimaryContainer = Color(0xFFC7E9D2),
            secondary = Color(0xFFB2CCB9),
            background = Color(0xFF0F1410),
            surface = Color(0xFF141A15),
            surfaceContainerLow = Color(0xFF19201A),
            surfaceContainer = Color(0xFF1E2620),
            surfaceContainerHigh = Color(0xFF28312A),
            onBackground = Color(0xFFE1E6E1),
            onSurface = Color(0xFFE1E6E1),
            onSurfaceVariant = Color(0xFFB8C2BA),
            outline = Color(0xFF828C84),
            outlineVariant = Color(0xFF3A443C)
        )
        RootinePalette.SLATE -> darkColorScheme(
            primary = Color(0xFFAEC3E3),
            onPrimary = Color(0xFF1B2C44),
            primaryContainer = Color(0xFF2B3C55),
            onPrimaryContainer = Color(0xFFD8E3F4),
            secondary = Color(0xFFBAC6D8),
            background = Color(0xFF111317),
            surface = Color(0xFF15181E),
            surfaceContainerLow = Color(0xFF1B1F26),
            surfaceContainer = Color(0xFF20252E),
            surfaceContainerHigh = Color(0xFF2A303B),
            onBackground = Color(0xFFE2E5EB),
            onSurface = Color(0xFFE2E5EB),
            onSurfaceVariant = Color(0xFFB9BFCA),
            outline = Color(0xFF828994),
            outlineVariant = Color(0xFF3C424D)
        )
        RootinePalette.AMBER -> darkColorScheme(
            primary = Color(0xFFF3BA78),
            onPrimary = Color(0xFF472500),
            primaryContainer = Color(0xFF6B3C05),
            onPrimaryContainer = Color(0xFFFBE1C0),
            secondary = Color(0xFFD8C2A8),
            background = Color(0xFF16130F),
            surface = Color(0xFF1C1813),
            surfaceContainerLow = Color(0xFF231E18),
            surfaceContainer = Color(0xFF29231C),
            surfaceContainerHigh = Color(0xFF342C24),
            onBackground = Color(0xFFEBE3DA),
            onSurface = Color(0xFFEBE3DA),
            onSurfaceVariant = Color(0xFFC8BCB0),
            outline = Color(0xFF91867A),
            outlineVariant = Color(0xFF4A4138)
        )
        RootinePalette.PLUM -> darkColorScheme(
            primary = Color(0xFFDEB5E3),
            onPrimary = Color(0xFF3F1C44),
            primaryContainer = Color(0xFF532A58),
            onPrimaryContainer = Color(0xFFF2DBF3),
            secondary = Color(0xFFCFC0D1),
            background = Color(0xFF151116),
            surface = Color(0xFF1B161C),
            surfaceContainerLow = Color(0xFF211B23),
            surfaceContainer = Color(0xFF272129),
            surfaceContainerHigh = Color(0xFF322A34),
            onBackground = Color(0xFFE9E1EA),
            onSurface = Color(0xFFE9E1EA),
            onSurfaceVariant = Color(0xFFC5B9C7),
            outline = Color(0xFF8E8390),
            outlineVariant = Color(0xFF473E49)
        )
    }
}

@Composable
fun RootineTheme(
    themeMode: String = "system",
    dynamicColor: Boolean = true,
    paletteKey: String = "sage",
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        "light" -> false
        "dark" -> true
        else -> isSystemInDarkTheme()
    }
    val palette = RootinePalette.entries.find { it.key == paletteKey } ?: RootinePalette.SAGE
    val context = LocalContext.current

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> darkSchemeFor(palette)
        else -> lightSchemeFor(palette)
    }

    MaterialTheme(
        colorScheme = colorScheme,
        shapes = RootineShapes,
        typography = RootineTypography,
        content = content
    )
}
