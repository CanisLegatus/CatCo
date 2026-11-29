@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.catco.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
    showCategories: (Boolean) -> Unit,
) {
    var shelfName by rememberSaveable { mutableStateOf(Shelf.GENERAL.name) }
    val shelf = Shelf.valueOf(shelfName)
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    var add by rememberSaveable { mutableStateOf(false) }
    var pages by remember(query, category) { mutableIntStateOf(1) }
    var loadedPages by remember(query, category) { mutableIntStateOf(0) }
    var builtIn by remember(query, category) { mutableStateOf<List<Word>>(emptyList()) }
    var more by remember(query, category) { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { file ->
        if (file != null) scope.launch {
            try {
                val text = withContext(Dispatchers.IO) {
                    val bytes = ByteArrayOutputStream()
                    checkNotNull(context.contentResolver.openInputStream(file)) { "Файл не удалось открыть" }.use {
                        val buffer = ByteArray(8192)
                        while (true) {
                            val count = it.read(buffer)
                            if (count == -1) break
                            require(bytes.size() + count <= WordImport.MAX_BYTES) { "Файл больше 1 МБ" }
                            bytes.write(buffer, 0, count)
                        }
                    }
                    bytes.toString(Charsets.UTF_8.name())
                }
                model.previewImport(text)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                model.report(failure.message ?: "Файл не удалось прочитать")
            }
        }
    }
    LaunchedEffect(query, category, pages, shelf, model.total) {
        if (shelf != Shelf.GENERAL || model.total == null || loadedPages == pages) return@LaunchedEffect
        if (pages == 1) delay(150)
        try {
            val batch = model.repository.browse(query, category, PAGE_SIZE, builtIn.size)
            builtIn = builtIn + batch
            more = batch.size == PAGE_SIZE
            loadedPages = pages
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            model.report(failure.message ?: "Поиск недоступен")
        }
    }

    val local = saved.filter { if (shelf == Shelf.PERSONAL) it.personal else it.school }
    val results = if (shelf == Shelf.GENERAL) builtIn else local.filter { entry ->
        (query.isBlank() || entry.word.contains(query, true) || entry.translations.any { it.contains(query, true) }) &&
            (category == null || category in entry.categories)
    }
    val tags = if (shelf == Shelf.GENERAL) {
        model.categories.map { it.category to it.total }
    } else {
        local.flatMap { it.categories }.groupingBy { it }.eachCount().entries.sortedBy { it.key }
            .map { it.key to it.value }
    }

    if (categoriesVisible) {
        CategoriesScreen(tags, onBack = { showCategories(false) }) {
            category = it
            showCategories(false)
        }
        return
    }

    LazyColumn(contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { PageTitle("Словарь") }
        item {
            OutlinedTextField(query, { query = it.take(150) }, Modifier.fillMaxWidth(), singleLine = true,
                shape = RoundedCornerShape(24.dp),
                leadingIcon = { ToyIcon(Symbol.Search, null, Modifier.size(23.dp), Plum) },
                colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = Paper,
                    focusedContainerColor = Paper, unfocusedBorderColor = Line),
                placeholder = { Text("Найти слово") })
        }
        item {
            RaisedTile(Modifier.fillMaxWidth(), radius = 21) {
                Row(Modifier.fillMaxWidth().selectableGroup().padding(3.dp)) {
                    listOf(Shelf.GENERAL, Shelf.PERSONAL, Shelf.SCHOOL).forEach { tab ->
                        val selected = shelf == tab
                        val shape = RoundedCornerShape(17.dp)
                        Text(tab.title, modifier = Modifier.weight(1f).clip(shape)
                            .background(if (selected) Plum else Color.Transparent)
                            .selectable(selected = selected, role = Role.Tab) {
                                if (!selected) {
                                    shelfName = tab.name
                                    category = null
                                }
                            }.padding(vertical = 10.dp), textAlign = TextAlign.Center,
                            color = if (selected) Paper else Ink, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
        item {
            RaisedTile(Modifier.fillMaxWidth(), color = Lilac, base = Color(0xFFBD8CD6),
                onClick = { showCategories(true) }) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Art(R.drawable.toy_books, Modifier.size(62.dp))
                    Text(category ?: "Категории", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                    ToyIcon(Symbol.Chevron, null, Modifier.size(22.dp), Plum)
                }
            }
        }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                TextButton(onClick = { add = true }) { Text("Добавить") }
                TextButton(onClick = { import.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }) {
                    Text("Импорт JSON")
                }
            }
        }
        if (results.isEmpty()) item {
            when {
                shelf == Shelf.SCHOOL && local.isEmpty() -> Text("Школьный словарь пуст. Добавьте слова или импортируйте список.")
                shelf == Shelf.PERSONAL && local.isEmpty() -> Text("Сохраните слова из общего словаря или добавьте свои.")
                shelf == Shelf.GENERAL && loadedPages == 0 -> Text("Загрузка словаря…")
                else -> Text("Ничего не найдено.")
            }
        }
        items(results, key = { it.id }) { entry ->
            RaisedTile(Modifier.fillMaxWidth(), radius = 19) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button) { model.open(entry) }
                        .padding(horizontal = 7.dp, vertical = 5.dp)) {
                        Text(entry.word, style = MaterialTheme.typography.titleLarge)
                        if (entry.ipa.isNotBlank()) Text(entry.ipa, style = MaterialTheme.typography.bodySmall, color = Muted)
                        Text(entry.translations.first(), style = MaterialTheme.typography.bodyMedium, color = Muted,
                            maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    if (pronounce != null) {
                        ToyIconButton(Symbol.Speaker, "Произнести ${entry.word}", { pronounce(entry.word) }, accent = true)
                    }
                }
            }
        }
        if (shelf == Shelf.GENERAL && more) item {
            TextButton(onClick = { pages++ }, enabled = pages == loadedPages) { Text("Показать ещё") }
        }
    }
    if (add) AddWordDialog(initialSchool = shelf == Shelf.SCHOOL, onDismiss = { add = false }) { draft ->
        model.previewDraft(draft)
        add = false
    }
    model.word?.let { DetailDialog(it, model::closeWord, model::updateWord, pronounce) }
    if (model.draftPreview.isNotEmpty()) ImportPreview(model)
}

@Composable
private fun DetailDialog(word: Word, onDismiss: () -> Unit, save: (Word) -> Unit, pronounce: ((String) -> Unit)?) {
    val uri = LocalUriHandler.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(word.word) },
        text = {
            Column(
                Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (word.ipa.isNotBlank()) Text(word.ipa)
                if (pronounce != null) TextButton(onClick = { pronounce(word.word) }) { Text("Произнести") }
                HorizontalDivider()
                SwitchLine("Мой словарь", word.personal) { save(word.copy(personal = it)) }
                SwitchLine("Школьный словарь", word.school) { save(word.copy(school = it)) }
                HorizontalDivider()
                word.translations.forEach { Text(it) }
                if (word.categories.isNotEmpty()) Text(word.categories.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall)
                if (word.school) {
                    val placement = listOfNotNull(word.grade?.let { "$it класс" }, word.unit, word.lesson?.let { "Урок $it" })
                    if (placement.isNotEmpty()) Text(placement.joinToString(" · "))
                }
                if (word.source.isNotBlank()) {
                    TextButton(onClick = { uri.openUri(word.source) }) { Text("Источник перевода · CC BY-SA 4.0") }
                    if (word.ipaSource.isNotBlank() && word.ipaSource != word.source) {
                        TextButton(onClick = { uri.openUri(word.ipaSource) }) { Text("Источник IPA") }
                    }
                }
            }
        },
        confirmButton = { TextButton(onDismiss) { Text("Готово") } },
    )
}

@Composable
private fun AddWordDialog(initialSchool: Boolean, onDismiss: () -> Unit, submit: (WordDraft) -> Unit) {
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
        title = { Text("Добавить слово") },
        text = {
            Column(Modifier.heightIn(max = 430.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(word, { word = it }, label = { Text("Английское слово") }, singleLine = true)
                OutlinedTextField(translation, { translation = it }, label = { Text("Переводы через ;") })
                OutlinedTextField(ipa, { ipa = it }, label = { Text("Британская IPA") }, singleLine = true)
                OutlinedTextField(tags, { tags = it }, label = { Text("Категории через ;") })
                SwitchLine("Школьное слово", school) { school = it }
                if (school) {
                    OutlinedTextField(grade, { grade = it.filter(Char::isDigit).take(2) }, label = { Text("Класс") })
                    OutlinedTextField(unit, { unit = it }, label = { Text("Раздел") })
                    OutlinedTextField(lesson, { lesson = it.filter(Char::isDigit).take(4) }, label = { Text("Урок") })
                }
            }
        },
        confirmButton = {
            Button(enabled = word.isNotBlank(), onClick = {
                submit(WordDraft(word, ipa, translation.split(';'), categories = tags.split(';'), school = school,
                    grade = grade.toIntOrNull(), unit = unit.takeIf(String::isNotBlank), lesson = lesson.toIntOrNull()))
            }) { Text("Предпросмотр") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Отмена") } },
    )
}

@Composable
private fun ImportPreview(model: CatCoModel) {
    val pending = model.draftPreview
    val ready = pending.count { it.ready }
    val repeatedRows = pending.withIndex().filter { it.value.ready }
        .groupBy { it.value.identity }.values.flatMap { it.drop(1) }.map { it.index }.toSet()
    AlertDialog(
        onDismissRequest = model::cancelImport,
        title = { Text("Предпросмотр добавления") },
        text = {
            LazyColumn(Modifier.heightIn(max = 390.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item { Text("Готово к добавлению: $ready из ${pending.size}. Новые категории будут созданы при сохранении.") }
                itemsIndexed(pending) { index, row ->
                    Column {
                        Text(row.draft.word, style = MaterialTheme.typography.titleMedium)
                        if (row.duplicate || index in repeatedRows) {
                            Text("Повторная запись · учебная история сохранится",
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
                            Text(display.firstOrNull() ?: "Нет перевода. Добавьте его вручную и повторите.")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = model::confirmImport, enabled = ready > 0) { Text("Сохранить $ready") }
        },
        dismissButton = { TextButton(model::cancelImport) { Text("Отмена") } },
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
