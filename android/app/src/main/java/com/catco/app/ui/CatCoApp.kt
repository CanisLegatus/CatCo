package com.catco.app.ui

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.catco.app.R
import com.catco.app.data.CoinTransaction
import com.catco.app.data.PlayerSettings
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class Destination(val label: String) {
    HOME("Главная"), DICTIONARY("Словарь"), STUDY("Занятия"), PROGRESS("Прогресс"), WORLD("Мир"),
    SETTINGS("Настройки"),
}

@Composable
fun CatCoApp(model: CatCoModel, worldVisible: Boolean, selectWorld: (Boolean) -> Unit) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val active = backStack?.destination?.route ?: Destination.HOME.name
    val inWorld = active == Destination.WORLD.name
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

    CatCoTheme {
        Scaffold(
            containerColor = if (inWorld && worldVisible) Color.Transparent else CanvasCream,
            snackbarHost = { SnackbarHost(snackbar) },
            bottomBar = {
                if (!inWorld) BottomBar(active) { nav.open(it) }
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
                    Dashboard(
                        balance, words.count { it.personal }, words.count { it.school }, due, mastered,
                        openDictionary = { nav.open(Destination.DICTIONARY) },
                        openStudy = { nav.open(Destination.STUDY) },
                        openWorld = { nav.open(Destination.WORLD) },
                        openSettings = { nav.open(Destination.SETTINGS) },
                    )
                }
                composable(Destination.DICTIONARY.name) { DictionaryScreen(model, words, pronounce) }
                composable(Destination.STUDY.name) {
                    StudyScreen(model, due, words, pronounce, openDictionary = { nav.open(Destination.DICTIONARY) })
                }
                composable(Destination.PROGRESS.name) {
                    ProgressScreen(model, transactions, balance, mastered, correct, due)
                }
                composable(Destination.SETTINGS.name) { SettingsScreen(settings, voice.available, model::setVoice) }
                composable(Destination.WORLD.name) {
                    WorldScreen(onExit = { nav.popBackStack(Destination.HOME.name, false) })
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
    Surface(color = Paper, shadowElevation = 8.dp) {
        Row(
            Modifier.fillMaxWidth().systemBarsPadding().padding(horizontal = 3.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            Destination.entries.filter { it != Destination.SETTINGS }.forEach { tab ->
                val selected = active == tab.name
                Box(
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        .background(if (selected) Peach else Color.Transparent, RoundedCornerShape(16.dp))
                        .clickable(onClickLabel = tab.label) { select(tab) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(tab.label, color = if (selected) Plum else Ink,
                        style = MaterialTheme.typography.labelMedium, maxLines = 1,
                        overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun Dashboard(
    balance: Int?,
    personal: Int,
    school: Int,
    due: Int,
    mastered: Int,
    openDictionary: () -> Unit,
    openStudy: () -> Unit,
    openWorld: () -> Unit,
    openSettings: () -> Unit,
) {
    LazyColumn(contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Text("CatCo", style = MaterialTheme.typography.headlineMedium, color = Plum)
                TextButton(onClick = openSettings) { Text("Настройки") }
            }
        }
        item {
            Panel(Peach) {
                Text("Английский каждый день", style = MaterialTheme.typography.headlineLarge)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Выберите слова и начните занятие.", Modifier.weight(1f))
                    Image(painterResource(R.drawable.mascot), null, Modifier.size(78.dp))
                }
                Button(openStudy, Modifier.fillMaxWidth()) { Text("Начать занятие") }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) { Metric("К повторению", due.toString(), Sage) }
                Column(Modifier.weight(1f)) { Metric("Кото-монеты", balance?.let { "$it CC" } ?: "…", Paper) }
            }
        }
        item {
            Panel {
                Text("Мои слова", style = MaterialTheme.typography.headlineMedium)
                Text("В личном словаре: $personal · Школьных: $school · Освоено: $mastered")
                TextButton(openDictionary) { Text("Открыть словарь") }
            }
        }
        item {
            Panel(Sage) {
                Text("Кошачий мир", style = MaterialTheme.typography.headlineMedium)
                Text("В разработке")
                TextButton(openWorld) { Text("Открыть мир") }
            }
        }
    }
}

@Composable
private fun Metric(label: String, value: String, color: Color) {
    Panel(color) {
        Text(value, style = MaterialTheme.typography.headlineMedium)
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun WorldScreen(onExit: () -> Unit) {
    Box(Modifier.fillMaxSize().padding(26.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.widthIn(max = 380.dp)) {
            Panel {
                Text("Кошачий мир", style = MaterialTheme.typography.headlineLarge)
                Text("В разработке")
                Button(onExit) { Text("На главную") }
            }
        }
    }
}

@Composable
private fun ProgressScreen(
    model: CatCoModel,
    transactions: List<CoinTransaction>,
    balance: Int?,
    mastered: Int,
    correct: Int,
    due: Int,
) {
    val history by model.repository.history.collectAsStateWithLifecycle(emptyList())
    val date = remember { DateTimeFormatter.ofPattern("d MMM, HH:mm", Locale.forLanguageTag("ru"))
        .withZone(ZoneId.systemDefault()) }
    LazyColumn(contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { PageTitle("Прогресс") }
        item {
            Panel(Sage) {
                Text("${balance ?: "…"} CC", style = MaterialTheme.typography.headlineLarge)
                Text("Освоено слов: $mastered · К повторению: $due")
                Text("Правильных ответов: $correct")
            }
        }
        item { Text("Журнал кото-монет", style = MaterialTheme.typography.headlineMedium) }
        items(transactions, key = { "coin-${it.id}" }) { item ->
            val label = when (item.reason) {
                "initial" -> "Стартовый капитал"
                "mastery" -> "Освоение слова"
                else -> "Повторение"
            }
            Panel {
                Text("$label   +${item.amount} CC", fontWeight = FontWeight.SemiBold)
                val word = item.entryId?.substringAfter(':')?.substringBeforeLast(':')
                Text(listOfNotNull(word, date.format(Instant.ofEpochMilli(item.at)), "Баланс ${item.balanceAfter} CC")
                    .joinToString(" · "), style = MaterialTheme.typography.bodySmall)
            }
        }
        item { Text("Последние ответы", style = MaterialTheme.typography.headlineMedium) }
        if (history.isEmpty()) item { Text("История появится после первого задания.") }
        items(history, key = { "attempt-${it.id}" }) { attempt ->
            Panel {
                Text(attempt.entryId.substringAfter(':').substringBeforeLast(':'), fontWeight = FontWeight.SemiBold)
                Text("${if (attempt.correct) "Верно" else "Ошибка"} · ${attempt.answer}")
                Text(date.format(Instant.ofEpochMilli(attempt.at)), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun SettingsScreen(settings: PlayerSettings, available: Boolean, toggleVoice: (Boolean) -> Unit) {
    LazyColumn(contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { PageTitle("Настройки") }
        item {
            Panel {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Британское произношение", fontWeight = FontWeight.SemiBold)
                        Text(if (available) "Доступен офлайн-голос"
                        else "Установите офлайн-голос English (United Kingdom) в настройках синтеза речи Android.",
                            style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(settings.voice, toggleVoice)
                }
            }
        }
        item {
            Panel {
                Text("CatCo Genesis · 0.1.0")
                Text("Словарные материалы — Wiktionary / Kaikki, CC BY-SA 4.0.")
            }
        }
    }
}

val ScreenPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp)

@Composable
fun PageTitle(text: String) {
    Text(text, color = Ink, style = MaterialTheme.typography.headlineLarge)
}

@Composable
fun Panel(color: Color = Paper, body: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = color),
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
            content = body)
    }
}
