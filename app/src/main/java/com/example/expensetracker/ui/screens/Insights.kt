package com.example.expensetracker.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.expensetracker.ui.AppVm
import com.example.expensetracker.ui.Body
import com.example.expensetracker.ui.Chip
import com.example.expensetracker.ui.ChipRow
import com.example.expensetracker.ui.Glass
import com.example.expensetracker.ui.IconTile
import com.example.expensetracker.ui.LinkRow
import com.example.expensetracker.ui.Sub
import com.example.expensetracker.ui.pal
import com.example.expensetracker.util.money
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

private val slices = listOf(
    Color(0xFFF2762E), Color(0xFF0E9F8F), Color(0xFF3A72E0), Color(0xFFE0457F),
    Color(0xFF7C4DDB), Color(0xFF16A34A), Color(0xFFD99A06), Color(0xFF64748B),
)

@Composable
fun InsightsScreen(vm: AppVm, go: (String) -> Unit) {
    val l by vm.ledger.collectAsStateWithLifecycle()
    val budgets by vm.budgets.collectAsStateWithLifecycle()
    var back by remember { mutableIntStateOf(0) }
    val ym = YearMonth.now().minusMonths(back.toLong())
    val list = l.inRange(ym.atDay(1).toEpochDay()..ym.atEndOfMonth().toEpochDay())
    val by = l.expenseByCategory(list)
    val total = by.sumOf { it.second }
    val prev = l.expense(l.inRange(ym.minusMonths(1).atDay(1).toEpochDay()..ym.minusMonths(1).atEndOfMonth().toEpochDay()))

    Page("Insights") {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Chip("‹") { back++ }
            Body("${ym.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)} ${ym.year}", bold = true)
            Chip("›") { if (back > 0) back-- }
        }
        Glass {
            Sub("Spent")
            Text(money(total), fontSize = 32.sp, fontWeight = FontWeight.Bold, color = pal.ink)
            if (prev > 0) {
                val diff = total - prev
                Sub(if (diff >= 0) "${money(diff)} more than the month before" else "${money(-diff)} less than the month before")
            }
            if (total > 0) {
                Box(Modifier.fillMaxWidth().padding(top = 12.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.size(160.dp)) {
                        var start = -90f
                        by.forEachIndexed { i, (_, v) ->
                            val sweep = 360f * v / total
                            drawArc(
                                slices[i % slices.size], start, maxOf(sweep - 1.5f, 0.5f), false,
                                topLeft = Offset(14f, 14f), size = Size(size.width - 28f, size.height - 28f),
                                style = Stroke(width = 28f, cap = StrokeCap.Butt),
                            )
                            start += sweep
                        }
                    }
                }
            }
        }
        if (by.isEmpty()) Sub("No spending in this month.")
        val budgetMap = budgets.associateBy { it.id }
        by.forEachIndexed { i, (c, v) ->
            val b = budgetMap[c.id]
            Glass(pad = 12, onClick = { go("activity?cat=${c.id}") }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    IconTile(c.icon, 40)
                    Column(Modifier.weight(1f)) {
                        Body(c.name, bold = true)
                        Sub("${(v * 100 / maxOf(total, 1))}% of spending" + (b?.let { " · budget ${money(it.limit)}" } ?: ""))
                    }
                    Body(money(v), bold = true)
                }
                if (b != null && b.limit > 0) {
                    val frac = (v.toFloat() / b.limit).coerceIn(0f, 1f)
                    Box(Modifier.fillMaxWidth().padding(top = 8.dp).height(8.dp).clip(RoundedCornerShape(4.dp)).background(pal.line)) {
                        Box(Modifier.fillMaxWidth(frac).height(8.dp).clip(RoundedCornerShape(4.dp)).background(if (v > b.limit) pal.red else slices[i % slices.size]))
                    }
                }
            }
        }
        LinkRow("Budgets") { go("budgets") }
        LinkRow("Goals") { go("goals") }
        LinkRow("Trips") { go("trips") }
        LinkRow("Cash flow") { go("cashflow") }
    }
}
