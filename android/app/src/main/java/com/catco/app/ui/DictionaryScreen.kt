@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.catco.app.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.catco.app.R
import com.catco.app.data.WordDraft
import com.catco.app.data.WordImport
import com.catco.app.learning.Word
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

private const val PAGE_SIZE = 60

@Composable
fun DictionaryScreen(
    model: CatCoModel,
    saved: List<Word>,
    pronounce: ((String) -> Unit)?,
    categoriesVisible: Boolean,
    openSchool: Boolean,
    onSchoolOpened: () -> Unit,
    requestUnlock: (() -> Unit) -> Unit,
    showCategories: (Boolean) -> Unit,
) {
    var shelfName by rememberSaveable { mutableStateOf<String?>(null) }
    val shelf = Shelf.entries.firstOrNull { it.name == shelfName }
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    var add by rememberSaveable { mutableStateOf(false) }
    var schoolImport by rememberSaveable { mutableStateOf(false) }
    var grade by rememberSaveable { mutableStateOf<Int?>(null) }
    var unit by rememberSaveable { mutableStateOf<String?>(null) }
    var lesson by rememberSaveable { mutableStateOf<Int?>(null) }
    var studyFilter by rememberSaveable { mutableStateOf("all") }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { file ->
        if (file != null) scope.launch {
            try {
                val text = withContext(Dispatchers.IO) {
                    val bytes = ByteArrayOutputStream()
                    checkNotNull(context.contentResolver.openInputStream(file)) { "Cannot open file / Файл не удалось открыть" }.use {
                        val buffer = ByteArray(8192)
                        while (true) {
                            val count = it.read(buffer)
                            if (count == -1) break
                            require(bytes.size() + count <= WordImport.MAX_BYTES) { "File exceeds 1 MB / Файл больше 1 МБ" }
                            bytes.write(buffer, 0, count)
                        }
                    }
                    bytes.toString(Charsets.UTF_8.name())
                }
                model.previewImport(text, schoolImport)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                model.report(failure.message ?: "Cannot read file / Файл не удалось прочитать")
            }
        }
    }
    fun useShelf(next: Shelf?) {
        shelfName = next?.name
        query = ""
        category = null
        grade = null
        unit = null
        lesson = null
        studyFilter = "all"
    }
    LaunchedEffect(openSchool) {
        if (openSchool) {
            useShelf(Shelf.SCHOOL)
            onSchoolOpened()
        }
    }
    val library = shelf == null && query.isBlank() && category == null
    val globalSearch = shelf == null && !library
    val browseBuiltIn = shelf == Shelf.GENERAL || globalSearch
    var pages by remember(query, category, browseBuiltIn) { mutableIntStateOf(1) }
    var loadedPages by remember(query, category, browseBuiltIn) { mutableIntStateOf(0) }
    var builtIn by remember(query, category, browseBuiltIn) { mutableStateOf<List<Word>>(emptyList()) }
    var more by remember(query, category, browseBuiltIn) { mutableStateOf(false) }
    LaunchedEffect(query, category, pages, browseBuiltIn, model.total) {
        if (!browseBuiltIn || model.total == null || loadedPages == pages) return@LaunchedEffect
        if (pages == 1) delay(130)
        try {
            val batch = model.repository.browse(query, category, PAGE_SIZE, builtIn.size)
            builtIn = builtIn + batch
            more = batch.size == PAGE_SIZE
            loadedPages = pages
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            model.report(failure.message ?: "Search unavailable / Поиск недоступен")
        }
    }
    val cards by model.repository.cards.collectAsStateWithLifecycle(emptyList())
    val cardsByWord = remember(cards) { cards.groupBy { it.entryId } }
    val now = System.currentTimeMillis()
    val savedById = remember(saved) { saved.associateBy { it.id } }
    val local = when (shelf) {
        Shelf.PERSONAL -> saved.filter { it.personal }
        Shelf.SCHOOL -> if (model.parentUnlocked) saved.filter { it.school } else emptyList()
        null -> if (globalSearch) saved.filter { it.personal || model.parentUnlocked && it.school } else emptyList()
        else -> emptyList()
    }
    val localMatches = local.filter { entry ->
        (query.isBlank() || entry.word.contains(query, true) || entry.translations.any { it.contains(query, true) }) &&
            (category == null || category in entry.categories) &&
            (grade == null || grade == entry.grade) && (unit == null || unit == entry.unit) &&
            (lesson == null || lesson == entry.lesson)
    }
    val results = if (browseBuiltIn) (localMatches + builtIn).distinctBy { it.id } else localMatches
    val filtered = results.filter { entry ->
        val states = cardsByWord[entry.id].orEmpty()
        when (studyFilter) {
            "due" -> states.any { it.dueAt <= now }
            "learning" -> states.isNotEmpty()
            else -> true
        }
    }
    val tags = if (shelf == null || shelf == Shelf.GENERAL) model.categories.map { it.category to it.total }
        else local.flatMap { it.categories }.groupingBy { it }.eachCount().toList().sortedBy { it.first }

    BackHandler(!library && !categoriesVisible) { useShelf(null) }
    if (model.draftPreview.isNotEmpty()) ImportPreview(model, requestUnlock)
    if (categoriesVisible) {
        CategoriesScreen(tags, onBack = { showCategories(false) }) {
            category = it
            showCategories(false)
        }
        return
    }
    if (shelf == Shelf.SCHOOL && !model.parentUnlocked) {
        LazyColumn(contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(11.dp)) {
            item { PageTitle(ui("Школьный словарь", "School dictionary")) { useShelf(null) } }
            item {
                Panel {
                    Text(ui("Доступ защищён родительским PIN.", "Parent PIN required."))
                    ToyButton(ui("Открыть", "Unlock"), { requestUnlock {} })
                }
            }
        }
        return
    }

    val title = when (shelf) {
        Shelf.GENERAL -> ui("Общий словарь", "General dictionary")
        Shelf.PERSONAL -> ui("Мой словарь", "My dictionary")
        Shelf.SCHOOL -> ui("Школьный словарь", "School dictionary")
        else -> if (globalSearch) ui("Поиск", "Search") else ui("Словарь", "Dictionary", "Dictionary")
    }
    LazyColumn(contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            if (library || shelf == Shelf.GENERAL && query.isBlank()) {
                AtlasHeader(R.drawable.atlas_library, title, height = if (library) 154 else 115,
                    onBack = if (library) null else ({ useShelf(null) }))
            } else PageTitle(title) { useShelf(null) }
        }
        item {
            OutlinedTextField(query, { query = it.take(150) }, Modifier.fillMaxWidth(), singleLine = true,
                shape = RoundedCornerShape(21.dp),
                leadingIcon = { ToyIcon(Symbol.Search, null, Modifier.size(23.dp), Plum) },
                colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = Paper,
                    focusedContainerColor = Paper, unfocusedBorderColor = Line),
                placeholder = { Text(ui("Найти слово", "Find a word", "Search")) })
        }
        if (library) {
            item {
                ShelfCard(ui("Общий", "General"), ui("Словарь CatCo", "CatCo dictionary"),
                    model.total?.toString() ?: "…", Plum, Symbol.Book) { useShelf(Shelf.GENERAL) }
            }
            item {
                ShelfCard(ui("Школьный", "School"), ui("Слова и темы уроков", "Class vocabulary"),
                    saved.count { it.school }.toString(), Color(0xFF64294F), Symbol.Lock) {
                    requestUnlock { useShelf(Shelf.SCHOOL) }
                }
            }
            item {
                ShelfCard(ui("Мой", "Personal"), ui("Личные слова и подборки", "Saved words and collections"),
                    saved.count { it.personal }.toString(), Color(0xFF926338), Symbol.Star) { useShelf(Shelf.PERSONAL) }
            }
        }
        if (library || shelf == Shelf.GENERAL || globalSearch || local.isNotEmpty()) item {
            TextButton(onClick = { showCategories(true) }) { Text(category ?: ui("Категории", "Categories")) }
        }
        if (library || shelf == Shelf.PERSONAL || shelf == Shelf.SCHOOL) item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { add = true }) {
                    Text(if (shelf == Shelf.SCHOOL) ui("Добавить слово", "Add a word") else ui("Добавить", "Add"))
                }
                TextButton(onClick = {
                    schoolImport = shelf == Shelf.SCHOOL
                    import.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
                }) { Text(ui("Импорт JSON", "Import JSON")) }
            }
        }
        if (shelf == Shelf.SCHOOL && local.isNotEmpty()) item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(grade == null, { grade = null; unit = null; lesson = null }, label = { Text(ui("Все классы", "All years")) })
                local.mapNotNull { it.grade }.distinct().sorted().forEach { option ->
                    FilterChip(grade == option, { grade = option; unit = null; lesson = null }, label = { Text(ui("$option класс", "Year $option")) })
                }
            }
            val withGrade = local.filter { grade == null || it.grade == grade }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val units = withGrade.mapNotNull { it.unit }.distinct().sorted()
                if (units.isNotEmpty()) {
                    FilterChip(unit == null, { unit = null; lesson = null }, label = { Text(ui("Все разделы", "All units")) })
                    units.forEach { option ->
                        FilterChip(unit == option, { unit = option; lesson = null }, label = { Text(option) })
                    }
                }
            }
            val lessons = withGrade.filter { unit == null || it.unit == unit }.mapNotNull { it.lesson }.distinct().sorted()
            if (lessons.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(lesson == null, { lesson = null }, label = { Text(ui("Все уроки", "All lessons")) })
                lessons.forEach { option ->
                    FilterChip(lesson == option, { lesson = option }, label = { Text(ui("Урок $option", "Lesson $option")) })
                }
            }
        }
        if (shelf == Shelf.PERSONAL) item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf("all" to ui("Все", "All"), "learning" to ui("Изучается", "Learning"),
                    "due" to ui("На повторение", "Due")).forEach { (filter, label) ->
                    FilterChip(studyFilter == filter, { studyFilter = filter }, label = { Text(label) })
                }
            }
        }
        if (!library && filtered.isEmpty()) item {
            Panel {
                Text(when {
                    shelf == Shelf.SCHOOL && local.isEmpty() ->
                        ui("Добавьте слова из урока или импортируйте список.", "Add words from a lesson or import a list.")
                    shelf == Shelf.PERSONAL && local.isEmpty() ->
                        ui("Сохраните слова из общего словаря или добавьте свои.", "Save words from the general dictionary or add your own.")
                    browseBuiltIn && loadedPages == 0 -> ui("Загрузка словаря…", "Loading dictionary…")
                    else -> ui("Ничего не найдено.", "No results.")
                })
            }
        }
        items(filtered, key = { it.id }) { entry ->
            val stored = savedById[entry.id]
            val learning = cardsByWord[entry.id].orEmpty()
            val personal = stored?.personal == true || entry.personal
            val mastered = learning.any { it.skill == "EN_RU" && it.firstCorrectAt != null } &&
                learning.any { it.skill == "SPELLING" && it.spacedCorrectAt != null }
            RaisedTile(Modifier.fillMaxWidth(), radius = 14) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    ToyIcon(Symbol.Book, null, Modifier.size(23.dp), Plum)
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                        .clickable(role = Role.Button) { model.open(entry) }
                        .padding(horizontal = 6.dp, vertical = 6.dp)) {
                        Text(entry.word, style = MaterialTheme.typography.titleLarge)
                        val meta = listOf(entry.ipa, partOfSpeech(entry.pos)).filter { it.isNotBlank() }.joinToString(" · ")
                        if (meta.isNotEmpty()) Text(meta, color = Muted, style = MaterialTheme.typography.bodySmall)
                        Text(entry.translations.firstOrNull().orEmpty(), maxLines = 2, overflow = TextOverflow.Ellipsis)
                        if (learning.isNotEmpty()) Text(when {
                            mastered -> ui("Освоено", "Mastered")
                            learning.any { it.dueAt <= now } -> ui("К повторению", "Due")
                            else -> ui("Изучается", "Learning")
                        }, color = Color(0xFF315623), style = MaterialTheme.typography.labelMedium)
                    }
                    if (pronounce != null) ToyIconButton(Symbol.Speaker, ui("Произнести ${entry.word}", "Pronounce ${entry.word}"),
                        { pronounce(entry.word) })
                    ToyIconButton(Symbol.Star, if (personal) ui("Убрать из моего словаря", "Remove from my dictionary")
                        else ui("В мой словарь", "Save to my dictionary"),
                        { model.setPersonal(entry, !personal) }, accent = personal)
                }
            }
        }
        if (browseBuiltIn && more) item {
            TextButton(onClick = { pages++ }, enabled = pages == loadedPages) { Text(ui("Показать ещё", "Show more")) }
        }
    }
    if (add) AddWordDialog(initialSchool = shelf == Shelf.SCHOOL, canManageSchool = model.parentUnlocked,
        onDismiss = { add = false }) { draft ->
        model.previewDraft(draft)
        add = false
    }
    model.word?.let { word ->
        DetailDialog(word, model::closeWord, { model.setPersonal(word, it) }, { model.setSchool(word, it) },
            { year, section, number -> model.updateSchoolWord(word, year, section, number) },
            pronounce, model.parentUnlocked, requestUnlock)
    }
}

@Composable
private fun partOfSpeech(value: String): String = when (value) {
    "noun" -> ui("сущ.", "noun")
    "verb" -> ui("гл.", "verb")
    "adj", "adjective" -> ui("прил.", "adj.")
    "adv", "adverb" -> ui("нареч.", "adv.")
    else -> value
}

@Composable
private fun ShelfCard(title: String, description: String, count: String, cover: Color, symbol: Symbol, open: () -> Unit) {
    RaisedTile(Modifier.fillMaxWidth(), radius = 18, onClick = open) {
        Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(11.dp),
            verticalAlignment = Alignment.CenterVertically) {
            RaisedTile(Modifier.size(67.dp, 66.dp), color = cover, base = Ink, highlight = Brass, radius = 9) {
                ToyIcon(symbol, null, Modifier.align(Alignment.Center).size(30.dp), Paper)
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.headlineMedium)
                Text(description, color = Muted, style = MaterialTheme.typography.bodySmall)
                Text(ui("$count слов", "$count words"), style = MaterialTheme.typography.labelMedium)
            }
            ToyIcon(Symbol.Chevron, null, Modifier.size(22.dp), Plum)
        }
    }
}

@Composable
private fun DetailDialog(
    word: Word,
    onDismiss: () -> Unit,
    personal: (Boolean) -> Unit,
    school: (Boolean) -> Unit,
    editSchool: (Int?, String?, Int?) -> Unit,
    pronounce: ((String) -> Unit)?,
    parentUnlocked: Boolean,
    requestUnlock: (() -> Unit) -> Unit,
) {
    val uri = LocalUriHandler.current
    var editing by rememberSaveable(word.id) { mutableStateOf(false) }
    if (editing && word.school && parentUnlocked) {
        SchoolWordDialog(word, { editing = false }) { year, section, number ->
            editSchool(year, section, number)
            editing = false
        }
        return
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(word.word) },
        text = {
            Column(
                Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (word.ipa.isNotBlank()) Text(word.ipa)
                if (pronounce != null) TextButton(onClick = { pronounce(word.word) }) { Text(ui("Произнести", "Pronounce")) }
                HorizontalDivider()
                SwitchLine(ui("Мой словарь", "My dictionary"), word.personal, personal)
                if (parentUnlocked) SwitchLine(ui("Школьный словарь", "School dictionary"), word.school, school)
                else TextButton(onClick = { requestUnlock {} }) { Text(ui("Школьный словарь · PIN", "School dictionary · PIN")) }
                HorizontalDivider()
                word.translations.forEach { Text(it) }
                if (word.categories.isNotEmpty()) Text(word.categories.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall)
                if (word.school && parentUnlocked) {
                    val placement = listOfNotNull(word.grade?.let { ui("$it класс", "Year $it") }, word.unit, word.lesson?.let { ui("Урок $it", "Lesson $it") })
                    if (placement.isNotEmpty()) Text(placement.joinToString(" · "))
                    TextButton(onClick = { editing = true }) { Text(ui("Изменить класс и урок", "Edit year and lesson")) }
                }
                if (word.source.isNotBlank()) {
                    TextButton(onClick = { uri.openUri(word.source) }) { Text(ui("Источник перевода · CC BY-SA 4.0", "Translation source · CC BY-SA 4.0")) }
                    if (word.ipaSource.isNotBlank() && word.ipaSource != word.source) {
                        TextButton(onClick = { uri.openUri(word.ipaSource) }) { Text(ui("Источник IPA", "IPA source")) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onDismiss) { Text(ui("Готово", "Done")) } },
    )
}

@Composable
private fun SchoolWordDialog(word: Word, onDismiss: () -> Unit, save: (Int?, String?, Int?) -> Unit) {
    var grade by rememberSaveable { mutableStateOf(word.grade?.toString().orEmpty()) }
    var unit by rememberSaveable { mutableStateOf(word.unit.orEmpty()) }
    var lesson by rememberSaveable { mutableStateOf(word.lesson?.toString().orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(word.word) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                OutlinedTextField(grade, { grade = it.filter(Char::isDigit).take(2) },
                    label = { Text(ui("Класс", "School year")) }, singleLine = true)
                OutlinedTextField(unit, { unit = it.take(120) }, label = { Text(ui("Раздел", "Unit")) }, singleLine = true)
                OutlinedTextField(lesson, { lesson = it.filter(Char::isDigit).take(4) },
                    label = { Text(ui("Урок", "Lesson")) }, singleLine = true)
            }
        },
        confirmButton = {
            Button(onClick = { save(grade.toIntOrNull()?.takeIf { it > 0 }, unit.trim().takeIf { it.isNotBlank() },
                lesson.toIntOrNull()?.takeIf { it > 0 }) }) { Text(ui("Сохранить", "Save")) }
        },
        dismissButton = { TextButton(onDismiss) { Text(ui("Отмена", "Cancel")) } },
    )
}

@Composable
private fun AddWordDialog(initialSchool: Boolean, canManageSchool: Boolean, onDismiss: () -> Unit, submit: (WordDraft) -> Unit) {
    var word by rememberSaveable { mutableStateOf("") }
    var translation by rememberSaveable { mutableStateOf("") }
    var ipa by rememberSaveable { mutableStateOf("") }
    var tags by rememberSaveable { mutableStateOf("") }
    var school by rememberSaveable { mutableStateOf(initialSchool) }
    var grade by rememberSaveable { mutableStateOf("") }
    var unit by rememberSaveable { mutableStateOf("") }
    var lesson by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(ui("Добавить слово", "Add a word")) },
        text = {
            Column(Modifier.heightIn(max = 430.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(word, { word = it }, label = { Text(ui("Английское слово", "English word")) }, singleLine = true)
                OutlinedTextField(translation, { translation = it }, label = { Text(ui("Переводы через ;", "Translations separated by ;")) })
                OutlinedTextField(ipa, { ipa = it }, label = { Text(ui("IPA · необязательно", "IPA · optional")) }, singleLine = true)
                OutlinedTextField(tags, { tags = it }, label = { Text(ui("Категории через ;", "Categories separated by ;")) })
                if (canManageSchool) SwitchLine(ui("Школьное слово", "School word"), school) { school = it }
                if (school) {
                    OutlinedTextField(grade, { grade = it.filter(Char::isDigit).take(2) }, label = { Text(ui("Класс", "School year")) })
                    OutlinedTextField(unit, { unit = it }, label = { Text(ui("Раздел", "Unit")) })
                    OutlinedTextField(lesson, { lesson = it.filter(Char::isDigit).take(4) }, label = { Text(ui("Урок", "Lesson")) })
                }
            }
        },
        confirmButton = {
            Button(enabled = word.isNotBlank(), onClick = {
                submit(WordDraft(word, ipa, translation.split(';'), categories = tags.split(';'), school = school,
                    grade = grade.toIntOrNull(), unit = unit.takeIf(String::isNotBlank), lesson = lesson.toIntOrNull()))
            }) { Text(ui("Предпросмотр", "Preview")) }
        },
        dismissButton = { TextButton(onDismiss) { Text(ui("Отмена", "Cancel")) } },
    )
}

@Composable
private fun ImportPreview(model: CatCoModel, requestUnlock: (() -> Unit) -> Unit) {
    val pending = model.draftPreview
    val ready = pending.count { it.ready }
    val repeatedRows = pending.withIndex().filter { it.value.ready }
        .groupBy { it.value.identity }.values.flatMap { it.drop(1) }.map { it.index }.toSet()
    val duplicates = pending.withIndex().count { (index, row) -> row.duplicate || index in repeatedRows }
    AlertDialog(
        onDismissRequest = model::cancelImport,
        title = { Text(ui("Предпросмотр добавления", "Import preview")) },
        text = {
            LazyColumn(Modifier.heightIn(max = 390.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item { Text(ui("Готово: $ready · Повторы: $duplicates · На проверку: ${pending.size - ready}",
                    "Ready: $ready · Duplicates: $duplicates · To check: ${pending.size - ready}")) }
                itemsIndexed(pending) { index, row ->
                    Column {
                        Text(row.draft.word, style = MaterialTheme.typography.titleMedium)
                        if (row.duplicate || index in repeatedRows) {
                            Text(ui("Повторная запись · учебная история сохранится", "Duplicate · study history is kept"),
                                style = MaterialTheme.typography.bodySmall)
                        }
                        if (row.draft.categories.isNotEmpty()) Text(row.draft.categories.joinToString(" · "))
                        if (row.matches.size > 1) {
                            row.matches.forEach { option ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    RadioButton(row.selected?.id == option.id, { model.selectMatch(index, option) })
                                    Text("${option.pos} · ${option.translations.first()}")
                                }
                            }
                        } else {
                            val display = row.draft.translations.ifEmpty { row.selected?.translations.orEmpty() }
                            Text(display.firstOrNull() ?: ui("Нет перевода. Добавьте его вручную и повторите.", "No translation. Add it manually and try again."))
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                model.needsImportUnlock { locked ->
                    if (locked) requestUnlock(model::confirmImport) else model.confirmImport()
                }
            }, enabled = ready > 0) { Text(ui("Сохранить $ready", "Save $ready")) }
        },
        dismissButton = { TextButton(model::cancelImport) { Text(ui("Отмена", "Cancel")) } },
    )
}

@Composable
private fun SwitchLine(title: String, selected: Boolean, change: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .toggleable(value = selected, role = Role.Switch, onValueChange = change),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, Modifier.weight(1f))
        Switch(selected, onCheckedChange = null)
    }
}
