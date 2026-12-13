package com.example.expensetracker.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.expensetracker.R
import com.example.expensetracker.ui.AppVm
import com.example.expensetracker.ui.Body
import com.example.expensetracker.ui.Chip
import com.example.expensetracker.ui.GhostButton
import com.example.expensetracker.ui.Glass
import com.example.expensetracker.ui.LinkRow
import com.example.expensetracker.ui.PrimaryButton
import com.example.expensetracker.ui.Segmented
import com.example.expensetracker.ui.Sub
import com.example.expensetracker.util.money
import com.example.expensetracker.util.parseAmount
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(vm: AppVm, back: () -> Unit, go: (String) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val s by vm.settings.collectAsStateWithLifecycle()
    val st = s ?: return
    val ws by vm.activeWs.collectAsStateWithLifecycle()
    val openingNow = ws?.opening ?: 0L
    var opening by remember(openingNow, ws?.id) { mutableStateOf(if (openingNow == 0L) "" else (openingNow / 100.0).toString().removeSuffix(".0")) }

    val askNotify = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        vm.setReminder(ok, st.reminderHour)
    }
    val saveBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let { u -> scope.launch { ctx.contentResolver.openOutputStream(u)?.use { it.write(vm.backupJson()) }; vm.message.value = "Backup saved" } }
    }
    val openBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { u -> ctx.contentResolver.openInputStream(u)?.use { vm.restore(it.readBytes()) } }
    }

    Page("Settings", back) {
        Sub("Appearance")
        Segmented(listOf("System", "Light", "Dark"), st.theme) { vm.setTheme(it) }

        Glass {
            ToggleRow("Daily reminder", "A nudge at ${st.reminderHour}:00 if nothing was added today", st.reminderOn) { on ->
                if (on) askNotify.launch(Manifest.permission.POST_NOTIFICATIONS) else vm.setReminder(false, st.reminderHour)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(8, 13, 18, 21).forEach { h -> Chip("$h:00", st.reminderHour == h) { vm.setReminder(st.reminderOn, h) } }
            }
        }

        Glass {
            Body("Opening balance: ${ws?.name ?: "Personal"}", bold = true)
            Sub("Money this organization already had when you started. Current: ${money(openingNow)}")
            Field("Amount", opening, { opening = it }, number = true)
            Chip("Save") { vm.setOpening(parseAmount(opening)) }
        }

        LinkRow("Organizations", ws?.name ?: "") { go("workspaces") }
        LinkRow("Categories and sub-categories") { go("newtag") }
        LinkRow("Recurring entries") { go("recurring") }
        LinkRow("Budgets") { go("budgets") }

        Sub("Backup and restore")
        PrimaryButton("Back up to a file") { saveBackup.launch("expense-backup.json") }
        GhostButton("Restore from a backup file") { openBackup.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }

        LinkRow("Privacy policy") {
            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(ctx.getString(R.string.privacy_policy_url))))
        }
    }
}
