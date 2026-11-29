@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.catco.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.catco.app.learning.Question
import com.catco.app.learning.Word

@Composable
fun StudyScreen(
    model: CatCoModel,
    due: Int,
    words: List<Word>,
    pronounce: ((String) -> Unit)?,
    openDictionary: () -> Unit,
) {
    val session = model.session
    BackHandler(session != null) { model.exitSession() }
    if (session != null) {
        SessionPage(session, model, pronounce)
        return
    }
    var shelfName by rememberSaveable { mutableStateOf(Shelf.PERSONAL.name) }
    var modeName by rememberSaveable { mutableStateOf(StudyMode.FLASHCARDS.name) }
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    var chooseCategory by remember { mutableStateOf(false) }
    val shelf = Shelf.valueOf(shelfName)
    val mode = StudyMode.valueOf(modeName)
    val poolSize = when (shelf) {
        Shelf.PERSONAL -> words.count { it.personal }
        Shelf.SCHOOL -> words.count { it.school }
        Shelf.TOPIC -> if (category != null) 1 else 0
        else -> 0
    }
    LazyColumn(contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { PageTitle("Занятия") }
        item {
            Panel(Sage) {
                Text("Интервальное повторение", style = MaterialTheme.typography.titleLarge)
                Text(if (due > 0) "Готово заданий: $due" else "На сейчас все повторения выполнены.")
                Button(onClick = { model.start(Shelf.DUE, StudyMode.REVIEW, null) }, enabled = due > 0) {
                    Text("Повторить")
                }
            }
        }
        item {
            Panel {
                Text("Подборка", style = MaterialTheme.typography.titleLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(Shelf.PERSONAL, Shelf.SCHOOL, Shelf.TOPIC).forEach { option ->
                        FilterChip(shelf == option, onClick = {
                            shelfName = option.name
                            if (option == Shelf.TOPIC && category == null) chooseCategory = true
                        }, label = { Text(option.title) })
                    }
                }
                if (shelf == Shelf.TOPIC) {
                    TextButton(onClick = { chooseCategory = true }) { Text(category ?: "Выбрать тему") }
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
                Button(onClick = { model.start(shelf, mode, category) }, enabled = poolSize > 0,
                    modifier = Modifier.fillMaxWidth()) { Text("Начать") }
            }
        }
    }
    if (chooseCategory) {
        val builtIn = model.categories.associate { it.category to it.total }
        val custom = words.flatMap { it.categories }.groupingBy { it }.eachCount().filterKeys { it !in builtIn }
        CategoryDialog((custom + builtIn).toList(), onDismiss = { chooseCategory = false }) {
            category = it
            chooseCategory = false
        }
    }
}

@Composable
private fun SessionPage(session: StudySession, model: CatCoModel, pronounce: ((String) -> Unit)?) {
    val current = session.current
    LazyColumn(contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            TextButton(model::exitSession) { Text("К занятиям") }
            PageTitle(session.mode.title)
        }
        if (current == null) {
            item {
                Panel(Sage) {
                    Text("Занятие завершено", style = MaterialTheme.typography.headlineMedium)
                    Text(if (session.mode == StudyMode.FLASHCARDS) "Просмотрено: ${session.items.size}"
                        else "Правильных ответов: ${session.correct} из ${session.items.size}")
                    Button(model::exitSession) { Text("Готово") }
                }
            }
        } else {
            item { Text("${session.index + 1} из ${session.items.size}", style = MaterialTheme.typography.bodyMedium) }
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
private fun Flashcard(word: Word, pronounce: ((String) -> Unit)?, next: () -> Unit) {
    var revealed by rememberSaveable { mutableStateOf(false) }
    Panel(Peach) {
        Text(word.word, style = MaterialTheme.typography.displayMedium)
        if (word.ipa.isNotBlank()) Text(word.ipa)
        if (pronounce != null) TextButton(onClick = { pronounce(word.word) }) { Text("Произнести") }
        if (revealed) {
            word.translations.forEach { Text(it) }
            Button(next) { Text("Следующая карточка") }
        } else {
            Button(onClick = { revealed = true }) { Text("Показать перевод") }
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
    Panel(Peach) {
        Text(question.skill.label, style = MaterialTheme.typography.labelLarge)
        Text(question.prompt, style = MaterialTheme.typography.headlineLarge)
        if (question.choices.isNotEmpty() && result == null) {
            question.choices.forEach { choice ->
                OutlinedButton(onClick = { submit(choice) }, enabled = !submitting, modifier = Modifier.fillMaxWidth()) {
                    Text(choice)
                }
            }
        } else if (result == null) {
            OutlinedTextField(answer, { answer = it.take(240) }, enabled = !submitting, singleLine = true,
                label = { Text("Ответ") }, modifier = Modifier.fillMaxWidth())
            Button(onClick = { submit(answer) }, enabled = answer.isNotBlank() && !submitting) { Text("Проверить") }
        }
        when (result) {
            true -> {
                Text("Верно", style = MaterialTheme.typography.titleMedium)
                if (pronounce != null) TextButton(onClick = { pronounce(question.word.word) }) { Text("Произнести") }
                Button(onClick = { next(true) }) { Text("Дальше") }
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
                Button(onClick = { next(false) }, enabled = question.accepts(correction)) { Text("Дальше") }
            }
            null -> Unit
        }
    }
}
