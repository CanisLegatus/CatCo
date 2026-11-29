package com.catco.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val CanvasCream = Color(0xFFFBF6EF)
val Plum = Color(0xFF582D46)
val Sage = Color(0xFFE3E8D9)
val Peach = Color(0xFFF7DFCD)
val Ink = Color(0xFF332621)
val Paper = Color(0xFFFFFBF7)
val Line = Color(0xFFE5D8CB)

private val scheme = lightColorScheme(
    primary = Plum,
    onPrimary = Color.White,
    primaryContainer = Peach,
    onPrimaryContainer = Ink,
    secondary = Color(0xFF456044),
    secondaryContainer = Sage,
    onSecondaryContainer = Ink,
    background = CanvasCream,
    surface = Paper,
    surfaceVariant = Peach,
    onSurface = Ink,
    onBackground = Ink,
    outlineVariant = Line,
)

private val type = Typography(
    displayMedium = TextStyle(fontFamily = FontFamily.Serif, fontSize = 46.sp, lineHeight = 50.sp),
    headlineLarge = TextStyle(fontFamily = FontFamily.Serif, fontSize = 31.sp, lineHeight = 36.sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.Serif, fontSize = 26.sp, lineHeight = 31.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
)

@Composable
fun CatCoTheme(content: @Composable () -> Unit) = MaterialTheme(
    colorScheme = scheme, typography = type, content = content,
)
