package com.example.expensetracker.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.expensetracker.data.EXPENSE
import com.example.expensetracker.data.INCOME
import com.example.expensetracker.ui.AppVm
import com.example.expensetracker.ui.Body
import com.example.expensetracker.ui.Chip
import com.example.expensetracker.ui.ChipRow
import com.example.expensetracker.ui.Glass
import com.example.expensetracker.ui.Segmented
import com.example.expensetracker.ui.Sub
import com.example.expensetracker.ui.pal
import com.example.expensetracker.util.day
import com.example.expensetracker.util.fmtDayYear
import com.example.expensetracker.util.money
import com.example.expensetracker.util.monthRange
import com.example.expensetracker.util.today
import java.time.LocalDate
import java.time.YearMonth

/**
 * Search and filter. Pick a category, then a sub-category such as Tuition fee, and the total for the
 * chosen period appears above the list of every payment. Works for every category, trips included.
 */
@Composable
fun ActivityScreen(vm: AppVm, startCategory: String?, go: (String) -> Unit) {
    val l by vm.ledger.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var type by rememberSaveable { mutableIntStateOf(0) }          // 0 all, 1 expense, 2 income
    var period by rememberSaveable { mutableIntStateOf(0) }        // 0 all time, 1 month, 2 three months, 3 year
    var catId by rememberSaveable { mutableStateOf(startCategory) }
    var subId by rememberSaveable { mutableStateOf<String?>(null) }

    val range: LongRange = when (period) {
        1 -> monthRange()
        2 -> YearMonth.now().minusMonths(2).atDay(1).toEpochDay()..today()
        3 -> LocalDate.of(LocalDate.now().year, 1, 1).toEpochDay()..today()
        else -> Long.MIN_VALUE..Long.MAX_VALUE
    }
    val q = query.trim().lowercase()
    val shown = l.txns.filter { t ->
        t.day in range &&
            (type == 0 || (type == 1 && t.type == EXPENSE) || (type == 2 && t.type == INCOME)) &&
            (catId == null || t.categoryId == catId) &&
            (subId == null || t.subCategoryId == subId) &&
            (q.isEmpty() || listOfNotNull(l.cat(t.categoryId)?.name, l.sub(t.subCategoryId)?.name, t.note, t.method, money(t.amount))
                .any { it.lowercase().contains(q) })
    }
    val spent = l.expense(shown)
    val earned = l.income(shown)

    Page("Activity") {
        if (l.txns.isEmpty()) {
            EmptyState("No entries yet", "Add your first expense or income and it will show up here.")
            return@Page
        }
        Field("Search merchants, notes, amounts", query, { query = it })
        Segmented(listOf("All", "Spent", "Received"), type) { type = it }
        ChipRow {
            listOf("All time", "This month", "3 months", "This year").forEachIndexed { i, t -> Chip(t, period == i) { period = i } }
        }
        ChipRow {
            Chip("All categories", catId == null) { catId = null; subId = null }
            l.cats.forEach { c -> Chip(c.name, catId == c.id) { catId = c.id; subId = null } }
        }
        val subs = catId?.let { l.subsOf(it) }.orEmpty()
        if (subs.isNotEmpty()) {
            ChipRow {
                Chip("Any", subId == null) { subId = null }
                subs.forEach { s -> Chip(s.name, subId == s.id) { subId = s.id } }
            }
        }

        Glass {
            Sub("${shown.size} ${if (shown.size == 1) "entry" else "entries"}")
            if (spent > 0) Text(money(spent), fontSize = 30.sp, color = pal.ink, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
            if (earned > 0) Body("Received ${money(earned)}", color = pal.green, bold = true)
            if (spent == 0L && earned == 0L) Sub("Nothing matches these filters")
        }

        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            var last = Long.MIN_VALUE
            shown.forEach { t ->
                if (t.day != last) { Sub(fmtDayYear(t.day)); last = t.day }
                TxnRow(l, t) { go("entry?id=${t.id}") }
            }
        }
    }
}
