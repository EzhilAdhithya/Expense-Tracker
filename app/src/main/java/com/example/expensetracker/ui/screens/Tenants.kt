package com.example.expensetracker.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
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
import com.example.expensetracker.data.INCOME
import com.example.expensetracker.data.Seed
import com.example.expensetracker.data.Tenant
import com.example.expensetracker.data.Txn
import com.example.expensetracker.data.newId
import com.example.expensetracker.data.now
import com.example.expensetracker.ui.AppVm
import com.example.expensetracker.ui.Body
import com.example.expensetracker.ui.Chip
import com.example.expensetracker.ui.Glass
import com.example.expensetracker.ui.PrimaryButton
import com.example.expensetracker.ui.Sub
import com.example.expensetracker.ui.pal
import com.example.expensetracker.util.money
import com.example.expensetracker.util.monthRange
import com.example.expensetracker.util.parseAmount
import com.example.expensetracker.util.today
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/** PG: who stays here, what rent is due this month and what has been collected. */
@Composable
fun TenantsScreen(vm: AppVm, back: () -> Unit) {
    val all by vm.tenants.collectAsStateWithLifecycle()
    val l by vm.ledger.collectAsStateWithLifecycle()
    val ws = vm.wsId()
    val range = monthRange()
    val monthName = LocalDate.now().month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
    val dayOfMonth = LocalDate.now().dayOfMonth

    var adding by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Tenant?>(null) }
    var leaving by remember { mutableStateOf<Tenant?>(null) }

    val active = all.filter { it.active }
    val due = active.sumOf { it.rent }
    val got = active.sumOf { l.rentPaid(ws, it.id, range) }

    Page("Tenants", back) {
        Glass {
            Sub("Rent, $monthName")
            Text(money(got), fontSize = 34.sp, fontWeight = FontWeight.Bold, color = pal.green)
            Sub("collected of ${money(due)}  ·  ${money(maxOf(0L, due - got))} pending")
            Sub("${active.size} tenants  ·  deposits held ${money(active.sumOf { it.deposit })}")
        }
        PrimaryButton("Add tenant") { adding = true }

        active.forEach { t ->
            val paid = l.rentPaid(ws, t.id, range)
            val pending = maxOf(0L, t.rent - paid)
            val late = pending > 0 && dayOfMonth > t.dueDay
            Glass(pad = 14) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f)) {
                        Body(t.name, bold = true)
                        Sub(buildString {
                            if (t.room.isNotBlank()) append("Room ${t.room}  ·  ")
                            append("rent ${money(t.rent)}, due on day ${t.dueDay}")
                        })
                        if (t.phone.isNotBlank()) Sub(t.phone)
                        if (t.deposit > 0) Sub("Deposit held ${money(t.deposit)}")
                    }
                    Column {
                        Body(if (pending == 0L) "Paid" else if (late) "Overdue" else "Due", bold = true, color = if (pending == 0L) pal.green else if (late) pal.red else pal.ink)
                        if (pending > 0) Sub(money(pending))
                    }
                }
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (pending > 0) Chip("Collect ${money(pending)}") {
                        vm.save(
                            Txn(
                                newId(), INCOME, pending, Seed.rentId(ws), null, "Rent $monthName", today(), "UPI", null, now(),
                                workspaceId = ws, party = t.name, room = t.room, tenantId = t.id,
                            ),
                        )
                    }
                    Chip("Edit") { editing = t }
                    Chip("Move out") { leaving = t }
                }
            }
        }
        if (active.isEmpty()) EmptyState("No tenants yet", "Add a tenant to track rent and deposits.")
        val gone = all.filter { !it.active }
        if (gone.isNotEmpty()) Sub("Moved out: " + gone.joinToString(", ") { it.name })
    }

    if (adding) TenantDialog(null, ws, { t, deposit ->
        vm.save(t)
        if (deposit > 0) {
            vm.save(
                Txn(
                    newId(), INCOME, deposit, Seed.depositInId(ws), null, "Deposit: ${t.name}", today(), "UPI", null, now(),
                    workspaceId = ws, party = t.name, room = t.room, tenantId = t.id,
                ),
            )
        }
    }) { adding = false }
    editing?.let { t -> TenantDialog(t, ws, { n, _ -> vm.save(n) }) { editing = null } }
    leaving?.let { t ->
        AlertDialog(
            onDismissRequest = { leaving = null },
            title = { Text("${t.name} moves out") },
            text = { Text(if (t.deposit > 0) "Deposit held is ${money(t.deposit)}. Refund it now?" else "They will be moved to the moved-out list.") },
            confirmButton = {
                if (t.deposit > 0) {
                    TextButton(onClick = {
                        vm.save(
                            Txn(
                                newId(), EXPENSE, t.deposit, Seed.depositOutId(ws), null, "Deposit refund: ${t.name}", today(), "UPI", null, now(),
                                workspaceId = ws, party = t.name, room = t.room, tenantId = t.id,
                            ),
                        )
                        vm.save(t.copy(active = false, deposit = 0))
                        leaving = null
                    }) { Text("Refund and move out") }
                } else {
                    TextButton(onClick = { vm.save(t.copy(active = false)); leaving = null }) { Text("Move out") }
                }
            },
            dismissButton = {
                Row {
                    if (t.deposit > 0) TextButton(onClick = { vm.save(t.copy(active = false)); leaving = null }) { Text("Move out only") }
                    TextButton(onClick = { leaving = null }) { Text("Cancel") }
                }
            },
        )
    }
}

@Composable
private fun TenantDialog(initial: Tenant?, wsId: String, onSave: (Tenant, Long) -> Unit, onClose: () -> Unit) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    var room by remember { mutableStateOf(initial?.room ?: "") }
    var rent by remember { mutableStateOf(initial?.rent?.takeIf { it > 0 }?.let { plain(it) } ?: "") }
    var deposit by remember { mutableStateOf("") }
    var dueDay by remember { mutableStateOf((initial?.dueDay ?: LocalDate.now().dayOfMonth).toString()) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(if (initial == null) "New tenant" else "Edit tenant") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Field("Name", name, { name = it })
                Field("Phone number", phone, { phone = it })
                Field("Room or bed", room, { room = it })
                Field("Monthly rent, in rupees", rent, { rent = it }, number = true)
                if (initial == null) Field("Deposit received, in rupees", deposit, { deposit = it }, number = true)
                Field("Rent due on day of month", dueDay, { dueDay = it.filter { c -> c.isDigit() }.take(2) })
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = {
                val d = parseAmount(deposit)
                val t = Tenant(
                    id = initial?.id ?: newId(), workspaceId = initial?.workspaceId ?: wsId, name = name.trim(), phone = phone.trim(), room = room.trim(),
                    rent = parseAmount(rent), deposit = initial?.deposit ?: d,
                    joinDay = initial?.joinDay ?: today(), dueDay = (dueDay.toIntOrNull() ?: 1).coerceIn(1, 31),
                    active = true, updatedAt = now(),
                )
                onSave(t, if (initial == null) d else 0L)
                onClose()
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancel") } },
    )
}

private fun plain(p: Long): String {
    val whole = p / 100; val frac = (p % 100).toInt()
    return if (frac == 0) "$whole" else "$whole." + frac.toString().padStart(2, '0').trimEnd('0')
}
