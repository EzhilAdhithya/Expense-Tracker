package com.example.expensetracker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.expensetracker.data.EXPENSE
import com.example.expensetracker.data.INCOME
import com.example.expensetracker.data.RecurringRule
import com.example.expensetracker.data.SITE_STAGES
import com.example.expensetracker.data.WS_PG
import com.example.expensetracker.data.WS_SITE
import com.example.expensetracker.data.SubCategory
import com.example.expensetracker.data.Txn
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
import com.example.expensetracker.ui.pal
import com.example.expensetracker.util.day
import com.example.expensetracker.util.fmtDayYear
import com.example.expensetracker.util.money
import com.example.expensetracker.util.parseAmount
import com.example.expensetracker.util.today

/** New entry, or edit when [editId] is given. */
@Composable
fun EntryScreen(vm: AppVm, editId: String?, close: () -> Unit) {
    val l by vm.ledger.collectAsStateWithLifecycle()
    val ws by vm.activeWs.collectAsStateWithLifecycle()
    val tenants by vm.tenants.collectAsStateWithLifecycle()
    val isPg = ws?.type == WS_PG
    val isSite = ws?.type == WS_SITE
    val existing = remember(editId, l.txns) { editId?.let { id -> l.txns.firstOrNull { it.id == id } } }

    var type by remember(existing?.id) { mutableStateOf(existing?.type ?: EXPENSE) }
    var amountText by remember(existing?.id) { mutableStateOf(existing?.let { trimAmount(it.amount) } ?: "") }
    var catId by remember(existing?.id) { mutableStateOf(existing?.categoryId) }
    var subId by remember(existing?.id) { mutableStateOf(existing?.subCategoryId) }
    var note by remember(existing?.id) { mutableStateOf(existing?.note ?: "") }
    var dayV by remember(existing?.id) { mutableLongStateOf(existing?.day ?: today()) }
    var method by remember(existing?.id) { mutableStateOf(existing?.method ?: "UPI") }
    var party by remember(existing?.id) { mutableStateOf(existing?.party ?: "") }
    var ref by remember(existing?.id) { mutableStateOf(existing?.ref ?: "") }
    var stage by remember(existing?.id) { mutableStateOf(existing?.stage ?: "") }
    var room by remember(existing?.id) { mutableStateOf(existing?.room ?: "") }
    var qtyText by remember(existing?.id) { mutableStateOf(existing?.qty?.takeIf { it > 0 }?.let { qtyStr(it) } ?: "") }
    var unit by remember(existing?.id) { mutableStateOf(existing?.unit ?: "") }
    var rateText by remember(existing?.id) { mutableStateOf(existing?.rate?.takeIf { it > 0 }?.let { trimAmount(it) } ?: "") }
    var unpaid by remember(existing?.id) { mutableStateOf(existing?.unpaid ?: false) }
    var tenantId by remember(existing?.id) { mutableStateOf(existing?.tenantId ?: "") }
    var repeatMonthly by remember { mutableStateOf(false) }
    var pickDate by remember { mutableStateOf(false) }
    var newSub by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    val kind = if (type == INCOME) INCOME else EXPENSE
    val cats = l.cats.filter { it.kind == kind }
    // choose the first category when none is picked, or when the type was switched
    val activeCat = cats.firstOrNull { it.id == catId } ?: cats.firstOrNull()
    val amount = parseAmount(amountText)

    Page(if (existing != null) "Edit entry" else "New entry", onBack = close) {
        Segmented(listOf("Expense", "Income"), if (type == INCOME) 1 else 0) {
            type = if (it == 1) INCOME else EXPENSE; catId = null; subId = null
        }
        Glass {
            Sub(if (type == INCOME) "Amount received" else "Amount")
            Text(if (amountText.isEmpty()) "₹ 0" else "₹ $amountText", fontSize = 40.sp, fontWeight = FontWeight.Bold, color = pal.ink)
            if (amount > 0) Sub(money(amount))
        }

        ChipRow {
            cats.forEach { c ->
                Column(
                    Modifier.clip(RoundedCornerShape(16.dp)).clickable { catId = c.id; subId = null }
                        .background(if (activeCat?.id == c.id) pal.card else androidx.compose.ui.graphics.Color.Transparent)
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    IconTile(c.icon, 48)
                    Text(c.name, fontSize = 12.sp, color = pal.ink, fontWeight = if (activeCat?.id == c.id) FontWeight.Bold else FontWeight.Normal, maxLines = 1)
                }
            }
        }
        if (activeCat != null) {
            ChipRow {
                Chip("No sub-category", subId == null) { subId = null }
                l.subsOf(activeCat.id).forEach { s -> Chip(s.name, subId == s.id) { subId = s.id } }
                Chip("+ New") { newSub = true }
            }
        }

        Field("Note", note, { note = it })

        // Fields that only a PG or a construction site needs
        if (isPg) {
            if (type == INCOME && tenants.any { it.active }) {
                Sub("Tenant")
                ChipRow {
                    Chip("None", tenantId.isEmpty()) { tenantId = "" }
                    tenants.filter { it.active }.forEach { t ->
                        Chip(t.name, tenantId == t.id) { tenantId = t.id; party = t.name; room = t.room }
                    }
                }
            }
            Field(if (type == INCOME) "Received from" else "Paid to", party, { party = it })
            Field("Room or bed", room, { room = it })
            Field("Receipt or bill number", ref, { ref = it })
        }
        if (isSite) {
            if (type == EXPENSE) {
                Sub("Stage of work")
                ChipRow {
                    Chip("None", stage.isEmpty()) { stage = "" }
                    SITE_STAGES.forEach { st -> Chip(st, stage == st) { stage = st } }
                }
            }
            Field(if (type == INCOME) "Received from" else "Supplier or worker", party, { party = it })
            if (type == EXPENSE) {
                val qty = qtyText.toDoubleOrNull() ?: 0.0
                val rate = parseAmount(rateText)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Field("Quantity", qtyText, { qtyText = it }, Modifier.weight(1f), number = true)
                    Field("Unit, such as bags", unit, { unit = it }, Modifier.weight(1f))
                }
                Field("Rate per unit, in rupees", rateText, { rateText = it }, number = true)
                if (qty > 0 && rate > 0) {
                    val total = Math.round(qty * rate)
                    Chip("Use ${money(total)} as the amount") { amountText = trimAmount(total) }
                }
            }
            Field("Bill number", ref, { ref = it })
            if (type == EXPENSE) {
                ToggleRow("Not paid yet", "Bought on credit. It counts as a cost, and as cash out only when you mark it paid.", unpaid) { unpaid = it }
            }
        }
        ChipRow {
            Chip(fmtDayYear(dayV)) { pickDate = true }
            listOf("UPI", "Cash", "Card").forEach { m -> Chip(m, method == m) { method = m } }
        }
        if (type == INCOME && existing == null) {
            ToggleRow("Repeats monthly", "Adds this again every month", repeatMonthly) { repeatMonthly = it }
        }

        Keypad(
            onKey = { k ->
                amountText = when (k) {
                    "⌫" -> amountText.dropLast(1)
                    "." -> if ('.' in amountText) amountText else if (amountText.isEmpty()) "0." else "$amountText."
                    else -> {
                        val dot = amountText.indexOf('.')
                        if (dot >= 0 && amountText.length - dot > 2) amountText
                        else if (amountText.length >= 10) amountText
                        else if (amountText == "0") k else amountText + k
                    }
                }
            },
        )

        PrimaryButton(if (existing != null) "Save changes" else if (type == INCOME) "Save income" else "Save expense", enabled = amount > 0 && activeCat != null) {
            val c = activeCat ?: return@PrimaryButton
            val t = (existing ?: Txn(newId(), type, amount, c.id, subId, note.trim(), dayV, method, null, now(), workspaceId = vm.wsId()))
                .copy(
                    type = type, amount = amount, categoryId = c.id, subCategoryId = subId, note = note.trim(), day = dayV, method = method,
                    party = party.trim(), ref = ref.trim(), stage = if (type == EXPENSE) stage else "", room = room.trim(),
                    qty = if (type == EXPENSE) qtyText.toDoubleOrNull() ?: 0.0 else 0.0,
                    unit = if (type == EXPENSE) unit.trim() else "",
                    rate = if (type == EXPENSE) parseAmount(rateText) else 0L,
                    unpaid = unpaid && type == EXPENSE,
                    tenantId = if (type == INCOME) tenantId else "",
                )
            vm.save(t)
            if (repeatMonthly) {
                val first = day(dayV).plusMonths(1).toEpochDay()
                vm.save(RecurringRule(newId(), note.trim().ifEmpty { c.name }, type, amount, c.id, subId, "MONTHLY", 1, dayV, null, first, true, now(), workspaceId = vm.wsId()))
            }
            close()
        }
        if (existing != null) GhostButton("Delete entry", pal.red) { confirmDelete = true }
    }

    if (pickDate) DatePickDialog(dayV, { dayV = it }) { pickDate = false }
    if (newSub && activeCat != null) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { newSub = false },
            title = { Text("New sub-category") },
            text = { Field("Name, for example Tuition fee", name, { name = it }) },
            confirmButton = {
                TextButton(enabled = name.isNotBlank(), onClick = {
                    val s = SubCategory(newId(), activeCat.id, name.trim(), now())
                    vm.save(s); subId = s.id; newSub = false
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { newSub = false }) { Text("Cancel") } },
        )
    }
    if (confirmDelete && existing != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this entry?") },
            text = { Text("It will be removed from this phone and from your other devices after the next sync.") },
            confirmButton = { TextButton(onClick = { vm.deleteTxn(existing.id); close() }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Keep") } },
        )
    }
}

private fun qtyStr(d: Double): String = if (d == Math.floor(d)) d.toLong().toString() else d.toString()

private fun trimAmount(p: Long): String {
    val whole = p / 100; val frac = (p % 100).toInt()
    return if (frac == 0) "$whole" else "$whole." + frac.toString().padStart(2, '0').trimEnd('0')
}

@Composable
private fun Keypad(onKey: (String) -> Unit) {
    val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf(".", "0", "⌫"))
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { r ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                r.forEach { k ->
                    Box(
                        Modifier.weight(1f).height(52.dp).clip(RoundedCornerShape(18.dp)).background(pal.card).clickable { onKey(k) },
                        contentAlignment = Alignment.Center,
                    ) { Text(k, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = pal.ink) }
                }
            }
        }
    }
}
