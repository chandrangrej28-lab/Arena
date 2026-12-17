package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val ArenaLightColorScheme = lightColorScheme(
    primary = ForestGreenPrimary,
    onPrimary = Color.White,
    primaryContainer = MintContainer,
    onPrimaryContainer = ForestGreenDeep,
    secondary = EmeraldVibrant,
    onSecondary = Color.White,
    secondaryContainer = MintContainerSoft,
    onSecondaryContainer = ForestGreenDark,
    tertiary = GoldReward,
    onTertiary = Color.White,
    tertiaryContainer = GoldContainer,
    onTertiaryContainer = Color(0xFF78350F),
    background = AlabasterBackground,
    onBackground = InkPrimary,
    surface = PureWhiteSurface,
    onSurface = InkPrimary,
    surfaceVariant = SoftNeutralSurface,
    onSurfaceVariant = InkSecondary,
    outline = SlateBorder,
    outlineVariant = Color(0xFFE7EFEA),
    error = CrimsonError,
    onError = Color.White,
    errorContainer = CrimsonContainer,
    onErrorContainer = Color(0xFF7F1D1D)
)

val ArenaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ArenaMintTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ArenaLightColorScheme,
        typography = Typography,
        shapes = ArenaShapes,
        content = content
    )
}
