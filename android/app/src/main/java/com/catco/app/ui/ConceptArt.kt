package com.catco.app.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catco.app.R

internal data class ConceptCrop(val resource: Int, val width: Int, val height: Int) {
    val aspect get() = width.toFloat() / height
}

internal data class AtlasHeader(
    val art: ConceptCrop,
    val plaqueX: Int,
    val plaqueY: Int,
    val plaqueWidth: Int,
    val titleSize: Int,
)

internal object AtlasCuts {
    val home = ConceptCrop(R.drawable.atlas_home_scene, 333, 187)
    val homeReview = ConceptCrop(R.drawable.atlas_home_review, 313, 56)
    val homeCalendar = ConceptCrop(R.drawable.atlas_home_calendar, 32, 31)
    val homeTrophy = ConceptCrop(R.drawable.atlas_home_trophy, 43, 46)
    val homeMission = ConceptCrop(R.drawable.atlas_home_mission, 44, 45)
    val homeCoin = ConceptCrop(R.drawable.atlas_coin, 18, 18)
    val homeShortcuts = listOf(
        ConceptCrop(R.drawable.atlas_home_dictionary, 52, 37),
        ConceptCrop(R.drawable.atlas_home_cards, 54, 38),
        ConceptCrop(R.drawable.atlas_home_practice, 50, 38),
        homeCoin,
    )
    val navOrnament = ConceptCrop(R.drawable.atlas_nav_ornament, 281, 10)
    val library = AtlasHeader(ConceptCrop(R.drawable.atlas_library_scene, 281, 115), 84, 87, 113, 21)
    val words = AtlasHeader(ConceptCrop(R.drawable.atlas_words_scene, 281, 103), 82, 79, 117, 15)
    val school = AtlasHeader(ConceptCrop(R.drawable.atlas_school_scene, 281, 160), 52, 128, 177, 17)
    val personal = AtlasHeader(ConceptCrop(R.drawable.atlas_personal_scene, 306, 76), 158, 24, 102, 15)
    val practice = AtlasHeader(ConceptCrop(R.drawable.atlas_practice_scene, 281, 154), 86, 122, 109, 20)
    val shelfCovers = listOf(
        ConceptCrop(R.drawable.atlas_cover_general, 265, 83),
        ConceptCrop(R.drawable.atlas_cover_school, 265, 79),
        ConceptCrop(R.drawable.atlas_cover_personal, 266, 84),
    )
    val add = ConceptCrop(R.drawable.atlas_add_icon, 32, 24)
    val import = ConceptCrop(R.drawable.atlas_import_icon, 30, 22)
    val schoolEmpty = ConceptCrop(R.drawable.atlas_school_empty, 226, 124)
    val personalVoice = ConceptCrop(R.drawable.atlas_speaker, 33, 35)
    val personalStar = ConceptCrop(R.drawable.atlas_bookmark, 34, 35)
    val wordArt = listOf(
        R.drawable.atlas_word_abandon, R.drawable.atlas_word_ability, R.drawable.atlas_word_absent,
        R.drawable.atlas_word_accept, R.drawable.atlas_word_accident, R.drawable.atlas_word_adventure,
        R.drawable.atlas_word_answer, R.drawable.atlas_word_autumn, R.drawable.atlas_word_bookcase,
        R.drawable.atlas_word_brave,
    ).map { ConceptCrop(it, 35, 23) }
    val practiceReview = ConceptCrop(R.drawable.atlas_practice_review, 268, 109)
    val practiceModes = listOf(
        ConceptCrop(R.drawable.atlas_practice_cards, 267, 49),
        ConceptCrop(R.drawable.atlas_practice_en_ru, 267, 45),
        ConceptCrop(R.drawable.atlas_practice_ru_en, 267, 43),
        ConceptCrop(R.drawable.atlas_practice_spelling, 267, 43),
    )
}

internal val Wood = Color(0xFF592631)
internal val AtlasPaper = Color(0xFFFFE7C5)
internal val AtlasGold = Color(0xFFE5A557)
internal val AtlasNav = Color(0xFF511735)
internal val atlasBackground = Brush.verticalGradient(
    0f to Ink, .28f to Wood, .68f to Color(0xFF793A4A), .88f to Color(0xFFAC655B), 1f to Color(0xFFE4A986)
)

@Composable
internal fun ConceptArt(art: ConceptCrop, modifier: Modifier, fit: Boolean = false) {
    Image(painterResource(art.resource), null, modifier, contentScale = if (fit) ContentScale.Fit else ContentScale.FillBounds)
}

@Composable
internal fun ConceptHeader(
    header: AtlasHeader,
    title: String,
    onBack: (() -> Unit)? = null,
) {
    BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(header.art.aspect)) {
        val unit = maxWidth / header.art.width
        ConceptArt(header.art, Modifier.fillMaxSize())
        AtlasInscription(
            title, unit * header.plaqueWidth, (unit.value * header.titleSize).coerceAtMost(36f),
            Modifier.offset(unit * header.plaqueX, unit * header.plaqueY).semantics { heading() },
            align = TextAlign.Center,
        )
        if (onBack != null) {
            val bakedArrow = header == AtlasCuts.words
            val label = ui("Назад", "Back")
            Box(
                Modifier.align(Alignment.BottomStart).padding(start = 4.dp)
                    .size(46.dp).clip(CircleShape)
                    .semantics { contentDescription = label }
                    .clickable(role = Role.Button, onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                if (!bakedArrow) {
                    Box(Modifier.size(29.dp).background(AtlasPaper, CircleShape)
                        .border(1.dp, AtlasGold, CircleShape), contentAlignment = Alignment.Center) {
                        ToyIcon(Symbol.Back, null, Modifier.size(15.dp), Ink)
                    }
                }
            }
        }
    }
}

@Composable
internal fun AtlasInscription(
    text: String,
    width: Dp,
    preferredSize: Float,
    modifier: Modifier = Modifier,
    align: TextAlign = TextAlign.Start,
) {
    val style = MaterialTheme.typography.titleLarge
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val measured = measurer.measure(text, style.copy(fontSize = preferredSize.sp), maxLines = 1, softWrap = false)
    val available = with(density) { width.toPx() }
    val fit = (available / measured.size.width.coerceAtLeast(1)).coerceAtMost(1f)
    val size = (preferredSize * fit).sp
    Text(text, modifier.width(width), color = Ink, style = style, fontSize = size,
        lineHeight = size * 1.08f, maxLines = 1, softWrap = false, textAlign = align)
}

@Composable
private fun Modifier.pressable(onClick: (() -> Unit)?, enabled: Boolean = true): Modifier {
    if (onClick == null) return this
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.978f else 1f, label = "Atlas button press")
    return clickable(interactionSource = interactions, indication = LocalIndication.current, enabled = enabled,
        role = Role.Button, onClick = onClick)
        .graphicsLayer { scaleX = scale; scaleY = scale; alpha = if (pressed) .88f else 1f }
}

@Composable
internal fun ConceptTile(
    modifier: Modifier = Modifier,
    color: Color = AtlasPaper,
    radius: Int = 15,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(radius.dp)
    val dark = color == Plum
    Box(
        modifier.shadow(4.dp, shape).clip(shape).pressable(onClick)
            .background(
                if (dark) Brush.verticalGradient(listOf(Color(0xFF8E5058), Plum, Ink))
                else Brush.linearGradient(listOf(Color(0xFFFFF7DD), color, Color(0xFFEAB184)))
            )
            .border(1.dp, if (dark) Color(0xFFBF7A6E) else Color(0xFFFFEBCB), shape)
            .padding(2.dp).border(1.dp, if (dark) Color(0xFF965863) else AtlasGold.copy(alpha = .6f),
                RoundedCornerShape((radius - 2).dp)),
        content = content,
    )
}

@Composable
internal fun IllustratedTile(
    art: ConceptCrop,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxWithConstraintsScope.() -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val scope = this
        Box(Modifier.fillMaxWidth().heightIn(min = maxWidth / art.aspect)
            .clip(RoundedCornerShape(13.dp)).pressable(onClick)) {
            ConceptArt(art, Modifier.matchParentSize())
            scope.content()
        }
    }
}

internal val ruby = Brush.verticalGradient(listOf(Color(0xFFEB8873), Color(0xFFC7433B), Color(0xFF9F3035)))

@Composable
internal fun ConceptAction(
    text: String,
    modifier: Modifier = Modifier,
    art: ConceptCrop? = null,
    primary: Boolean = false,
    enabled: Boolean = true,
    arrow: Boolean = false,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(24.dp)
    val fill = when {
        !enabled -> Brush.verticalGradient(listOf(Color(0xFFF0DEC7), Color(0xFFD9BBA1)))
        primary -> ruby
        else -> Brush.verticalGradient(listOf(Color(0xFFFFF5E0), Color(0xFFF0BB8A)))
    }
    Row(
        modifier.heightIn(min = 44.dp).shadow(3.dp, shape).clip(shape).pressable(onClick, enabled)
            .background(fill).border(1.dp, Color(0xFFFFE3BF), shape)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
    ) {
        art?.let { ConceptArt(it, Modifier.size(24.dp, 20.dp)) }
        Text(text, color = if (primary && enabled) Paper else Ink,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp), textAlign = TextAlign.Center)
        if (arrow) ToyIcon(Symbol.Forward, null, Modifier.size(13.dp), if (enabled) Paper else Ink)
    }
}

@Composable
internal fun AtlasSegment(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier.heightIn(min = 44.dp).clip(shape)
            .then(if (selected) Modifier.background(ruby).border(1.dp, Color(0xFFFFE3BF), shape) else Modifier)
            .selectable(selected, role = Role.Tab, onClick = onClick).padding(horizontal = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = if (selected) Paper else Ink, style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center)
    }
}

@Composable
internal fun ConceptPracticeRow(title: String, art: ConceptCrop, onClick: () -> Unit) {
    IllustratedTile(art, onClick = onClick) {
        AtlasInscription(title, maxWidth * .57f, 17f,
            Modifier.align(Alignment.CenterStart).offset(x = maxWidth * .29f))
    }
}
