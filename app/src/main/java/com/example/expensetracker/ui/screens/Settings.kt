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
import com.example.expensetracker.work.Scheduler
import com.example.expensetracker.util.parseAmount
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(vm: AppVm, back: () -> Unit, go: (String) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val s by vm.settings.collectAsStateWithLifecycle()
    val st = s ?: return
    val ws by vm.activeWs.collectAsStateWithLifecycle()
    var pickTime by remember { mutableStateOf(false) }
    if (pickTime) ReminderTimeDialog(st.reminderHour, st.reminderMinute, android.text.format.DateFormat.is24HourFormat(ctx), { h, m -> vm.setReminder(st.reminderOn, h, m) }) { pickTime = false }
    val openingNow = ws?.opening ?: 0L
    var opening by remember(openingNow, ws?.id) { mutableStateOf(if (openingNow == 0L) "" else (openingNow / 100.0).toString().removeSuffix(".0")) }

    val askNotify = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        vm.setReminder(ok, st.reminderHour, st.reminderMinute)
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
            val is24 = android.text.format.DateFormat.is24HourFormat(ctx)
            val timeText = java.time.LocalTime.of(st.reminderHour, st.reminderMinute)
                .format(java.time.format.DateTimeFormatter.ofPattern(if (is24) "HH:mm" else "h:mm a", java.util.Locale.ENGLISH))
            ToggleRow("Daily reminder", "A nudge at $timeText if nothing was added today", st.reminderOn) { on ->
                if (on) askNotify.launch(Manifest.permission.POST_NOTIFICATIONS) else vm.setReminder(false, st.reminderHour, st.reminderMinute)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("Time: $timeText") { pickTime = true }
            }
            if (st.reminderOn && !Scheduler.canBeExact(ctx)) {
                Sub("Android may delay the reminder by a few minutes. Allow exact alarms to make it arrive on the minute.")
                Chip("Allow exact time") {
                    ctx.startActivity(Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}")))
                }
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

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun ReminderTimeDialog(hour: Int, minute: Int, is24: Boolean, onPick: (Int, Int) -> Unit, onClose: () -> Unit) {
    val state = androidx.compose.material3.rememberTimePickerState(hour, minute, is24)
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onClose,
        title = { androidx.compose.material3.Text("Reminder time") },
        text = { androidx.compose.material3.TimePicker(state = state) },
        confirmButton = { androidx.compose.material3.TextButton(onClick = { onPick(state.hour, state.minute); onClose() }) { androidx.compose.material3.Text("Set") } },
        dismissButton = { androidx.compose.material3.TextButton(onClick = onClose) { androidx.compose.material3.Text("Cancel") } },
    )
}
