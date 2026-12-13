package com.example.expensetracker.data

class SeedCat(val category: Category, val subs: List<String> = emptyList())

object Seed {
    /** The default organization keeps the original ids; others get ids that start with their own id. */
    private fun c(ws: String, key: String, name: String, kind: String, subs: List<String> = emptyList()): SeedCat {
        val id = if (ws == DEFAULT_WS) "seed-$key" else "$ws-$key"
        return SeedCat(Category(id, name, key, kind, false, now(), false, ws), subs)
    }

    fun categories(ws: String = DEFAULT_WS) = listOf(
        c(ws, "food", "Food", EXPENSE, listOf("Groceries", "Eating out")),
        c(ws, "fuel", "Fuel", EXPENSE),
        c(ws, "bill", "Bills", EXPENSE, listOf("Electricity", "Phone", "Internet")),
        c(ws, "shop", "Shopping", EXPENSE),
        c(ws, "edu", "Education", EXPENSE, listOf("Tuition fee", "Hostel fee", "Mess fee")),
        c(ws, "health", "Health", EXPENSE),
        c(ws, "fun", "Entertainment", EXPENSE),
        c(ws, "other", "Other", EXPENSE),
        c(ws, "pocket", "Pocket money", INCOME),
        c(ws, "scholar", "Scholarship", INCOME),
        c(ws, "salary", "Salary", INCOME),
        c(ws, "farm", "Farm", INCOME),
        c(ws, "freelance", "Freelance", INCOME),
        c(ws, "otherin", "Other income", INCOME),
    )
}
