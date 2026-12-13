package com.example.expensetracker.ui.screens

import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.expensetracker.export.Exporter
import com.example.expensetracker.export.ReportData
import com.example.expensetracker.export.Row as ExRow
import com.example.expensetracker.ui.AppVm
import com.example.expensetracker.ui.Body
import com.example.expensetracker.ui.Chip
import com.example.expensetracker.ui.ChipRow
import com.example.expensetracker.ui.Glass
import com.example.expensetracker.ui.PrimaryButton
import com.example.expensetracker.ui.GhostButton
import com.example.expensetracker.ui.Segmented
import com.example.expensetracker.ui.Sub
import com.example.expensetracker.ui.pal
import com.example.expensetracker.util.Ledger
import com.example.expensetracker.util.day
import com.example.expensetracker.util.fmtDay
import com.example.expensetracker.util.fmtDayYear
import com.example.expensetracker.util.money
import com.example.expensetracker.util.today
import java.io.File
import java.time.LocalDate
import java.time.YearMonth

private class Bar(val label: String, val income: Long, val expense: Long)

private fun bars(l: Ledger, mode: Int): List<Bar> {
    val t = LocalDate.now()
    return when (mode) {
        0 -> (6 downTo 0).map { i ->
            val d = t.minusDays(i.toLong()).toEpochDay(); val list = l.txns.filter { it.day == d }
            Bar(day(d).dayOfWeek.name.take(1), l.income(list), l.expense(list))
        }
        1 -> (1..t.lengthOfMonth()).map { n ->
            val d = t.withDayOfMonth(n).toEpochDay(); val list = l.txns.filter { it.day == d }
            Bar(if (n % 5 == 0 || n == 1) "$n" else "", l.income(list), l.expense(list))
        }
        else -> (1..12).map { m ->
            val ym = YearMonth.of(t.year, m)
            val list = l.inRange(ym.atDay(1).toEpochDay()..ym.atEndOfMonth().toEpochDay())
            Bar(ym.month.name.take(1), l.income(list), l.expense(list))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CashflowScreen(vm: AppVm, back: () -> Unit) {
    val l by vm.ledger.collectAsStateWithLifecycle()
    val ws by vm.activeWs.collectAsStateWithLifecycle()
    var mode by remember { mutableIntStateOf(1) }
    var sheet by remember { mutableStateOf(false) }
    val data = bars(l, mode)
    val inc = data.sumOf { it.income }; val exp = data.sumOf { it.expense }
    val top = maxOf(1L, data.maxOf { maxOf(it.income, it.expense) })
    val green = pal.green; val bar = pal.teal; val sub = pal.sub

    Page("Cash flow", back, trailing = { Chip("Export") { sheet = true } }) {
        Segmented(listOf("Week", "Month", "Year"), mode) { mode = it }
        Glass {
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Column { Sub("Income"); Body(money(inc), bold = true, color = pal.green) }
                Column { Sub("Spent"); Body(money(exp), bold = true) }
                Column { Sub("Net"); Body(money(inc - exp), bold = true, color = if (inc - exp < 0) pal.red else pal.ink) }
            }
            Canvas(Modifier.fillMaxWidth().height(160.dp).padding(top = 16.dp)) {
                val slot = size.width / data.size
                val w = slot * 0.34f
                data.forEachIndexed { i, b ->
                    val x = slot * i + slot / 2
                    val hi = size.height * (b.income.toFloat() / top)
                    val he = size.height * (b.expense.toFloat() / top)
                    drawRoundRect(green, Offset(x - w, size.height - hi), Size(w * 0.95f, hi), CornerRadius(3f))
                    drawRoundRect(bar, Offset(x + w * 0.05f, size.height - he), Size(w * 0.95f, he), CornerRadius(3f))
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                data.forEach { Text(it.label, fontSize = 10.sp, color = sub) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(top = 8.dp)) {
                Sub("Green: income"); Sub("Teal: spent")
            }
        }
    }
    if (sheet) ModalBottomSheet(onDismissRequest = { sheet = false }) { ExportSheet(l, ws?.name ?: "Personal") }
}

private fun periodRange(i: Int): Pair<LongRange, String> {
    val t = LocalDate.now()
    return when (i) {
        0 -> YearMonth.now().let { it.atDay(1).toEpochDay()..it.atEndOfMonth().toEpochDay() } to "This month"
        1 -> YearMonth.now().minusMonths(2).atDay(1).toEpochDay()..today() to "Last 3 months"
        2 -> LocalDate.of(t.year, 1, 1).toEpochDay()..today() to "This year"
        else -> Long.MIN_VALUE..Long.MAX_VALUE to "All time"
    }
}

@Composable
private fun ExportSheet(l: Ledger, orgName: String) {
    val ctx = LocalContext.current
    var format by remember { mutableIntStateOf(0) }  // 0 PDF, 1 CSV
    var period by remember { mutableIntStateOf(0) }
    var summary by remember { mutableStateOf(true) }
    var list by remember { mutableStateOf(true) }
    var charts by remember { mutableStateOf(true) }

    fun build(): ByteArray {
        val (r, label) = periodRange(period)
        val items = l.inRange(r).sortedBy { it.day }
        val rows = items.map { t ->
            ExRow(fmtDayYear(t.day), t.type, l.cat(t.categoryId)?.name.orEmpty(), l.sub(t.subCategoryId)?.name.orEmpty(), t.note, t.amount, party = t.party, stage = t.stage, room = t.room, ref = t.ref)
        }
        val by = l.expenseByCategory(items).map { it.first.name to it.second }
        val first = items.firstOrNull()?.day; val last = items.lastOrNull()?.day
        val span = if (first != null && last != null) "$label · ${fmtDay(first)} to ${fmtDayYear(last)} · ${items.size} entries" else "$label · no entries"
        val rd = ReportData("Expense report: $orgName", span, l.income(items), l.expense(items), by, rows)
        return if (format == 0) Exporter.pdf(rd, summary, list, charts) else Exporter.csv(rd)
    }

    val savePdf = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        uri?.let { ctx.contentResolver.openOutputStream(it)?.use { o -> o.write(build()) } }
    }
    val saveCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        uri?.let { ctx.contentResolver.openOutputStream(it)?.use { o -> o.write(build()) } }
    }

    Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Export report", fontSize = 22.sp, color = pal.ink, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
        Segmented(listOf("PDF", "CSV"), format) { format = it }
        ChipRow { listOf("This month", "Last 3 months", "This year", "All time").forEachIndexed { i, t -> Chip(t, period == i) { period = i } } }
        if (format == 0) {
            ToggleRow("Category summary", "Totals by category", summary) { summary = it }
            ToggleRow("Payment list", "Every entry with date and amount", list) { list = it }
            ToggleRow("Charts", "Bars in the summary", charts) { charts = it }
        } else Sub("One row per entry, ready for Excel or Sheets.")
        PrimaryButton("Save to phone") {
            if (format == 0) savePdf.launch("expense-report.pdf") else saveCsv.launch("expense-report.csv")
        }
        GhostButton("Share") { share(ctx, build(), if (format == 0) "expense-report.pdf" else "expense-report.csv", if (format == 0) "application/pdf" else "text/csv") }
    }
}

private fun share(ctx: Context, bytes: ByteArray, name: String, mime: String) {
    val dir = File(ctx.cacheDir, "exports").apply { mkdirs() }
    val f = File(dir, name).apply { writeBytes(bytes) }
    val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", f)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = mime
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    ctx.startActivity(Intent.createChooser(send, "Share report"))
}
