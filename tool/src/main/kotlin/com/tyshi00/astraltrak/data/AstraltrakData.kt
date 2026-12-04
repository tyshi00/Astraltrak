package com.tyshi00.astraltrak.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase

// ---- Entities ----

/** Generic key/value store for settings. */
@Entity(tableName = "preferences")
data class PreferenceEntity(
    @PrimaryKey val key: String,
    val value: String,
)

// ---- DAOs ----

@Dao
interface PreferenceDao {
    @Query("SELECT * FROM preferences WHERE key = :key LIMIT 1")
    suspend fun get(key: String): PreferenceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun set(entity: PreferenceEntity)

    @Query("DELETE FROM preferences WHERE key = :key")
    suspend fun delete(key: String)

    @Query("DELETE FROM preferences")
    suspend fun deleteAll()
}

// ---- Database ----

@Database(
    entities = [PreferenceEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class AstraltrakDatabase : RoomDatabase() {
    abstract fun preferenceDao(): PreferenceDao
}
