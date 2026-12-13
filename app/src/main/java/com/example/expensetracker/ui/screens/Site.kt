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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.expensetracker.data.EXPENSE
import com.example.expensetracker.ui.AppVm
import com.example.expensetracker.ui.Body
import com.example.expensetracker.ui.Chip
import com.example.expensetracker.ui.GhostButton
import com.example.expensetracker.ui.Glass
import com.example.expensetracker.ui.Sub
import com.example.expensetracker.ui.pal
import com.example.expensetracker.util.money
import com.example.expensetracker.util.parseAmount

/** Construction: cost against budget, cost by stage, what is owed to suppliers, and what was bought. */
@Composable
fun SiteScreen(vm: AppVm, back: () -> Unit) {
    val l by vm.ledger.collectAsStateWithLifecycle()
    val w by vm.activeWs.collectAsStateWithLifecycle()
    var edit by remember { mutableStateOf(false) }

    val costs = l.txns.filter { it.type == EXPENSE }
    val spent = l.expense()
    val budget = w?.budget ?: 0L
    val area = w?.area ?: 0L

    Page("Site report", back) {
        Glass {
            Sub("Spent so far")
            Text(money(spent), fontSize = 34.sp, fontWeight = FontWeight.Bold, color = pal.ink)
            if (budget > 0) {
                val left = budget - spent
                Sub("of ${money(budget)} budget  ·  ${spent * 100 / budget}% used")
                Body(if (left >= 0) "${money(left)} left" else "${money(-left)} over budget", bold = true, color = if (left >= 0) pal.green else pal.red)
            } else {
                Sub("No total budget set yet")
            }
            if (area > 0 && spent > 0) Sub("About ${money(spent / area)} per square foot of $area sq ft")
        }
        GhostButton("Set total budget and built-up area") { edit = true }

        if (l.owed() > 0) {
            Glass {
                Body("Owed to suppliers: ${money(l.owed())}", bold = true)
                costs.filter { it.unpaid }.groupBy { it.party.ifBlank { "No name" } }.entries.sortedByDescending { e -> e.value.sumOf { it.amount } }.forEach { (who, list) ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(Modifier.weight(1f)) { Body(who); Sub("${list.size} bills") }
                        Column { Body(money(list.sumOf { it.amount }), bold = true) }
                    }
                    Chip("Mark $who paid") { list.forEach { vm.save(it.copy(unpaid = false)) } }
                }
            }
        }

        Section("Cost by stage")
        val byStage = costs.groupBy { it.stage.ifBlank { "No stage" } }.mapValues { e -> e.value.sumOf { it.amount } }.entries.sortedByDescending { it.value }
        if (byStage.isEmpty()) Sub("Choose a stage when you add an expense and it will show up here.")
        byStage.forEach { (k, v) -> KeyValue(k, money(v)) }

        Section("Spent on, by category")
        l.expenseByCategory(costs).forEach { (c, v) -> KeyValue(c.name, money(v)) }

        Section("Spent by supplier or worker")
        val byParty = costs.filter { it.party.isNotBlank() }.groupBy { it.party }.mapValues { e -> e.value.sumOf { it.amount } }.entries.sortedByDescending { it.value }
        if (byParty.isEmpty()) Sub("Fill in the supplier or worker on an entry to see totals here.")
        byParty.take(15).forEach { (k, v) -> KeyValue(k, money(v)) }

        Section("Materials bought")
        val bought = costs.filter { it.qty > 0 }
            .groupBy { (l.sub(it.subCategoryId)?.name ?: l.cat(it.categoryId)?.name ?: "Item") to it.unit.ifBlank { "units" } }
        if (bought.isEmpty()) Sub("Enter quantity and rate on an expense to see what was bought.")
        bought.entries.sortedByDescending { e -> e.value.sumOf { it.amount } }.forEach { (k, list) ->
            val q = list.sumOf { it.qty }
            KeyValue("${k.first}: ${if (q == Math.floor(q)) q.toLong().toString() else q.toString()} ${k.second}", money(list.sumOf { it.amount }))
        }
    }

    if (edit) {
        var b by remember { mutableStateOf(if (budget > 0) (budget / 100).toString() else "") }
        var a by remember { mutableStateOf(if (area > 0) area.toString() else "") }
        AlertDialog(
            onDismissRequest = { edit = false },
            title = { Text("Budget and area") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Field("Total budget, in rupees", b, { b = it }, number = true)
                    Field("Built-up area, in square feet", a, { a = it.filter { c -> c.isDigit() } }, number = true)
                }
            },
            confirmButton = {
                TextButton(onClick = { vm.setSite(parseAmount(b), a.toLongOrNull() ?: 0L); edit = false }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { edit = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun Section(title: String) {
    Body(title, bold = true)
}
