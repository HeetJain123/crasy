package com.example.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [MessageEntity::class], version = 1, exportSchema = false)
abstract class SecureVaultDatabase : RoomDatabase() {
    abstract fun messageDao(): MessageDao

    companion object {
        @Volatile
        private var INSTANCE: SecureVaultDatabase? = null

        fun getDatabase(context: Context): SecureVaultDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    SecureVaultDatabase::class.java,
                    "secure_vault_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
