package com.example.expensetracker

import android.app.Application
import androidx.room.Room
import com.example.expensetracker.data.AppDb
import com.example.expensetracker.data.MIGRATION_1_2
import com.example.expensetracker.data.MIGRATION_2_3
import com.example.expensetracker.data.Prefs
import com.example.expensetracker.data.Repo
import com.example.expensetracker.work.Scheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class App : Application() {
    lateinit var repo: Repo
    lateinit var prefs: Prefs
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        val db = Room.databaseBuilder(this, AppDb::class.java, "expenses.db").addMigrations(MIGRATION_1_2, MIGRATION_2_3).build()
        repo = Repo(db)
        prefs = Prefs(this)
        Scheduler.createChannel(this)
        Scheduler.scheduleRecurring(this)
        scope.launch {
            repo.seedIfNeeded(prefs.seeded())
            repo.runRecurring()
            val s = prefs.flow.first()
            if (s.reminderOn) Scheduler.scheduleReminder(this@App, s.reminderHour, s.reminderMinute)
        }
    }
}
