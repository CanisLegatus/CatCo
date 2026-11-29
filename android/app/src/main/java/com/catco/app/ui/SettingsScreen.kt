package com.catco.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.catco.app.BuildConfig
import com.catco.app.data.PlayerSettings

private enum class Info(val ru: String, val en: String) {
    SOURCES("Источники словаря", "Dictionary sources"),
    ABOUT("О приложении", "About"),
    PRIVACY("Конфиденциальность", "Privacy"),
}

@Composable
fun SettingsScreen(
    settings: PlayerSettings,
    available: Boolean,
    toggleVoice: (Boolean) -> Unit,
    currentLanguage: UiLanguage,
    changeLanguage: (UiLanguage) -> Unit,
    openParent: () -> Unit,
    onBack: () -> Unit,
) {
    var info by rememberSaveable { mutableStateOf<Info?>(null) }
    LazyColumn(contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(11.dp)) {
        item { PageTitle(ui("Настройки", "Settings", "Settings"), onBack) }
        item {
            Panel {
                Text(ui("Язык интерфейса", "Interface language"), style = MaterialTheme.typography.titleLarge)
                Column(Modifier.selectableGroup()) {
                    UiLanguage.entries.forEach { language ->
                        val chosen = language == currentLanguage
                        Row(Modifier.fillMaxWidth().selectable(chosen, role = Role.RadioButton) { changeLanguage(language) },
                            verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(chosen, onClick = { changeLanguage(language) })
                            Text(language.title)
                        }
                    }
                }
            }
        }
        item {
            Panel {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(ui("Британский голос в словаре", "British dictionary voice"), Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium)
                    Switch(settings.voice, onCheckedChange = toggleVoice)
                }
                if (!available) Text(ui("Для озвучки словаря скачайте голос English (United Kingdom) в настройках Android.",
                    "Download an offline English (United Kingdom) voice in Android settings for dictionary audio."), color = Muted)
                Text(ui("Звук в уроках и диктантах включён в приложение.", "Lesson and dictation audio is bundled."), color = Muted)
            }
        }
        item { AtlasLink(ui("Родительский режим", "Parent mode"), null, Symbol.Lock, Lilac, openParent) }
        item { AtlasLink(ui(Info.SOURCES.ru, Info.SOURCES.en), null, Symbol.Book) { info = Info.SOURCES } }
        item { AtlasLink(ui(Info.ABOUT.ru, Info.ABOUT.en), null, Symbol.Info) { info = Info.ABOUT } }
        item { AtlasLink(ui(Info.PRIVACY.ru, Info.PRIVACY.en), null, Symbol.Shield) { info = Info.PRIVACY } }
    }
    info?.let { detail ->
        val uri = LocalUriHandler.current
        AlertDialog(
            onDismissRequest = { info = null },
            title = { Text(ui(detail.ru, detail.en)) },
            text = {
                Column {
                    when (detail) {
                        Info.SOURCES -> {
                            Text(ui("Словарные материалы — Wiktionary / Kaikki, CC BY-SA 4.0.",
                                "Dictionary materials come from Wiktionary / Kaikki, CC BY-SA 4.0."))
                            TextButton({ uri.openUri("https://kaikki.org/ruwiktionary/") }) {
                                Text(ui("Открыть Kaikki", "Open Kaikki"))
                            }
                        }
                        Info.ABOUT -> Text("CatCo Academia · ${BuildConfig.VERSION_NAME}")
                        Info.PRIVACY -> Text(ui("Словари, ответы и баланс хранятся на устройстве.",
                            "Your saved words, answers and balance stay on this device."))
                    }
                }
            },
            confirmButton = { TextButton({ info = null }) { Text(ui("Готово", "Done")) } },
        )
    }
}
