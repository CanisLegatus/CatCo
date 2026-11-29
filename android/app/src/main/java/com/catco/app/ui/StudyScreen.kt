@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.catco.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.catco.app.R
import com.catco.app.learning.Question
import com.catco.app.learning.Skill
import com.catco.app.learning.Word

@Composable
fun StudyScreen(
    model: CatCoModel,
    due: Int,
    words: List<Word>,
    pronounce: ((String) -> Unit)?,
    categoriesVisible: Boolean,
    showCategories: (Boolean) -> Unit,
    openDictionary: () -> Unit,
) {
    val session = model.session
    BackHandler(session != null && !categoriesVisible) { model.exitSession() }
    if (session != null) {
        SessionPage(session, model, pronounce)
        return
    }
    var shelfName by rememberSaveable { mutableStateOf(Shelf.PERSONAL.name) }
    var modeName by rememberSaveable { mutableStateOf(StudyMode.FLASHCARDS.name) }
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    val shelf = Shelf.valueOf(shelfName)
    val mode = StudyMode.valueOf(modeName)
    val poolSize = when (shelf) {
        Shelf.PERSONAL -> words.count { it.personal }
        Shelf.SCHOOL -> words.count { it.school }
        Shelf.TOPIC -> if (category != null) 1 else 0
        else -> 0
    }
    if (categoriesVisible) {
        val builtIn = remember(model.categories) { model.categories.associate { it.category to it.total } }
        val custom = remember(words, builtIn) {
            words.flatMap { it.categories }.groupingBy { it }.eachCount().filterKeys { it !in builtIn }
        }
        CategoriesScreen((custom + builtIn).toList(), onBack = { showCategories(false) }) {
            category = it
            showCategories(false)
        }
        return
    }
    LazyColumn(contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { PageTitle("Практика") }
        item {
            Panel(Sage) {
                Text("Интервальное повторение", style = MaterialTheme.typography.titleLarge)
                Text(if (due > 0) "Готово заданий: $due" else "На сейчас все повторения выполнены.")
                ToyButton("Повторить", { model.start(Shelf.DUE, StudyMode.REVIEW, null) }, enabled = due > 0)
            }
        }
        item {
            Panel {
                Text("Подборка", style = MaterialTheme.typography.titleLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(Shelf.PERSONAL, Shelf.SCHOOL, Shelf.TOPIC).forEach { option ->
                        FilterChip(shelf == option, onClick = {
                            shelfName = option.name
                            if (option == Shelf.TOPIC && category == null) showCategories(true)
                        }, label = { Text(option.title) })
                    }
                }
                if (shelf == Shelf.TOPIC) {
                    TextButton(onClick = { showCategories(true) }) { Text(category ?: "Выбрать тему") }
                } else if (poolSize == 0) {
                    Text("Сохраните слова в этой подборке, чтобы начать.")
                    TextButton(openDictionary) { Text("Открыть словарь") }
                }
            }
        }
        item {
            Panel {
                Text("Режим", style = MaterialTheme.typography.titleLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StudyMode.entries.filter { it != StudyMode.REVIEW }.forEach { option ->
                        FilterChip(mode == option, { modeName = option.name }, label = { Text(option.title) })
                    }
                }
                ToyButton("Начать", { model.start(shelf, mode, category) }, enabled = poolSize > 0, arrow = true)
            }
        }
    }
}

@Composable
private fun SessionPage(session: StudySession, model: CatCoModel, pronounce: ((String) -> Unit)?) {
    val current = session.current
    val scroll = rememberLazyListState()
    LaunchedEffect(session.index) { scroll.scrollToItem(0) }
    LazyColumn(state = scroll, contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { PageTitle("Занятие", model::exitSession) }
        if (current == null) {
            item {
                Panel(Sage) {
                    Text("Занятие завершено", style = MaterialTheme.typography.headlineMedium)
                    Text(if (session.mode == StudyMode.FLASHCARDS) "Просмотрено: ${session.items.size}"
                        else "Правильных ответов: ${session.correct} из ${session.items.size}")
                    ToyButton("Готово", model::exitSession)
                }
            }
        } else {
            item { LessonProgress(session.index + 1, session.items.size) }
            item {
                key(session.index, current.word.id) {
                    val question = current.question
                    if (question == null) {
                        Flashcard(current.word, pronounce, next = { model.advance(correct = false) })
                    } else {
                        Exercise(question, pronounce, model, next = model::advance)
                    }
                }
            }
        }
    }
}

@Composable
private fun LessonProgress(position: Int, total: Int) {
    RaisedTile(Modifier.fillMaxWidth(), radius = 19) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Text("$position из $total", style = MaterialTheme.typography.labelLarge)
            Row(Modifier.weight(1f).height(11.dp).semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(position.toFloat(), 0f..total.toFloat())
            }, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                repeat(total) { step ->
                    Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(8.dp))
                        .background(if (step < position) Coral else Line))
                }
            }
        }
    }
}

@Composable
private fun LessonCard(prompt: String, ipa: String? = null, say: (() -> Unit)? = null) {
    RaisedTile(Modifier.fillMaxWidth(), color = Color(0xFF8DC0FF), base = Blue, radius = 27) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Art(R.drawable.toy_tutor, Modifier.fillMaxWidth().height(128.dp))
            Text(prompt, style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center)
            if (!ipa.isNullOrBlank() || say != null) {
                Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!ipa.isNullOrBlank()) Text(ipa)
                    if (say != null) ToyIconButton(Symbol.Speaker, "Произнести", say, accent = true)
                }
            }
        }
    }
}

@Composable
private fun Flashcard(word: Word, pronounce: ((String) -> Unit)?, next: () -> Unit) {
    var revealed by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(11.dp)) {
        LessonCard(word.word, word.ipa, pronounce?.let { { it(word.word) } })
        if (revealed) {
            Panel { word.translations.forEach { Text(it) } }
            ToyButton("Следующая карточка", next, arrow = true)
        } else {
            ToyButton("Показать перевод", { revealed = true }, arrow = true)
        }
    }
}

@Composable
private fun Exercise(question: Question, pronounce: ((String) -> Unit)?, model: CatCoModel, next: (Boolean) -> Unit) {
    var answer by rememberSaveable { mutableStateOf("") }
    var sentAnswer by rememberSaveable { mutableStateOf("") }
    var correction by rememberSaveable { mutableStateOf("") }
    var result by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var submitting by remember { mutableStateOf(false) }
    fun submit(value: String) {
        if (submitting || result != null) return
        submitting = true
        sentAnswer = value
        model.submit(question, value) {
            result = it
            submitting = false
        }
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(11.dp)) {
        LessonCard(question.prompt)
        if (result == null) {
            RaisedTile(Modifier.fillMaxWidth(), radius = 18) {
                Text(when (question.skill) {
                    Skill.EN_RU -> "Как переводится?"
                    Skill.RU_EN -> "Как это будет по-английски?"
                    Skill.SPELLING -> "Как пишется по-английски?"
                }, Modifier.fillMaxWidth().padding(9.dp), style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center)
            }
            if (question.choices.isNotEmpty()) {
                // Stack longer answers so their full text remains readable.
                if (question.choices.any { it.length > 8 }) {
                    question.choices.forEach { choice ->
                        AnswerChoice(choice, answer, Modifier.fillMaxWidth(), !submitting) { answer = choice }
                    }
                } else {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        question.choices.forEach { choice ->
                            AnswerChoice(choice, answer, Modifier.weight(1f), !submitting) { answer = choice }
                        }
                    }
                }
            } else {
                OutlinedTextField(answer, { answer = it.take(240) }, enabled = !submitting, singleLine = true,
                    label = { Text("Ответ") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(19.dp))
            }
            ToyButton("Проверить", { submit(answer) }, enabled = answer.isNotBlank() && !submitting, arrow = true)
        }
        when (result) {
            true -> {
                Text("Верно", style = MaterialTheme.typography.titleMedium)
                if (pronounce != null) TextButton(onClick = { pronounce(question.word.word) }) { Text("Произнести") }
                ToyButton("Дальше", { next(true) }, arrow = true)
            }
            false -> {
                Text("Ваш ответ: $sentAnswer", color = MaterialTheme.colorScheme.error)
                val expected = question.answer
                val prefix = expected.commonPrefixWith(sentAnswer, ignoreCase = true).length
                val suffix = expected.drop(prefix).commonSuffixWith(sentAnswer.drop(prefix), ignoreCase = true).length
                val errorColor = MaterialTheme.colorScheme.error
                Text(buildAnnotatedString {
                    append("Правильный ответ: ")
                    append(expected.take(prefix))
                    withStyle(SpanStyle(color = errorColor, fontWeight = FontWeight.Bold)) {
                        append(expected.substring(prefix, expected.length - suffix))
                    }
                    append(expected.takeLast(suffix))
                })
                OutlinedTextField(correction, { correction = it.take(240) }, singleLine = true,
                    label = { Text("Введите правильный ответ") }, modifier = Modifier.fillMaxWidth())
                ToyButton("Дальше", { next(false) }, enabled = question.accepts(correction), arrow = true)
            }
            null -> Unit
        }
    }
}


@Composable
private fun AnswerChoice(choice: String, answer: String, modifier: Modifier, enabled: Boolean, onClick: () -> Unit) {
    val isSelected = choice == answer
    RaisedTile(modifier.semantics { selected = isSelected }, color = if (isSelected) Sage else Paper,
        base = if (isSelected) Color(0xFF73B78F) else Line,
        radius = 15, enabled = enabled, onClick = onClick) {
        Box(Modifier.fillMaxWidth().heightIn(min = 43.dp).padding(horizontal = 3.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center) {
            Text(choice, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
        }
    }
}
