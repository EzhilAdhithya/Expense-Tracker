package com.example.expensetracker.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.expensetracker.data.EXPENSE
import com.example.expensetracker.data.INCOME
import com.example.expensetracker.data.RecurringRule
import com.example.expensetracker.data.newId
import com.example.expensetracker.data.now
import com.example.expensetracker.ui.AppVm
import com.example.expensetracker.ui.Body
import com.example.expensetracker.ui.Chip
import com.example.expensetracker.ui.ChipRow
import com.example.expensetracker.ui.Glass
import com.example.expensetracker.ui.IconTile
import com.example.expensetracker.ui.PrimaryButton
import com.example.expensetracker.ui.Segmented
import com.example.expensetracker.ui.Sub
import com.example.expensetracker.util.fmtDayYear
import com.example.expensetracker.util.money
import com.example.expensetracker.util.parseAmount
import com.example.expensetracker.util.today

private fun every(r: RecurringRule): String {
    val n = r.every
    val unit = when (r.period) { "DAILY" -> "day"; "WEEKLY" -> "week"; "YEARLY" -> "year"; else -> "month" }
    return if (n == 1) "Every $unit" else "Every $n ${unit}s"
}

@Composable
fun RecurringScreen(vm: AppVm, back: () -> Unit, go: (String) -> Unit) {
    val rules by vm.recurring.collectAsStateWithLifecycle()
    val l by vm.ledger.collectAsStateWithLifecycle()
    Page("Recurring", back) {
        Sub("Entries that are added for you on a schedule. Turn one off to pause it.")
        if (rules.isEmpty()) EmptyState("Nothing scheduled", "Add rent, a fee or pocket money that repeats.")
        rules.forEach { r ->
            Glass(pad = 12) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    IconTile(l.cat(r.categoryId)?.icon ?: "other", 40)
                    Column(Modifier.weight(1f)) {
                        Body(r.name, bold = true)
                        Sub("${every(r)} · next ${fmtDayYear(r.nextDay)}")
                    }
                    Body(if (r.type == INCOME) money(r.amount, true) else money(-r.amount), bold = true)
                    Switch(checked = r.active, onCheckedChange = { vm.save(r.copy(active = it)) })
                }
                Chip("Delete") { vm.deleteRecurring(r.id) }
            }
        }
        PrimaryButton("Add recurring entry") { go("recurringnew") }
    }
}

@Composable
fun RecurringNewScreen(vm: AppVm, close: () -> Unit) {
    val l by vm.ledger.collectAsStateWithLifecycle()
    var name by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var income by remember { mutableStateOf(false) }
    var catId by remember { mutableStateOf<String?>(null) }
    var period by remember { mutableStateOf(2) }
    var everyN by remember { mutableStateOf("1") }
    var start by remember { mutableLongStateOf(today()) }
    var end by remember { mutableStateOf<Long?>(null) }
    var pickStart by remember { mutableStateOf(false) }
    var pickEnd by remember { mutableStateOf(false) }
    val kind = if (income) INCOME else EXPENSE
    val cats = l.cats.filter { it.kind == kind }
    val active = cats.firstOrNull { it.id == catId } ?: cats.firstOrNull()
    val periods = listOf("DAILY", "WEEKLY", "MONTHLY", "YEARLY")

    Page("New recurring", close) {
        Segmented(listOf("Expense", "Income"), if (income) 1 else 0) { income = it == 1; catId = null }
        Field("Name, for example Mess fee", name, { name = it })
        Field("Amount", amount, { amount = it }, number = true)
        ChipRow { cats.forEach { c -> Chip(c.name, active?.id == c.id) { catId = c.id } } }
        Sub("Repeats")
        Segmented(listOf("Daily", "Weekly", "Monthly", "Yearly"), period) { period = it }
        Field("Every (number)", everyN, { everyN = it.filter(Char::isDigit).take(2) })
        ChipRow {
            Chip("Starts ${fmtDayYear(start)}") { pickStart = true }
            Chip(end?.let { "Ends ${fmtDayYear(it)}" } ?: "Ends: never") { pickEnd = true }
            if (end != null) Chip("Clear end") { end = null }
        }
        PrimaryButton("Save recurring entry", enabled = name.isNotBlank() && parseAmount(amount) > 0 && active != null) {
            val c = active ?: return@PrimaryButton
            vm.save(RecurringRule(newId(), name.trim(), kind, parseAmount(amount), c.id, null, periods[period], maxOf(1, everyN.toIntOrNull() ?: 1), start, end, start, true, now(), workspaceId = vm.wsId()))
            close()
        }
    }
    if (pickStart) DatePickDialog(start, { start = it }) { pickStart = false }
    if (pickEnd) DatePickDialog(end ?: start, { end = it }) { pickEnd = false }
}
