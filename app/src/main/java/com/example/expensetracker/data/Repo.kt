package com.example.expensetracker.data

import com.example.expensetracker.util.advance
import java.time.LocalDate
import java.util.UUID

fun now() = System.currentTimeMillis()
fun newId() = UUID.randomUUID().toString()

class Repo(private val db: AppDb) {
    val workspaces = db.workspaces().all()
    val categories = db.categories().all()
    val subs = db.subs().all()
    val txns = db.txns().all()
    val recurring = db.recurring().all()
    val goals = db.goals().all()
    val budgets = db.budgets().all()
    val tenants = db.tenants().all()

    suspend fun save(w: Workspace) = db.workspaces().put(w.copy(updatedAt = now()))
    suspend fun save(c: Category) = db.categories().put(c.copy(updatedAt = now()))
    suspend fun save(s: SubCategory) = db.subs().put(s.copy(updatedAt = now()))
    suspend fun save(t: Txn) = db.txns().put(t.copy(updatedAt = now()))
    suspend fun save(r: RecurringRule) = db.recurring().put(r.copy(updatedAt = now()))
    suspend fun save(g: Goal) = db.goals().put(g.copy(updatedAt = now()))
    suspend fun save(b: Budget) = db.budgets().put(b.copy(updatedAt = now()))
    suspend fun save(t: Tenant) = db.tenants().put(t.copy(updatedAt = now()))

    /** Deleting keeps a marker so that the delete also reaches other devices on sync. */
    suspend fun deleteTxn(id: String) { db.txns().get(id)?.let { save(it.copy(deleted = true)) } }
    suspend fun deleteRecurring(id: String) { db.recurring().get(id)?.let { save(it.copy(deleted = true)) } }
    suspend fun deleteGoal(id: String) { db.goals().get(id)?.let { save(it.copy(deleted = true)) } }
    suspend fun deleteSub(id: String) { db.subs().get(id)?.let { save(it.copy(deleted = true)) } }
    suspend fun deleteCategory(id: String) { db.categories().get(id)?.let { save(it.copy(deleted = true)) } }
    /** Deletes a category with its sub-categories and budget. Entries and repeating rules move to [moveTo] when it is given. */
    suspend fun deleteCategoryMoving(id: String, moveTo: String?) {
        val c = db.categories().get(id) ?: return
        if (moveTo != null) {
            db.txns().inWorkspace(c.workspaceId).filter { it.categoryId == id }.forEach { save(it.copy(categoryId = moveTo, subCategoryId = null)) }
            db.recurring().inWorkspace(c.workspaceId).filter { it.categoryId == id }.forEach { save(it.copy(categoryId = moveTo, subCategoryId = null)) }
        }
        db.subs().inWorkspace(c.workspaceId).filter { it.categoryId == id }.forEach { save(it.copy(deleted = true)) }
        db.budgets().get(id)?.let { save(it.copy(deleted = true)) }
        save(c.copy(deleted = true))
    }
    suspend fun countOnDay(day: Long) = db.txns().countOnDay(day)

    /** Adds the entries that were due since the last run, one per missed date. */
    suspend fun runRecurring(today: Long = LocalDate.now().toEpochDay()) {
        for (r in db.recurring().activeNow()) {
            var next = r.nextDay
            var guard = 0
            while (next <= today && guard++ < 1000 && (r.endDay == null || next <= r.endDay)) {
                // The id depends on the rule and the date, so two devices never add the same entry twice.
                val id = UUID.nameUUIDFromBytes("${r.id}:$next".toByteArray()).toString()
                if (db.txns().get(id) == null) {
                    save(Txn(id, r.type, r.amount, r.categoryId, r.subCategoryId, r.name, next, "Auto", r.id, 0, workspaceId = r.workspaceId))
                }
                next = advance(r, next)
            }
            if (next != r.nextDay) save(r.copy(nextDay = next))
        }
    }

    suspend fun seedIfNeeded(alreadySeeded: Boolean) {
        if (db.workspaces().get(DEFAULT_WS) == null) db.workspaces().put(Workspace(DEFAULT_WS, "Personal", 0, now()))
        if (alreadySeeded || db.categories().count() > 0) return
        seedWorkspace(DEFAULT_WS)
    }

    /** Adds the starter categories of this type. A category that already exists is left alone. */
    private suspend fun seedWorkspace(ws: String, type: String = WS_GENERAL) {
        for (s in Seed.categories(ws, type)) {
            if (db.categories().get(s.category.id) == null) db.categories().put(s.category)
            for (n in s.subs) {
                val sid = "${s.category.id}-$n"
                if (db.subs().get(sid) == null) db.subs().put(SubCategory(sid, s.category.id, n, now()))
            }
        }
    }

    suspend fun addWorkspace(name: String, type: String = WS_GENERAL): String {
        val id = newId()
        db.workspaces().put(Workspace(id, name.trim(), 0, now(), type = type))
        seedWorkspace(id, type)
        return id
    }

    /** Changes the type of an existing organization and adds the starter categories of the new type. */
    suspend fun setWorkspaceType(w: Workspace, type: String) {
        save(w.copy(type = type))
        if (type != WS_GENERAL) seedWorkspace(w.id, type)
    }

    /** Hides the organization and everything in it. The change reaches other devices on the next sync. */
    suspend fun deleteWorkspace(id: String) {
        db.txns().inWorkspace(id).forEach { save(it.copy(deleted = true)) }
        db.recurring().inWorkspace(id).forEach { save(it.copy(deleted = true)) }
        db.goals().inWorkspace(id).forEach { save(it.copy(deleted = true)) }
        db.budgets().inWorkspace(id).forEach { save(it.copy(deleted = true)) }
        db.tenants().inWorkspace(id).forEach { save(it.copy(deleted = true)) }
        db.subs().inWorkspace(id).forEach { save(it.copy(deleted = true)) }
        db.categories().inWorkspace(id).forEach { save(it.copy(deleted = true)) }
        db.workspaces().get(id)?.let { save(it.copy(deleted = true)) }
    }

    suspend fun snapshotSince(since: Long) = Snapshot(
        workspaces = db.workspaces().changedSince(since),
        categories = db.categories().changedSince(since),
        subs = db.subs().changedSince(since),
        txns = db.txns().changedSince(since),
        recurring = db.recurring().changedSince(since),
        goals = db.goals().changedSince(since),
        budgets = db.budgets().changedSince(since),
        tenants = db.tenants().changedSince(since),
    )

    /** Merges a snapshot: an item is taken only when it is newer than the local copy. */
    suspend fun apply(s: Snapshot) {
        db.workspaces().putAll(s.workspaces.filter { n -> db.workspaces().get(n.id).let { it == null || it.updatedAt < n.updatedAt } })
        db.categories().putAll(s.categories.filter { n -> db.categories().get(n.id).let { it == null || it.updatedAt < n.updatedAt } })
        db.subs().putAll(s.subs.filter { n -> db.subs().get(n.id).let { it == null || it.updatedAt < n.updatedAt } })
        db.txns().putAll(s.txns.filter { n -> db.txns().get(n.id).let { it == null || it.updatedAt < n.updatedAt } })
        db.recurring().putAll(s.recurring.filter { n -> db.recurring().get(n.id).let { it == null || it.updatedAt < n.updatedAt } })
        db.goals().putAll(s.goals.filter { n -> db.goals().get(n.id).let { it == null || it.updatedAt < n.updatedAt } })
        db.budgets().putAll(s.budgets.filter { n -> db.budgets().get(n.id).let { it == null || it.updatedAt < n.updatedAt } })
        db.tenants().putAll(s.tenants.filter { n -> db.tenants().get(n.id).let { it == null || it.updatedAt < n.updatedAt } })
    }
}