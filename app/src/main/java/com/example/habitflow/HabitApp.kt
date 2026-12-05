package com.example.habitflow

import android.app.Application
import androidx.room.Room
import com.example.habitflow.data.AppDatabase
import com.example.habitflow.data.Repository
import com.example.habitflow.reminders.Reminders

class HabitApp : Application() {
    val db by lazy { Room.databaseBuilder(this, AppDatabase::class.java, "habitflow.db").build() }
    val repository by lazy { Repository(db) }
    val reminders by lazy { Reminders(this) }
    override fun onCreate() { super.onCreate(); reminders.createChannel() }
}
