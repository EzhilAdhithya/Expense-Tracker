package com.example.expensetracker.data

class SeedCat(val category: Category, val subs: List<String> = emptyList())

object Seed {
    private fun c(key: String, name: String, kind: String, subs: List<String> = emptyList()) =
        SeedCat(Category("seed-$key", name, key, kind, false, now()), subs)

    fun categories() = listOf(
        c("food", "Food", EXPENSE, listOf("Groceries", "Eating out")),
        c("fuel", "Fuel", EXPENSE),
        c("bill", "Bills", EXPENSE, listOf("Electricity", "Phone", "Internet")),
        c("shop", "Shopping", EXPENSE),
        c("edu", "Education", EXPENSE, listOf("Tuition fee", "Hostel fee", "Mess fee")),
        c("health", "Health", EXPENSE),
        c("fun", "Entertainment", EXPENSE),
        c("other", "Other", EXPENSE),
        c("pocket", "Pocket money", INCOME),
        c("scholar", "Scholarship", INCOME),
        c("salary", "Salary", INCOME),
        c("farm", "Farm", INCOME),
        c("freelance", "Freelance", INCOME),
        c("otherin", "Other income", INCOME),
    )
}
