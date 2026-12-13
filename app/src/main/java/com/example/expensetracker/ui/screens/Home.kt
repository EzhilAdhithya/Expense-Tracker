package com.example.expensetracker.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.expensetracker.data.WS_PG
import com.example.expensetracker.data.WS_SITE
import com.example.expensetracker.ui.AppVm
import com.example.expensetracker.ui.Body
import com.example.expensetracker.ui.Chip
import com.example.expensetracker.ui.ChipRow
import com.example.expensetracker.ui.Glass
import com.example.expensetracker.ui.Sub
import com.example.expensetracker.ui.pal
import com.example.expensetracker.util.money
import com.example.expensetracker.util.monthRange
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun HomeScreen(vm: AppVm, go: (String) -> Unit) {
    val l by vm.ledger.collectAsStateWithLifecycle()
    val s by vm.settings.collectAsStateWithLifecycle()
    val budgets by vm.budgets.collectAsStateWithLifecycle()
    val ws by vm.activeWs.collectAsStateWithLifecycle()
    val orgCount by vm.workspaces.collectAsStateWithLifecycle()
    val tenants by vm.tenants.collectAsStateWithLifecycle()
    val hide = s?.hideBalance == true
    val month = l.inRange(monthRange())
    val monthName = LocalDate.now().month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)

    Page(
        "Home",
        trailing = {
            Icon(
                if (hide) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                if (hide) "Show balance" else "Hide balance", tint = pal.sub,
                modifier = Modifier.size(28.dp).clickable { vm.setHide(!hide) },
            )
        },
    ) {
        Chip((ws?.name ?: "Personal") + if (orgCount.size > 1) "  ▾" else "") { go("workspaces") }
        Glass {
            Sub("Balance left")
            Text(if (hide) "₹ ••••••" else money(l.balance), fontSize = 38.sp, fontWeight = FontWeight.Bold, color = if (l.balance < 0) pal.red else pal.ink)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Column { Sub("Income, $monthName"); Body(if (hide) "••••" else money(l.income(month)), bold = true, color = pal.green) }
                Column { Sub("Spent, $monthName"); Body(if (hide) "••••" else money(l.expense(month)), bold = true) }
            }
            if (l.balance > 0) {
                Spacer(Modifier.height(10.dp))
                Sub(if (hide) "Safe to spend a day: ••••" else "Safe to spend about ${money(l.safePerDay())} a day for the rest of the month")
            }
        }

        ChipRow {
            if (ws?.type == WS_PG) Chip("Tenants") { go("tenants") }
            if (ws?.type == WS_SITE) Chip("Site report") { go("site") }
            Chip("Cash flow") { go("cashflow") }
            Chip("Trips") { go("trips") }
            Chip("Goals") { go("goals") }
            Chip("Ask") { go("ask") }
        }

        if (ws?.type == WS_PG && tenants.any { it.active }) {
            val wid = vm.wsId()
            val active = tenants.filter { it.active }
            val due = active.sumOf { it.rent }
            val got = active.sumOf { l.rentPaid(wid, it.id, monthRange()) }
            Glass(onClick = { go("tenants") }) {
                Body("Rent, $monthName", bold = true)
                Sub(if (hide) "••••" else "${money(got)} collected of ${money(due)}")
                if (due > got && !hide) Sub("${money(due - got)} still to collect from ${active.count { l.rentPaid(wid, it.id, monthRange()) < it.rent }} tenants")
            }
        }
        if (ws?.type == WS_SITE && l.owed() > 0) {
            Glass(onClick = { go("site") }) {
                Body("Owed to suppliers", bold = true)
                Sub(if (hide) "••••" else money(l.owed()))
            }
        }

        // Budgets that are nearly used up
        val spentBy = month.filter { it.type == "EXPENSE" }.groupBy { it.categoryId }.mapValues { e -> e.value.sumOf { it.amount } }
        val warn = budgets.mapNotNull { b ->
            val spent = spentBy[b.id] ?: 0L
            val c = l.cat(b.id)
            if (c != null && b.limit > 0 && spent * 100 / b.limit >= 80) Triple(c.name, spent, b.limit) else null
        }
        if (warn.isNotEmpty()) {
            Glass(onClick = { go("budgets") }) {
                Body("Budget watch", bold = true)
                warn.forEach { (n, sp, lim) -> Sub("$n: ${money(sp)} of ${money(lim)}") }
            }
        }

        Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Body("Recent", bold = true)
        }
        if (l.txns.isEmpty()) {
            EmptyState("No entries yet", "Tap the yellow plus to add your first expense or income.")
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                l.txns.take(6).forEach { t -> TxnRow(l, t, hide) { go("entry?id=${t.id}") } }
            }
            Chip("See all activity") { go("activity") }
        }
    }
}
