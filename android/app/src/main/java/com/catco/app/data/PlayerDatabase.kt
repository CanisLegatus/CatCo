package com.catco.app.data

import androidx.room.AutoMigration
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Entity
data class WorldVisit(@PrimaryKey val id: Int = 1, val lastOpenedAt: Long)

@Entity
data class SavedWord(
    @PrimaryKey val id: String,
    val word: String,
    val ipa: String,
    val senses: String,
    val pos: String,
    val categories: String,
    val personal: Boolean,
    val school: Boolean,
    val grade: Int?,
    val unit: String?,
    val lesson: Int?,
)

@Entity(primaryKeys = ["entryId", "skill"])
data class CardState(
    val entryId: String,
    val skill: String,
    val stability: Double,
    val difficulty: Double,
    val lastAt: Long,
    val dueAt: Long,
    val firstCorrectAt: Long?,
    val spacedCorrectAt: Long?,
)

@Entity
data class Attempt(
    @PrimaryKey val id: String,
    val entryId: String,
    val skill: String,
    val answer: String,
    val correct: Boolean,
    val at: Long,
)

@Entity(indices = [Index(value = ["rewardKey"], unique = true)])
data class CoinTransaction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val rewardKey: String,
    val at: Long,
    val amount: Int,
    val reason: String,
    val entryId: String?,
    val balanceAfter: Int,
)

@Entity
data class PlayerSettings(@PrimaryKey val id: Int = 1, val voice: Boolean = true)

@Dao
interface PlayerDao {
    @Upsert suspend fun recordVisit(visit: WorldVisit)
    @Query("SELECT lastOpenedAt FROM WorldVisit WHERE id = 1")
    suspend fun lastWorldVisit(): Long?

    @Query("SELECT * FROM SavedWord ORDER BY word COLLATE NOCASE, id")
    fun savedWords(): Flow<List<SavedWord>>

    @Query("SELECT * FROM SavedWord WHERE id = :id")
    suspend fun savedWord(id: String): SavedWord?

    @Upsert suspend fun save(word: SavedWord)

    @Query("SELECT * FROM CardState WHERE entryId = :entryId AND skill = :skill")
    suspend fun card(entryId: String, skill: String): CardState?

    @Query("SELECT * FROM CardState WHERE entryId = :entryId")
    suspend fun cards(entryId: String): List<CardState>

    @Query("SELECT * FROM CardState ORDER BY dueAt")
    fun allCards(): Flow<List<CardState>>

    @Upsert suspend fun saveCard(state: CardState)

    @Query("SELECT correct FROM Attempt WHERE id = :id")
    suspend fun attemptCorrect(id: String): Boolean?

    @Insert suspend fun addAttempt(attempt: Attempt)

    @Query("SELECT max(at) FROM Attempt")
    suspend fun latestAttemptAt(): Long?

    @Query("SELECT * FROM Attempt ORDER BY at DESC LIMIT 100")
    fun history(): Flow<List<Attempt>>

    @Query("SELECT at FROM Attempt WHERE correct AND at >= :since AND at < :until")
    fun correctAttemptsBetween(since: Long, until: Long): Flow<List<Long>>

    @Query("SELECT count(*) FROM Attempt WHERE correct")
    fun correctCount(): Flow<Int>

    @Query("SELECT EXISTS(SELECT 1 FROM CoinTransaction WHERE rewardKey = :key)")
    suspend fun hasReward(key: String): Boolean

    @Query("SELECT balanceAfter FROM CoinTransaction ORDER BY id DESC LIMIT 1")
    suspend fun balance(): Int?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun credit(transaction: CoinTransaction)

    @Query("SELECT * FROM CoinTransaction ORDER BY id DESC")
    fun transactions(): Flow<List<CoinTransaction>>

    @Query("SELECT count(*) FROM CoinTransaction WHERE reason = 'mastery'")
    fun masteredCount(): Flow<Int>

    @Query("SELECT * FROM PlayerSettings WHERE id = 1")
    fun settings(): Flow<PlayerSettings?>

    @Upsert suspend fun setSettings(settings: PlayerSettings)
}

@Database(
    entities = [WorldVisit::class, SavedWord::class, CardState::class, Attempt::class,
        CoinTransaction::class, PlayerSettings::class],
    version = 2,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
abstract class PlayerDatabase : RoomDatabase() {
    abstract fun player(): PlayerDao
}
