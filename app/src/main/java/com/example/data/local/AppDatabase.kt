package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        TimerEntity::class,
        FastReplyEntity::class,
        SilentUserEntity::class,
        AdminUserEntity::class,
        CommandLogEntity::class,
        AssistantLogEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun timerDao(): TimerDao
    abstract fun fastReplyDao(): FastReplyDao
    abstract fun silentUserDao(): SilentUserDao
    abstract fun adminUserDao(): AdminUserDao
    abstract fun commandLogDao(): CommandLogDao
    abstract fun assistantLogDao(): AssistantLogDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "nigself_database"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
