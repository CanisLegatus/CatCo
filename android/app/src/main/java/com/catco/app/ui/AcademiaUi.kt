package com.catco.app.ui

import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.catco.app.data.AcademySettings
import com.catco.app.data.PinResult
import com.catco.app.learning.Academia
import com.catco.app.learning.Skill

enum class UiLanguage(val title: String) {
    RU("Русский"), EN("English"), MIXED("Смешанный / Mixed"),
}

val LocalUiLanguage = compositionLocalOf { UiLanguage.RU }

@Composable
fun ui(ru: String, en: String, mixed: String = ru): String = when (LocalUiLanguage.current) {
    UiLanguage.RU -> ru
    UiLanguage.EN -> en
    UiLanguage.MIXED -> mixed
}

@Composable
fun Skill.title() = ui(label, english)

@Composable
fun StudyMode.title() = ui(title, english)

@Composable
fun Shelf.title() = ui(title, english)

@Composable
fun topicTitle(topic: String): String = Academia.lessons.firstOrNull { it.id == topic }?.let {
    ui(it.title, it.english)
} ?: if (topic == "language") ui("Грамматика и лексика", "Grammar and vocabulary") else topic

@Composable
fun ParentPinDialog(
    model: CatCoModel,
    creating: Boolean,
    changing: Boolean = false,
    onDismiss: () -> Unit,
    onGranted: () -> Unit,
) {
    var pin by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<PinResult?>(null) }
    var busy by remember { mutableStateOf(false) }
    val setPin = creating || changing
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = {
            Text(when {
                changing -> ui("Новый PIN", "New PIN")
                creating -> ui("Создайте PIN", "Create a PIN")
                else -> ui("Родительский режим", "Parent mode")
            })
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (setPin) ui("Четыре цифры защищают школьный словарь и учебные настройки.",
                    "Four digits protect the school dictionary and study settings.")
                else ui("Введите родительский PIN.", "Enter the parent PIN."))
                PinField(pin, ui("PIN", "PIN")) { pin = it; result = null }
                if (setPin) PinField(confirmation, ui("Повторите PIN", "Confirm PIN")) { confirmation = it }
                if (setPin && confirmation.length == 4 && confirmation != pin) {
                    Text(ui("PIN не совпадает.", "The PINs do not match."), color = MaterialTheme.colorScheme.error)
                }
                when (result) {
                    PinResult.WRONG -> Text(ui("Неверный PIN.", "Incorrect PIN."), color = MaterialTheme.colorScheme.error)
                    PinResult.WAIT -> Text(ui("Подождите 30 секунд перед следующей попыткой.",
                        "Wait 30 seconds before trying again."), color = MaterialTheme.colorScheme.error)
                    else -> Unit
                }
            }
        },
        confirmButton = {
            val keyboard = LocalSoftwareKeyboardController.current
            Button(enabled = !busy && pin.length == 4 && (!setPin || pin == confirmation), onClick = {
                busy = true
                if (setPin) model.savePin(pin, changing) { success ->
                    busy = false
                    if (success) {
                        keyboard?.hide()
                        onGranted()
                    }
                } else model.unlockParent(pin) {
                    busy = false
                    result = it
                    if (it == PinResult.OPEN) {
                        keyboard?.hide()
                        onGranted()
                    } else pin = ""
                }
            }) { Text(if (setPin) ui("Сохранить", "Save") else ui("Открыть", "Unlock")) }
        },
        dismissButton = { TextButton(onDismiss, enabled = !busy) { Text(ui("Отмена", "Cancel")) } },
    )
}

@Composable
private fun PinField(pin: String, label: String, change: (String) -> Unit) {
    OutlinedTextField(pin, { change(it.filter { digit -> digit in '0'..'9' }.take(4)) },
        modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        visualTransformation = PasswordVisualTransformation())
}

@Composable
fun ParentScreen(
    model: CatCoModel,
    settings: AcademySettings,
    schoolCount: Int,
    openSchool: () -> Unit,
    openProgress: () -> Unit,
    requestUnlock: (() -> Unit) -> Unit,
    onBack: () -> Unit,
) {
    var changePin by remember { mutableStateOf(false) }
    LazyColumn(contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { PageTitle(ui("Родительский кабинет", "Parent dashboard"), onBack) }
        if (!model.parentUnlocked) {
            item { ToyButton(ui("Открыть кабинет", "Unlock dashboard"), { requestUnlock {} }) }
        } else {
            item {
                AtlasLink(ui("Школьный словарь", "School dictionary"), "$schoolCount", Symbol.Book, onClick = openSchool)
            }
            item {
                AtlasLink(ui("Учебная статистика", "Study statistics"), null, Symbol.Chart, onClick = openProgress)
            }
            item {
                Panel {
                    Text(ui("Учебные настройки", "Study settings"), style = MaterialTheme.typography.titleLarge)
                    Text(ui("Дневная цель по заданиям", "Daily exercise goal"))
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf(5, 10, 20, 30).forEach { goal ->
                            FilterChip(settings.dailyGoal == goal,
                                onClick = { model.setStudyPolicy(goal, settings.prioritiseSchool) },
                                label = { Text("$goal") })
                        }
                    }
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(ui("Приоритет школьных слов", "Prioritise school vocabulary"), Modifier.weight(1f))
                        Switch(settings.prioritiseSchool, { model.setStudyPolicy(settings.dailyGoal, it) })
                    }
                }
            }
            item {
                TextButton(onClick = { changePin = true }) { Text(ui("Сменить PIN", "Change PIN")) }
                TextButton(onClick = model::lockParent) { Text(ui("Закрыть доступ", "Lock parent mode")) }
            }
        }
    }
    if (changePin && model.parentUnlocked) {
        ParentPinDialog(model, creating = false, changing = true,
            onDismiss = { changePin = false }, onGranted = { changePin = false })
    }
}

@Composable
fun AtlasLink(
    title: String,
    detail: String?,
    symbol: Symbol,
    color: androidx.compose.ui.graphics.Color = Paper,
    onClick: () -> Unit,
) {
    RaisedTile(Modifier.fillMaxWidth(), color = color, onClick = onClick, radius = 16) {
        Row(Modifier.fillMaxWidth().heightIn(min = 55.dp).padding(horizontal = 12.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(11.dp), verticalAlignment = Alignment.CenterVertically) {
            ToyIcon(symbol, null, Modifier.size(24.dp), Plum)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                if (detail != null) Text(detail, color = Muted, style = MaterialTheme.typography.bodySmall)
            }
            ToyIcon(Symbol.Chevron, null, Modifier.size(19.dp), Plum)
        }
    }
}
