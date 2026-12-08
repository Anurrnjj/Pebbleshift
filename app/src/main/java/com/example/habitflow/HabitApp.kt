package com.example.habitflow

import android.app.Application
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.habitflow.data.AppDatabase
import com.example.habitflow.data.Repository
import com.example.habitflow.reminders.Reminders

class HabitApp : Application() {
    val db by lazy {
        Room.databaseBuilder(this, AppDatabase::class.java, "habitflow.db")
            .addMigrations(
                object : Migration(1, 2) {
                    override fun migrate(db: SupportSQLiteDatabase) {
                        db.execSQL("ALTER TABLE Habit ADD COLUMN archived INTEGER NOT NULL DEFAULT 0")
                    }
                },
                object : Migration(2, 3) {
                    override fun migrate(db: SupportSQLiteDatabase) {
                        db.execSQL("ALTER TABLE Habit ADD COLUMN cue TEXT NOT NULL DEFAULT ''")
                        db.execSQL("ALTER TABLE Habit ADD COLUMN identity TEXT NOT NULL DEFAULT ''")
                    }
                },
                object : Migration(3, 4) {
                    override fun migrate(db: SupportSQLiteDatabase) {
                        db.execSQL("ALTER TABLE Task ADD COLUMN createdEpochDay INTEGER NOT NULL DEFAULT 0")
                    }
                },
                object : Migration(4, 5) {
                    override fun migrate(db: SupportSQLiteDatabase) {
                        db.execSQL("ALTER TABLE HabitEntry ADD COLUMN completedAt INTEGER")
                    }
                }
            )
            .build()
    }
    val repository by lazy { Repository(db) }
    val reminders by lazy { Reminders(this) }
    override fun onCreate() { super.onCreate(); reminders.createChannel() }
}
