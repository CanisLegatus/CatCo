package com.catco.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.catco.app.R
import com.catco.app.data.CoinTransaction
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ProgressScreen(
    model: CatCoModel,
    transactions: List<CoinTransaction>,
    balance: Int?,
    mastered: Int,
    correct: Int,
    due: Int,
    now: Long,
) {
    val history by model.repository.history.collectAsStateWithLifecycle(emptyList())
    val zone = ZoneId.systemDefault()
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val days = remember(today) { (6 downTo 0).map { today.minusDays(it.toLong()) } }
    val attempts by remember(today, zone, model) {
        model.repository.correctAttemptsBetween(
            days.first().atStartOfDay(zone).toInstant().toEpochMilli(),
            today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli(),
        )
    }.collectAsStateWithLifecycle(emptyList())
    val dailyCounts = remember(attempts, zone) {
        attempts.groupingBy { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }.eachCount()
    }
    val date = remember(zone) {
        DateTimeFormatter.ofPattern("d MMM, HH:mm", Locale.forLanguageTag("ru")).withZone(zone)
    }

    LazyColumn(contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(11.dp)) {
        item { PageTitle("Прогресс") }
        item {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                RaisedTile(Modifier.fillMaxWidth(0.83f), color = Plum, base = Ink, radius = 36) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically) {
                        Art(R.drawable.toy_coin, Modifier.size(52.dp))
                        Text("${balance ?: "…"} CC", color = Paper, style = MaterialTheme.typography.headlineLarge)
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Metric("Выучено", mastered, Symbol.Book, Sage, Modifier.weight(1f))
                Metric("К повторению", due, Symbol.Repeat, Peach, Modifier.weight(1f))
            }
        }
        item { WeekChart(days, dailyCounts, correct) }
        item { Text("История", style = MaterialTheme.typography.headlineMedium) }
        items(transactions, key = { "coin-${it.id}" }) { item ->
            val label = when (item.reason) {
                "initial" -> "Стартовый капитал"
                "mastery" -> "Освоение слова"
                else -> "Повторение"
            }
            RaisedTile(Modifier.fillMaxWidth(), radius = 17) {
                Row(Modifier.fillMaxWidth().padding(11.dp),
                    horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
                    Art(R.drawable.toy_coin, Modifier.size(35.dp))
                    Column(Modifier.weight(1f)) {
                        Text(label, style = MaterialTheme.typography.titleMedium)
                        val word = item.entryId?.substringAfter(':')?.substringBeforeLast(':')
                        Text(listOfNotNull(word, date.format(Instant.ofEpochMilli(item.at)), "Баланс ${item.balanceAfter} CC")
                            .joinToString(" · "), color = Muted, style = MaterialTheme.typography.bodySmall)
                    }
                    Text("+${item.amount} CC", style = MaterialTheme.typography.titleMedium, color = Color(0xFF256638))
                }
            }
        }
        item { Text("Последние ответы", style = MaterialTheme.typography.headlineMedium) }
        if (history.isEmpty()) item { Text("История появится после первого задания.") }
        items(history, key = { "attempt-${it.id}" }) { attempt ->
            Panel {
                Text(attempt.entryId.substringAfter(':').substringBeforeLast(':'), fontWeight = FontWeight.Bold)
                Text("${if (attempt.correct) "Верно" else "Ошибка"} · ${attempt.answer}")
                Text(date.format(Instant.ofEpochMilli(attempt.at)), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun Metric(label: String, value: Int, symbol: Symbol, color: Color, modifier: Modifier) {
    RaisedTile(modifier, color = color) {
        Column(Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            ToyIcon(symbol, null, Modifier.size(24.dp), Plum)
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(value.toString(), style = MaterialTheme.typography.headlineMedium)
        }
    }
}

@Composable
private fun WeekChart(days: List<LocalDate>, dailyCounts: Map<LocalDate, Int>, correct: Int) {
    val peak = days.maxOf { dailyCounts[it] ?: 0 }.coerceAtLeast(1)
    val locale = Locale.forLanguageTag("ru")
    val dayLabel = remember { DateTimeFormatter.ofPattern("EE", locale) }
    val dateLabel = remember { DateTimeFormatter.ofPattern("d MMMM", locale) }
    Panel {
        Text("Последние 7 дней", style = MaterialTheme.typography.titleMedium)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.Bottom) {
            days.forEach { day ->
                val count = dailyCounts[day] ?: 0
                Column(Modifier.weight(1f).clearAndSetSemantics {
                    contentDescription = "${dateLabel.format(day)}, правильных ответов: $count"
                }, horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(count.toString(), style = MaterialTheme.typography.labelMedium)
                    Box(Modifier.fillMaxWidth().height((63f * count / peak).coerceAtLeast(4f).dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Brush.verticalGradient(listOf(Lilac, Color(0xFF9E54BC)))))
                    Text(dayLabel.format(day).replaceFirstChar { it.titlecase(locale) },
                        style = MaterialTheme.typography.labelMedium, color = Muted)
                }
            }
        }
        Text("Всего правильных ответов: $correct", style = MaterialTheme.typography.bodySmall, color = Muted)
    }
}
