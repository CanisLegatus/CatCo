package com.catco.app.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catco.app.R

val CanvasCream = Color(0xFFFFF1DF)
val Plum = Color(0xFF5C2355)
val Ink = Color(0xFF3D103B)
val Muted = Color(0xFF705E63)
val Paper = Color(0xFFFFF8EA)
val Line = Color(0xFFE8CFB6)
val Sage = Color(0xFFBDEBD0)
val Peach = Color(0xFFFFCEC0)
val Lilac = Color(0xFFE5BCF5)
val Coral = Color(0xFFFF7160)
val Blue = Color(0xFF3C82D0)

private val scheme = lightColorScheme(
    primary = Plum,
    onPrimary = Paper,
    primaryContainer = Lilac,
    onPrimaryContainer = Ink,
    secondary = Color(0xFF346345),
    secondaryContainer = Sage,
    onSecondaryContainer = Ink,
    background = CanvasCream,
    surface = Paper,
    surfaceVariant = Peach,
    onSurface = Ink,
    onSurfaceVariant = Muted,
    onBackground = Ink,
    outlineVariant = Line,
)

@OptIn(ExperimentalTextApi::class)
private val nunito = FontFamily(
    Font(R.font.nunito, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(R.font.nunito, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(R.font.nunito, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
    Font(R.font.nunito, FontWeight.ExtraBold, variationSettings = FontVariation.Settings(FontVariation.weight(800))),
    Font(R.font.nunito, FontWeight.Black, variationSettings = FontVariation.Settings(FontVariation.weight(900))),
)

private fun rounded(size: Int, height: Int, weight: FontWeight = FontWeight.SemiBold) =
    TextStyle(fontFamily = nunito, fontSize = size.sp, lineHeight = height.sp, fontWeight = weight)

private val type = Typography(
    displayMedium = rounded(44, 45, FontWeight.Black),
    headlineLarge = rounded(34, 36, FontWeight.Black),
    headlineMedium = rounded(26, 29, FontWeight.Black),
    titleLarge = rounded(22, 25, FontWeight.ExtraBold),
    titleMedium = rounded(17, 21, FontWeight.ExtraBold),
    bodyLarge = rounded(17, 23),
    bodyMedium = rounded(15, 19),
    bodySmall = rounded(13, 17),
    labelLarge = rounded(15, 19, FontWeight.ExtraBold),
    labelMedium = rounded(12, 15, FontWeight.ExtraBold),
)

@Composable
fun CatCoTheme(content: @Composable () -> Unit) = MaterialTheme(
    colorScheme = scheme, typography = type, content = content,
)

@Composable
fun RaisedTile(
    modifier: Modifier = Modifier,
    color: Color = Paper,
    base: Color = Line,
    highlight: Color = Color.White.copy(alpha = 0.62f),
    radius: Int = 21,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(radius.dp)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val depth by animateDpAsState(if (pressed) 1.dp else 5.dp, label = "tile depth")
    val action = if (onClick == null) Modifier else Modifier.clickable(
        interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick,
    )
    Box(
        modifier.shadow(4.dp, shape).clip(shape)
            .background(if (enabled) base else Line).then(action)
            .padding(top = 5.dp - depth, bottom = depth),
        propagateMinConstraints = true,
    ) {
        Box(
            Modifier.fillMaxWidth().clip(shape)
                .background(Brush.verticalGradient(listOf(
                    if (enabled) color else Paper,
                    if (enabled) color.copy(alpha = 0.84f) else Paper,
                )))
                .border(1.dp, highlight, shape),
            content = content,
        )
    }
}

@Composable
fun Panel(color: Color = Paper, body: @Composable ColumnScope.() -> Unit) {
    RaisedTile(Modifier.fillMaxWidth(), color = color) {
        Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
            content = body)
    }
}

@Composable
fun ToyButton(text: String, onClick: () -> Unit, enabled: Boolean = true, arrow: Boolean = false) {
    RaisedTile(Modifier.fillMaxWidth(), color = Coral, base = Color(0xFFB63B34), radius = 25,
        enabled = enabled, onClick = onClick) {
        Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Text(text, color = if (enabled) Ink else Muted, textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f, fill = false))
            if (arrow) ToyIcon(Symbol.Forward, null, Modifier.padding(start = 8.dp).size(22.dp), Ink)
        }
    }
}

@Composable
fun PageTitle(text: String, onBack: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().heightIn(min = 50.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) ToyIconButton(Symbol.Back, "Назад", onBack)
        Text(text, color = Ink, style = MaterialTheme.typography.headlineLarge, modifier = Modifier.weight(1f))
    }
}

@Composable
fun ToyIconButton(symbol: Symbol, label: String, onClick: () -> Unit, accent: Boolean = false) {
    RaisedTile(Modifier.size(48.dp), color = if (accent) Plum else Paper,
        base = if (accent) Ink else Line, radius = 15, onClick = onClick) {
        ToyIcon(symbol, label, Modifier.align(Alignment.Center).size(24.dp), if (accent) Paper else Ink)
    }
}

@Composable
fun Art(resource: Int, modifier: Modifier = Modifier) {
    Image(painterResource(resource), contentDescription = null, modifier = modifier)
}

@Composable
fun CornerAccent(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        drawPath(Path().apply {
            moveTo(0f, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width, size.height)
            cubicTo(size.width * 0.64f, size.height, size.width * 0.63f, size.height * 0.65f,
                size.width * 0.39f, size.height * 0.54f)
            cubicTo(size.width * 0.16f, size.height * 0.44f, size.width * 0.07f, size.height * 0.25f, 0f, 0f)
            close()
        }, color)
    }
}

enum class Symbol(val path: String) {
    Home("M3,10 L12,3 L21,10 M5,9 V21 H10 V15 H14 V21 H19 V9"),
    Book("M12,6 C9,3 5,3 2.5,4.5 V18 C6,16.5 9,17 12,20 C15,17 18,16.5 21.5,18 V4.5 C18,3 15,3 12,6 Z M12,6 V20"),
    Practice("M7,6 H17 C20,6 22,12 22,16 C22,19 19,20 17,16 H7 C5,20 2,19 2,16 C2,12 4,6 7,6 Z M7,9 V14 M4.5,11.5 H9.5 M16,10 L16.1,10 M19,13 L19.1,13"),
    Chart("M4,20 V13 H7 V20 Z M10.5,20 V8 H13.5 V20 Z M17,20 V3 H20 V20 Z"),
    Settings("M10,2.5 H14 L15,5.5 L18,6 L20.5,9 L19.4,12 L20.5,15 L18,18 L15,18.5 L14,21.5 H10 L9,18.5 L6,18 L3.5,15 L4.6,12 L3.5,9 L6,6 L9,5.5 Z M15,12 A3,3 0 1,1 9,12 A3,3 0 1,1 15,12"),
    Search("M16,10 A6,6 0 1,1 4,10 A6,6 0 1,1 16,10 M14.5,14.5 L20,20"),
    Speaker("M3,9 H7 L12,5 V19 L7,15 H3 Z M15,9 Q18,12 15,15 M18,6 Q24,12 18,18"),
    Back("M20,12 H4 M4,12 L11,5 M4,12 L11,19"),
    Forward("M4,12 H20 M20,12 L13,5 M20,12 L13,19"),
    Chevron("M9,5 L16,12 L9,19"),
    Repeat("M4,9 A8,8 0 0,1 19,7 L20,9 M20,4 V9 H15 M20,15 A8,8 0 0,1 5,17 L4,15 M4,20 V15 H9"),
    Download("M12,3 V16 M7,11 L12,16 L17,11 M4,16 V21 H20 V16"),
    Info("M22,12 A10,10 0 1,1 2,12 A10,10 0 1,1 22,12 M12,11 V17 M12,7 L12.1,7"),
    Shield("M12,2 L21,6 V12 C21,17 16,21 12,22 C8,21 3,17 3,12 V6 Z M8,12 L11,15 L17,9"),
    Paw("M7,12 C7,10 8,9 9,9 C10,9 11,10 11,12 M13,12 C13,10 14,9 15,9 C16,9 17,10 17,12 M3,14 C3,12 4,11 5,11 M21,14 C21,12 20,11 19,11 M12,13 C10,13 9,15 7,17 C5,20 8,22 12,20 C16,22 19,20 17,17 C15,15 14,13 12,13 Z"),
}

@Composable
fun ToyIcon(symbol: Symbol, label: String?, modifier: Modifier, color: Color) {
    val path = remember(symbol) { PathParser().parsePathString(symbol.path).toPath() }
    val iconModifier = if (label == null) modifier else modifier.semantics { contentDescription = label }
    Canvas(iconModifier) {
        scale(size.width / 24f, size.height / 24f, pivot = androidx.compose.ui.geometry.Offset.Zero) {
            drawPath(path, color, style = Stroke(width = 2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}
