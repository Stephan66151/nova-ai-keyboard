package com.nova.aikeyboard.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/** One saved AI request and its result. Stored only on this device. */
@Entity(tableName = "ai_history")
data class AiHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tool: String,
    val provider: String,
    val source: String,
    val result: String,
    val createdAt: Long
)

@Dao
interface AiHistoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: AiHistoryEntity)

    @Query("SELECT * FROM ai_history ORDER BY createdAt DESC LIMIT 100")
    fun observeAll(): Flow<List<AiHistoryEntity>>

    @Query("DELETE FROM ai_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM ai_history")
    suspend fun clear()
}

@Database(entities = [AiHistoryEntity::class], version = 1, exportSchema = false)
abstract class NovaDatabase : RoomDatabase() {
    abstract fun aiHistoryDao(): AiHistoryDao

    companion object {
        @Volatile
        private var instance: NovaDatabase? = null

        fun get(context: Context): NovaDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    NovaDatabase::class.java,
                    "nova.db"
                ).build().also { instance = it }
            }
    }
}

class AiHistoryRepository(private val dao: AiHistoryDao) {

    val history: Flow<List<AiHistoryEntity>> = dao.observeAll()

    suspend fun record(tool: String, provider: String, source: String, result: String) {
        withContext(Dispatchers.IO) {
            dao.insert(
                AiHistoryEntity(
                    tool = tool,
                    provider = provider,
                    source = source,
                    result = result,
                    createdAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun delete(id: Long) {
        withContext(Dispatchers.IO) { dao.deleteById(id) }
    }

    suspend fun clear() {
        withContext(Dispatchers.IO) { dao.clear() }
    }
}
