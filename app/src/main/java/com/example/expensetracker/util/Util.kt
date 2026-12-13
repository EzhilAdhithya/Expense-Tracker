package com.example.expensetracker.util

import com.example.expensetracker.data.RecurringRule
import com.example.expensetracker.data.Txn
import com.example.expensetracker.data.Category
import com.example.expensetracker.data.EXPENSE
import com.example.expensetracker.data.INCOME
import com.example.expensetracker.data.Seed
import com.example.expensetracker.data.SubCategory
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

/** 1234567 paise -> "₹ 12,345.67". Indian digit grouping. Decimals only when there are paise. */
fun money(paise: Long, sign: Boolean = false): String {
    val neg = paise < 0
    val a = abs(paise)
    val rupees = (a / 100).toString()
    val p = (a % 100).toInt()
    val g = if (rupees.length <= 3) rupees else {
        val head = rupees.dropLast(3)
        val parts = head.reversed().chunked(2).joinToString(",").reversed()
        "$parts,${rupees.takeLast(3)}"
    }
    val body = if (p == 0) g else "$g.${p.toString().padStart(2, '0')}"
    val prefix = if (neg) "−" else if (sign) "+" else ""
    return "$prefix₹ $body"
}

/** Parses what the keypad typed, such as "450.5", into paise. */
fun parseAmount(text: String): Long {
    if (text.isBlank() || text == ".") return 0L
    val parts = text.split(".")
    val whole = parts[0].ifEmpty { "0" }.toLongOrNull() ?: 0L
    val frac = if (parts.size > 1) parts[1].take(2).padEnd(2, '0').toLongOrNull() ?: 0L else 0L
    return whole * 100 + frac
}

fun today(): Long = LocalDate.now().toEpochDay()
fun day(d: Long): LocalDate = LocalDate.ofEpochDay(d)
private val dm = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
private val dmy = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
fun fmtDay(d: Long): String = day(d).format(dm)
fun fmtDayYear(d: Long): String = day(d).format(dmy)
fun monthRange(ym: YearMonth = YearMonth.now()): LongRange = ym.atDay(1).toEpochDay()..ym.atEndOfMonth().toEpochDay()

fun advance(r: RecurringRule, current: Long): Long {
    val d = day(current)
    val n = maxOf(1, r.every)
    return when (r.period) {
        "DAILY" -> d.plusDays(n.toLong())
        "WEEKLY" -> d.plusWeeks(n.toLong())
        "YEARLY" -> d.plusYears(n.toLong())
        else -> {
            val anchor = day(r.startDay).dayOfMonth
            val m = d.withDayOfMonth(1).plusMonths(n.toLong())
            m.withDayOfMonth(minOf(anchor, m.lengthOfMonth()))
        }
    }.toEpochDay()
}

/** Everything the screens compute from the list of entries. */
class Ledger(
    val txns: List<Txn>,
    val cats: List<Category>,
    val subs: List<SubCategory>,
    val opening: Long,
) {
    private val catMap = cats.associateBy { it.id }
    private val subMap = subs.associateBy { it.id }
    fun cat(id: String?) = id?.let { catMap[it] }
    fun sub(id: String?) = id?.let { subMap[it] }
    fun subsOf(catId: String) = subs.filter { it.categoryId == catId }

    fun inRange(r: LongRange) = txns.filter { it.day in r }
    fun income(list: List<Txn> = txns) = list.filter { it.type == INCOME }.sumOf { it.amount }
    fun expense(list: List<Txn> = txns) = list.filter { it.type == EXPENSE }.sumOf { it.amount }
    /** Cash actually spent. A bill bought on credit and not paid yet is a cost, but not cash out. */
    fun cashExpense(list: List<Txn> = txns) = list.filter { it.type == EXPENSE && !it.unpaid }.sumOf { it.amount }
    /** Total of bills bought on credit and still unpaid. */
    fun owed() = txns.filter { it.type == EXPENSE && it.unpaid }.sumOf { it.amount }
    val balance get() = opening + income() - cashExpense()

    /** PG: rent collected from one tenant in a date range. */
    fun rentPaid(ws: String, tenantId: String, r: LongRange) = txns.filter {
        it.type == INCOME && it.tenantId == tenantId && it.categoryId == Seed.rentId(ws) && it.day in r
    }.sumOf { it.amount }

    fun safePerDay(): Long {
        val t = LocalDate.now()
        val left = t.lengthOfMonth() - t.dayOfMonth + 1
        return if (balance > 0) balance / left else 0L
    }

    fun expenseByCategory(list: List<Txn>): List<Pair<Category, Long>> =
        list.filter { it.type == EXPENSE }.groupBy { it.categoryId }
            .mapNotNull { (id, l) -> cat(id)?.let { it to l.sumOf { t -> t.amount } } }
            .sortedByDescending { it.second }

    /** Total spent per trip, for the Trips screen. */
    fun tripTotals(): List<Triple<Category, Long, Int>> =
        cats.filter { it.isTrip }.map { c ->
            val l = txns.filter { it.categoryId == c.id }
            Triple(c, l.sumOf { it.amount }, l.size)
        }
}
