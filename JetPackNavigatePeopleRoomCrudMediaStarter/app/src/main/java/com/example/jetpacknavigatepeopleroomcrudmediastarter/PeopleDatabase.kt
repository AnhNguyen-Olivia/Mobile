package com.example.jetpacknavigatepeopleroomcrudmediastarter

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

// 1. Bump version from 1 -> 2 because Person gained a new column (audioPath)
@Database(entities = [Person::class], version = 2, exportSchema = false)
abstract class PeopleDatabase : RoomDatabase() {
    abstract fun personDao(): PersonDao

    companion object {
        @Volatile
        private var instance: PeopleDatabase? = null

        @Volatile
        var databaseName: String = "people.db"

        fun getInstance(context: Context): PeopleDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    PeopleDatabase::class.java,
                    databaseName
                )
                    // 2. Allow Room to wipe and recreate the table when version increases
                    //    without a manual Migration object (fine for dev/labs; wipes existing rows).
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build().also { instance = it }
            }
        }
    }
}