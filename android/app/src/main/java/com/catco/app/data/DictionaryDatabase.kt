package com.catco.app.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.FtsOptions
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase

@Entity(tableName = "entries", indices = [Index("word")])
data class DictionaryEntry(
    @PrimaryKey val id: String,
    val word: String,
    val ipa: String,
    val senses: String,
    val pos: String,
    val source: String,
    val ipaSource: String,
)

@Entity(tableName = "entry_categories", primaryKeys = ["entryId", "category"], indices = [Index("category")])
data class EntryCategory(val entryId: String, val category: String)

@Entity(tableName = "entry_search")
@Fts4(tokenizer = FtsOptions.TOKENIZER_UNICODE61, notIndexed = ["entryId"])
data class EntrySearch(val entryId: String, val word: String, val russian: String)

data class CategoryCount(val category: String, val total: Int)

@Dao
interface DictionaryDao {
    @Query("SELECT count(*) FROM entries")
    suspend fun total(): Int

    @Query("SELECT * FROM entries WHERE id = :id")
    suspend fun entry(id: String): DictionaryEntry?

    @Query("SELECT * FROM entries WHERE word = :word COLLATE NOCASE ORDER BY id")
    suspend fun byWord(word: String): List<DictionaryEntry>

    @Query("SELECT category FROM entry_categories WHERE entryId = :id ORDER BY category")
    suspend fun entryCategories(id: String): List<String>

    @Query("SELECT category, count(*) AS total FROM entry_categories GROUP BY category ORDER BY total DESC, category")
    suspend fun categories(): List<CategoryCount>

    @Query("""
        SELECT * FROM entries WHERE
        (:category IS NULL OR id IN (SELECT entryId FROM entry_categories WHERE category = :category))
        ORDER BY word COLLATE NOCASE, id LIMIT :limit OFFSET :offset
    """)
    suspend fun browse(category: String?, limit: Int, offset: Int): List<DictionaryEntry>

    @Query("""
        SELECT e.* FROM entries e INNER JOIN entry_search f ON f.entryId = e.id
        WHERE entry_search MATCH :query AND
        (:category IS NULL OR e.id IN (SELECT entryId FROM entry_categories WHERE category = :category))
        ORDER BY e.word COLLATE NOCASE, e.id LIMIT :limit OFFSET :offset
    """)
    suspend fun search(query: String, category: String?, limit: Int, offset: Int): List<DictionaryEntry>

    @Query("""
        SELECT e.* FROM entries e JOIN entry_categories c ON c.entryId = e.id
        WHERE c.category = :category ORDER BY RANDOM() LIMIT :limit
    """)
    suspend fun sample(category: String, limit: Int): List<DictionaryEntry>
}

@Database(entities = [DictionaryEntry::class, EntryCategory::class, EntrySearch::class], version = 1)
abstract class DictionaryDatabase : RoomDatabase() {
    abstract fun dictionary(): DictionaryDao
}
