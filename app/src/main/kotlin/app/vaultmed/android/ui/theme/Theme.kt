package app.vaultmed.android.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import app.vaultmed.android.R

val PlusJakartaSans = FontFamily(
    Font(R.font.plus_jakarta_sans_regular, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans_medium, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans_bold, FontWeight.Bold),
)

@Immutable
data class VaultMedExtendedColors(
    val subtle: Color,
    val border: Color,
    val borderStrong: Color,
    val cardTopHighlight: Color,
    val iconLagoon: Color,
    val coralAccent: Color,
    val normalFg: Color,
    val normalBg: Color,
    val watchFg: Color,
    val watchBg: Color,
    val alertFg: Color,
    val alertBg: Color,
    val isDark: Boolean,
)

val LocalVaultMedColors = staticCompositionLocalOf {
    VaultMedExtendedColors(
        subtle = SubtleLight,
        border = BorderLight,
        borderStrong = BorderStrongLight,
        cardTopHighlight = Color.White,
        iconLagoon = LagoonIcon,
        coralAccent = CoralHeart,
        normalFg = NormalFgLight,
        normalBg = NormalBgLight,
        watchFg = WatchFgLight,
        watchBg = WatchBgLight,
        alertFg = CoralInk,
        alertBg = CoralSoft,
        isDark = false,
    )
}

fun categoryColors(type: String, isDark: Boolean): Pair<Color, Color> = when (type) {
    "lab" -> if (isDark) CatLabFgDark to CatLabBgDark else CatLabFgLight to CatLabBgLight
    "prescription" -> if (isDark) CatRxFgDark to CatRxBgDark else CatRxFgLight to CatRxBgLight
    "discharge" -> if (isDark) CatDischargeFgDark to CatDischargeBgDark else CatDischargeFgLight to CatDischargeBgLight
    "scan" -> if (isDark) CatScanFgDark to CatScanBgDark else CatScanFgLight to CatScanBgLight
    "bill" -> if (isDark) CatBillFgDark to CatBillBgDark else CatBillFgLight to CatBillBgLight
    else -> if (isDark) CatOtherFgDark to CatOtherBgDark else CatOtherFgLight to CatOtherBgLight
}

fun categoryAccentBarColor(type: String, isDark: Boolean): Color = when (type) {
    "lab" -> if (isDark) CatLabFgDark else CatLabFgLight
    "prescription" -> if (isDark) CatRxFgDark else CatRxFgLight
    "discharge" -> if (isDark) CatDischargeFgDark else CatDischargeFgLight
    "scan" -> if (isDark) CatScanFgDark else CatScanFgLight
    "bill" -> if (isDark) CatBillFgDark else CatBillFgLight
    else -> if (isDark) CatOtherFgDark else CatOtherFgLight
}

private val LightColors = lightColorScheme(
    primary = LagoonPrimary,
    onPrimary = Color.White,
    primaryContainer = LagoonSoft,
    onPrimaryContainer = InkPrimary,
    secondary = CoralInk,
    onSecondary = Color.White,
    secondaryContainer = CoralSoft,
    onSecondaryContainer = CoralInk,
    background = MistCanvas,
    onBackground = InkPrimary,
    surface = PureSurface,
    onSurface = InkPrimary,
    surfaceVariant = SubtleLight,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = PureSurface,
    surfaceContainerLow = Color(0xFFF7FAFB),
    surfaceContainer = MistCanvas,
    surfaceContainerHigh = SubtleLight,
    surfaceContainerHighest = Color(0xFFE0EBEE),
    outline = BorderLight,
    outlineVariant = BorderStrongLight,
    error = CoralInk,
    onError = Color.White,
    errorContainer = CoralSoft,
    onErrorContainer = CoralInk,
)

private val DarkColors = darkColorScheme(
    primary = NightPrimary,
    onPrimary = NightOnPrimary,
    primaryContainer = NightPrimarySoft,
    onPrimaryContainer = NightInk,
    secondary = NightCoral,
    onSecondary = NightOnPrimary,
    secondaryContainer = NightCoralBg,
    onSecondaryContainer = NightCoral,
    background = NightCanvas,
    onBackground = NightInk,
    surface = NightSurface,
    onSurface = NightInk,
    surfaceVariant = NightSubtle,
    onSurfaceVariant = NightMuted,
    surfaceContainerLowest = NightCanvas,
    surfaceContainerLow = Color(0xFF14181B),
    surfaceContainer = NightSurface,
    surfaceContainerHigh = NightSubtle,
    surfaceContainerHighest = Color(0xFF283136),
    outline = NightBorder,
    outlineVariant = NightBorder,
    error = NightCoral,
    onError = NightOnPrimary,
    errorContainer = NightCoralBg,
    onErrorContainer = NightCoral,
)

// Locked 4-role + numeric scale — hard minimum floor: 12sp everywhere!
private fun scaledTypography(scale: Float): Typography = Typography(
    displaySmall = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Bold,
        fontSize = (26f * scale).sp,
        lineHeight = (32f * scale).sp,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = "tnum",
    ),
    headlineLarge = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Bold,
        fontSize = (26f * scale).sp,
        lineHeight = (32f * scale).sp,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = "tnum",
    ),
    headlineMedium = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Bold,
        fontSize = (20f * scale).sp,
        lineHeight = (26f * scale).sp,
        letterSpacing = (-0.3).sp,
        fontFeatureSettings = "tnum",
    ),
    titleMedium = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = (15f * scale).sp,
        lineHeight = (21f * scale).sp,
        letterSpacing = (-0.15).sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Normal,
        fontSize = (15f * scale).sp,
        lineHeight = (22f * scale).sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Normal,
        fontSize = (14f * scale).sp,
        lineHeight = (20f * scale).sp,
    ),
    labelLarge = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = (13f * scale).sp,
        lineHeight = (18f * scale).sp,
        fontFeatureSettings = "tnum",
    ),
    labelMedium = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Medium,
        fontSize = (12f * scale).sp,
        lineHeight = (16f * scale).sp,
        letterSpacing = 0.1.sp,
        fontFeatureSettings = "tnum",
    ),
)

/** Apply tabular numerals (tnum) explicitly to any numeric text style. */
fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")

@Composable
fun VaultMedTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    largeText: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val resolvedColorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }
    val extended = if (darkTheme) {
        VaultMedExtendedColors(
            subtle = NightSubtle,
            border = NightBorder,
            borderStrong = Color(0xFF354148),
            cardTopHighlight = Color(0x0DFFFFFF),
            iconLagoon = NightPrimary,
            coralAccent = Color(0xFFFF786B),
            normalFg = NormalFgDark,
            normalBg = NormalBgDark,
            watchFg = WatchFgDark,
            watchBg = WatchBgDark,
            alertFg = NightCoral,
            alertBg = NightCoralBg,
            isDark = true,
        )
    } else {
        VaultMedExtendedColors(
            subtle = SubtleLight,
            border = BorderLight,
            borderStrong = BorderStrongLight,
            cardTopHighlight = Color.White,
            iconLagoon = LagoonIcon,
            coralAccent = CoralHeart,
            normalFg = NormalFgLight,
            normalBg = NormalBgLight,
            watchFg = WatchFgLight,
            watchBg = WatchBgLight,
            alertFg = CoralInk,
            alertBg = CoralSoft,
            isDark = false,
        )
    }

    val scale = if (largeText) 1.15f else 1.0f

    CompositionLocalProvider(LocalVaultMedColors provides extended) {
        MaterialTheme(
            colorScheme = resolvedColorScheme,
            typography = scaledTypography(scale),
            content = content,
        )
    }
}
