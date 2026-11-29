package com.catco.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.catco.app.data.Attempt
import com.catco.app.data.CatCoRepository
import com.catco.app.data.PinResult
import com.catco.app.data.CategoryCount
import com.catco.app.data.PendingWord
import com.catco.app.data.WordDraft
import com.catco.app.data.WordImport
import com.catco.app.learning.Academia
import com.catco.app.learning.LessonWord
import com.catco.app.learning.UnitLesson
import com.catco.app.learning.Question
import com.catco.app.learning.Skill
import com.catco.app.learning.Word
import com.catco.app.learning.normaliseAnswer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

enum class Shelf(val title: String, val english: String) {
    GENERAL("Общий", "General"), PERSONAL("Мой", "Personal"), SCHOOL("Школьный", "School"),
    TOPIC("Тема", "Topic"), DUE("К повторению", "Due"),
}

enum class StudyMode(val title: String, val english: String, val skill: Skill? = null) {
    FLASHCARDS("Карточки", "Flashcards"),
    EN_RU(Skill.EN_RU.label, Skill.EN_RU.english, Skill.EN_RU),
    RU_EN(Skill.RU_EN.label, Skill.RU_EN.english, Skill.RU_EN),
    SPELLING(Skill.SPELLING.label, Skill.SPELLING.english, Skill.SPELLING),
    REVIEW("Интервальное повторение", "Spaced review"),
    LESSON("Урок", "Lesson"),
    LISTENING(Skill.LISTENING.label, Skill.LISTENING.english, Skill.LISTENING),
    DICTATION(Skill.DICTATION.label, Skill.DICTATION.english, Skill.DICTATION),
    PLURAL(Skill.PLURAL.label, Skill.PLURAL.english, Skill.PLURAL),
    IRREGULAR(Skill.IRREGULAR.label, Skill.IRREGULAR.english, Skill.IRREGULAR),
    PHRASAL(Skill.PHRASAL.label, Skill.PHRASAL.english, Skill.PHRASAL),
    RELATIONS(Skill.RELATIONS.label, Skill.RELATIONS.english, Skill.RELATIONS),
    SENTENCE(Skill.SENTENCE.label, Skill.SENTENCE.english, Skill.SENTENCE),
    EXAM("Смешанный экзамен", "Mixed exam"),
    MISTAKES("Работа над ошибками", "Review mistakes");

    val usesShelf get() = this == FLASHCARDS || skill?.spaced == true
}

data class StudyItem(
    val word: Word,
    val question: Question? = null,
    val lessonWord: LessonWord? = null,
    val audio: String? = null,
)

data class StudySession(
    val mode: StudyMode,
    val items: List<StudyItem>,
    val balanceBefore: Int,
    val lesson: UnitLesson? = null,
    val index: Int = 0,
    val correct: Int = 0,
    val mistakes: List<Question> = emptyList(),
) {
    val current get() = items.getOrNull(index)
    val assessed get() = items.count { it.question != null }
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
    private var pinVersion = 0
    var parentUnlocked by mutableStateOf(false)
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

    fun setPersonal(word: Word, personal: Boolean) = work {
        val updated = repository.setMembership(word, personal = personal)
        if (this.word?.id == word.id) this.word = updated
    }

    fun setSchool(word: Word, school: Boolean) = work {
        requireParent()
        val updated = repository.setMembership(word, school = school)
        if (this.word?.id == word.id) this.word = updated
    }

    fun updateSchoolWord(word: Word, grade: Int?, unit: String?, lesson: Int?) = work {
        requireParent()
        val updated = repository.updateSchoolWord(word, grade, unit, lesson)
        if (this.word?.id == word.id) this.word = updated
    }

    fun previewDraft(draft: WordDraft) = work {
        draftPreview = listOf(repository.prepare(WordImport.validate(draft)))
    }

    fun previewImport(text: String, school: Boolean) = work {
        draftPreview = WordImport.parse(text).map { repository.prepare(if (school) it.copy(school = true) else it) }
    }

    fun selectMatch(index: Int, match: Word) {
        draftPreview = draftPreview.mapIndexed { position, row ->
            if (position == index) row.copy(selected = match) else row
        }
    }

    fun cancelImport() { draftPreview = emptyList() }

    fun confirmImport() = work {
        val pending = draftPreview
        if (!parentUnlocked && pending.any { row ->
                row.ready && (row.draft.school || repository.word(row.identity)?.school == true)
            }) requireParent()
        repository.importWords(pending)
        draftPreview = emptyList()
    }

    fun needsImportUnlock(done: (Boolean) -> Unit) = work {
        done(!parentUnlocked && draftPreview.any { row ->
            row.ready && (row.draft.school || repository.word(row.identity)?.school == true)
        })
    }

    fun setLanguage(language: UiLanguage) = work { repository.setLanguage(language.name) }

    fun setStudyPolicy(goal: Int, prioritiseSchool: Boolean) = work {
        requireParent()
        repository.setStudyPolicy(goal, prioritiseSchool)
    }

    fun lockParent() {
        pinVersion++
        parentUnlocked = false
    }

    fun unlockParent(pin: String, done: (PinResult?) -> Unit) = work {
        val version = pinVersion
        var result: PinResult? = null
        try {
            val checked = repository.unlockPin(pin)
            if (version == pinVersion) {
                if (checked == PinResult.OPEN) parentUnlocked = true
                result = checked
            }
        } finally {
            done(result)
        }
    }

    fun savePin(pin: String, replacing: Boolean, done: (Boolean) -> Unit) = work {
        val version = pinVersion
        var opened = false
        try {
            if (replacing) requireParent()
            repository.savePin(pin, replacing)
            if (version == pinVersion) {
                parentUnlocked = true
                opened = true
            }
        } finally {
            done(opened)
        }
    }

    private fun requireParent() = check(parentUnlocked) { "Unlock Parent mode / Откройте родительский режим" }

    fun start(shelf: Shelf, mode: StudyMode, category: String?, count: Int = 10) = work {
        val source = when (shelf) {
            Shelf.PERSONAL -> repository.words.first().filter { it.personal }
            Shelf.SCHOOL -> repository.words.first().filter { it.school }
            Shelf.TOPIC -> {
                val topic = checkNotNull(category) { "Pick a topic / Выберите тему" }
                val saved = repository.words.first().filter { topic in it.categories && (it.personal || it.school) }
                (saved + repository.topicWords(topic)).distinctBy { it.id }
            }
            Shelf.GENERAL -> if (mode.usesShelf || mode == StudyMode.EXAM) repository.generalWords() else emptyList()
            Shelf.DUE -> emptyList()
        }.filter { it.translations.isNotEmpty() }
        val items = when {
            mode == StudyMode.REVIEW -> repository.cards.first()
                .filter { it.dueAt <= System.currentTimeMillis() }.take(count).mapNotNull { state ->
                    val skill = Skill.entries.firstOrNull { it.name == state.skill && it.spaced }
                    val word = repository.word(state.entryId)
                    if (word == null || word.translations.isEmpty() || skill == null) null else
                        StudyItem(word, Question(word, skill))
                }
            mode.usesShelf -> source.shuffled().take(count).map { word ->
                StudyItem(word, mode.skill?.let { makeQuestion(word, it, source).copy(topic = category.orEmpty()) })
            }
            mode == StudyMode.EXAM -> {
                val core = Academia.content.filter { it.skill != Skill.LESSON_RECALL }.groupBy { it.skill }
                    .values.map { it.random() }
                val vocabulary = source.shuffled().take(3).zip(Skill.entries.filter { it.spaced }) { word, skill ->
                    makeQuestion(word, skill, source)
                }
                val firstRound = vocabulary + core
                val extra = Academia.content.filter { it.skill != Skill.LESSON_RECALL && it !in core }.shuffled()
                (firstRound.shuffled() + extra).take(count).map(::itemFor)
            }
            else -> Academia.content.filter { it.skill == mode.skill }.shuffled().take(count).map(::itemFor)
        }
        begin(mode, items)
    }

    fun startLesson(lesson: UnitLesson) = work {
        val questions = Academia.forLesson(lesson, Skill.LESSON_RECALL)
        val preview = lesson.words.zip(questions) { entry, question ->
            StudyItem(question.word, lessonWord = entry, audio = question.audio)
        }
        val assessment = questions.shuffled().map(::itemFor)
        begin(StudyMode.LESSON, preview + assessment, lesson)
    }

    fun reviewErrors(attempts: List<Attempt>, limit: Int = 10) = work {
        val items = attempts.take(limit).mapNotNull { attempt ->
            val skill = Skill.entries.firstOrNull { it.name == attempt.skill } ?: return@mapNotNull null
            val builtIn = Academia.content.firstOrNull { it.skill == skill && it.word.id == attempt.entryId }
            val question = builtIn ?: repository.word(attempt.entryId)
                ?.takeIf { it.translations.isNotEmpty() && skill.spaced }
                ?.let { Question(it, skill, topic = attempt.topic) }
            question?.let(::itemFor)
        }
        begin(StudyMode.MISTAKES, items)
    }

    fun retrySessionMistakes() = work {
        val questions = session?.mistakes.orEmpty()
        begin(StudyMode.MISTAKES, questions.map(::itemFor))
    }

    private fun itemFor(question: Question): StudyItem = StudyItem(question.word, Academia.fresh(question))

    private suspend fun begin(mode: StudyMode, items: List<StudyItem>, lesson: UnitLesson? = null) {
        check(items.isNotEmpty()) { "No exercises available / В подборке пока нет заданий" }
        session = StudySession(mode, items, repository.balance(), lesson)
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
        session = session?.let { current ->
            val mistake = current.current?.question?.takeUnless { correct }
            current.copy(index = current.index + 1, correct = current.correct + if (correct) 1 else 0,
                mistakes = if (mistake == null) current.mistakes else current.mistakes + mistake)
        }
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
        val question = Question(word, skill)
        if (skill == Skill.SPELLING) return question
        val matching = word.translations.flatMap { it.split('(', ',', ';') }.map(::normaliseAnswer).toSet()
        val wrong = source.shuffled().filter { candidate ->
            candidate.pos == word.pos && candidate.id != word.id &&
                candidate.translations.none { normaliseAnswer(it) in matching }
        }.map { if (skill == Skill.RU_EN) it.word else it.translations.first() }
            .distinctBy(::normaliseAnswer).filterNot(question::accepts).take(3)
        return question.copy(choices = if (wrong.size >= 2) (wrong + question.answer).shuffled() else emptyList())
    }
}
