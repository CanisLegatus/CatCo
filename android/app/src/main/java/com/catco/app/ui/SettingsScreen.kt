package com.catco.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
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
import com.catco.app.R
import com.catco.app.data.PlayerSettings

private enum class SettingsInfo(val title: String) {
    SOURCES("Источники словаря"), ABOUT("О приложении"), PRIVACY("Конфиденциальность"),
}

@Composable
fun SettingsScreen(settings: PlayerSettings, available: Boolean, toggleVoice: (Boolean) -> Unit, onBack: () -> Unit) {
    var info by rememberSaveable { mutableStateOf<SettingsInfo?>(null) }
    LazyColumn(contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(13.dp)) {
        item { PageTitle("Настройки", onBack) }
        item { Art(R.drawable.toy_tutor, Modifier.fillMaxWidth().heightIn(max = 150.dp)) }
        item {
            SettingsGroup("Обучение") {
                SettingsRow(Symbol.Speaker, "Британский голос",
                    modifier = Modifier.toggleable(settings.voice, role = Role.Switch, onValueChange = toggleVoice)) {
                    Switch(settings.voice, onCheckedChange = null)
                }
                HorizontalDivider(color = Line)
                SettingsRow(Symbol.Download, "Офлайн-озвучка",
                    detail = if (available) "Доступна" else
                        "Установите офлайн-голос English (United Kingdom) в настройках синтеза речи Android.")
                HorizontalDivider(color = Line)
                SettingsLink(Symbol.Book, SettingsInfo.SOURCES) { info = it }
            }
        }
        item {
            SettingsGroup("О приложении") {
                SettingsLink(Symbol.Info, SettingsInfo.ABOUT) { info = it }
                HorizontalDivider(color = Line)
                SettingsLink(Symbol.Shield, SettingsInfo.PRIVACY) { info = it }
            }
        }
    }
    info?.let { detail ->
        val uri = LocalUriHandler.current
        AlertDialog(
            onDismissRequest = { info = null },
            title = { Text(detail.title) },
            text = {
                Column {
                    when (detail) {
                        SettingsInfo.SOURCES -> {
                            Text("Словарные материалы — Wiktionary / Kaikki, CC BY-SA 4.0.")
                            TextButton({ uri.openUri("https://kaikki.org/ruwiktionary/") }) { Text("Открыть Kaikki") }
                        }
                        SettingsInfo.ABOUT -> Text("CatCo Genesis · ${BuildConfig.VERSION_NAME}\nАнглийская лексика и интервальные повторения.")
                        SettingsInfo.PRIVACY -> Text("Словари, ответы и баланс хранятся на устройстве. Для произношения используется установленный в Android офлайн-голос.")
                    }
                }
            },
            confirmButton = { TextButton({ info = null }) { Text("Готово") } },
        )
    }
}

@Composable
private fun SettingsGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    RaisedTile(Modifier.fillMaxWidth()) {
        Column {
            Text(title, Modifier.fillMaxWidth().background(Lilac).padding(horizontal = 14.dp, vertical = 7.dp),
                style = MaterialTheme.typography.titleLarge)
            content()
        }
    }
}

@Composable
private fun SettingsRow(symbol: Symbol, label: String, modifier: Modifier = Modifier, detail: String? = null,
                        trailing: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().then(modifier).heightIn(min = 49.dp).padding(horizontal = 12.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        ToyIcon(symbol, null, Modifier.size(23.dp), Plum)
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.titleMedium)
            if (detail != null) Text(detail, style = MaterialTheme.typography.bodySmall, color = Muted)
        }
        trailing()
    }
}

@Composable
private fun SettingsLink(symbol: Symbol, info: SettingsInfo, onClick: (SettingsInfo) -> Unit) {
    SettingsRow(symbol, info.title, Modifier.clickable(role = Role.Button) { onClick(info) }) {
        ToyIcon(Symbol.Chevron, null, Modifier.size(18.dp), Plum)
    }
}
