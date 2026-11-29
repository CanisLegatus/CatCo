package com.catco.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.catco.app.data.CatCoRepository
import com.catco.app.data.CategoryCount
import com.catco.app.data.PendingWord
import com.catco.app.data.WordDraft
import com.catco.app.data.WordImport
import com.catco.app.learning.Question
import com.catco.app.learning.Skill
import com.catco.app.learning.Word
import com.catco.app.learning.normaliseAnswer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

enum class Shelf(val title: String) {
    GENERAL("Общий"), PERSONAL("Мой"), SCHOOL("Школьный"), TOPIC("Тема"), DUE("К повторению"),
}

enum class StudyMode(val title: String, val skill: Skill?) {
    FLASHCARDS("Карточки", null), EN_RU(Skill.EN_RU.label, Skill.EN_RU),
    RU_EN(Skill.RU_EN.label, Skill.RU_EN), SPELLING(Skill.SPELLING.label, Skill.SPELLING),
    REVIEW("Интервальное повторение", null),
}

data class StudyItem(val word: Word, val question: Question? = null)

data class StudySession(val mode: StudyMode, val items: List<StudyItem>, val index: Int = 0, val correct: Int = 0) {
    val current get() = items.getOrNull(index)
}

class CatCoModel(val repository: CatCoRepository) : ViewModel() {
    var total by mutableStateOf<Int?>(null)
        private set
    var categories by mutableStateOf<List<CategoryCount>>(emptyList())
        private set
    var word by mutableStateOf<Word?>(null)
        private set
    var draftPreview by mutableStateOf<List<PendingWord>>(emptyList())
        private set
    var session by mutableStateOf<StudySession?>(null)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    init {
        work {
            repository.initialise()
            total = repository.total()
            categories = repository.categories()
        }
    }

    fun open(word: Word) = work { this.word = repository.resolve(word) }
    fun closeWord() { word = null }
    fun clearError() { error = null }
    fun setVoice(voice: Boolean) = work { repository.setVoice(voice) }

    fun updateWord(word: Word) = work {
        repository.save(word)
        this.word = repository.resolve(word)
    }

    fun previewDraft(draft: WordDraft) = work {
        draftPreview = listOf(repository.prepare(WordImport.validate(draft)))
    }

    fun previewImport(text: String) = work {
        draftPreview = WordImport.parse(text).map { repository.prepare(it) }
    }

    fun selectMatch(index: Int, match: Word) {
        draftPreview = draftPreview.mapIndexed { position, row ->
            if (position == index) row.copy(selected = match) else row
        }
    }

    fun cancelImport() { draftPreview = emptyList() }

    fun confirmImport() = work {
        repository.importWords(draftPreview)
        draftPreview = emptyList()
    }

    fun start(shelf: Shelf, mode: StudyMode, category: String?) = work {
        val source = when (shelf) {
            Shelf.PERSONAL -> repository.words.first().filter { it.personal }
            Shelf.SCHOOL -> repository.words.first().filter { it.school }
            Shelf.TOPIC -> {
                val topic = checkNotNull(category) { "Выберите тему" }
                val saved = repository.words.first().filter { topic in it.categories && (it.personal || it.school) }
                (saved + repository.topicWords(topic)).distinctBy { it.id }
            }
            Shelf.DUE, Shelf.GENERAL -> emptyList()
        }
        val items = if (shelf == Shelf.DUE || mode == StudyMode.REVIEW) {
            repository.cards.first().filter { it.dueAt <= System.currentTimeMillis() }.take(20).mapNotNull { state ->
                repository.word(state.entryId)?.let { StudyItem(it, Question(it, Skill.valueOf(state.skill))) }
            }
        } else {
            source.shuffled().take(20).map { word ->
                StudyItem(word, mode.skill?.let { skill -> makeQuestion(word, skill, source) })
            }
        }
        check(items.isNotEmpty()) { "В этой подборке пока нет слов для занятия" }
        session = StudySession(mode, items)
    }

    fun submit(question: Question, answer: String, done: (Boolean?) -> Unit) = work {
        var recorded: Boolean? = null
        try {
            recorded = repository.answer(question, answer)
        } finally {
            done(recorded)
        }
    }

    fun advance(correct: Boolean) {
        session = session?.let { it.copy(index = it.index + 1, correct = it.correct + if (correct) 1 else 0) }
    }

    fun exitSession() { session = null }

    fun report(message: String) { error = message }

    private fun work(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                android.util.Log.e("CatCo", "Operation failed", failure)
                error = failure.message ?: "Действие не выполнено"
            }
        }
    }

    private fun makeQuestion(word: Word, skill: Skill, source: List<Word>): Question {
        if (skill != Skill.RU_EN) return Question(word, skill)
        val matching = word.translations.map(::normaliseAnswer).toSet()
        val wrong = source.shuffled().filter { candidate ->
            candidate.pos == word.pos && candidate.id != word.id &&
                candidate.translations.none { normaliseAnswer(it) in matching }
        }.map { it.word }.distinct().filterNot { normaliseAnswer(it) == normaliseAnswer(word.word) }.take(3)
        return Question(word, skill, if (wrong.size >= 2) (wrong + word.word).shuffled() else emptyList())
    }
}
