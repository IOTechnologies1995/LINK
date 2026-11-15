package com.example.data.local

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
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "call_history")
data class CallHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val contactName: String?,
    val phoneNumber: String,
    val direction: String,
    val statusLabel: String,
    val timestampMillis: Long,
    val durationSeconds: Int,
)

@Entity(tableName = "pinned_contacts")
data class PinnedContactEntity(
    @PrimaryKey val normalizedNumber: String,
    val displayName: String,
    val phoneNumber: String,
    val pinnedAtMillis: Long,
)

@Dao
interface CallHistoryDao {
    @Query("SELECT * FROM call_history ORDER BY timestampMillis DESC")
    fun observeAll(): Flow<List<CallHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: CallHistoryEntity): Long

    @Query("UPDATE call_history SET durationSeconds = :durationSeconds, statusLabel = :statusLabel WHERE id = :id")
    suspend fun updateStatus(id: Long, durationSeconds: Int, statusLabel: String)

    @Query("DELETE FROM call_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM call_history")
    suspend fun clearAll()
}

@Dao
interface PinnedContactDao {
    @Query("SELECT * FROM pinned_contacts ORDER BY pinnedAtMillis DESC")
    fun observePinned(): Flow<List<PinnedContactEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun pin(contact: PinnedContactEntity)

    @Query("DELETE FROM pinned_contacts WHERE normalizedNumber = :normalizedNumber")
    suspend fun unpin(normalizedNumber: String)
}

@Database(
    entities = [CallHistoryEntity::class, PinnedContactEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class LinkDatabase : RoomDatabase() {
    abstract fun callHistoryDao(): CallHistoryDao
    abstract fun pinnedContactDao(): PinnedContactDao

    companion object {
        @Volatile
        private var INSTANCE: LinkDatabase? = null

        fun getInstance(context: Context): LinkDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LinkDatabase::class.java,
                    "link_telecom.db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}
