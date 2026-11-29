package com.catco.app.ui

import android.app.Activity
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.catco.app.R
import com.catco.app.data.PlayerSettings
import kotlinx.coroutines.delay

private enum class Destination(val label: String, val symbol: Symbol) {
    HOME("Главная", Symbol.Home), DICTIONARY("Словарь", Symbol.Book), STUDY("Практика", Symbol.Practice),
    PROGRESS("Прогресс", Symbol.Chart), WORLD("Мир", Symbol.Home), SETTINGS("Настройки", Symbol.Settings),
}

@Composable
fun CatCoApp(model: CatCoModel, worldVisible: Boolean, selectWorld: (Boolean) -> Unit) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val active = backStack?.destination?.route ?: Destination.HOME.name
    val inWorld = active == Destination.WORLD.name
    var categoriesVisible by rememberSaveable(active) { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val error = model.error
    LaunchedEffect(error) {
        if (error != null) {
            snackbar.showSnackbar(error)
            model.clearError()
        }
    }
    LaunchedEffect(inWorld) { selectWorld(inWorld) }
    val repository = model.repository
    val words by repository.words.collectAsStateWithLifecycle(emptyList())
    val transactions by repository.transactions.collectAsStateWithLifecycle(emptyList())
    val cards by repository.cards.collectAsStateWithLifecycle(emptyList())
    val mastered by repository.masteredCount.collectAsStateWithLifecycle(0)
    val correct by repository.correctCount.collectAsStateWithLifecycle(0)
    val settings by repository.settings.collectAsStateWithLifecycle(PlayerSettings())
    val context = LocalContext.current
    val view = LocalView.current
    SideEffect {
        val window = (context as? Activity)?.window
        if (window != null) {
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = categoriesVisible
        }
    }
    val voice = remember { BritishVoice(context) }
    DisposableEffect(voice) { onDispose { voice.close() } }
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
    val goHome: () -> Unit = { nav.popBackStack(Destination.HOME.name, false) }

    CatCoTheme {
        Scaffold(
            containerColor = if (inWorld && worldVisible) Color.Transparent else CanvasCream,
            contentColor = Ink,
            snackbarHost = { SnackbarHost(snackbar) },
            bottomBar = {
                if (!categoriesVisible) BottomBar(active) { nav.open(it) }
            },
        ) { padding ->
            Box(Modifier.fillMaxSize()) {
                if (active != Destination.HOME.name) {
                    CornerAccent(
                        if (active in listOf(Destination.PROGRESS.name, Destination.WORLD.name) || categoriesVisible)
                            Peach else Lilac,
                        Modifier.align(Alignment.TopEnd).size(164.dp, 113.dp),
                    )
                }
                NavHost(
                    navController = nav,
                    startDestination = Destination.HOME.name,
                    enterTransition = { EnterTransition.None },
                    exitTransition = { ExitTransition.None },
                    modifier = Modifier.fillMaxSize().padding(padding),
                ) {
                    composable(Destination.HOME.name) {
                        Dashboard(
                            balance, due, openStudy,
                            openProgress = { nav.open(Destination.PROGRESS) },
                            openWorld = { nav.open(Destination.WORLD) },
                            openSettings = { nav.open(Destination.SETTINGS) },
                        )
                    }
                    composable(Destination.DICTIONARY.name) {
                        DictionaryScreen(model, words, pronounce, categoriesVisible) { categoriesVisible = it }
                    }
                    composable(Destination.STUDY.name) {
                        StudyScreen(model, due, words, pronounce, categoriesVisible,
                            showCategories = { categoriesVisible = it },
                            openDictionary = { nav.open(Destination.DICTIONARY) })
                    }
                    composable(Destination.PROGRESS.name) {
                        ProgressScreen(model, transactions, balance, mastered, correct, due, now)
                    }
                    composable(Destination.SETTINGS.name) {
                        SettingsScreen(settings, voice.available, model::setVoice, goHome)
                    }
                    composable(Destination.WORLD.name) { WorldScreen(goHome) }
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
                    Brush.verticalGradient(listOf(Color(0xFFFF8876), Coral, Color(0xFFEC594C))), tabShape,
                ) else Modifier
                val tint = if (selected) Ink else Paper
                Column(
                    Modifier.weight(1f).heightIn(min = 54.dp).clip(tabShape).then(selectedBackground)
                        .selectable(selected, role = Role.Tab) { select(tab) }.padding(vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                ) {
                    ToyIcon(tab.symbol, null, Modifier.size(23.dp), tint)
                    Text(tab.label, color = tint, style = MaterialTheme.typography.labelMedium,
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
    openStudy: () -> Unit,
    openProgress: () -> Unit,
    openWorld: () -> Unit,
    openSettings: () -> Unit,
) {
    LazyColumn(contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(9.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(buildAnnotatedString {
                        append("Cat")
                        withStyle(SpanStyle(color = Color(0xFFD74946))) { append("Co") }
                    }, style = MaterialTheme.typography.displayMedium, color = Ink)
                    ToyIcon(Symbol.Paw, null, Modifier.size(27.dp), Color(0xFFD74946))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    RaisedTile(Modifier.size(64.dp, 48.dp), radius = 15, onClick = openWorld) {
                        Text("Мир", Modifier.align(Alignment.Center), style = MaterialTheme.typography.labelLarge)
                    }
                    ToyIconButton(Symbol.Settings, "Настройки", openSettings)
                }
            }
        }
        item {
            Box(Modifier.fillMaxWidth().aspectRatio(1.13f)) {
                Box(Modifier.fillMaxSize().padding(top = 30.dp)
                    .clip(RoundedCornerShape(topStart = 57.dp, topEnd = 30.dp, bottomEnd = 45.dp, bottomStart = 28.dp))
                    .background(Brush.linearGradient(listOf(Lilac, Color(0xFFB276D6)))))
                Art(R.drawable.toy_home, Modifier.fillMaxSize())
            }
        }
        item {
            Text("Время\nанглийского", color = Ink, style = MaterialTheme.typography.headlineLarge)
        }
        item { ToyButton("Начать занятие", openStudy, arrow = true) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RaisedTile(Modifier.weight(1.25f), radius = 18, onClick = openStudy) {
                    Row(Modifier.fillMaxWidth().heightIn(min = 46.dp).padding(horizontal = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
                        ToyIcon(Symbol.Repeat, null, Modifier.size(20.dp), Plum)
                        Text("К повторению\n$due", style = MaterialTheme.typography.labelMedium)
                    }
                }
                RaisedTile(Modifier.weight(1f), radius = 18, onClick = openProgress) {
                    Row(Modifier.fillMaxWidth().heightIn(min = 46.dp).padding(horizontal = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)) {
                        Art(R.drawable.toy_coin, Modifier.size(28.dp))
                        Text("${balance ?: "…"} CC", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun WorldScreen(onExit: () -> Unit) {
    LazyColumn(contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { PageTitle("Кошачий мир", onExit) }
        item {
            Box(Modifier.fillMaxWidth().aspectRatio(1.03f)) {
                Box(Modifier.fillMaxSize().padding(top = 24.dp, bottom = 10.dp)
                    .clip(RoundedCornerShape(45.dp, 60.dp, 31.dp, 35.dp))
                    .background(Brush.linearGradient(listOf(Lilac, Color(0xFFC68AE6)))))
                Art(R.drawable.toy_world, Modifier.fillMaxSize())
            }
        }
        item {
            RaisedTile(Modifier.fillMaxWidth()) {
                Text("В разработке", Modifier.fillMaxWidth().padding(14.dp),
                    style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
            }
        }
        item { ToyButton("На главную", onExit, arrow = true) }
    }
}

val ScreenPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
