package com.example.expensetracker.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

const val DEFAULT_WS = "default"
const val EXPENSE = "EXPENSE"
const val INCOME = "INCOME"

/** What an organization is. The type decides its starter categories and the extra fields on its entries. */
const val WS_GENERAL = "GENERAL"
const val WS_PG = "PG"
const val WS_SITE = "CONSTRUCTION"

/** The stages of a building job, offered as choices on a construction entry. */
val SITE_STAGES = listOf(
    "Site preparation", "Foundation", "Plinth", "Structure and slab", "Brickwork", "Plastering",
    "Electrical and plumbing", "Flooring and tiling", "Painting", "Finishing", "Other",
)

/** A category. A trip (trip1, trip2...) is a category with isTrip = true. */
@Serializable
@Entity(tableName = "categories")
data class Category(
    @PrimaryKey val id: String,
    val name: String,
    val icon: String,
    val kind: String = EXPENSE,
    val isTrip: Boolean = false,
    val updatedAt: Long,
    val deleted: Boolean = false,
    val workspaceId: String = DEFAULT_WS,
)

/** For example Tuition fee under Education. */
@Serializable
@Entity(tableName = "subcategories")
data class SubCategory(
    @PrimaryKey val id: String,
    val categoryId: String,
    val name: String,
    val updatedAt: Long,
    val deleted: Boolean = false,
)

/** amount is stored in paise (1 rupee = 100). day is a LocalDate epoch day. */
@Serializable
@Entity(tableName = "txns")
data class Txn(
    @PrimaryKey val id: String,
    val type: String,
    val amount: Long,
    val categoryId: String,
    val subCategoryId: String? = null,
    val note: String = "",
    val day: Long,
    val method: String = "UPI",
    val recurringId: String? = null,
    val updatedAt: Long,
    val deleted: Boolean = false,
    val workspaceId: String = DEFAULT_WS,
    // Extra fields for PG and construction organizations. All are optional.
    val party: String = "",        // paid to, or received from: supplier, worker, tenant
    val ref: String = "",          // bill number or receipt number
    val stage: String = "",        // construction stage
    val room: String = "",         // PG room or bed
    val qty: Double = 0.0,         // quantity bought
    val unit: String = "",         // bags, kg, loads, days ...
    val rate: Long = 0L,           // price per unit, in paise
    val unpaid: Boolean = false,   // bought on credit and not paid yet
    val tenantId: String = "",     // PG: which tenant this entry belongs to
)

@Serializable
@Entity(tableName = "recurring")
data class RecurringRule(
    @PrimaryKey val id: String,
    val name: String,
    val type: String,
    val amount: Long,
    val categoryId: String,
    val subCategoryId: String? = null,
    val period: String = "MONTHLY", // DAILY, WEEKLY, MONTHLY, YEARLY
    val every: Int = 1,
    val startDay: Long,
    val endDay: Long? = null,
    val nextDay: Long,
    val active: Boolean = true,
    val updatedAt: Long,
    val deleted: Boolean = false,
    val workspaceId: String = DEFAULT_WS,
)

@Serializable
@Entity(tableName = "goals")
data class Goal(
    @PrimaryKey val id: String,
    val name: String,
    val target: Long,
    val saved: Long,
    val targetDay: Long,
    val updatedAt: Long,
    val deleted: Boolean = false,
    val workspaceId: String = DEFAULT_WS,
)

/** id is the category id, so each category has at most one monthly budget. */
@Serializable
@Entity(tableName = "budgets")
data class Budget(
    @PrimaryKey val id: String,
    val limit: Long,
    val updatedAt: Long,
    val deleted: Boolean = false,
)

/** An organization (or "Personal"). Each one has its own entries, categories, goals, budgets and opening balance. */
@Serializable
@Entity(tableName = "workspaces")
data class Workspace(
    @PrimaryKey val id: String,
    val name: String,
    val opening: Long = 0L,
    val updatedAt: Long,
    val deleted: Boolean = false,
    val type: String = WS_GENERAL,
    val budget: Long = 0L,   // construction: total budget, in paise
    val area: Long = 0L,     // construction: built-up area in square feet
)

/** A PG tenant. Rent collected is found from the entries that carry this tenant's id. */
@Serializable
@Entity(tableName = "tenants")
data class Tenant(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val name: String,
    val phone: String = "",
    val room: String = "",
    val rent: Long = 0L,      // monthly rent, in paise
    val deposit: Long = 0L,   // deposit held, in paise
    val joinDay: Long,
    val dueDay: Int = 1,      // day of the month the rent is due
    val active: Boolean = true,
    val updatedAt: Long,
    val deleted: Boolean = false,
)

@Serializable
data class Snapshot(
    val version: Int = 1,
    val workspaces: List<Workspace> = emptyList(),
    val categories: List<Category> = emptyList(),
    val subs: List<SubCategory> = emptyList(),
    val txns: List<Txn> = emptyList(),
    val recurring: List<RecurringRule> = emptyList(),
    val goals: List<Goal> = emptyList(),
    val budgets: List<Budget> = emptyList(),
    val tenants: List<Tenant> = emptyList(),
)
