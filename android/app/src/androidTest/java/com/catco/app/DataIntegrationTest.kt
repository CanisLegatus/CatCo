package com.catco.app

import android.content.Context
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.catco.app.data.CatCoRepository
import com.catco.app.data.DictionaryDatabase
import com.catco.app.data.PlayerDatabase
import com.catco.app.data.WordImport
import com.catco.app.learning.DAY_MS
import com.catco.app.learning.Question
import com.catco.app.learning.Skill
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DataIntegrationTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun dictionarySearchImportAndRewardLedger() = runBlocking {
        val name = "test-dictionary.db"
        context.deleteDatabase(name)
        val dictionary = Room.databaseBuilder(context, DictionaryDatabase::class.java, name)
            .createFromAsset("dictionary.db").build()
        val player = Room.inMemoryDatabaseBuilder(context, PlayerDatabase::class.java).build()
        try {
            val repository = CatCoRepository(player, dictionary)
            repository.initialise()
            repository.initialise()
            assertEquals(300, player.player().balance())
            assertTrue(repository.total() > 9_000)
            assertTrue(repository.browse("beav", null, 10, 0).any { it.word == "beaver" })
            assertTrue(repository.browse("бобёр", null, 30, 0).any { it.word == "beaver" })
            val sun = repository.lookup("sun").first { it.pos == "noun" }
            assertEquals("wk:sun:noun", sun.id)
            assertEquals("/sʌn/", sun.ipa)
            assertTrue("солнце" in sun.translations)
            assertEquals(sun.id, repository.browse("sun", null, 10, 0).first().id)
            assertTrue(repository.browse("sun", "Базовая лексика", 10, 0).any { it.id == sun.id })
            assertTrue(repository.words.first().none { it.school })

            val draft = WordImport.parse("""{"schema_version":1,"words":[{"word":"beaver",
                "part_of_speech":"noun","school":true,"grade":3,"categories":["School Test"]}]}""").single()
            val pending = repository.prepare(draft)
            assertTrue(pending.ready)
            assertEquals("wk:beaver:noun", pending.selected?.id)
            assertEquals("wk:Beaver:noun", repository.prepare(draft.copy(word = "Beaver")).selected?.id)
            repository.importWords(listOf(pending, pending))
            val word = repository.words.first().single()
            assertTrue(word.school && word.personal)
            assertEquals(3, word.grade)
            assertTrue("School Test" in word.categories)
            assertEquals("/ˈbiːvə/", word.ipa)
            val time = 100 * DAY_MS
            val translation = Question(word, Skill.EN_RU)
            assertTrue(repository.answer(translation, "бобёр", time))
            assertFalse(repository.answer(Question(word, Skill.RU_EN), "fox", time))
            assertTrue(repository.answer(Question(word, Skill.SPELLING), "beaver", time))
            assertEquals(300, player.player().balance())
            val review = Question(word, Skill.SPELLING)
            val correctly = async { repository.answer(review, "beaver", time + 2 * DAY_MS) }
            val duplicate = async { repository.answer(review, "beaver", time + 2 * DAY_MS) }
            assertTrue(correctly.await() && duplicate.await())
            assertEquals(325, player.player().balance())
            assertEquals(4, repository.history.first().size)
            assertEquals(listOf(time, time), repository.correctAttemptsBetween(time, time + 2 * DAY_MS).first())
            assertEquals(listOf(time + 2 * DAY_MS), repository.correctAttemptsBetween(
                time + 2 * DAY_MS, time + 3 * DAY_MS,
            ).first())

            repository.importWords(listOf(pending))
            assertEquals(4, repository.history.first().size)
            assertTrue(repository.answer(Question(word, Skill.EN_RU), "бобр", time + 3 * DAY_MS))
            assertEquals(330, player.player().balance())
            assertTrue(repository.answer(Question(word, Skill.EN_RU), "бобр", time + 3 * DAY_MS))
            assertEquals(330, player.player().balance())
            assertTrue(repository.answer(Question(word, Skill.SPELLING), "beaver", time + DAY_MS))
            assertEquals(330, player.player().balance())
        } finally {
            dictionary.close()
            player.close()
            context.deleteDatabase(name)
        }
    }

    @Test
    fun replacesLegacyDictionaryWithBundledSnapshot() = runBlocking {
        val name = "test-dictionary-upgrade.db"
        context.deleteDatabase(name)
        context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { old ->
            old.execSQL("CREATE TABLE entries (id TEXT NOT NULL PRIMARY KEY)")
            old.execSQL("INSERT INTO entries VALUES ('old-snapshot')")
            old.version = 1
        }
        val dictionary = Room.databaseBuilder(context, DictionaryDatabase::class.java, name)
            .createFromAsset("dictionary.db")
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()
        try {
            assertEquals("sun", dictionary.dictionary().entry("wk:sun:noun")?.word)
            assertEquals(null, dictionary.dictionary().entry("old-snapshot"))
        } finally {
            dictionary.close()
            context.deleteDatabase(name)
        }
    }

    @Test
    fun migratesProbeDatabaseWithoutLosingTheWorldVisit() = runBlocking {
        val name = "test-player-migration.db"
        context.deleteDatabase(name)
        context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { old ->
            old.execSQL("CREATE TABLE WorldVisit (id INTEGER NOT NULL PRIMARY KEY, lastOpenedAt INTEGER NOT NULL)")
            old.execSQL("INSERT INTO WorldVisit VALUES (1, 123)")
            old.version = 1
        }
        val database = Room.databaseBuilder(context, PlayerDatabase::class.java, name).build()
        try {
            assertEquals(123L, database.player().lastWorldVisit())
            assertTrue(database.player().transactions().first().isEmpty())
        } finally {
            database.close()
            context.deleteDatabase(name)
        }
    }
}
