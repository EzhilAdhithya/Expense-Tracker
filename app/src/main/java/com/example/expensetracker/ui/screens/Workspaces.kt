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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.expensetracker.data.WS_GENERAL
import com.example.expensetracker.data.WS_PG
import com.example.expensetracker.data.WS_SITE
import com.example.expensetracker.data.Workspace
import com.example.expensetracker.ui.AppVm
import com.example.expensetracker.ui.Body
import com.example.expensetracker.ui.Chip
import com.example.expensetracker.ui.ChipRow
import com.example.expensetracker.ui.Segmented
import com.example.expensetracker.ui.Glass
import com.example.expensetracker.ui.PrimaryButton
import com.example.expensetracker.ui.Sub
import com.example.expensetracker.ui.pal

/**
 * Each organization keeps its own entries, categories, goals, budgets, recurring entries,
 * opening balance and reports. Switching here changes every screen.
 */
@Composable
fun WorkspacesScreen(vm: AppVm, back: () -> Unit) {
    val all by vm.workspaces.collectAsStateWithLifecycle()
    val active by vm.activeWs.collectAsStateWithLifecycle()
    var name by remember { mutableStateOf("") }
    var newType by remember { mutableStateOf(0) }
    var rename by remember { mutableStateOf<Workspace?>(null) }
    var delete by remember { mutableStateOf<Workspace?>(null) }

    Page("Organizations", back) {
        Sub("Keep each organization's money separate. Pick one to work in it.")
        all.forEach { w ->
            val on = w.id == active?.id
            Glass(pad = 14) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f)) {
                        Body(w.name, bold = true)
                        Sub(typeLabel(w.type) + "  ·  " + if (on) "open now" else "tap Open to switch")
                    }
                    if (!on) Chip("Open") { vm.switchWorkspace(w.id) }
                }
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip("Rename") { rename = w }
                    if (!on && all.size > 1) Chip("Delete") { delete = w }
                }
            }
        }
        Glass {
            Body("New organization", bold = true)
            Field("Name, for example Farm or Company B", name, { name = it })
            Sub("Type")
            Segmented(listOf("General", "PG", "Construction"), newType) { newType = it }
            Sub(typeHelp(types[newType]))
            PrimaryButton("Create and open", enabled = name.isNotBlank()) { vm.addWorkspace(name, types[newType]); name = ""; newType = 0 }
        }
    }

    rename?.let { w ->
        var n by remember(w.id) { mutableStateOf(w.name) }
        var t by remember(w.id) { mutableStateOf(w.type) }
        AlertDialog(
            onDismissRequest = { rename = null },
            title = { Text("Rename") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Field("Name", n, { n = it })
                    ChipRow {
                        types.forEach { ty -> Chip(typeLabel(ty), t == ty) { t = ty } }
                    }
                    if (t != w.type && t != WS_GENERAL) Text("The starter categories for this type will be added. Your existing ones stay.")
                }
            },
            confirmButton = { TextButton(enabled = n.isNotBlank(), onClick = { vm.updateWorkspace(w, n, t); rename = null }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { rename = null }) { Text("Cancel") } },
        )
    }
    delete?.let { w ->
        AlertDialog(
            onDismissRequest = { delete = null },
            title = { Text("Delete ${w.name}?") },
            text = { Text("Its entries, categories, goals, budgets and recurring entries will be removed from this phone and, after the next sync, from your other devices.") },
            confirmButton = { TextButton(onClick = { vm.deleteWorkspace(w.id); delete = null }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { delete = null }) { Text("Keep") } },
        )
    }
}

private val types = listOf(WS_GENERAL, WS_PG, WS_SITE)

private fun typeLabel(t: String) = when (t) {
    WS_PG -> "PG"
    WS_SITE -> "Construction site"
    else -> "General"
}

private fun typeHelp(t: String) = when (t) {
    WS_PG -> "Adds tenants, rent due and collected, deposits, and PG categories such as kitchen, staff and repairs."
    WS_SITE -> "Adds stages, supplier and worker, quantity and rate, bills on credit, budget and cost per square foot."
    else -> "The standard personal or household categories."
}
