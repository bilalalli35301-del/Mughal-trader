package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [UserEntity::class, DemoTradeEntity::class, NotificationEntity::class],
    version = 1,
    exportSchema = false
)
abstract class BilalTraderDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun demoTradeDao(): DemoTradeDao
    abstract fun notificationDao(): NotificationDao

    companion object {
        @Volatile
        private var INSTANCE: BilalTraderDatabase? = null

        fun getInstance(context: Context): BilalTraderDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BilalTraderDatabase::class.java,
                    "bilal_ai_trader.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
