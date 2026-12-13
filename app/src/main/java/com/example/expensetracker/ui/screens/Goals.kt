package com.example.expensetracker.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.expensetracker.data.Goal
import com.example.expensetracker.data.newId
import com.example.expensetracker.data.now
import com.example.expensetracker.ui.AppVm
import com.example.expensetracker.ui.Body
import com.example.expensetracker.ui.Chip
import com.example.expensetracker.ui.Glass
import com.example.expensetracker.ui.GhostButton
import com.example.expensetracker.ui.IconTile
import com.example.expensetracker.ui.PrimaryButton
import com.example.expensetracker.ui.Sub
import com.example.expensetracker.ui.pal
import com.example.expensetracker.util.fmtDayYear
import com.example.expensetracker.util.money
import com.example.expensetracker.util.parseAmount
import com.example.expensetracker.util.today
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Composable
fun GoalsScreen(vm: AppVm, back: () -> Unit, go: (String) -> Unit) {
    val goals by vm.goals.collectAsStateWithLifecycle()
    var addTo by remember { mutableStateOf<Goal?>(null) }

    Page("Goals", back) {
        if (goals.isEmpty()) EmptyState("No goals yet", "Save for something: a laptop, a trip, a fee.")
        goals.forEach { g ->
            val frac = (g.saved.toFloat() / maxOf(g.target, 1)).coerceIn(0f, 1f)
            val months = maxOf(1L, ChronoUnit.MONTHS.between(LocalDate.now(), LocalDate.ofEpochDay(g.targetDay)))
            val perMonth = maxOf(0L, g.target - g.saved) / months
            Glass {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    IconTile("goal", 44)
                    Column(Modifier.weight(1f)) {
                        Body(g.name, bold = true)
                        Sub("${money(g.saved)} of ${money(g.target)} · by ${fmtDayYear(g.targetDay)}")
                    }
                }
                Box(Modifier.fillMaxWidth().padding(top = 10.dp).height(10.dp).clip(RoundedCornerShape(5.dp)).background(pal.line)) {
                    Box(Modifier.fillMaxWidth(frac).height(10.dp).clip(RoundedCornerShape(5.dp)).background(pal.amber))
                }
                if (g.saved < g.target) Sub("About ${money(perMonth)} a month to reach it on time") else Body("Goal reached", bold = true, color = pal.green)
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip("Add money") { addTo = g }
                    Chip("Delete") { vm.deleteGoal(g.id) }
                }
            }
        }
        PrimaryButton("New goal") { go("goalnew") }
    }

    addTo?.let { g ->
        var text by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { addTo = null },
            title = { Text("Add to ${g.name}") },
            text = { Field("Amount", text, { text = it }, number = true) },
            confirmButton = {
                TextButton(enabled = parseAmount(text) > 0, onClick = { vm.save(g.copy(saved = g.saved + parseAmount(text))); addTo = null }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { addTo = null }) { Text("Cancel") } },
        )
    }
}

@Composable
fun GoalNewScreen(vm: AppVm, close: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("") }
    var saved by remember { mutableStateOf("") }
    var due by remember { mutableLongStateOf(LocalDate.now().plusMonths(6).toEpochDay()) }
    var pick by remember { mutableStateOf(false) }
    val t = parseAmount(target); val s = parseAmount(saved)
    val months = maxOf(1L, ChronoUnit.MONTHS.between(LocalDate.now(), LocalDate.ofEpochDay(due)))

    Page("New goal", close) {
        Field("Goal name", name, { name = it })
        Field("Target amount", target, { target = it }, number = true)
        Field("Saved so far", saved, { saved = it }, number = true)
        Chip("Target date: ${fmtDayYear(due)}") { pick = true }
        if (t > s) Glass {
            Sub("To reach it on time")
            Body("About ${money((t - s) / months)} a month", bold = true)
            Sub("${money(t - s)} left over $months months")
        }
        PrimaryButton("Create goal", enabled = name.isNotBlank() && t > 0) {
            vm.save(Goal(newId(), name.trim(), t, s, due, now(), workspaceId = vm.wsId())); close()
        }
    }
    if (pick) DatePickDialog(due, { due = it }) { pick = false }
}
