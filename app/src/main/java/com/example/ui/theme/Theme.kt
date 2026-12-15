package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val GreenMobDarkColorScheme = darkColorScheme(
    primary = NeonEmerald,
    onPrimary = Color(0xFF00210E),
    primaryContainer = DeepForestContainer,
    onPrimaryContainer = SoftMint,
    secondary = MintSpark,
    onSecondary = Color(0xFF002914),
    secondaryContainer = ElevatedCarbon,
    onSecondaryContainer = TextPrimary,
    tertiary = GoldCoin,
    onTertiary = Color(0xFF261A00),
    background = VoidBlack,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = CarbonCard,
    onSurfaceVariant = TextSecondary,
    outline = EmeraldBorder,
    outlineVariant = Color(0xFF152A1D),
    error = DangerCrimson,
    onError = Color.White,
    errorContainer = DangerSurface,
    onErrorContainer = Color(0xFFFFDAD6)
)

val GreenMobShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun GreenMobTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = false
                    isAppearanceLightNavigationBars = false
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = GreenMobDarkColorScheme,
        typography = Typography,
        shapes = GreenMobShapes,
        content = content
    )
}
