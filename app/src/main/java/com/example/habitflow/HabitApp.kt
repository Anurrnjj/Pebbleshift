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
                },
                object : Migration(5, 6) {
                    override fun migrate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `PdfBook` (
                                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                `title` TEXT NOT NULL,
                                `fileName` TEXT NOT NULL,
                                `storagePath` TEXT NOT NULL,
                                `coverPath` TEXT,
                                `pageCount` INTEGER NOT NULL,
                                `currentPage` INTEGER NOT NULL,
                                `fileSizeBytes` INTEGER NOT NULL,
                                `addedAt` INTEGER NOT NULL,
                                `lastReadAt` INTEGER NOT NULL,
                                `totalReadSeconds` INTEGER NOT NULL,
                                `bookmarkedPages` TEXT NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `BookAnnotation` (
                                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                `bookId` INTEGER NOT NULL,
                                `pageIndex` INTEGER NOT NULL,
                                `kind` INTEGER NOT NULL,
                                `shape` INTEGER NOT NULL,
                                `left` REAL NOT NULL,
                                `top` REAL NOT NULL,
                                `right` REAL NOT NULL,
                                `bottom` REAL NOT NULL,
                                `colorArgb` INTEGER NOT NULL,
                                `note` TEXT NOT NULL,
                                `createdAt` INTEGER NOT NULL,
                                FOREIGN KEY(`bookId`) REFERENCES `PdfBook`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            "CREATE INDEX IF NOT EXISTS `index_BookAnnotation_bookId` ON `BookAnnotation` (`bookId`)"
                        )
                        db.execSQL(
                            "CREATE INDEX IF NOT EXISTS `index_BookAnnotation_bookId_pageIndex` ON `BookAnnotation` (`bookId`, `pageIndex`)"
                        )
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `ReadingSession` (
                                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                `bookId` INTEGER,
                                `bookTitle` TEXT NOT NULL,
                                `epochDay` INTEGER NOT NULL,
                                `durationSeconds` INTEGER NOT NULL,
                                `targetSeconds` INTEGER,
                                `completedGoal` INTEGER NOT NULL,
                                `pagesRead` INTEGER NOT NULL,
                                `endedAt` INTEGER NOT NULL,
                                FOREIGN KEY(`bookId`) REFERENCES `PdfBook`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            "CREATE INDEX IF NOT EXISTS `index_ReadingSession_bookId` ON `ReadingSession` (`bookId`)"
                        )
                        db.execSQL(
                            "CREATE INDEX IF NOT EXISTS `index_ReadingSession_epochDay` ON `ReadingSession` (`epochDay`)"
                        )
                    }
                },
                object : Migration(6, 7) {
                    override fun migrate(db: SupportSQLiteDatabase) {
                        db.execSQL("ALTER TABLE Task ADD COLUMN completedAt INTEGER")
                    }
                },
                object : Migration(7, 8) {
                    override fun migrate(db: SupportSQLiteDatabase) {
                        db.execSQL("ALTER TABLE Task ADD COLUMN repeatStartEpochDay INTEGER")
                        db.execSQL("ALTER TABLE Task ADD COLUMN repeatEndEpochDay INTEGER")
                        db.execSQL("ALTER TABLE Task ADD COLUMN repeatDaysMask INTEGER NOT NULL DEFAULT 127")
                        db.execSQL("ALTER TABLE Task ADD COLUMN dailyTarget INTEGER NOT NULL DEFAULT 1")
                        db.execSQL("ALTER TABLE Task ADD COLUMN dailyTimesMinutes TEXT NOT NULL DEFAULT ''")
                        db.execSQL("ALTER TABLE Task ADD COLUMN repeatRemindOffsetMinutes INTEGER")
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `TaskOccurrenceLog` (
                                `taskId` INTEGER NOT NULL,
                                `epochDay` INTEGER NOT NULL,
                                `slotIndex` INTEGER NOT NULL,
                                `status` INTEGER NOT NULL,
                                `completedAt` INTEGER,
                                PRIMARY KEY(`taskId`, `epochDay`, `slotIndex`),
                                FOREIGN KEY(`taskId`) REFERENCES `Task`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            "CREATE INDEX IF NOT EXISTS `index_TaskOccurrenceLog_taskId` ON `TaskOccurrenceLog` (`taskId`)"
                        )
                        db.execSQL(
                            "CREATE INDEX IF NOT EXISTS `index_TaskOccurrenceLog_epochDay` ON `TaskOccurrenceLog` (`epochDay`)"
                        )
                    }
                }
            )
            .build()
    }
    val repository by lazy { Repository(db, applicationContext) }
    val reminders by lazy { Reminders(this) }
    override fun onCreate() { super.onCreate(); reminders.createChannel() }
}
