package com.example.expensetracker.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import com.example.expensetracker.data.Workspace
import com.example.expensetracker.ui.AppVm
import com.example.expensetracker.ui.Body
import com.example.expensetracker.ui.Chip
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
                        Sub(if (on) "Open now" else "Tap Open to switch")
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
            PrimaryButton("Create and open", enabled = name.isNotBlank()) { vm.addWorkspace(name); name = "" }
            Sub("It starts with the standard categories. You can add your own.")
        }
    }

    rename?.let { w ->
        var n by remember(w.id) { mutableStateOf(w.name) }
        AlertDialog(
            onDismissRequest = { rename = null },
            title = { Text("Rename") },
            text = { Field("Name", n, { n = it }) },
            confirmButton = { TextButton(enabled = n.isNotBlank(), onClick = { vm.renameWorkspace(w, n); rename = null }) { Text("Save") } },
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
