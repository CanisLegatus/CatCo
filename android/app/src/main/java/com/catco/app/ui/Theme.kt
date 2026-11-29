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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val CanvasCream = Color(0xFFFAE8D3)
val Plum = Color(0xFF44132F)
val Ink = Color(0xFF321127)
val Muted = Color(0xFF63424E)
val Paper = Color(0xFFFFF2DE)
val Line = Color(0xFFD4B08B)
val Sage = Color(0xFFE2EDCB)
val Peach = Color(0xFFFBE0DF)
val Lilac = Color(0xFFEEC9D9)
val Coral = Color(0xFFB73436)
val Brass = Color(0xFFD89B4C)

private val scheme = lightColorScheme(
    primary = Coral,
    onPrimary = Paper,
    primaryContainer = Lilac,
    onPrimaryContainer = Ink,
    secondary = Color(0xFF315623),
    secondaryContainer = Sage,
    onSecondaryContainer = Ink,
    background = CanvasCream,
    surface = Paper,
    surfaceVariant = Peach,
    onSurface = Ink,
    onSurfaceVariant = Muted,
    onBackground = Ink,
    outline = Color(0xFF744B25),
    outlineVariant = Line,
    error = Color(0xFF8A2635),
    errorContainer = Peach,
)

private fun typeStyle(size: Int, height: Int, weight: FontWeight = FontWeight.Normal, serif: Boolean = false) =
    TextStyle(fontFamily = if (serif) FontFamily.Serif else FontFamily.SansSerif,
        fontSize = size.sp, lineHeight = height.sp, fontWeight = weight)

private val type = Typography(
    displayMedium = typeStyle(44, 48, FontWeight.Bold, serif = true),
    headlineLarge = typeStyle(30, 36, FontWeight.Bold, serif = true),
    headlineMedium = typeStyle(26, 32, FontWeight.Bold, serif = true),
    titleLarge = typeStyle(21, 27, FontWeight.Bold, serif = true),
    titleMedium = typeStyle(17, 23, FontWeight.SemiBold),
    bodyLarge = typeStyle(17, 23),
    bodyMedium = typeStyle(16, 22),
    bodySmall = typeStyle(14, 19),
    labelLarge = typeStyle(15, 20, FontWeight.SemiBold),
    labelMedium = typeStyle(12, 16, FontWeight.SemiBold),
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
    val depth by animateDpAsState(if (pressed) 0.dp else 2.dp, label = "tile depth")
    val action = if (onClick == null) Modifier else Modifier.clickable(
        interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick,
    )
    Box(
        modifier.shadow(2.dp, shape).clip(shape)
            .background(if (enabled) base else Line).then(action)
            .padding(top = 2.dp - depth, bottom = depth),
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
    RaisedTile(Modifier.fillMaxWidth(), color = Coral, base = Color(0xFF7E1F2C), radius = 22,
        enabled = enabled, onClick = onClick) {
        Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Text(text, color = if (enabled) Paper else Muted, textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f, fill = false))
            if (arrow) ToyIcon(Symbol.Forward, null, Modifier.padding(start = 8.dp).size(22.dp), Paper)
        }
    }
}

@Composable
fun PageTitle(text: String, onBack: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().heightIn(min = 50.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) ToyIconButton(Symbol.Back, ui("Назад", "Back"), onBack)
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
fun AtlasHeader(resource: Int, title: String, height: Int, onBack: (() -> Unit)? = null) {
    val shape = RoundedCornerShape(20.dp)
    Box(Modifier.fillMaxWidth().height(height.dp).clip(shape).border(1.dp, Brass, shape)) {
        Image(painterResource(resource), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
            0f to Color.Transparent, 0.57f to Color.Transparent, 1f to Ink.copy(alpha = .95f))))
        if (onBack != null) Box(Modifier.align(Alignment.TopStart).padding(8.dp)) {
            ToyIconButton(Symbol.Back, ui("Назад", "Back"), onBack, accent = true)
        }
        Text(title, Modifier.align(Alignment.BottomCenter).padding(horizontal = 16.dp, vertical = 10.dp),
            style = MaterialTheme.typography.headlineLarge, color = Paper, textAlign = TextAlign.Center, maxLines = 2)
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
    Lock("M6,10 H18 V21 H6 Z M8,10 V7 A4,4 0 0,1 16,7 V10 M12,14 V17"),
    Star("M12,2 L15,9 L22,9 L17,14 L19,21 L12,17 L5,21 L7,14 L2,9 L9,9 Z"),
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
