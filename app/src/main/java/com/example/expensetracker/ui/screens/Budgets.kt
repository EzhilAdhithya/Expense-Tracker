package com.example.expensetracker.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.expensetracker.data.Budget
import com.example.expensetracker.data.EXPENSE
import com.example.expensetracker.data.now
import com.example.expensetracker.ui.AppVm
import com.example.expensetracker.ui.Body
import com.example.expensetracker.ui.Glass
import com.example.expensetracker.ui.IconTile
import com.example.expensetracker.ui.PrimaryButton
import com.example.expensetracker.ui.Sub
import com.example.expensetracker.util.money
import com.example.expensetracker.util.monthRange
import com.example.expensetracker.util.parseAmount

@Composable
fun BudgetsScreen(vm: AppVm, back: () -> Unit) {
    val l by vm.ledger.collectAsStateWithLifecycle()
    val budgets by vm.budgets.collectAsStateWithLifecycle()
    val texts = remember { mutableStateMapOf<String, String>() }
    val month = l.inRange(monthRange()).filter { it.type == EXPENSE }.groupBy { it.categoryId }
    val cats = l.cats.filter { it.kind == EXPENSE }

    Page("Budgets", back) {
        Sub("A monthly limit for each category. You will see a warning on Home at 80%.")
        cats.forEach { c ->
            val spent = month[c.id]?.sumOf { it.amount } ?: 0L
            val current = budgets.firstOrNull { it.id == c.id }
            val shown = texts[c.id] ?: current?.let { (it.limit / 100).toString() } ?: ""
            Glass(pad = 12) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    IconTile(c.icon, 40)
                    Column(androidx.compose.ui.Modifier.weight(1f)) { Body(c.name, bold = true); Sub("${money(spent)} spent this month") }
                }
                Field("Monthly limit", shown, { texts[c.id] = it }, number = true)
            }
        }
        PrimaryButton("Save budgets") {
            cats.forEach { c ->
                val text = texts[c.id] ?: return@forEach
                val limit = parseAmount(text)
                val existing = budgets.firstOrNull { it.id == c.id }
                if (limit > 0) vm.save(Budget(c.id, limit, now()))
                else if (existing != null) vm.save(existing.copy(deleted = true))
            }
            back()
        }
    }
}
