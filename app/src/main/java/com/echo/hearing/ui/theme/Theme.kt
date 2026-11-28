package com.echo.hearing.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Deep Slate Surface Hierarchy
val Slate950 = Color(0xFF030712)
val Slate925 = Color(0xFF0B1120)
val Slate900 = Color(0xFF0F172A)
val Slate850 = Color(0xFF131D31)
val Slate800 = Color(0xFF1E293B)
val Slate750 = Color(0xFF26334D)
val Slate700 = Color(0xFF334155)
val Slate600 = Color(0xFF475569)
val Slate500 = Color(0xFF64748B)
val Slate400 = Color(0xFF94A3B8)
val Slate300 = Color(0xFFCBD5E1)
val Slate200 = Color(0xFFE2E8F0)
val Slate100 = Color(0xFFF1F5F9)

// Clinical & Brand Accent Colors
val Cyan400 = Color(0xFF22D3EE)
val Cyan300 = Color(0xFF67E8F9)
val Cyan500 = Color(0xFF06B6D4)
val Sky500 = Color(0xFF0EA5E9)
val Sky400 = Color(0xFF38BDF8)
val Sky600 = Color(0xFF0284C7)

val Emerald500 = Color(0xFF10B981)
val Emerald400 = Color(0xFF34D399)
val Emerald600 = Color(0xFF059669)

val Amber500 = Color(0xFFF59E0B)
val Amber400 = Color(0xFFFBBF24)
val Amber600 = Color(0xFFD97706)

val Rose500 = Color(0xFFF43F5E)
val Rose400 = Color(0xFFFB7185)
val Rose600 = Color(0xFFE11D48)

val Indigo400 = Color(0xFF818CF8)
val Violet400 = Color(0xFFA78BFA)

// Audiometric Clinical Ear Markers
val EarLeftBlue = Color(0xFF38BDF8)
val EarRightRed = Color(0xFFEF4444)

// Gradient Helpers
val PrimaryCyanGradient = Brush.horizontalGradient(
    listOf(Color(0xFF06B6D4), Color(0xFF38BDF8))
)

val LeftEarGradient = Brush.horizontalGradient(
    listOf(Color(0xFF0284C7), Color(0xFF38BDF8))
)

val RightEarGradient = Brush.horizontalGradient(
    listOf(Color(0xFFDC2626), Color(0xFFF87171))
)

val EmeraldGradient = Brush.horizontalGradient(
    listOf(Color(0xFF059669), Color(0xFF10B981))
)

val AmberGradient = Brush.horizontalGradient(
    listOf(Color(0xFFD97706), Color(0xFFF59E0B))
)

val CardSurfaceGradient = Brush.verticalGradient(
    listOf(Slate900, Slate925)
)

val ElevatedCardGradient = Brush.verticalGradient(
    listOf(Slate850, Slate900)
)

private val EchoDarkColorScheme = darkColorScheme(
    primary = Sky500,
    onPrimary = Color.White,
    primaryContainer = Slate800,
    onPrimaryContainer = Cyan400,
    secondary = Cyan400,
    onSecondary = Slate950,
    background = Slate950,
    onBackground = Slate100,
    surface = Slate900,
    onSurface = Slate100,
    surfaceVariant = Slate800,
    onSurfaceVariant = Slate400,
    error = Rose500,
    onError = Color.White
)

@Composable
fun EchoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = EchoDarkColorScheme,
        content = content
    )
}
