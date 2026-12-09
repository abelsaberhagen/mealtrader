package edu.virginia.cs4720.mealtrader.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = Orange,
    onPrimary = NavyBackground,
    secondary = Orange,
    onSecondary = NavyBackground,
    secondaryContainer = OrangeContainerDark,
    onSecondaryContainer = OnOrangeContainerDark,
    outline = Orange,
    outlineVariant = Orange,
    tertiary = Pink80,
    background = NavyBackground,
    onBackground = Color.White,
    surface = NavyBackground,
    onSurface = Color.White,
    surfaceContainer = NavySurfaceContainer,
    surfaceContainerLow = NavySurfaceContainer,
    surfaceContainerHigh = NavySurfaceContainer,
    surfaceVariant = NavySurfaceContainer
)

private val LightColorScheme = lightColorScheme(
    primary = Purple40,
    secondary = PurpleGrey40,
    tertiary = Pink40
)

@Composable
fun MealtraderTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}