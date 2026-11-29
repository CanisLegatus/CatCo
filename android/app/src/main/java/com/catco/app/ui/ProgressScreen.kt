@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.catco.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.catco.app.data.Attempt
import com.catco.app.data.CoinTransaction
import com.catco.app.learning.Skill
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ProgressScreen(
    model: CatCoModel,
    mastered: Int,
    correct: Int,
    due: Int,
    now: Long,
    review: (List<Attempt>) -> Unit,
) {
    var page by rememberSaveable { mutableStateOf("summary") }
    var period by rememberSaveable { mutableStateOf(7) }
    val history by model.repository.history.collectAsStateWithLifecycle(emptyList())
    val errors by model.repository.outstandingErrors.collectAsStateWithLifecycle(emptyList())
    val zone = ZoneId.systemDefault()
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val days = remember(today) { (6 downTo 0).map { today.minusDays(it.toLong()) } }
    fun start(day: LocalDate) = day.atStartOfDay(zone).toInstant().toEpochMilli()
    val times by remember(today, zone, model) {
        model.repository.correctAttemptsBetween(start(days.first()), start(today.plusDays(1)))
    }.collectAsStateWithLifecycle(emptyList())
    val since = if (period == 0) 0L else start(today.minusDays(period - 1L))
    val skills by remember(since, model) { model.repository.skillCounts(since) }
        .collectAsStateWithLifecycle(emptyList())
    val dailyCounts = remember(times, zone) {
        times.groupingBy { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }.eachCount()
    }
    val date = localDates("d MMM, HH:mm")
    BackHandler(page != "summary") { page = "summary" }
    if (page == "calendar") {
        StudyCalendar(model, today, zone) { page = "summary" }
        return
    }

    LazyColumn(contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(11.dp)) {
        if (page == "history") {
            item { PageTitle(ui("История ответов", "Answer history")) { page = "summary" } }
            if (history.isEmpty()) item { Panel { Text(ui("История появится после первого задания.", "Your answers will appear here.")) } }
            items(history, key = { it.id }) { attempt -> AttemptCard(attempt, date, zone) }
        } else {
            item { PageTitle(ui("Прогресс", "Progress", "Progress")) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Metric(ui("Освоено слов", "Words mastered"), mastered, Sage, Modifier.weight(1f))
                    Metric(ui("К повторению", "Due for review"), due, Lilac, Modifier.weight(1f))
                }
            }
            item { WeekChart(days, dailyCounts, correct) }
            item {
                Panel {
                    Text(ui("Навыки", "Skills"), style = MaterialTheme.typography.titleLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(7 to ui("7 дней", "7 days"), 30 to ui("30 дней", "30 days"), 0 to ui("Всё время", "All time"))
                            .forEach { (days, label) -> FilterChip(period == days, { period = days }, label = { Text(label) }) }
                    }
                    if (skills.isEmpty()) Text(ui("Пройдите занятие, чтобы увидеть результаты.", "Complete a session to see results."))
                    skills.forEach { row ->
                        val skill = Skill.entries.firstOrNull { it.name == row.skill }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(skill?.title() ?: row.skill, Modifier.weight(1f))
                            Text("${row.correct} / ${row.total}", style = MaterialTheme.typography.labelLarge)
                        }
                        LinearProgressIndicator(progress = { row.correct.toFloat() / row.total }, modifier = Modifier.fillMaxWidth(),
                            color = Color(0xFF315623), trackColor = Line)
                    }
                }
            }
            item { AtlasLink(ui("Календарь занятий", "Study calendar"), null, Symbol.Chart) { page = "calendar" } }
            item { AtlasLink(ui("История ответов", "Answer history"), null, Symbol.Book) { page = "history" } }
            if (errors.isNotEmpty()) item {
                AtlasLink(ui("Работа над ошибками", "Review mistakes"), "${errors.size}", Symbol.Repeat, Lilac) { review(errors) }
            }
        }
    }
}

@Composable
fun WalletScreen(transactions: List<CoinTransaction>, balance: Int?, onBack: () -> Unit) {
    val date = localDates("d MMM, HH:mm")
    val zone = ZoneId.systemDefault()
    LazyColumn(contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(11.dp)) {
        item { PageTitle(ui("Кошелёк", "Wallet"), onBack) }
        item {
            RaisedTile(Modifier.fillMaxWidth(), color = Plum, base = Ink, highlight = Brass) {
                Row(Modifier.fillMaxWidth().padding(18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    ConceptArt(AtlasCuts.homeCoin, Modifier.size(52.dp).clip(RoundedCornerShape(50)))
                    Column {
                        Text(ui("Баланс кото-монет", "CatCoin balance"), color = Paper)
                        Text("${balance ?: "…"} CC", color = Paper, style = MaterialTheme.typography.headlineLarge)
                    }
                }
            }
        }
        item { Text(ui("Финансовый журнал", "Transaction history"), style = MaterialTheme.typography.headlineMedium) }
        items(transactions, key = { it.id }) { entry ->
            val label = when (entry.reason) {
                "initial" -> ui("Стартовый капитал", "Opening balance")
                "mastery" -> ui("Освоение слова", "Word mastery")
                else -> ui("Повторение", "Spaced review")
            }
            Panel {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(label, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    Text("+${entry.amount} CC", color = Color(0xFF315623), style = MaterialTheme.typography.labelLarge)
                }
                Text("${date.format(Instant.ofEpochMilli(entry.at).atZone(zone))} · " +
                    ui("Баланс ${entry.balanceAfter} CC", "Balance ${entry.balanceAfter} CC"),
                    color = Muted, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun StudyCalendar(model: CatCoModel, today: LocalDate, zone: ZoneId, onBack: () -> Unit) {
    var offset by rememberSaveable { mutableStateOf(0) }
    val month = YearMonth.from(today).plusMonths(offset.toLong())
    var day by rememberSaveable(month.toString()) { mutableStateOf(if (offset == 0) today.dayOfMonth else 1) }
    val attempts by remember(model, month, zone) {
        model.repository.attemptsBetween(month.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli(),
            month.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli())
    }.collectAsStateWithLifecycle(emptyList())
    val groups = remember(attempts, zone) {
        attempts.groupBy { Instant.ofEpochMilli(it.at).atZone(zone).dayOfMonth }
    }
    val date = localDates("d MMM, HH:mm")
    val monthLabel = month.format(localDates("LLLL yyyy"))
    val selectedLabel = month.atDay(day).format(localDates("d MMM"))
    val cells = List(month.atDay(1).dayOfWeek.value - 1) { null } + (1..month.lengthOfMonth()).toList()
    LazyColumn(contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { PageTitle(ui("Календарь занятий", "Study calendar"), onBack) }
        item {
            Panel {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    ToyIconButton(Symbol.Back, ui("Предыдущий месяц", "Previous month"), { offset-- })
                    Text(monthLabel, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    if (offset < 0) ToyIconButton(Symbol.Forward, ui("Следующий месяц", "Next month"), { offset++ })
                }
                cells.chunked(7).forEach { week ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        (week + List(7 - week.size) { null }).forEach { value ->
                            if (value == null) Box(Modifier.weight(1f))
                            else {
                                val marker = groups[value]?.size ?: 0
                                RaisedTile(Modifier.weight(1f).heightIn(min = 48.dp), radius = 8,
                                    color = if (value == day) Lilac else Paper, onClick = { day = value }) {
                                    Column(Modifier.align(Alignment.Center).padding(vertical = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("$value", style = MaterialTheme.typography.labelMedium)
                                        if (marker > 0) Box(Modifier.size(5.dp)
                                            .background(Coral, RoundedCornerShape(100)))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        val selected = groups[day].orEmpty()
        item {
            Text(selectedLabel,
                style = MaterialTheme.typography.titleLarge)
        }
        if (selected.isEmpty()) item { Panel { Text(ui("В этот день занятий нет.", "No exercises on this day.")) } }
        items(selected, key = { it.id }) { AttemptCard(it, date, zone) }
    }
}

@Composable
private fun AttemptCard(attempt: Attempt, date: DateTimeFormatter, zone: ZoneId) {
    val skill = Skill.entries.firstOrNull { it.name == attempt.skill }
    val prompt = attempt.prompt.ifBlank { attempt.entryId.split(':').getOrElse(1) { "" } }
    Panel(if (attempt.correct) Paper else Peach) {
        Text(skill?.title() ?: attempt.skill, style = MaterialTheme.typography.titleMedium)
        if (prompt.isNotBlank()) Text(prompt)
        Text((if (attempt.correct) ui("Верно", "Correct") else ui("Ошибка", "Incorrect")) + " · ${attempt.answer}")
        if (!attempt.correct && attempt.expected.isNotBlank()) Text(ui("Ответ: ${attempt.expected}", "Expected: ${attempt.expected}"))
        Text(date.format(Instant.ofEpochMilli(attempt.at).atZone(zone)), color = Muted, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun localDates(pattern: String): DateTimeFormatter = DateTimeFormatter.ofPattern(pattern,
    if (LocalUiLanguage.current == UiLanguage.EN) Locale.UK else Locale.forLanguageTag("ru"))

@Composable
private fun Metric(label: String, value: Int, color: Color, modifier: Modifier) {
    RaisedTile(modifier, color = color) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(value.toString(), style = MaterialTheme.typography.headlineMedium)
        }
    }
}

@Composable
private fun WeekChart(days: List<LocalDate>, counts: Map<LocalDate, Int>, total: Int) {
    val largest = counts.values.maxOrNull()?.coerceAtLeast(1) ?: 1
    val dayLabel = localDates("EE")
    Panel {
        Text(ui("Верные ответы за 7 дней", "Correct answers over 7 days"), style = MaterialTheme.typography.titleLarge)
        Text(ui("Всего за всё время: $total", "$total correct all time"), color = Muted)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.Bottom) {
            days.forEach { day ->
                val number = counts[day] ?: 0
                val label = day.format(dayLabel)
                Column(Modifier.weight(1f).clearAndSetSemantics { contentDescription = "$label · $number" },
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$number", style = MaterialTheme.typography.labelMedium)
                    Box(Modifier.fillMaxWidth(.72f).height((3 + 54 * number.toFloat() / largest).dp)
                        .background(if (number > 0) Plum else Line, RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp)))
                    Text(label, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
