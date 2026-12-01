package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserProfileEntity::class,
        SchoolClassEntity::class,
        StudentEntity::class,
        SavingsTransactionEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class TabunganDatabase : RoomDatabase() {
    abstract fun tabunganDao(): TabunganDao

    companion object {
        @Volatile
        private var INSTANCE: TabunganDatabase? = null

        fun getInstance(context: Context): TabunganDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TabunganDatabase::class.java,
                    "tabungan_siswa.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
