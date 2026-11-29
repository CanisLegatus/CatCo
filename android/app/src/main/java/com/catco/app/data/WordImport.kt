package com.catco.app.data

import com.catco.app.learning.Word
import com.catco.app.learning.normaliseAnswer
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener

data class WordDraft(
    val word: String,
    val ipa: String = "",
    val translations: List<String> = emptyList(),
    val pos: String = "",
    val categories: List<String> = emptyList(),
    val school: Boolean = false,
    val grade: Int? = null,
    val unit: String? = null,
    val lesson: Int? = null,
)

data class PendingWord(
    val draft: WordDraft,
    val matches: List<Word>,
    val selected: Word? = matches.singleOrNull(),
    val alreadySaved: Set<String> = emptySet(),
) {
    val identity get() = selected?.id ?: WordImport.customId(draft)
    val ready get() = selected != null || (matches.isEmpty() && draft.translations.isNotEmpty())
    val duplicate get() = ready && identity in alreadySaved
}

object WordImport {
    const val MAX_BYTES = 1_048_576

    fun parse(text: String): List<WordDraft> {
        val parser = JSONTokener(text)
        val words = when (val root = parser.nextValue()) {
            is JSONArray -> root
            is JSONObject -> {
                require(root.optInt("schema_version", 1) == 1) { "Поддерживается schema_version 1" }
                require(root.optString("locale", "en-GB") == "en-GB") { "Поддерживается locale en-GB" }
                root.getJSONArray("words")
            }
            else -> error("Ожидается объект со списком words или массив слов")
        }
        require(parser.nextClean() == '\u0000') { "Лишний текст после JSON" }
        require(words.length() in 1..1000) { "В файле должно быть от 1 до 1000 слов" }
        return List(words.length()) { index ->
            try {
                val value = words.get(index)
                val draft = when (value) {
                    is String -> WordDraft(value, school = true)
                    is JSONObject -> WordDraft(
                        word = value.getString("word"),
                        ipa = value.optString("ipa"),
                        translations = value.strings("translations"),
                        pos = value.optString("part_of_speech"),
                        categories = value.strings("categories"),
                        school = value.optBoolean("school", true),
                        grade = value.optInt("grade").takeIf { it > 0 },
                        unit = value.optString("unit").takeIf { it.isNotBlank() },
                        lesson = value.optInt("lesson").takeIf { it > 0 },
                    )
                    else -> error("Запись должна быть строкой или объектом")
                }
                validate(draft)
            } catch (failure: Exception) {
                throw IllegalArgumentException("Запись ${index + 1}. ${failure.message}", failure)
            }
        }
    }

    fun validate(draft: WordDraft): WordDraft {
        val lemma = draft.word.trim().replace('’', '\'').replace(Regex("\\s+"), " ")
        require(lemma.length in 1..120 && Regex("[A-Za-z]+(?:[-' ][A-Za-z]+)*").matches(lemma)) {
            "Укажите английское слово или выражение"
        }
        require(draft.ipa.length <= 160) { "Слишком длинная транскрипция" }
        require(draft.translations.size <= 20 && draft.translations.all { it.length <= 240 }) {
            "Допустимо до 20 переводов по 240 символов"
        }
        require(draft.categories.size <= 20 && draft.categories.all { it.length <= 80 }) {
            "Допустимо до 20 категорий по 80 символов"
        }
        require((draft.unit?.length ?: 0) <= 120 && draft.pos.length <= 30) { "Слишком длинное поле" }
        return draft.copy(
            word = lemma,
            ipa = draft.ipa.trim(),
            translations = draft.translations.map(String::trim).filter(String::isNotEmpty).distinct(),
            categories = draft.categories.map(String::trim).filter(String::isNotEmpty).distinct(),
        )
    }

    fun customId(draft: WordDraft) = "local:${normaliseAnswer(draft.word)}:${normaliseAnswer(draft.pos)}"

    private fun JSONObject.strings(key: String): List<String> {
        if (!has(key)) return emptyList()
        val items = getJSONArray(key)
        return List(items.length()) { items.getString(it) }
    }
}
