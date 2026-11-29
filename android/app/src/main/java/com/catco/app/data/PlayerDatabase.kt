package com.catco.app.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.RoomDatabase
import androidx.room.Upsert

@Entity
data class WorldVisit(
    @PrimaryKey val id: Int = 1,
    val lastOpenedAt: Long,
)

@Dao
interface PlayerDao {
    @Upsert
    suspend fun recordVisit(visit: WorldVisit)
}

@Database(entities = [WorldVisit::class], version = 1, exportSchema = true)
abstract class PlayerDatabase : RoomDatabase() {
    abstract fun player(): PlayerDao
}
