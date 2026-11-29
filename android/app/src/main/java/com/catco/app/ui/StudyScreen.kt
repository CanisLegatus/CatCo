@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.catco.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.catco.app.data.AcademySettings
import com.catco.app.learning.Academia
import com.catco.app.learning.Question
import com.catco.app.learning.Skill
import com.catco.app.learning.Word

@Composable
fun StudyScreen(
    model: CatCoModel,
    due: Int,
    words: List<Word>,
    balance: Int?,
    policy: AcademySettings,
    pronounce: ((String) -> Unit)?,
    play: (String, Boolean) -> Unit,
    categoriesVisible: Boolean,
    showCategories: (Boolean) -> Unit,
    openDictionary: () -> Unit,
) {
    val session = model.session
    var pane by rememberSaveable { mutableStateOf<String?>(null) }
    var shelfName by rememberSaveable { mutableStateOf(Shelf.GENERAL.name) }
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    var count by rememberSaveable { mutableStateOf(10) }
    val shelf = Shelf.valueOf(shelfName)
    val mode = StudyMode.entries.firstOrNull { it.name == pane }
    val errors by model.repository.outstandingErrors.collectAsStateWithLifecycle(emptyList())
    val lessonCounts by model.repository.lessonCounts.collectAsStateWithLifecycle(emptyList())
    BackHandler((session != null || pane != null || categoriesVisible)) {
        when {
            categoriesVisible -> showCategories(false)
            session != null -> model.exitSession()
            else -> pane = null
        }
    }
    if (session != null) {
        SessionPage(session, model, balance, pronounce, play)
        return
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
    val schoolCount = words.count { it.school }
    val available = when (shelf) {
        Shelf.PERSONAL -> words.any { it.personal }
        Shelf.SCHOOL -> schoolCount > 0
        Shelf.TOPIC -> category != null
        else -> true
    }
    val practiceMenu = pane == null
    val pageBackground = if (practiceMenu) Modifier.background(atlasBackground)
        else Modifier.background(Ink).statusBarsPadding().background(CanvasCream)
    LazyColumn(Modifier.fillMaxSize().then(pageBackground),
        contentPadding = if (practiceMenu) PaddingValues(bottom = 8.dp) else ScreenPadding,
        verticalArrangement = Arrangement.spacedBy(if (practiceMenu) 6.dp else 11.dp)) {
        item {
            val title = when (pane) {
                "lessons" -> ui("Уроки", "Lessons", "Lessons")
                "grammar" -> ui("Грамматика", "Grammar", "Grammar")
                "errors" -> ui("Работа над ошибками", "Review mistakes")
                else -> mode?.title() ?: ui("Практика", "Practice", "Practice")
            }
            if (pane == null) ConceptHeader(AtlasCuts.practice, title)
            else PageTitle(title) { pane = null }
        }
        when (pane) {
            null -> {
                item {
                    IllustratedTile(AtlasCuts.practiceReview, Modifier.padding(horizontal = 7.dp)) {
                        Column(
                            Modifier.align(Alignment.CenterEnd).fillMaxWidth(.57f).padding(end = 13.dp, top = 7.dp, bottom = 7.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(ui("Интервальное\nповторение", "Spaced review"),
                                style = MaterialTheme.typography.titleLarge, fontSize = 18.sp, lineHeight = 19.sp)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                ToyIcon(Symbol.Paw, null, Modifier.size(13.dp), Plum)
                                Text(ui("$due к повторению", "$due due"), style = MaterialTheme.typography.labelMedium)
                            }
                            ConceptAction(ui("Начать", "Start"), Modifier.fillMaxWidth(), primary = true,
                                enabled = due > 0, arrow = true) {
                                model.start(Shelf.DUE, StudyMode.REVIEW, null, 20)
                            }
                        }
                    }
                }
                listOf(StudyMode.FLASHCARDS, StudyMode.EN_RU, StudyMode.RU_EN, StudyMode.SPELLING)
                    .forEachIndexed { index, option ->
                        item {
                            Box(Modifier.padding(horizontal = 7.dp)) {
                                ConceptPracticeRow(option.title(), AtlasCuts.practiceModes[index]) { pane = option.name }
                            }
                        }
                    }
                if (errors.isNotEmpty() || policy.prioritiseSchool && schoolCount > 0) item {
                    val schoolIds = if (policy.prioritiseSchool) words.filter { it.school }.map { it.id }.toSet() else emptySet()
                    val suggestedErrors = if (schoolIds.isEmpty()) errors else errors.filter { it.entryId in schoolIds }
                    val latest = suggestedErrors.firstOrNull()
                    val skill = Skill.entries.firstOrNull { it.name == latest?.skill }
                    val reason = if (latest != null && skill != null) {
                        val topic = latest.topic.takeIf { it.isNotBlank() }?.let { topicTitle(it) }
                        listOfNotNull(topic, skill.title()).joinToString(" · ")
                    } else ui("Школьные слова", "School vocabulary")
                    Box(Modifier.padding(horizontal = 8.dp)) {
                        AtlasLink(ui("Рекомендация", "Recommended"), reason, Symbol.Repeat, Lilac) {
                            if (latest != null) model.reviewErrors(suggestedErrors.filter {
                                if (latest.topic.isNotBlank()) it.topic == latest.topic else it.skill == latest.skill
                            }) else {
                                shelfName = Shelf.SCHOOL.name
                                pane = StudyMode.EN_RU.name
                            }
                        }
                    }
                }
                item { AtlasLink(ui("Уроки", "Lessons", "Lessons"), null, Symbol.Book) { pane = "lessons" } }
                item { Text(ui("Задания Academia", "Academia exercises"), color = Paper,
                    style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 12.dp)) }
                listOf(StudyMode.LISTENING, StudyMode.DICTATION, StudyMode.RELATIONS, StudyMode.SENTENCE, StudyMode.EXAM)
                    .forEach { option ->
                        item {
                            val symbol = if (option == StudyMode.LISTENING || option == StudyMode.DICTATION)
                                Symbol.Speaker else Symbol.Practice
                            AtlasLink(option.title(), null, symbol) { pane = option.name }
                        }
                    }
                item { AtlasLink(ui("Грамматика", "Grammar"), null, Symbol.Book) { pane = "grammar" } }
                item { AtlasLink(ui("Работа над ошибками", "Review mistakes"), "${errors.size}", Symbol.Repeat) { pane = "errors" } }
            }
            "lessons" -> Academia.lessons.forEach { lesson ->
                item {
                    val recalled = lessonCounts.firstOrNull { it.topic == lesson.id }?.correct ?: 0
                    val count = lesson.words.size
                    val status = if (recalled == 0) ui("$count слова и проверка", "$count words and a quiz")
                        else ui("Вспомнили $recalled из $count", "$recalled of $count words recalled")
                    AtlasLink(ui(lesson.title, lesson.english), status, Symbol.Book) { model.startLesson(lesson) }
                }
            }
            "grammar" -> listOf(StudyMode.PLURAL, StudyMode.IRREGULAR, StudyMode.PHRASAL).forEach { option ->
                item { AtlasLink(option.title(), null, Symbol.Book) { model.start(Shelf.GENERAL, option, null) } }
            }
            "errors" -> {
                if (errors.isEmpty()) item { Panel { Text(ui("Нет ошибок для повторения.", "No mistakes to review.")) } }
                else {
                    item { ToyButton(ui("Повторить все", "Review all"), { model.reviewErrors(errors) }) }
                    errors.groupBy { it.skill }.forEach { (name, attempts) ->
                        val skill = Skill.entries.firstOrNull { it.name == name }
                        item {
                            Panel {
                                Text(skill?.title() ?: name, style = MaterialTheme.typography.titleLarge)
                                attempts.forEach { mistake ->
                                    val expected = mistake.expected.ifBlank { mistake.entryId.split(':').getOrElse(1) { "…" } }
                                    Text("${mistake.answer} → $expected", color = Muted)
                                }
                                TextButton(onClick = { model.reviewErrors(attempts) }) { Text(ui("Повторить навык", "Review skill")) }
                            }
                        }
                    }
                }
            }
            else -> if (mode != null) {
                if (mode.usesShelf || mode == StudyMode.EXAM) item {
                    Panel {
                        Text(ui("Подборка", "Word source"), style = MaterialTheme.typography.titleLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(Shelf.GENERAL, Shelf.PERSONAL, Shelf.SCHOOL, Shelf.TOPIC).forEach { option ->
                                FilterChip(shelf == option, onClick = {
                                    shelfName = option.name
                                    if (option == Shelf.TOPIC && category == null) showCategories(true)
                                }, label = { Text(option.title()) })
                            }
                        }
                        if (shelf == Shelf.TOPIC) TextButton(onClick = { showCategories(true) }) {
                            Text(category ?: ui("Выбрать тему", "Pick a topic"))
                        }
                        if (!available && shelf != Shelf.TOPIC) TextButton(onClick = openDictionary) {
                            Text(ui("Открыть словарь", "Open dictionary"))
                        }
                    }
                }
                if (mode.usesShelf || mode == StudyMode.EXAM) item {
                    Panel {
                        Text(ui("Количество заданий", "Number of exercises"))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(5, 10, 20).forEach { amount ->
                                FilterChip(count == amount, { count = amount }, label = { Text("$amount") })
                            }
                        }
                    }
                }
                item {
                    ToyButton(ui("Начать", "Start", "Start"), {
                        model.start(if (mode.usesShelf || mode == StudyMode.EXAM) shelf else Shelf.GENERAL,
                            mode, category, count)
                    }, enabled = !(mode.usesShelf || mode == StudyMode.EXAM) || available, arrow = true)
                }
            }
        }
    }
}

@Composable
private fun SessionPage(
    session: StudySession,
    model: CatCoModel,
    balance: Int?,
    pronounce: ((String) -> Unit)?,
    play: (String, Boolean) -> Unit,
) {
    val current = session.current
    val scroll = rememberLazyListState()
    LaunchedEffect(session) { scroll.scrollToItem(0) }
    LazyColumn(state = scroll, modifier = Modifier.imePadding(), contentPadding = ScreenPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { PageTitle(session.lesson?.let { ui(it.title, it.english) } ?: session.mode.title(), model::exitSession) }
        if (current == null) {
            item {
                Panel(Sage) {
                    Text(ui("Занятие завершено", "Session complete"), style = MaterialTheme.typography.headlineMedium)
                    Text(if (session.assessed == 0) ui("Просмотрено: ${session.items.size}", "${session.items.size} cards viewed")
                        else ui("Верно: ${session.correct} из ${session.assessed}", "${session.correct} of ${session.assessed} correct"))
                    val earned = (balance ?: session.balanceBefore) - session.balanceBefore
                    if (earned > 0) Text(ui("Зачислено +$earned CC", "+$earned CC earned"))
                    ToyButton(ui("Готово", "Done", "Done"), model::exitSession)
                }
            }
            if (session.mistakes.isNotEmpty()) item {
                Panel {
                    Text(ui("Ошибки", "Mistakes"), style = MaterialTheme.typography.titleLarge)
                    session.mistakes.forEach { mistake -> Text(mistake.answer) }
                    TextButton(onClick = model::retrySessionMistakes) { Text(ui("Повторить ошибки", "Review mistakes")) }
                }
            }
        } else {
            item {
                Panel {
                    Text(ui("${session.index + 1} из ${session.items.size}", "${session.index + 1} of ${session.items.size}"))
                    LinearProgressIndicator(progress = { (session.index + 1f) / session.items.size },
                        modifier = Modifier.fillMaxWidth(), color = Coral, trackColor = Line)
                }
            }
            item {
                key(session.index, current.question?.id ?: current.word.id) {
                    val question = current.question
                    if (question != null) Exercise(question, pronounce, play, model, next = model::advance)
                    else Flashcard(current, pronounce, play, next = { model.advance(correct = false) })
                }
            }
        }
    }
}

@Composable
private fun Flashcard(
    item: StudyItem,
    pronounce: ((String) -> Unit)?,
    play: (String, Boolean) -> Unit,
    next: () -> Unit,
) {
    var revealed by rememberSaveable { mutableStateOf(item.lessonWord != null) }
    val word = item.word
    val speak: (() -> Unit)? = item.audio?.let { clip -> { play(clip, false) } }
        ?: pronounce?.let { { it(word.word) } }
    Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
        PromptCard(word.word, word.ipa, speak)
        if (revealed) {
            Panel {
                word.translations.forEach { Text(it, style = MaterialTheme.typography.titleLarge) }
                item.lessonWord?.let {
                    Text(it.example)
                    Text(it.exampleTranslation, color = Muted)
                    val sentence = item.audio?.removeSuffix("_word")?.plus("_sentence")
                    if (sentence != null) TextButton(onClick = { play(sentence, false) }) {
                        Text(ui("Прослушать пример", "Play example"))
                    }
                }
            }
            ToyButton(ui("Далее", "Next", "Next"), next, arrow = true)
        } else ToyButton(ui("Показать перевод", "Reveal translation"), { revealed = true })
    }
}

@Composable
private fun PromptCard(prompt: String, ipa: String? = null, say: (() -> Unit)? = null) {
    RaisedTile(Modifier.fillMaxWidth(), color = Paper, radius = 19) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 17.dp, vertical = 21.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(prompt, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
            if (!ipa.isNullOrBlank()) Text(ipa, color = Muted)
            if (say != null) ToyIconButton(Symbol.Speaker, ui("Произнести", "Pronounce"), say)
        }
    }
}

@Composable
private fun Exercise(
    question: Question,
    pronounce: ((String) -> Unit)?,
    play: (String, Boolean) -> Unit,
    model: CatCoModel,
    next: (Boolean) -> Unit,
) {
    var answer by rememberSaveable { mutableStateOf("") }
    var correction by rememberSaveable { mutableStateOf("") }
    var result by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var submitting by remember { mutableStateOf(false) }
    val tiles = remember(question.id) { question.tiles.shuffled(java.util.Random(question.id.hashCode().toLong())) }
    var selectedTiles by rememberSaveable { mutableStateOf(arrayListOf<Int>()) }
    val clip = question.audio
    val isAudio = question.skill == Skill.LISTENING || question.skill == Skill.DICTATION
    val submittedAnswer = if (tiles.isEmpty()) answer else selectedTiles.joinToString(" ") { tiles[it] }
    fun submit() {
        if (submitting || result != null) return
        submitting = true
        model.submit(question, submittedAnswer) {
            result = it
            submitting = false
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
        val instruction = when (question.skill) {
            Skill.EN_RU -> ui("Переведите на русский", "Translate into Russian")
            Skill.RU_EN, Skill.LESSON_RECALL -> ui("Переведите на английский", "Translate into English")
            Skill.SPELLING -> ui("Напишите по-английски", "Write in English")
            Skill.LISTENING -> ui("Выберите перевод услышанного", "Choose the translation")
            Skill.DICTATION -> ui("Напишите услышанное", "Write what you hear")
            Skill.PLURAL -> ui("Выберите форму множественного числа", "Choose the plural form")
            Skill.IRREGULAR -> ui("Выберите форму прошедшего времени", "Choose the past tense")
            Skill.PHRASAL -> ui("Дополните фразовый глагол", "Complete the phrasal verb")
            Skill.RELATIONS -> ui("Выберите подходящее слово", "Choose the matching word")
            Skill.SENTENCE -> ui("Соберите предложение", "Build the sentence")
        }
        Text(instruction, color = Muted)
        if (isAudio && clip != null) {
            Panel(Lilac) {
                Button(onClick = { play(clip, false) }) { Text(ui("Прослушать", "Play", "Play")) }
                TextButton(onClick = { play(clip, true) }) { Text(ui("Медленнее", "Play slowly")) }
            }
        } else {
            val prompt = ui(question.prompt, question.englishPrompt ?: question.prompt)
            val say = if (question.skill == Skill.EN_RU) pronounce?.let { { it(question.word.word) } } else null
            PromptCard(prompt, say = say)
        }
        if (result == null) {
            if (tiles.isNotEmpty()) {
                Panel {
                    Text(ui("Предложение", "Sentence"), style = MaterialTheme.typography.titleMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        selectedTiles.forEach { index ->
                            FilterChip(true, { selectedTiles = ArrayList(selectedTiles - index) },
                                label = { Text(tiles[index]) })
                        }
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    tiles.forEachIndexed { index, tile ->
                        if (index !in selectedTiles) FilterChip(false,
                            { selectedTiles = ArrayList(selectedTiles + index) }, label = { Text(tile) })
                    }
                }
            } else if (question.choices.isNotEmpty()) {
                question.choices.forEach { choice ->
                    val selected = choice == answer
                    RaisedTile(Modifier.fillMaxWidth().semantics { this.selected = selected },
                        color = if (selected) Sage else Paper, radius = 14, enabled = !submitting,
                        onClick = { answer = choice }) {
                        Box(Modifier.fillMaxWidth().padding(13.dp), contentAlignment = Alignment.CenterStart) {
                            Text(choice, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            } else OutlinedTextField(answer, { answer = it.take(240) }, enabled = !submitting, singleLine = true,
                label = { Text(ui("Ответ", "Answer")) }, modifier = Modifier.fillMaxWidth())
            ToyButton(ui("Проверить", "Check", "Check"), ::submit,
                enabled = submittedAnswer.isNotBlank() && !submitting && (tiles.isEmpty() || selectedTiles.size == tiles.size))
        }
        when (result) {
            true -> {
                Panel(Sage) { Text(ui("Верно", "Correct"), style = MaterialTheme.typography.titleMedium) }
                ToyButton(ui("Дальше", "Next", "Next"), { next(true) }, arrow = true)
            }
            false -> {
                Panel(Peach) {
                    Text(ui("Ваш ответ: $submittedAnswer", "Your answer: $submittedAnswer"))
                    val expected = question.answer
                    val prefix = expected.commonPrefixWith(submittedAnswer, ignoreCase = true).length
                    val suffix = expected.drop(prefix).commonSuffixWith(submittedAnswer.drop(prefix), ignoreCase = true).length
                    val errorColour = MaterialTheme.colorScheme.error
                    val label = ui("Правильный ответ: ", "Expected answer: ")
                    Text(buildAnnotatedString {
                        append(label)
                        append(expected.take(prefix))
                        withStyle(SpanStyle(color = errorColour, fontWeight = FontWeight.Bold)) {
                            append(expected.substring(prefix, expected.length - suffix))
                        }
                        append(expected.takeLast(suffix))
                    })
                }
                OutlinedTextField(correction, { correction = it.take(240) }, singleLine = true,
                    label = { Text(ui("Введите правильный ответ", "Enter the correct answer")) }, modifier = Modifier.fillMaxWidth())
                ToyButton(ui("Дальше", "Next", "Next"), { next(false) }, enabled = question.accepts(correction), arrow = true)
            }
            null -> Unit
        }
    }
}
