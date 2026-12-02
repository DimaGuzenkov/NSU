package com.devvault.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devvault.domain.model.ThemeMode

private val LightColors = lightColorScheme(
    primary = Color(0xFF6250A4), onPrimary = Color.White,
    primaryContainer = Color(0xFFE6DEFF), onPrimaryContainer = Color(0xFF211047),
    secondary = Color(0xFF605970), onSecondary = Color.White,
    secondaryContainer = Color(0xFFE7DFF2), onSecondaryContainer = Color(0xFF1D192B),
    tertiary = Color(0xFF79536A), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFD8EB), onTertiaryContainer = Color(0xFF301124),
    background = Color(0xFFF8F7FC), onBackground = Color(0xFF1D1B22),
    surface = Color.White, onSurface = Color(0xFF1D1B22),
    surfaceVariant = Color(0xFFE8E3EE), onSurfaceVariant = Color(0xFF494652),
    surfaceTint = Color(0xFF6250A4), inverseSurface = Color(0xFF322F38), inverseOnSurface = Color(0xFFF5EFFA),
    inversePrimary = Color(0xFFCCBEFF), outline = Color(0xFF797480), outlineVariant = Color(0xFFCCC5D3),
    error = Color(0xFFBA1A1A), onError = Color.White,
    errorContainer = Color(0xFFFFDAD6), onErrorContainer = Color(0xFF410002),
    surfaceDim = Color(0xFFDED8E3), surfaceBright = Color.White,
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFF4F1F8),
    surfaceContainer = Color(0xFFEFECF3), surfaceContainerHigh = Color(0xFFE9E6ED), surfaceContainerHighest = Color(0xFFE3E0E7),
)
private val DarkColors = darkColorScheme(
    primary = Color(0xFFCCBEFF), onPrimary = Color(0xFF33235C),
    primaryContainer = Color(0xFF493B74), onPrimaryContainer = Color(0xFFE6DEFF),
    secondary = Color(0xFFCBC2DC), onSecondary = Color(0xFF322D41),
    secondaryContainer = Color(0xFF494458), onSecondaryContainer = Color(0xFFE7DFF2),
    tertiary = Color(0xFFE9B9D2), onTertiary = Color(0xFF47263A),
    tertiaryContainer = Color(0xFF603C51), onTertiaryContainer = Color(0xFFFFD8EB),
    background = Color(0xFF141218), onBackground = Color(0xFFE8E1EC),
    surface = Color(0xFF211F26), onSurface = Color(0xFFE8E1EC),
    surfaceVariant = Color(0xFF49454F), onSurfaceVariant = Color(0xFFCBC4D0),
    surfaceTint = Color(0xFFCCBEFF), inverseSurface = Color(0xFFE8E1EC), inverseOnSurface = Color(0xFF322F38),
    inversePrimary = Color(0xFF6250A4), outline = Color(0xFF958E9C), outlineVariant = Color(0xFF49454F),
    error = Color(0xFFFFB4AB), onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A), onErrorContainer = Color(0xFFFFDAD6),
    surfaceDim = Color(0xFF141218), surfaceBright = Color(0xFF3B383F),
    surfaceContainerLowest = Color(0xFF0F0D13), surfaceContainerLow = Color(0xFF1C1A20),
    surfaceContainer = Color(0xFF211F26), surfaceContainerHigh = Color(0xFF2B2930), surfaceContainerHighest = Color(0xFF36333B),
)
private val VaultTypography = Typography(
    headlineMedium = TextStyle(fontSize = 28.sp, lineHeight = 36.sp, fontWeight = FontWeight.SemiBold),
    headlineSmall = TextStyle(fontSize = 24.sp, lineHeight = 32.sp, fontWeight = FontWeight.SemiBold),
    titleLarge = TextStyle(fontSize = 24.sp, lineHeight = 32.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 18.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
)

@Composable
fun DevVaultTheme(mode: ThemeMode = ThemeMode.SYSTEM, content: @Composable () -> Unit) {
    val dark = when (mode) { ThemeMode.SYSTEM -> isSystemInDarkTheme(); ThemeMode.LIGHT -> false; ThemeMode.DARK -> true }
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        typography = VaultTypography,
        shapes = Shapes(extraSmall = RoundedCornerShape(8.dp), small = RoundedCornerShape(12.dp), medium = RoundedCornerShape(20.dp), large = RoundedCornerShape(28.dp), extraLarge = RoundedCornerShape(28.dp)),
        content = content,
    )
}

fun ThemeMode.label() = when (this) { ThemeMode.SYSTEM -> "Системная"; ThemeMode.LIGHT -> "Светлая"; ThemeMode.DARK -> "Тёмная" }

object VaultDimensions {
    val SpaceSmall = 8.dp
    val SpaceMedium = 16.dp
    val NoteContentMinHeight = 280.dp
}
