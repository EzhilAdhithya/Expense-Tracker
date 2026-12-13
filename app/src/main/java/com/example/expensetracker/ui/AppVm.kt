package com.example.expensetracker.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.expensetracker.App
import com.example.expensetracker.data.Budget
import com.example.expensetracker.data.Category
import com.example.expensetracker.data.Goal
import com.example.expensetracker.data.RecurringRule
import com.example.expensetracker.data.Settings
import com.example.expensetracker.data.Snapshot
import com.example.expensetracker.data.SubCategory
import com.example.expensetracker.data.Txn
import com.example.expensetracker.sync.Sync
import com.example.expensetracker.util.Ledger
import com.example.expensetracker.work.Scheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AppVm(app: Application) : AndroidViewModel(app) {
    private val a = app as App
    val repo = a.repo
    private val prefs = a.prefs

    val settings: StateFlow<Settings?> = prefs.flow.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val ledger: StateFlow<Ledger> = combine(repo.txns, repo.categories, repo.subs, prefs.flow) { t, c, s, p ->
        Ledger(t, c, s, p.opening)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, Ledger(emptyList(), emptyList(), emptyList(), 0))

    val recurring = repo.recurring.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val goals = repo.goals.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val budgets = repo.budgets.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Shown on the Account screen. Null means nothing is happening. */
    val syncing = MutableStateFlow(false)
    val message = MutableStateFlow<String?>(null)

    fun launch(block: suspend () -> Unit) { viewModelScope.launch { block() } }

    fun save(t: Txn) = launch { repo.save(t) }
    fun deleteTxn(id: String) = launch { repo.deleteTxn(id) }
    fun save(c: Category) = launch { repo.save(c) }
    fun save(s: SubCategory) = launch { repo.save(s) }
    fun deleteSub(id: String) = launch { repo.deleteSub(id) }
    fun save(r: RecurringRule) = launch { repo.save(r); repo.runRecurring() }
    fun deleteRecurring(id: String) = launch { repo.deleteRecurring(id) }
    fun save(g: Goal) = launch { repo.save(g) }
    fun deleteGoal(id: String) = launch { repo.deleteGoal(id) }
    fun save(b: Budget) = launch { repo.save(b) }

    fun finishOnboarding() = launch { prefs.setOnboarded() }
    fun setTheme(v: Int) = launch { prefs.setTheme(v) }
    fun setHide(v: Boolean) = launch { prefs.setHide(v) }
    fun setOpening(v: Long) = launch { prefs.setOpening(v) }
    fun setReminder(on: Boolean, hour: Int) = launch {
        prefs.setReminder(on, hour)
        if (on) Scheduler.scheduleReminder(a, hour) else Scheduler.cancelReminder(a)
    }

    fun syncNow() = launch {
        if (syncing.value) return@launch
        syncing.value = true
        try {
            val since = settings.value?.lastSync ?: 0L
            val at = Sync.run(a, repo, since)
            prefs.setSync(at, false)
        } catch (e: Exception) {
            prefs.setSync(0, true)
            message.value = "Sync did not finish. Your data is safe on this phone. ${e.message.orEmpty()}".trim()
        } finally {
            syncing.value = false
        }
    }

    suspend fun backupJson(): ByteArray {
        val all = repo.snapshotSince(0)
        return Sync.json.encodeToString(Snapshot.serializer(), all).toByteArray()
    }

    fun restore(bytes: ByteArray) = launch {
        try {
            val s = Sync.json.decodeFromString(Snapshot.serializer(), String(bytes))
            repo.apply(s)
            message.value = "Restored ${s.txns.size} entries"
        } catch (e: Exception) {
            message.value = "That file is not a backup from this app"
        }
    }
}
