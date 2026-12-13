package com.example.expensetracker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.expensetracker.data.EXPENSE
import com.example.expensetracker.data.INCOME
import com.example.expensetracker.ui.AppVm
import com.example.expensetracker.ui.Chip
import com.example.expensetracker.ui.ChipRow
import com.example.expensetracker.ui.PrimaryButton
import com.example.expensetracker.ui.Sub
import com.example.expensetracker.ui.pal
import com.example.expensetracker.util.Ledger
import com.example.expensetracker.util.fmtDayYear
import com.example.expensetracker.util.money
import com.example.expensetracker.util.today
import java.time.LocalDate
import java.time.YearMonth

private class Msg(val mine: Boolean, val text: String)

/** Answers questions about your own entries. It runs on the phone and does not use any AI service. */
@Composable
fun AskScreen(vm: AppVm, back: () -> Unit) {
    val l by vm.ledger.collectAsStateWithLifecycle()
    val chat = remember { mutableStateListOf(Msg(false, "Ask about your spending, for example: tuition fee this year, food last month, how much did I earn this month.")) }
    var q by remember { mutableStateOf("") }

    fun send(text: String) {
        if (text.isBlank()) return
        chat += Msg(true, text.trim())
        chat += Msg(false, answer(l, text))
        q = ""
    }

    Page("Ask", back) {
        ChipRow {
            listOf("How much this month", "Food last month", "Tuition fee this year", "Balance").forEach { Chip(it) { send(it) } }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            chat.forEach { m ->
                Column(Modifier.fillMaxWidth()) {
                    Text(
                        m.text, fontSize = 14.sp, color = if (m.mine) pal.onButton else pal.ink,
                        modifier = Modifier.padding(start = if (m.mine) 48.dp else 0.dp, end = if (m.mine) 0.dp else 48.dp)
                            .clip(RoundedCornerShape(18.dp)).background(if (m.mine) pal.button else pal.card).padding(12.dp),
                    )
                }
            }
        }
        Field("Type a question", q, { q = it })
        PrimaryButton("Ask", enabled = q.isNotBlank()) { send(q) }
    }
}

private val stop = setOf("how", "much", "did", "i", "spend", "spent", "on", "in", "the", "my", "for", "of", "a", "to", "total", "what", "was", "is", "earn", "earned", "income", "this", "last", "month", "year", "week", "today", "yesterday", "all", "time", "paid", "pay")

private fun answer(l: Ledger, text: String): String {
    val q = text.lowercase()
    if (l.txns.isEmpty()) return "There are no entries yet. Add some and ask again."
    if (listOf("balance", "left", "remaining").any { q.contains(it) } && !q.contains("last month")) {
        return "Your balance is ${money(l.balance)}. You can spend about ${money(l.safePerDay())} a day for the rest of this month."
    }
    val t = LocalDate.now()
    val (range, label) = when {
        q.contains("yesterday") -> t.minusDays(1).toEpochDay().let { it..it } to "yesterday"
        q.contains("today") -> today().let { it..it } to "today"
        q.contains("this week") -> t.minusDays(6).toEpochDay()..today() to "in the last 7 days"
        q.contains("last month") -> YearMonth.now().minusMonths(1).let { it.atDay(1).toEpochDay()..it.atEndOfMonth().toEpochDay() } to "last month"
        q.contains("this month") -> YearMonth.now().let { it.atDay(1).toEpochDay()..it.atEndOfMonth().toEpochDay() } to "this month"
        q.contains("last year") -> LocalDate.of(t.year - 1, 1, 1).toEpochDay()..LocalDate.of(t.year - 1, 12, 31).toEpochDay() to "last year"
        q.contains("this year") -> LocalDate.of(t.year, 1, 1).toEpochDay()..today() to "this year"
        else -> Long.MIN_VALUE..Long.MAX_VALUE to "in total"
    }
    val income = listOf("earn", "income", "received", "salary", "got").any { q.contains(it) }
    val wanted = if (income) INCOME else EXPENSE

    // Which sub-category or category is the question about? Longest name wins.
    val sub = l.subs.filter { q.contains(it.name.lowercase()) }.maxByOrNull { it.name.length }
    val cat = l.cats.filter { q.contains(it.name.lowercase()) }.maxByOrNull { it.name.length }
    val words = q.split(Regex("[^a-z0-9]+")).filter { it.length > 2 && it !in stop }

    var list = l.txns.filter { it.day in range && it.type == wanted }
    val about: String
    if (sub != null) { list = list.filter { it.subCategoryId == sub.id }; about = sub.name }
    else if (cat != null) { list = list.filter { it.categoryId == cat.id }; about = cat.name }
    else if (words.isNotEmpty()) {
        list = list.filter { t2 -> words.any { w -> (t2.note.lowercase() + " " + (l.cat(t2.categoryId)?.name ?: "").lowercase()).contains(w) } }
        about = words.joinToString(" ")
    } else about = if (income) "income" else "spending"

    if (list.isEmpty()) return "I found no ${if (income) "income" else "spending"} for \"$about\" $label."
    val total = list.sumOf { it.amount }
    val latest = list.maxByOrNull { it.day }!!
    val verb = if (income) "received" else "spent"
    return "You $verb ${money(total)} on $about $label, across ${list.size} ${if (list.size == 1) "entry" else "entries"}. The latest was ${money(latest.amount)} on ${fmtDayYear(latest.day)}."
}
