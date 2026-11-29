package com.catco.app.ui

import android.app.Activity
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.catco.app.data.AcademySettings
import com.catco.app.data.PlayerSettings
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.delay

private enum class Destination(val label: String, val english: String, val symbol: Symbol) {
    HOME("Главная", "Home", Symbol.Home),
    DICTIONARY("Словарь", "Dictionary", Symbol.Book),
    STUDY("Практика", "Practice", Symbol.Practice),
    PROGRESS("Прогресс", "Progress", Symbol.Chart),
    WORLD("Мир", "World", Symbol.Home),
    WALLET("Кошелёк", "Wallet", Symbol.Paw),
    SETTINGS("Настройки", "Settings", Symbol.Settings),
    PARENT("Родительский режим", "Parent mode", Symbol.Lock),
}

@Composable
fun CatCoApp(model: CatCoModel, worldVisible: Boolean, selectWorld: (Boolean) -> Unit) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val active = backStack?.destination?.route ?: Destination.HOME.name
    val inWorld = active == Destination.WORLD.name
    val illustratedTab = active in listOf(Destination.HOME.name, Destination.DICTIONARY.name, Destination.STUDY.name)
    val tabs = active in listOf(Destination.HOME.name, Destination.DICTIONARY.name, Destination.STUDY.name, Destination.PROGRESS.name)
    var categoriesVisible by rememberSaveable(active) { mutableStateOf(false) }
    var schoolFromParent by remember { mutableStateOf(false) }
    var afterPin by remember { mutableStateOf<(() -> Unit)?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val error = model.error
    LaunchedEffect(error) {
        if (error != null) {
            snackbar.showSnackbar(error)
            model.clearError()
        }
    }
    LaunchedEffect(inWorld) { selectWorld(inWorld) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { model.lockParent() }
    LaunchedEffect(active) {
        if (active !in listOf(Destination.SETTINGS.name, Destination.PARENT.name, Destination.DICTIONARY.name)) {
            model.lockParent()
        }
    }
    val repository = model.repository
    val words by repository.words.collectAsStateWithLifecycle(emptyList())
    val transactions by repository.transactions.collectAsStateWithLifecycle(emptyList())
    val cards by repository.cards.collectAsStateWithLifecycle(emptyList())
    val mastered by repository.masteredCount.collectAsStateWithLifecycle(0)
    val correct by repository.correctCount.collectAsStateWithLifecycle(0)
    val settings by repository.settings.collectAsStateWithLifecycle(PlayerSettings())
    val academy by repository.academySettings.collectAsStateWithLifecycle(initialValue = null)
    val policy = academy ?: AcademySettings()
    val locale = UiLanguage.entries.firstOrNull { it.name == policy.language } ?: UiLanguage.RU
    val context = LocalContext.current
    val view = LocalView.current
    val fullScreenStudy = active == Destination.STUDY.name && model.session != null
    val illustrated = illustratedTab && !categoriesVisible && !fullScreenStudy
    SideEffect {
        val window = (context as? Activity)?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightNavigationBars = !tabs || categoriesVisible || fullScreenStudy
            controller.isAppearanceLightStatusBars = !illustratedTab || categoriesVisible || fullScreenStudy
        }
    }
    val voice = remember { BritishVoice(context) }
    val audio = remember { AcademyAudio(context) }
    DisposableEffect(voice, audio) { onDispose { voice.close(); audio.stop() } }
    val activeQuestion = model.session?.current
    LaunchedEffect(active, activeQuestion) { audio.stop() }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { audio.stop() }
    val play: (String, Boolean) -> Unit = { clip, slow ->
        runCatching { audio.play(clip, slow) }.onFailure { model.report("Audio unavailable / Ошибка воспроизведения") }
    }
    val pronounce: ((String) -> Unit)? = if (settings.voice && voice.available) voice::say else null
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(cards) {
        while (true) {
            now = System.currentTimeMillis()
            delay(30_000)
        }
    }
    val due = cards.count { it.dueAt <= now }
    val balance = transactions.firstOrNull()?.balanceAfter
    val openStudy = { nav.open(Destination.STUDY) }
    val goBack: () -> Unit = { nav.popBackStack() }
    val requestUnlock: (() -> Unit) -> Unit = { done ->
        if (model.parentUnlocked) done() else afterPin = done
    }
    CompositionLocalProvider(LocalUiLanguage provides locale) {
        CatCoTheme {
            Scaffold(
                contentWindowInsets = if (illustrated) WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
                    else WindowInsets.safeDrawing,
                containerColor = when {
                    inWorld && worldVisible -> Color.Transparent
                    illustratedTab && !categoriesVisible && !fullScreenStudy -> Ink
                    else -> CanvasCream
                },
                contentColor = Ink,
                snackbarHost = { SnackbarHost(snackbar) },
                bottomBar = {
                    if (tabs && !categoriesVisible && !fullScreenStudy) {
                        Box(Modifier.fillMaxWidth().background(AtlasNav), contentAlignment = Alignment.Center) {
                            Box(Modifier.widthIn(max = 560.dp)) { BottomBar(active) { nav.open(it) } }
                        }
                    }
                },
            ) { padding ->
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
                    NavHost(
                        navController = nav,
                        startDestination = Destination.HOME.name,
                        enterTransition = {
                            if (initialState.destination.route == Destination.WORLD.name ||
                                targetState.destination.route == Destination.WORLD.name) EnterTransition.None
                            else fadeIn(tween(160))
                        },
                        exitTransition = {
                            if (initialState.destination.route == Destination.WORLD.name ||
                                targetState.destination.route == Destination.WORLD.name) ExitTransition.None
                            else fadeOut(tween(110))
                        },
                        modifier = Modifier.widthIn(max = 560.dp).fillMaxSize(),
                    ) {
                        composable(Destination.HOME.name) {
                            val zone = ZoneId.systemDefault()
                            val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
                            val start = today.atStartOfDay(zone).toInstant().toEpochMilli()
                            val end = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
                            val completed by remember(start, end, repository) { repository.attemptsBetween(start, end) }
                                .collectAsStateWithLifecycle(emptyList())
                            Dashboard(
                                balance, due, mastered, completed.size, policy.dailyGoal, model.total, openStudy,
                                openReview = {
                                    if (due > 0) model.start(Shelf.DUE, StudyMode.REVIEW, null, 20)
                                    openStudy()
                                },
                                openDictionary = { nav.open(Destination.DICTIONARY) },
                                openCards = {
                                    model.start(Shelf.GENERAL, StudyMode.FLASHCARDS, null)
                                    openStudy()
                                },
                                openProgress = { nav.open(Destination.PROGRESS) },
                                openWallet = { nav.open(Destination.WALLET) },
                                openWorld = { nav.open(Destination.WORLD) },
                                openSettings = { nav.open(Destination.SETTINGS) },
                            )
                        }
                        composable(Destination.DICTIONARY.name) {
                            DictionaryScreen(model, words, pronounce, categoriesVisible,
                                openSchool = schoolFromParent, onSchoolOpened = { schoolFromParent = false },
                                requestUnlock = requestUnlock, showCategories = { categoriesVisible = it })
                        }
                        composable(Destination.STUDY.name) {
                            StudyScreen(model, due, words, balance, policy, pronounce, play, categoriesVisible,
                                showCategories = { categoriesVisible = it },
                                openDictionary = { nav.open(Destination.DICTIONARY) })
                        }
                        composable(Destination.PROGRESS.name) {
                            ProgressScreen(model, mastered, correct, due, now,
                                review = { attempts -> model.reviewErrors(attempts); openStudy() })
                        }
                        composable(Destination.WALLET.name) { WalletScreen(transactions, balance, goBack) }
                        composable(Destination.SETTINGS.name) {
                            SettingsScreen(settings, voice.available, model::setVoice, locale, model::setLanguage,
                                openParent = {
                                    requestUnlock { nav.navigate(Destination.PARENT.name) { launchSingleTop = true } }
                                }, onBack = goBack)
                        }
                        composable(Destination.PARENT.name) {
                            ParentScreen(model, policy, words.count { it.school },
                                openSchool = { schoolFromParent = true; nav.open(Destination.DICTIONARY) },
                                openProgress = { nav.open(Destination.PROGRESS) }, requestUnlock = requestUnlock, onBack = goBack)
                        }
                        composable(Destination.WORLD.name) { WorldScreen(goBack) }
                    }
                }
                afterPin?.let { onGranted ->
                    if (academy != null) ParentPinDialog(model, creating = policy.pinHash == null,
                        onDismiss = { afterPin = null }, onGranted = {
                            afterPin = null
                            onGranted()
                        })
                }
            }
        }
    }
}

private fun NavHostController.open(destination: Destination) {
    navigate(destination.name) {
        popUpTo(Destination.HOME.name) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun BottomBar(active: String, select: (Destination) -> Unit) {
    val destinations = listOf(Destination.HOME, Destination.DICTIONARY, Destination.STUDY, Destination.PROGRESS)
    Column(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(AtlasNav, Ink)))
        .navigationBarsPadding()) {
        ConceptArt(AtlasCuts.navOrnament, Modifier.fillMaxWidth().height(11.dp))
        Row(
            Modifier.fillMaxWidth().selectableGroup().padding(horizontal = 14.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            destinations.forEach { tab ->
                val selected = active == tab.name
                val shape = RoundedCornerShape(19.dp)
                val selectedBackground = if (selected) Modifier.background(ruby, shape)
                    .border(1.dp, Color(0xFFD98669), shape) else Modifier
                Column(
                    Modifier.weight(1f).heightIn(min = 49.dp).clip(shape).then(selectedBackground)
                        .selectable(selected, role = Role.Tab) { select(tab) }.padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                ) {
                    ToyIcon(tab.symbol, null, Modifier.size(22.dp), Paper)
                    Text(ui(tab.label, tab.english, tab.english), color = Paper, style = MaterialTheme.typography.labelMedium,
                        textAlign = TextAlign.Center, maxLines = 2)
                }
            }
        }
    }
}

@Composable
private fun Dashboard(
    balance: Int?,
    due: Int,
    mastered: Int,
    completed: Int,
    goal: Int,
    total: Int?,
    openStudy: () -> Unit,
    openReview: () -> Unit,
    openDictionary: () -> Unit,
    openCards: () -> Unit,
    openProgress: () -> Unit,
    openWallet: () -> Unit,
    openWorld: () -> Unit,
    openSettings: () -> Unit,
) {
    val progress = (completed.toFloat() / goal).coerceIn(0f, 1f)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val gap = ((maxHeight - maxWidth * 1.42f) / 6).coerceIn(7.dp, 23.dp)
        LazyColumn(
            Modifier.fillMaxSize().background(atlasBackground),
            contentPadding = PaddingValues(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            item { ConceptHomeHero(balance, openWorld, openSettings, openWallet) }
            item {
                Row(Modifier.padding(horizontal = 12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    ConceptTile(Modifier.weight(1f), radius = 12, onClick = openProgress) {
                        Row(Modifier.heightIn(min = 42.dp).padding(horizontal = 4.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            ConceptArt(AtlasCuts.homeCalendar, Modifier.size(31.dp))
                            Column {
                                Text(ui("Сегодня", "Today"), style = MaterialTheme.typography.labelMedium)
                                Text(ui("$completed заданий", "$completed tasks"), style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                    ConceptTile(Modifier.weight(1.6f), radius = 12, onClick = openProgress) {
                        Column(Modifier.fillMaxWidth().heightIn(min = 42.dp).padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(ui("Учебная цель", "Study goal"), style = MaterialTheme.typography.labelMedium)
                                Text("${(progress * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                            }
                            Row(Modifier.fillMaxWidth().semantics {
                                contentDescription = "$completed / $goal"
                            }, horizontalArrangement = Arrangement.SpaceBetween) {
                                repeat(12) { index ->
                                    ToyIcon(Symbol.Paw, null, Modifier.size(10.dp),
                                        if (index < (progress * 12).toInt()) Coral else Color(0xFFC29575))
                                }
                            }
                        }
                    }
                }
            }
            item {
                IllustratedTile(AtlasCuts.homeReview, Modifier.padding(horizontal = 10.dp), onClick = openReview) {
                    Row(Modifier.fillMaxWidth().align(Alignment.Center).padding(start = maxWidth * .23f, end = 6.dp, top = 5.dp, bottom = 5.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(ui("Интервальное повторение", "Spaced review"), style = MaterialTheme.typography.titleLarge,
                                fontSize = 14.sp, lineHeight = 15.sp)
                            Text(ui("К повторению: $due", "$due due"), style = MaterialTheme.typography.labelMedium)
                        }
                        val shape = RoundedCornerShape(22.dp)
                        Row(Modifier.background(ruby, shape).border(1.dp, Color(0xFFFFD8AF), shape)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(if (due > 0) ui("Повторить", "Review") else ui("Практика", "Practice"),
                                color = Paper, style = MaterialTheme.typography.labelMedium)
                            ToyIcon(Symbol.Forward, null, Modifier.size(11.dp), Paper)
                        }
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ConceptTile(Modifier.weight(1.28f).heightIn(min = 66.dp), onClick = openStudy) {
                        Row(Modifier.fillMaxWidth().align(Alignment.Center).padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(ui("Ежедневная цель", "Daily goal"), style = MaterialTheme.typography.titleLarge,
                                    fontSize = 14.sp, lineHeight = 16.sp)
                                Text(ui("$completed из $goal заданий", "$completed of $goal tasks"),
                                    style = MaterialTheme.typography.labelMedium)
                            }
                            ConceptArt(AtlasCuts.homeMission, Modifier.size(34.dp, 36.dp))
                        }
                    }
                    ConceptTile(Modifier.weight(1f).heightIn(min = 66.dp), color = Plum, onClick = openProgress) {
                        Row(Modifier.align(Alignment.CenterStart).padding(horizontal = 4.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            ConceptArt(AtlasCuts.homeTrophy, Modifier.size(36.dp, 38.dp))
                            Column {
                                Text(ui("Прогресс", "Progress"), color = Paper, style = MaterialTheme.typography.labelMedium)
                                Text(ui("$mastered освоено", "$mastered mastered"), color = Paper,
                                    style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    HomeShortcut(ui("Словарь", "Dictionary", "Dictionary"), total?.toString(),
                        AtlasCuts.homeShortcuts[0], Modifier.weight(1f), openDictionary)
                    HomeShortcut(ui("Карточки", "Cards", "Cards"), null,
                        AtlasCuts.homeShortcuts[1], Modifier.weight(1f), openCards)
                    HomeShortcut(ui("Практика", "Practice", "Practice"), null,
                        AtlasCuts.homeShortcuts[2], Modifier.weight(1f), openStudy)
                    HomeShortcut(ui("Кошелёк", "Wallet", "Wallet"), balance?.let { "$it CC" },
                        AtlasCuts.homeShortcuts[3], Modifier.weight(1f), openWallet)
                }
            }
        }
    }
}

@Composable
private fun ConceptHomeHero(balance: Int?, openWorld: () -> Unit, openSettings: () -> Unit, openWallet: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(AtlasCuts.home.aspect)) {
        val unit = maxWidth / AtlasCuts.home.width
        ConceptArt(AtlasCuts.home, Modifier.fillMaxSize())
        Row(Modifier.align(Alignment.TopEnd).padding(top = 16.dp, end = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            HeroBadge(ui("Мир", "World"), openWorld, Symbol.Home)
            HeroBadge(ui("Настройки", "Settings"), openSettings, Symbol.Settings, iconOnly = true)
        }
        Box(Modifier.align(Alignment.TopEnd).padding(top = 55.dp, end = 9.dp)) {
            HeroBadge("${balance ?: "…"} CC", openWallet, coin = true)
        }
        Text(ui("Готовы к уроку?", "Ready to study?", "Ready to study?"),
            Modifier.offset(x = unit * 150, y = unit * 69).width(unit * 76),
            style = MaterialTheme.typography.labelMedium,
            fontSize = (unit.value * 10).coerceAtMost(15f).sp, lineHeight = (unit.value * 11).coerceAtMost(16f).sp,
            textAlign = TextAlign.Center, maxLines = 3)
    }
}

@Composable
private fun HeroBadge(
    title: String,
    onClick: () -> Unit,
    symbol: Symbol? = null,
    iconOnly: Boolean = false,
    coin: Boolean = false,
) {
    val shape = RoundedCornerShape(19.dp)
    Box(Modifier.heightIn(min = 44.dp).widthIn(min = 44.dp).clip(shape).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center) {
        Row(Modifier.background(Brush.verticalGradient(listOf(Color(0xFF80534D), Plum)), shape)
            .border(1.dp, AtlasGold, shape).padding(horizontal = 7.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (coin) ConceptArt(AtlasCuts.homeCoin, Modifier.size(19.dp))
            if (symbol != null) ToyIcon(symbol, title.takeIf { iconOnly }, Modifier.size(15.dp), AtlasPaper)
            if (!iconOnly) Text(title, color = Paper, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun HomeShortcut(title: String, subtitle: String?, art: ConceptCrop, modifier: Modifier, open: () -> Unit) {
    ConceptTile(modifier, radius = 15, onClick = open) {
        Column(Modifier.fillMaxWidth().heightIn(min = 73.dp).padding(3.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)) {
            ConceptArt(art, Modifier.size(49.dp, 36.dp), fit = true)
            Text(title, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center)
            Text(subtitle.orEmpty(), color = Muted, style = MaterialTheme.typography.labelMedium,
                fontSize = 10.sp, lineHeight = 11.sp, maxLines = 1)
        }
    }
}

@Composable
private fun WorldScreen(onExit: () -> Unit) {
    LazyColumn(contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { PageTitle(ui("Кошачий мир", "Cat world"), onExit) }
        item {
            Panel {
                ToyIcon(Symbol.Home, null, Modifier.size(40.dp), Plum)
                Text(ui("Мир в разработке", "World under development"), style = MaterialTheme.typography.headlineMedium)
                ToyButton(ui("На главную", "Back to home"), onExit, arrow = true)
            }
        }
    }
}

val ScreenPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
