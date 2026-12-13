package com.example.expensetracker.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.expensetracker.data.Category
import com.example.expensetracker.data.EXPENSE
import com.example.expensetracker.data.INCOME
import com.example.expensetracker.data.SubCategory
import com.example.expensetracker.data.newId
import com.example.expensetracker.data.now
import com.example.expensetracker.ui.AppVm
import com.example.expensetracker.ui.Body
import com.example.expensetracker.ui.Chip
import com.example.expensetracker.ui.ChipRow
import com.example.expensetracker.ui.Glass
import com.example.expensetracker.ui.GhostButton
import com.example.expensetracker.ui.IconTile
import com.example.expensetracker.ui.PrimaryButton
import com.example.expensetracker.ui.Segmented
import com.example.expensetracker.ui.Sub
import com.example.expensetracker.ui.iconKeys
import com.example.expensetracker.ui.pal
import com.example.expensetracker.util.money

@Composable
fun TripsScreen(vm: AppVm, back: () -> Unit, go: (String) -> Unit) {
    val l by vm.ledger.collectAsStateWithLifecycle()
    val trips = l.tripTotals()
    Page("Trips", back) {
        Sub("Add a trip such as Trip 1 or Goa 2027, tag entries to it, and see its total here.")
        if (trips.isEmpty()) EmptyState("No trips yet", "Create one and pick it as the category when you add an expense.")
        trips.forEach { (c, total, count) ->
            Glass(onClick = { go("activity?cat=${c.id}") }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    IconTile("trip", 44)
                    Column(Modifier.weight(1f)) { Body(c.name, bold = true); Sub("$count ${if (count == 1) "entry" else "entries"}") }
                    Body(money(total), bold = true)
                }
            }
        }
        PrimaryButton("New trip") { go("newtag") }
    }
}

/** Create a category or trip with sub-categories, and manage the ones that exist. */
@Composable
fun NewTagScreen(vm: AppVm, back: () -> Unit) {
    val l by vm.ledger.collectAsStateWithLifecycle()
    var name by remember { mutableStateOf("") }
    var what by remember { mutableStateOf(0) }       // 0 category, 1 trip
    var income by remember { mutableStateOf(false) }
    var icon by remember { mutableStateOf("other") }
    var subText by remember { mutableStateOf("") }
    var pendingSubs by remember { mutableStateOf(listOf<String>()) }
    var addSubFor by remember { mutableStateOf<Category?>(null) }

    Page("Categories", back) {
        Glass {
            Body("New", bold = true)
            Segmented(listOf("Category", "Trip"), what) { what = it }
            Field(if (what == 1) "Trip name, for example Trip 1" else "Category name", name, { name = it })
            if (what == 0) Segmented(listOf("Expense", "Income"), if (income) 1 else 0) { income = it == 1 }
            if (what == 0) ChipRow { iconKeys.filter { it != "trip" }.forEach { k -> Chip(k, icon == k) { icon = k } } }
            if (what == 0) {
                Field("Sub-category, for example Tuition fee", subText, { subText = it })
                Chip("+ Add sub-category") { if (subText.isNotBlank()) { pendingSubs = pendingSubs + subText.trim(); subText = "" } }
                if (pendingSubs.isNotEmpty()) ChipRow { pendingSubs.forEach { s -> Chip("$s  ×") { pendingSubs = pendingSubs - s } } }
            }
            PrimaryButton("Create", enabled = name.isNotBlank()) {
                val c = Category(newId(), name.trim(), if (what == 1) "trip" else icon, if (what == 0 && income) INCOME else EXPENSE, what == 1, now(), workspaceId = vm.wsId())
                vm.save(c)
                pendingSubs.forEach { vm.save(SubCategory(newId(), c.id, it, now())) }
                name = ""; pendingSubs = emptyList()
            }
        }

        Body("Your categories", bold = true)
        l.cats.forEach { c ->
            Glass(pad = 12) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    IconTile(c.icon, 36)
                    Column(Modifier.weight(1f)) { Body(c.name, bold = true); Sub(if (c.isTrip) "Trip" else if (c.kind == INCOME) "Income" else "Expense") }
                }
                ChipRow {
                    l.subsOf(c.id).forEach { s -> Chip("${s.name}  ×") { vm.deleteSub(s.id) } }
                    Chip("+ Sub-category") { addSubFor = c }
                }
            }
        }
    }

    addSubFor?.let { c ->
        var n by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { addSubFor = null },
            title = { Text("New sub-category in ${c.name}") },
            text = { Field("Name", n, { n = it }) },
            confirmButton = { TextButton(enabled = n.isNotBlank(), onClick = { vm.save(SubCategory(newId(), c.id, n.trim(), now())); addSubFor = null }) { Text("Add") } },
            dismissButton = { TextButton(onClick = { addSubFor = null }) { Text("Cancel") } },
        )
    }
}
