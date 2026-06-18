package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.entities.*
import com.example.data.dao.*

@Database(
    entities = [
        Contact::class,
        Chat::class,
        Message::class,
        Status::class,
        Channel::class,
        CallHistory::class
    ],
    version = 1,
    exportSchema = false
)
abstract class RabitaDatabase : RoomDatabase() {
    abstract fun contactDao(): ContactDao
    abstract fun chatDao(): ChatDao
    abstract fun messageDao(): MessageDao
    abstract fun statusDao(): StatusDao
    abstract fun channelDao(): ChannelDao
    abstract fun callHistoryDao(): CallHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: RabitaDatabase? = null

        fun getDatabase(context: Context): RabitaDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    RabitaDatabase::class.java,
                    "rabita_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
