package com.example.expensetracker.data

class SeedCat(val category: Category, val subs: List<String> = emptyList())

object Seed {
    /** The default organization keeps the original ids; others get ids that start with their own id. */
    private fun c(ws: String, key: String, name: String, kind: String, subs: List<String> = emptyList(), icon: String = key): SeedCat {
        val id = if (ws == DEFAULT_WS) "seed-$key" else "$ws-$key"
        return SeedCat(Category(id, name, icon, kind, false, now(), false, ws), subs)
    }

    /** Id of the Rent category of a PG organization. Rent collected is counted from this category. */
    fun rentId(ws: String) = "$ws-rent"
    fun depositInId(ws: String) = "$ws-depin"
    fun depositOutId(ws: String) = "$ws-depout"

    fun categories(ws: String = DEFAULT_WS, type: String = WS_GENERAL): List<SeedCat> = when (type) {
        WS_PG -> pg(ws)
        WS_SITE -> site(ws)
        else -> general(ws)
    }

    private fun general(ws: String) = listOf(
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

    /** Paying guest accommodation. */
    private fun pg(ws: String) = listOf(
        c(ws, "kitchen", "Food and kitchen", EXPENSE, listOf("Groceries", "Vegetables and milk", "Gas cylinder", "Cook supplies"), "food"),
        c(ws, "staff", "Staff salary", EXPENSE, listOf("Cook", "Cleaner", "Watchman", "Manager"), "salary"),
        c(ws, "utilities", "Utilities", EXPENSE, listOf("Electricity", "Water", "Internet", "DTH"), "bill"),
        c(ws, "repairs", "Repairs and maintenance", EXPENSE, listOf("Plumbing", "Electrical", "Painting", "Furniture", "Appliances"), "other"),
        c(ws, "housekeeping", "Housekeeping", EXPENSE, listOf("Cleaning supplies", "Laundry", "Linen and bedding"), "shop"),
        c(ws, "buildingrent", "Building rent and tax", EXPENSE, listOf("Rent to owner", "Property tax"), "bill"),
        c(ws, "licence", "Licences and fees", EXPENSE, emptyList(), "edu"),
        c(ws, "depout", "Deposit refunded", EXPENSE, emptyList(), "pocket"),
        c(ws, "pgother", "Other", EXPENSE, emptyList(), "other"),
        c(ws, "rent", "Rent", INCOME, emptyList(), "pocket"),
        c(ws, "depin", "Deposit received", INCOME, emptyList(), "scholar"),
        c(ws, "mess", "Food charges", INCOME, emptyList(), "farm"),
        c(ws, "elecin", "Electricity charges", INCOME, emptyList(), "salary"),
        c(ws, "otherin", "Other income", INCOME, emptyList(), "otherin"),
    )

    /** A building job. */
    private fun site(ws: String) = listOf(
        c(ws, "materials", "Materials", EXPENSE, listOf("Cement", "Steel", "Sand", "Aggregate", "Bricks", "Tiles", "Wood", "Paint", "Electrical items", "Plumbing items"), "shop"),
        c(ws, "labour", "Labour", EXPENSE, listOf("Mason", "Helpers", "Carpenter", "Bar bender", "Electrician", "Plumber", "Contractor payment", "Advance"), "salary"),
        c(ws, "machinery", "Machinery and equipment", EXPENSE, listOf("JCB or excavator", "Mixer", "Shuttering", "Scaffolding", "Water tanker"), "fuel"),
        c(ws, "transport", "Transport", EXPENSE, listOf("Material transport", "Loading and unloading", "Fuel"), "bus"),
        c(ws, "fees", "Fees and approvals", EXPENSE, listOf("Architect", "Engineer", "Plan approval", "Permits", "Utility connection"), "edu"),
        c(ws, "siterunning", "Site running", EXPENSE, listOf("Electricity", "Water", "Security", "Temporary shed"), "bill"),
        c(ws, "siteother", "Other", EXPENSE, emptyList(), "other"),
        c(ws, "funds", "Funds received", INCOME, listOf("Own funds", "Bank loan", "Client payment"), "pocket"),
        c(ws, "otherin", "Other income", INCOME, emptyList(), "otherin"),
    )
}
