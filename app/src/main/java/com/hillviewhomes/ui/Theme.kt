package com.hillviewhomes.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hillviewhomes.Status

// Taken from the logo: forest ring, hill green, gold rim.
val Forest = Color(0xFF04371B)
val Hill = Color(0xFF1F6B40)
val Gold = Color(0xFFD9A93A)
val Mist = Color(0xFFF1F5F1)
val Ink = Color(0xFF14231A)
val Muted = Color(0xFF56675C)
val Line = Color(0xFFD6E0D8)

val Status.color: Color
    get() = when (this) {
        Status.CONFIRMED -> Color(0xFF1F7A47)
        Status.PENDING -> Color(0xFFE0A21B)
        Status.BLOCKED -> Color(0xFF7A3B46)
    }
val Status.onColor: Color get() = if (this == Status.PENDING) Color(0xFF2B1D00) else Color.White
val Status.tint: Color
    get() = when (this) {
        Status.CONFIRMED -> Color(0xFFDDF0E3)
        Status.PENDING -> Color(0xFFFCEFCB)
        Status.BLOCKED -> Color(0xFFF3E0E3)
    }
val Status.onTint: Color
    get() = when (this) {
        Status.CONFIRMED -> Color(0xFF0E4F2B)
        Status.PENDING -> Color(0xFF6A4700)
        Status.BLOCKED -> Color(0xFF5E2631)
    }

private val scheme = lightColorScheme(
    primary = Hill, onPrimary = Color.White,
    primaryContainer = Color(0xFFD5EBDC), onPrimaryContainer = Forest,
    secondary = Hill, onSecondary = Color.White,
    secondaryContainer = Color(0xFFD5EBDC), onSecondaryContainer = Forest,
    background = Mist, onBackground = Ink,
    surface = Color.White, onSurface = Ink,
    surfaceVariant = Color(0xFFE4ECE6), onSurfaceVariant = Muted,
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color.White,
    surfaceContainer = Color.White, surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color(0xFFE4ECE6),
    outline = Color(0xFF7C8D82), outlineVariant = Line,
    error = Color(0xFFA6261D),
)

@Composable
fun HillviewTheme(content: @Composable () -> Unit) {
    val d = Typography()
    val serif = FontFamily.Serif
    MaterialTheme(
        colorScheme = scheme,
        shapes = Shapes(small = RoundedCornerShape(8.dp), medium = RoundedCornerShape(14.dp), large = RoundedCornerShape(20.dp)),
        typography = d.copy(
            headlineLarge = d.headlineLarge.copy(fontFamily = serif, fontWeight = FontWeight.Bold),
            headlineMedium = d.headlineMedium.copy(fontFamily = serif, fontWeight = FontWeight.Bold),
            headlineSmall = d.headlineSmall.copy(fontFamily = serif, fontWeight = FontWeight.Bold),
            titleLarge = d.titleLarge.copy(fontFamily = serif, fontWeight = FontWeight.Bold),
            titleMedium = d.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        ),
        content = content,
    )
}
