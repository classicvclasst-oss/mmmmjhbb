package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TimerDao {
    @Query("SELECT * FROM timers ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<TimerEntity>>

    @Query("SELECT * FROM timers ORDER BY createdAtMillis DESC")
    suspend fun getAllOnce(): List<TimerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(timer: TimerEntity)

    @Query("DELETE FROM timers WHERE name = :name")
    suspend fun deleteByName(name: String): Int

    @Query("DELETE FROM timers")
    suspend fun clearAll()
}

@Dao
interface FastReplyDao {
    @Query("SELECT * FROM fast_replies ORDER BY keyword ASC")
    fun observeAll(): Flow<List<FastReplyEntity>>

    @Query("SELECT * FROM fast_replies ORDER BY keyword ASC")
    suspend fun getAllOnce(): List<FastReplyEntity>

    @Query("SELECT * FROM fast_replies WHERE keyword = :keyword LIMIT 1")
    suspend fun findByKeyword(keyword: String): FastReplyEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: FastReplyEntity)

    @Query("DELETE FROM fast_replies WHERE keyword = :keyword")
    suspend fun deleteByKeyword(keyword: String): Int
}

@Dao
interface SilentUserDao {
    @Query("SELECT * FROM silent_users ORDER BY addedAtMillis DESC")
    fun observeAll(): Flow<List<SilentUserEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(user: SilentUserEntity)

    @Query("DELETE FROM silent_users WHERE userIdOrName = :id AND scope = :scope")
    suspend fun delete(id: String, scope: String): Int
}

@Dao
interface AdminUserDao {
    @Query("SELECT * FROM group_admins ORDER BY addedAtMillis DESC")
    fun observeAll(): Flow<List<AdminUserEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(admin: AdminUserEntity)

    @Query("DELETE FROM group_admins WHERE userIdOrName = :id")
    suspend fun delete(id: String): Int
}

@Dao
interface CommandLogDao {
    @Query("SELECT * FROM command_logs ORDER BY id DESC LIMIT 100")
    fun observeRecent(): Flow<List<CommandLogEntity>>

    @Insert
    suspend fun insert(log: CommandLogEntity)

    @Query("DELETE FROM command_logs")
    suspend fun clearAll()
}

@Dao
interface AssistantLogDao {
    @Query("SELECT * FROM assistant_logs ORDER BY id DESC LIMIT 80")
    fun observeRecent(): Flow<List<AssistantLogEntity>>

    @Insert
    suspend fun insert(log: AssistantLogEntity)

    @Query("DELETE FROM assistant_logs")
    suspend fun clearAll()
}
