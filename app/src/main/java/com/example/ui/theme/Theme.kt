package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val AmarDokanLightColors = lightColorScheme(
    primary = ForestGreenPrimary,
    onPrimary = Color.White,
    primaryContainer = FreshMintContainer,
    onPrimaryContainer = OnFreshMint,
    secondary = HarvestAmber,
    onSecondary = Color.White,
    secondaryContainer = WarmGoldContainer,
    onSecondaryContainer = OnWarmGold,
    tertiary = SageTeal,
    onTertiary = Color.White,
    tertiaryContainer = SageTealContainer,
    onTertiaryContainer = DeepForest,
    background = SoftSageBackground,
    onBackground = TextDarkPrimary,
    surface = WarmPaperSurface,
    onSurface = TextDarkPrimary,
    surfaceVariant = SoftLeafSurfaceVariant,
    onSurfaceVariant = TextDarkSecondary,
    outline = SubtleLeafOutline,
    outlineVariant = Color(0xFFDDE7DA),
    error = ErrorCrimson,
    onError = Color.White,
    errorContainer = ErrorSoftContainer,
    onErrorContainer = Color(0xFF410002)
)

private val AmarDokanDarkColors = darkColorScheme(
    primary = DarkForestPrimary,
    onPrimary = DarkOnForestPrimary,
    primaryContainer = DarkForestPrimaryContainer,
    onPrimaryContainer = FreshMintContainer,
    secondary = DarkHarvestAmber,
    onSecondary = Color(0xFF462700),
    secondaryContainer = Color(0xFF633B00),
    onSecondaryContainer = WarmGoldContainer,
    tertiary = Color(0xFF8CD5BE),
    onTertiary = Color(0xFF00382B),
    background = DarkForestBackground,
    onBackground = DarkTextPrimary,
    surface = DarkForestSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkForestSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = Color(0xFF354F3B),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

val AmarDokanShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AmarDokanTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) AmarDokanDarkColors else AmarDokanLightColors

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AmarDokanTypography,
        shapes = AmarDokanShapes,
        content = content
    )
}
