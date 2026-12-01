package com.asisqr.ucv.ui.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

private val UcvColorScheme = lightColorScheme(
    primary = DarkBlue,
    onPrimary = Color.White,
    secondary = UcvBlue,
    onSecondary = Color.White,
    tertiary = UcvRed,
    background = AppBackground,
    onBackground = TextPrimary,
    surface = CardBackground,
    onSurface = TextPrimary,
    onSurfaceVariant = TextSecondary,
    outline = TextDetail,
    error = ErrorRed,
    onError = Color.White
)

@Composable
fun AsisQRUCVTheme(
    darkTheme: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = UcvColorScheme,
        typography = Typography
    ) {
        CompositionLocalProvider(
            LocalContentColor provides TextSecondary,
            content = content
        )
    }
}
