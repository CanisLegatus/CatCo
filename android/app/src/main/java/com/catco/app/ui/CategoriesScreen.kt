package com.catco.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.catco.app.R

private data class IllustratedCategory(
    val category: String,
    val art: Int,
    val tint: Color,
    val base: Color,
    val label: String = category,
)

private val illustratedCategories = listOf(
    IllustratedCategory("Животные", R.drawable.toy_animals, Peach, Line),
    IllustratedCategory("Транспорт", R.drawable.toy_transport, Paper, Line),
    IllustratedCategory("Еда и напитки", R.drawable.toy_food, Lilac, Line, "Еда"),
    IllustratedCategory("Дом", R.drawable.toy_house, Sage, Line),
    IllustratedCategory("Природа", R.drawable.toy_nature, Paper, Line),
    IllustratedCategory("Семья", R.drawable.toy_family, Peach, Line),
)

@Composable
fun CategoriesScreen(
    categories: List<Pair<String, Int>>,
    onBack: () -> Unit,
    onChoose: (String?) -> Unit,
) {
    BackHandler(onBack = onBack)
    var filter by rememberSaveable { mutableStateOf("") }
    val (featured, others) = remember(categories, filter) {
        val available = categories.map { it.first }.toSet()
        val featured = illustratedCategories.filter { it.category in available &&
            (it.category.contains(filter, true) || it.label.contains(filter, true)) }
        val featuredNames = featured.map { it.category }.toSet()
        val others = categories.filter { (name, _) -> name !in featuredNames && name.contains(filter, true) }
        featured to others
    }
    LazyColumn(contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { PageTitle(ui("Категории", "Categories"), onBack) }
        if (filter.isBlank()) {
            items(featured.chunked(2)) { row -> IllustratedCategoryRow(row, onChoose) }
        }
        item {
            OutlinedTextField(filter, { filter = it.take(80) }, Modifier.fillMaxWidth(), singleLine = true,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
                leadingIcon = { ToyIcon(Symbol.Search, null, Modifier.size(22.dp), Plum) },
                label = { Text(ui("Поиск категории", "Find a category")) })
        }
        if (filter.isNotBlank()) {
            items(featured.chunked(2)) { row -> IllustratedCategoryRow(row, onChoose) }
        }
        if (filter.isBlank()) item {
            TextButton(onClick = { onChoose(null) }) { Text(ui("Все категории", "All categories")) }
        }
        if (others.isNotEmpty()) {
            if (featured.isNotEmpty() && filter.isBlank()) {
                item { Text(ui("Другие категории", "Other categories"), style = MaterialTheme.typography.headlineMedium) }
            }
            items(others, key = { it.first }) { (name, count) ->
                RaisedTile(Modifier.fillMaxWidth(), radius = 17, onClick = { onChoose(name) }) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                        Text(count.toString(), color = Muted, style = MaterialTheme.typography.labelMedium)
                        ToyIcon(Symbol.Chevron, null, Modifier.size(18.dp), Plum)
                    }
                }
            }
        } else if (featured.isEmpty()) {
            item { Text(if (filter.isBlank()) ui("В этой подборке пока нет категорий.", "No categories in this collection.") else ui("Категории не найдены.", "No categories found.")) }
        }
    }
}

@Composable
private fun IllustratedCategoryRow(row: List<IllustratedCategory>, onChoose: (String) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        row.forEach { tile ->
            RaisedTile(Modifier.weight(1f).aspectRatio(1f), color = tile.tint, base = tile.base,
                radius = 23, onClick = { onChoose(tile.category) }) {
                Column(Modifier.fillMaxSize().padding(horizontal = 5.dp, vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Art(tile.art, Modifier.fillMaxWidth().weight(1f))
                    Text(tile.label, style = MaterialTheme.typography.titleMedium, color = Ink,
                        textAlign = TextAlign.Center)
                }
            }
        }
        if (row.size == 1) Box(Modifier.weight(1f))
    }
}
