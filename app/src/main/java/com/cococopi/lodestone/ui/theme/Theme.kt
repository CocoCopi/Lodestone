package com.cococopi.lodestone.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.cococopi.lodestone.R

val Basalt = Color(0xFF08070A)
val BasaltRaised = Color(0xFF0E0C12)
val BasaltDeep = Color(0xFF050408)
val Field = Color(0xFF151219)
val Line = Color(0xFF2B2531)
val Copper = Color(0xFFE2874A)
val CopperBright = Color(0xFFFFB27A)
val Ember = Color(0xFFF4C45E)
val Sage = Color(0xFF7CD3A7)
val Rust = Color(0xFFE2584A)
val Ash = Color(0xFF9C919F)
val Parchment = Color(0xFFF3EDE4)

val SpaceGrotesk = FontFamily(
    Font(R.font.space_grotesk_400, FontWeight.Normal),
    Font(R.font.space_grotesk_500, FontWeight.Medium),
    Font(R.font.space_grotesk_700, FontWeight.Bold)
)

val JetBrainsMono = FontFamily(
    Font(R.font.jetbrains_mono_400, FontWeight.Normal),
    Font(R.font.jetbrains_mono_700, FontWeight.Bold)
)

private val LodestoneType = Typography(
    displayLarge = TextStyle(
        fontFamily = SpaceGrotesk,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.8).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = SpaceGrotesk,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.4).sp
    ),
    titleLarge = TextStyle(
        fontFamily = SpaceGrotesk,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = SpaceGrotesk,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = SpaceGrotesk,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = JetBrainsMono,
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        letterSpacing = 1.4.sp
    ),
    labelSmall = TextStyle(
        fontFamily = JetBrainsMono,
        fontWeight = FontWeight.Normal,
        fontSize = 8.5.sp,
        letterSpacing = 1.2.sp
    )
)

@Composable
fun LodestoneTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Copper,
            onPrimary = Basalt,
            secondary = Ember,
            background = Basalt,
            onBackground = Parchment,
            surface = BasaltRaised,
            onSurface = Parchment,
            surfaceVariant = Field,
            onSurfaceVariant = Ash,
            outline = Line,
            error = Rust
        ),
        typography = LodestoneType,
        content = content
    )
}
