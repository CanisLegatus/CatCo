package com.catco.app.data

import android.content.Context
import androidx.room.Room
import androidx.room.withTransaction
import com.catco.app.learning.DAY_MS
import com.catco.app.learning.Fsrs
import com.catco.app.learning.Memory
import com.catco.app.learning.Question
import com.catco.app.learning.Skill
import com.catco.app.learning.Word
import com.catco.app.learning.normaliseAnswer
import com.catco.app.learning.toJsonArrayString
import com.catco.app.learning.toJsonItems
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

class CatCoRepository(private val playerDb: PlayerDatabase, dictionaryDb: DictionaryDatabase) {
    private val player = playerDb.player()
    private val dictionary = dictionaryDb.dictionary()

    val words = player.savedWords().map { saved -> saved.map { it.toWord() } }
    val cards = player.allCards()
    val transactions = player.transactions()
    val history = player.history()
    val correctCount = player.correctCount()
    val masteredCount = player.masteredCount()
    val settings = player.settings().map { it ?: PlayerSettings() }

    val academySettings = player.academySettings().map { it ?: AcademySettings() }
    val outstandingErrors = player.outstandingErrors()
    val lessonCounts = player.lessonCounts()

    fun skillCounts(since: Long) = player.skillCounts(since)
    fun attemptsBetween(since: Long, until: Long) = player.attemptsBetween(since, until)

    fun correctAttemptsBetween(since: Long, until: Long) = player.correctAttemptsBetween(since, until)

    suspend fun initialise() = playerDb.withTransaction {
        credit("initial", 300, "initial", null, System.currentTimeMillis())
    }

    suspend fun balance() = player.balance() ?: 0

    suspend fun recordVisit() = player.recordVisit(WorldVisit(lastOpenedAt = System.currentTimeMillis()))

    suspend fun total() = dictionary.total()

    suspend fun categories() = dictionary.categories()

    suspend fun lookup(word: String) = dictionary.byWord(normaliseAnswer(word)).map { it.toWord() }

    suspend fun browse(text: String, category: String?, limit: Int, offset: Int): List<Word> {
        val tokens = Regex("[\\p{L}\\p{N}]+").findAll(text.lowercase()).take(8).toList()
        val entries = if (tokens.isEmpty()) dictionary.browse(category, limit, offset) else {
            val match = tokens.joinToString(" ") { "${it.value}*" }
            dictionary.search(match, normaliseAnswer(text), category, limit, offset)
        }
        return entries.map { it.toWord() }
    }

    suspend fun resolve(word: Word): Word {
        val saved = player.savedWord(word.id)
        val tags = dictionary.entryCategories(word.id) + saved?.categories?.toJsonItems().orEmpty()
        return word.copy(
            ipa = saved?.ipa ?: word.ipa,
            translations = saved?.senses?.toJsonItems() ?: word.translations,
            categories = tags.distinct(),
            personal = saved?.personal ?: word.personal,
            school = saved?.school ?: word.school,
            grade = saved?.grade,
            unit = saved?.unit,
            lesson = saved?.lesson,
        )
    }

    suspend fun word(id: String): Word? =
        dictionary.entry(id)?.toWord()?.let { resolve(it) } ?: player.savedWord(id)?.toWord()

    suspend fun generalWords() = dictionary.sample("Базовая лексика", 35)
        .ifEmpty { dictionary.sampleGeneral(35) }.map { it.toWord() }

    suspend fun topicWords(category: String) = dictionary.sample(category, 35).map { it.toWord() }

    suspend fun setMembership(word: Word, personal: Boolean? = null, school: Boolean? = null): Word =
        playerDb.withTransaction {
            val resolved = resolve(word)
            val updated = resolved.copy(personal = personal ?: resolved.personal, school = school ?: resolved.school)
            save(updated)
            updated
        }

    suspend fun updateSchoolWord(word: Word, grade: Int?, unit: String?, lesson: Int?): Word =
        playerDb.withTransaction {
            val resolved = resolve(word)
            check(resolved.school)
            val updated = resolved.copy(grade = grade, unit = unit, lesson = lesson)
            save(updated)
            updated
        }

    suspend fun save(word: Word) = saveAll(listOf(word))

    suspend fun saveAll(words: List<Word>) = playerDb.withTransaction {
        words.forEach { word ->
            player.save(
                SavedWord(word.id, word.word, word.ipa, word.translations.toJsonArrayString(), word.pos,
                    word.categories.toJsonArrayString(), word.personal, word.school, word.grade,
                    word.unit, word.lesson),
            )
        }
    }

    suspend fun prepare(draft: WordDraft): PendingWord {
        val matches = lookup(draft.word).filter { draft.pos.isBlank() || it.pos == draft.pos.lowercase() }
        val selected = matches.filter { it.word == draft.word }.ifEmpty { matches }.singleOrNull()
        val found = (matches.map { it.id } + WordImport.customId(draft)).filter { id ->
            player.savedWord(id)?.let { it.personal || it.school } == true
        }
        return PendingWord(draft, matches, selected = selected, alreadySaved = found.toSet())
    }

    suspend fun importWords(pending: List<PendingWord>) = playerDb.withTransaction {
        val knownTags = dictionary.categories().associateBy { it.category.lowercase() }
        pending.filter { it.ready }.forEach { item ->
            val draft = item.draft
            val baseline = item.selected?.let { word(it.id) }
                ?: word(WordImport.customId(draft))
                ?: Word(WordImport.customId(draft), draft.word, draft.ipa, draft.translations, draft.pos)
            val tags = draft.categories.map { knownTags[it.lowercase()]?.category ?: it }
            save(baseline.copy(
                ipa = draft.ipa.ifBlank { baseline.ipa },
                translations = if (draft.translations.isEmpty()) baseline.translations else draft.translations,
                categories = (baseline.categories + tags).distinctBy { it.lowercase() },
                personal = true,
                school = baseline.school || draft.school,
                grade = draft.grade ?: baseline.grade,
                unit = draft.unit ?: baseline.unit,
                lesson = draft.lesson ?: baseline.lesson,
            ))
        }
    }

    suspend fun setVoice(enabled: Boolean) = player.setSettings(PlayerSettings(voice = enabled))

    suspend fun setLanguage(language: String) = editAcademySettings { it.copy(language = language) }

    suspend fun setStudyPolicy(goal: Int, prioritiseSchool: Boolean) = editAcademySettings {
        it.copy(dailyGoal = goal.coerceIn(5, 50), prioritiseSchool = prioritiseSchool)
    }

    private suspend fun editAcademySettings(edit: (AcademySettings) -> AcademySettings) = playerDb.withTransaction {
        player.setAcademySettings(edit(player.readAcademySettings() ?: AcademySettings()))
    }

    suspend fun savePin(pin: String, replacing: Boolean) = playerDb.withTransaction {
        require(pin.length == 4 && pin.all { it in '0'..'9' })
        val settings = player.readAcademySettings() ?: AcademySettings()
        check((settings.pinHash != null) == replacing)
        val salt = ByteArray(16).also(SecureRandom()::nextBytes)
        val hash = withContext(Dispatchers.Default) { pinDigest(pin, salt) }
        player.setAcademySettings(settings.copy(
            pinSalt = salt.encode(), pinHash = hash.encode(), failedPins = 0, retryAt = 0,
        ))
    }

    suspend fun unlockPin(pin: String): PinResult = playerDb.withTransaction {
        val settings = player.readAcademySettings() ?: return@withTransaction PinResult.WRONG
        val salt = settings.pinSalt?.decode() ?: return@withTransaction PinResult.WRONG
        val expected = settings.pinHash?.decode() ?: return@withTransaction PinResult.WRONG
        val now = System.currentTimeMillis()
        if (now < settings.retryAt) return@withTransaction PinResult.WAIT
        val valid = withContext(Dispatchers.Default) { MessageDigest.isEqual(expected, pinDigest(pin, salt)) }
        val failures = if (valid) 0 else (settings.failedPins + 1).coerceAtMost(5)
        val delay = if (failures >= 5) 30_000L else 0L
        player.setAcademySettings(settings.copy(failedPins = failures, retryAt = if (delay > 0) now + delay else 0))
        if (valid) PinResult.OPEN else if (delay > 0) PinResult.WAIT else PinResult.WRONG
    }

    suspend fun answer(question: Question, input: String, now: Long = System.currentTimeMillis()): Boolean {
        val correct = question.accepts(input)
        return playerDb.withTransaction {
            player.attemptCorrect(question.id)?.let { return@withTransaction it }
            val word = question.word
            val current = player.card(word.id, question.skill.name)
            val lastAt = current?.lastAt ?: 0L
            val previousAttempt = player.latestAttemptAt() ?: 0L
            val at = maxOf(now, lastAt, previousAttempt)
            val trustedTime = now >= previousAttempt
            player.addAttempt(Attempt(question.id, word.id, question.skill.name, input, correct, at,
                question.prompt, question.answer, question.topic))
            if (!question.skill.spaced) return@withTransaction correct
            val scheduled = Fsrs.review(current?.let { Memory(it.stability, it.difficulty) }, lastAt, at, correct)
            val firstCorrect = current?.firstCorrectAt ?: at.takeIf { correct }
            val spaced = trustedTime && correct && current?.firstCorrectAt?.let {
                at - it >= DAY_MS && at >= current.dueAt
            } == true
            player.saveCard(
                CardState(word.id, question.skill.name, scheduled.memory.stability,
                    scheduled.memory.difficulty, at, scheduled.dueAt, firstCorrect,
                    current?.spacedCorrectAt ?: at.takeIf { spaced }),
            )
            if (trustedTime && correct) {
                val lemma = normaliseAnswer(word.word)
                credit("initial", 300, "initial", null, at)
                val mastery = player.cards(word.id).associateBy { it.skill }
                val isMastered = mastery[Skill.EN_RU.name]?.firstCorrectAt != null &&
                    mastery[Skill.SPELLING.name]?.spacedCorrectAt != null
                val firstMastery = isMastered && credit("mastery:$lemma", 25, "mastery", word.id, at)
                if (spaced && !firstMastery) {
                    credit("review:$lemma:${at / DAY_MS}", 5, "review", word.id, at)
                }
            }
            correct
        }
    }

    private fun pinDigest(pin: String, salt: ByteArray): ByteArray {
        val key = PBEKeySpec(pin.toCharArray(), salt, 120_000, 256)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(key).encoded
        } finally {
            key.clearPassword()
        }
    }

    private fun ByteArray.encode() = android.util.Base64.encodeToString(this, android.util.Base64.NO_WRAP)

    private fun String.decode() = android.util.Base64.decode(this, android.util.Base64.NO_WRAP)

    private suspend fun credit(key: String, amount: Int, reason: String, entry: String?, time: Long): Boolean {
        if (player.hasReward(key)) return false
        val balance = (player.balance() ?: 0) + amount
        player.credit(CoinTransaction(rewardKey = key, at = time, amount = amount,
            reason = reason, entryId = entry, balanceAfter = balance))
        return true
    }

    companion object {
        fun create(context: Context): CatCoRepository = CatCoRepository(
            Room.databaseBuilder(context, PlayerDatabase::class.java, "player.db").build(),
            Room.databaseBuilder(context, DictionaryDatabase::class.java, "dictionary.db")
                .createFromAsset("dictionary.db")
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build(),
        )
    }
}

private fun DictionaryEntry.toWord() = Word(id, word, ipa, senses.toJsonItems(), pos,
    source = source, ipaSource = ipaSource)

private fun SavedWord.toWord() = Word(id, word, ipa, senses.toJsonItems(), pos, categories.toJsonItems(),
    personal = personal, school = school, grade = grade, unit = unit, lesson = lesson)

enum class PinResult { OPEN, WRONG, WAIT }
