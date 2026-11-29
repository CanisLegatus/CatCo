package com.catco.app.ui

import android.app.Activity
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.catco.app.R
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
    SideEffect {
        val window = (context as? Activity)?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightNavigationBars = !tabs || categoriesVisible || fullScreenStudy
            controller.isAppearanceLightStatusBars = true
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
                containerColor = if (inWorld && worldVisible) Color.Transparent else CanvasCream,
                contentColor = Ink,
                snackbarHost = { SnackbarHost(snackbar) },
                bottomBar = {
                    if (tabs && !categoriesVisible && !fullScreenStudy) BottomBar(active) { nav.open(it) }
                },
            ) { padding ->
                NavHost(
                    navController = nav,
                    startDestination = Destination.HOME.name,
                    enterTransition = { EnterTransition.None },
                    exitTransition = { ExitTransition.None },
                    modifier = Modifier.fillMaxSize().padding(padding),
                ) {
                    composable(Destination.HOME.name) {
                        val zone = ZoneId.systemDefault()
                        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
                        val start = today.atStartOfDay(zone).toInstant().toEpochMilli()
                        val end = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
                        val completed by remember(start, end, repository) { repository.attemptsBetween(start, end) }
                            .collectAsStateWithLifecycle(emptyList())
                        Dashboard(
                            balance, due, mastered, completed.size, policy.dailyGoal, openStudy,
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
    val shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    Box(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Plum, Ink)), shape)
        .navigationBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().selectableGroup().padding(horizontal = 7.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            listOf(Destination.HOME, Destination.DICTIONARY, Destination.STUDY, Destination.PROGRESS).forEach { tab ->
                val selected = active == tab.name || tab == Destination.HOME &&
                    active in listOf(Destination.WORLD.name, Destination.SETTINGS.name)
                val tabShape = RoundedCornerShape(17.dp)
                val selectedBackground = if (selected) Modifier.background(
                    Brush.verticalGradient(listOf(Color(0xFFB73436), Coral, Color(0xFF962630))), tabShape,
                ) else Modifier
                val tint = Paper
                Column(
                    Modifier.weight(1f).heightIn(min = 54.dp).clip(tabShape).then(selectedBackground)
                        .selectable(selected, role = Role.Tab) { select(tab) }.padding(vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                ) {
                    ToyIcon(tab.symbol, null, Modifier.size(23.dp), tint)
                    Text(ui(tab.label, tab.english, tab.english), color = tint, style = MaterialTheme.typography.labelMedium,
                        textAlign = TextAlign.Center)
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
    openStudy: () -> Unit,
    openReview: () -> Unit,
    openDictionary: () -> Unit,
    openCards: () -> Unit,
    openProgress: () -> Unit,
    openWallet: () -> Unit,
    openWorld: () -> Unit,
    openSettings: () -> Unit,
) {
    LazyColumn(contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            val shape = RoundedCornerShape(22.dp)
            Box(Modifier.fillMaxWidth().aspectRatio(1.26f).clip(shape)) {
                Image(painterResource(R.drawable.atlas_home), null,
                    Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                    0f to Ink.copy(alpha = .64f), .37f to Color.Transparent,
                    .62f to Color.Transparent, 1f to Ink.copy(alpha = .95f))))
                Row(Modifier.fillMaxWidth().align(Alignment.TopCenter).padding(9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                    Text("CatCo", color = Paper, style = MaterialTheme.typography.headlineLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        RaisedTile(Modifier.size(58.dp, 45.dp), color = Plum, base = Ink,
                            highlight = Brass, radius = 14, onClick = openWorld) {
                            Text(ui("Мир", "World"), Modifier.align(Alignment.Center),
                                style = MaterialTheme.typography.labelMedium, color = Paper)
                        }
                        ToyIconButton(Symbol.Settings, ui("Настройки", "Settings"), openSettings, accent = true)
                    }
                }
                Row(Modifier.fillMaxWidth().align(Alignment.BottomCenter).padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
                    Text(ui("Академия английского", "English Academy"), Modifier.weight(1f),
                        color = Paper, style = MaterialTheme.typography.titleLarge)
                    RaisedTile(Modifier.size(94.dp, 40.dp), color = Plum, base = Ink,
                        highlight = Brass, radius = 16, onClick = openWallet) {
                        Row(Modifier.align(Alignment.Center), verticalAlignment = Alignment.CenterVertically) {
                            Art(R.drawable.toy_coin, Modifier.size(19.dp))
                            Text("${balance ?: "…"} CC", color = Paper, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
        item {
            Panel(Lilac) {
                Text(ui("Интервальное повторение", "Spaced review"), style = MaterialTheme.typography.titleLarge)
                Text(if (due > 0) ui("Готово заданий: $due", "$due exercises due") else
                    ui("На сегодня повторений нет", "No reviews due"))
                ToyButton(if (due > 0) ui("Повторить", "Review") else ui("К практике", "Open practice"),
                    openReview, arrow = true)
            }
        }
        item {
            Panel {
                Text(ui("Цель на сегодня", "Today's goal"), style = MaterialTheme.typography.titleLarge)
                Text(ui("$completed из $goal заданий", "$completed of $goal exercises"))
                Text(ui("Освоено слов: $mastered", "$mastered words mastered"), color = Muted,
                    style = MaterialTheme.typography.bodySmall)
                androidx.compose.material3.LinearProgressIndicator(
                    progress = { (completed.toFloat() / goal).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(), color = Coral, trackColor = Line)
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                HomeShortcut(ui("Словарь", "Dictionary", "Dictionary"), Symbol.Book, Modifier.weight(1f), openDictionary)
                HomeShortcut(ui("Карточки", "Cards", "Cards"), Symbol.Star, Modifier.weight(1f), openCards)
                HomeShortcut(ui("Практика", "Practice", "Practice"), Symbol.Practice, Modifier.weight(1f), openStudy)
            }
        }
        item { AtlasLink(ui("Учебный прогресс", "Study progress"), null, Symbol.Chart, onClick = openProgress) }
    }
}

@Composable
private fun HomeShortcut(title: String, symbol: Symbol, modifier: Modifier, open: () -> Unit) {
    RaisedTile(modifier, radius = 15, onClick = open) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 3.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            ToyIcon(symbol, null, Modifier.size(25.dp), Plum)
            Text(title, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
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
