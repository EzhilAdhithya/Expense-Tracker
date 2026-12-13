package com.example.expensetracker.ui.screens

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.expensetracker.sync.Sync
import com.example.expensetracker.ui.AppVm
import com.example.expensetracker.ui.Body
import com.example.expensetracker.ui.GhostButton
import com.example.expensetracker.ui.Glass
import com.example.expensetracker.ui.LinkRow
import com.example.expensetracker.ui.PrimaryButton
import com.example.expensetracker.ui.Sub
import com.example.expensetracker.ui.pal
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

@Composable
fun AccountScreen(vm: AppVm, go: (String) -> Unit) {
    val ctx = LocalContext.current
    val s by vm.settings.collectAsStateWithLifecycle()
    val syncing by vm.syncing.collectAsStateWithLifecycle()
    val msg by vm.message.collectAsStateWithLifecycle()
    var user by remember { mutableStateOf(Sync.user(ctx)) }
    var confirmDelete by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val configured = Sync.configured(ctx)

    Page("Account") {
        if (!configured) {
            Glass {
                Body("Cloud sync is not set up in this build", bold = true)
                Sub("Everything is saved on this phone and works offline. To turn on sign-in and sync, add your Firebase file as described in the README.")
            }
        } else if (user == null) {
            Glass {
                Body("You are using the app offline", bold = true)
                Sub("Sign in to back up your entries and use them on another phone.")
            }
            PrimaryButton("Sign in or create an account") { go("signin") }
        } else {
            Glass {
                Body(user?.email ?: "Signed in", bold = true)
                val last = s?.lastSync ?: 0L
                Sub(if (last == 0L) "Not synced yet" else "Last synced ${DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(last))}")
            }
            if (s?.syncError == true) {
                Glass {
                    Body("Sync paused", bold = true, color = pal.red)
                    Sub("No connection or a problem on the server. Your entries are safe on this phone and will upload on the next try.")
                }
            }
            PrimaryButton(if (syncing) "Syncing…" else "Sync now", enabled = !syncing) { vm.syncNow() }
        }

        LinkRow("Settings") { go("settings") }
        LinkRow("Export a report", "PDF · CSV") { go("cashflow") }
        LinkRow("Recurring entries") { go("recurring") }

        if (configured && user != null) {
            GhostButton("Sign out") { Sync.signOut(); user = null }
            GhostButton("Delete account", pal.red) { confirmDelete = true }
        }
    }

    msg?.let {
        AlertDialog(
            onDismissRequest = { vm.message.value = null },
            text = { Text(it) },
            confirmButton = { TextButton(onClick = { vm.message.value = null }) { Text("OK") } },
        )
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete your account?") },
            text = { Text("This deletes your sign-in and the copy stored in the cloud. Entries on this phone stay until you remove them or uninstall.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    scope.launch {
                        try { Sync.deleteAccount(ctx); user = null; vm.message.value = "Account deleted" }
                        catch (e: Exception) { vm.message.value = "Could not delete. If you signed in a while ago, sign out, sign in again and retry. ${e.message.orEmpty()}" }
                    }
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Keep") } },
        )
    }
}

@Composable
fun SignInScreen(vm: AppVm, activity: Activity, done: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var create by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val configured = Sync.configured(ctx)

    fun after() { vm.syncNow(); done() }

    Page("Sign in") {
        Sub("Optional. Your entries stay on this phone either way.")
        if (!configured) {
            Glass { Body("Cloud sync is not set up in this build", bold = true); Sub("Add google-services.json from Firebase to turn it on. You can keep using the app offline.") }
        } else {
            PrimaryButton(if (busy) "Please wait…" else "Continue with Google", enabled = !busy) {
                busy = true; error = null
                scope.launch {
                    try { Sync.signInGoogle(activity); after() }
                    catch (e: Exception) { error = e.message ?: "Sign-in did not finish" }
                    busy = false
                }
            }
            Field("Email", email, { email = it })
            Field("Password", password, { password = it }, password = true)
            error?.let { Body(it, color = pal.red, size = 13) }
            PrimaryButton(if (create) "Create account" else "Sign in", enabled = !busy && email.isNotBlank() && password.length >= 6) {
                busy = true; error = null
                scope.launch {
                    try { if (create) Sync.createEmail(email, password) else Sync.signInEmail(email, password); after() }
                    catch (e: Exception) { error = e.message ?: "That did not work" }
                    busy = false
                }
            }
            GhostButton(if (create) "I already have an account" else "Create a new account") { create = !create }
        }
        GhostButton("Continue without an account") { done() }
    }
}
