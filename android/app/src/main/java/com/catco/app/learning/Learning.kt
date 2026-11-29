package com.catco.app.learning

import java.text.Normalizer
import java.util.Locale
import java.util.UUID
import org.json.JSONArray

enum class Skill(val label: String) {
    EN_RU("Английский → русский"),
    RU_EN("Русский → английский"),
    SPELLING("Написание"),
}

data class Word(
    val id: String,
    val word: String,
    val ipa: String,
    val translations: List<String>,
    val pos: String = "",
    val categories: List<String> = emptyList(),
    val source: String = "",
    val ipaSource: String = "",
    val personal: Boolean = false,
    val school: Boolean = false,
    val grade: Int? = null,
    val unit: String? = null,
    val lesson: Int? = null,
)

data class Question(
    val word: Word,
    val skill: Skill,
    val choices: List<String> = emptyList(),
    val id: String = UUID.randomUUID().toString(),
) {
    val prompt get() = if (skill == Skill.EN_RU) word.word else word.translations.first()
    val answer get() = if (skill == Skill.EN_RU) word.translations.first() else word.word

    fun accepts(input: String): Boolean {
        val expected = if (skill == Skill.EN_RU) word.translations.flatMap {
            val plain = it.replace(Regex("\\([^)]*\\)"), "").trim()
            it.split(Regex("[,;]")) + plain.split(Regex("[,;]")) + listOf(it, plain)
        } else {
            listOf(word.word)
        }
        val typed = normaliseAnswer(input)
        return typed.isNotEmpty() && expected.any { normaliseAnswer(it) == typed }
    }
}

fun normaliseAnswer(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFC)
    .lowercase(Locale.ROOT).replace('’', '\'').replace('ё', 'е').replace("\u0301", "")
    .trim().trimEnd('.', '!', '?').replace(Regex("\\s+"), " ")

fun String.toJsonItems(): List<String> = JSONArray(this).let { values ->
    List(values.length()) { values.getString(it) }
}

fun List<String>.toJsonArrayString(): String = JSONArray(this).toString()
