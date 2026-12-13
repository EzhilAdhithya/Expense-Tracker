package com.example.expensetracker.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.expensetracker.data.EXPENSE
import com.example.expensetracker.data.INCOME
import com.example.expensetracker.data.Txn
import com.example.expensetracker.ui.Body
import com.example.expensetracker.ui.IconTile
import com.example.expensetracker.ui.Sub
import com.example.expensetracker.ui.Title
import com.example.expensetracker.ui.pal
import com.example.expensetracker.util.Ledger
import com.example.expensetracker.util.fmtDay
import com.example.expensetracker.util.money
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** Scrolling screen with a title and an optional back button. */
@Composable
fun Page(
    title: String,
    onBack: (() -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (onBack != null) {
                Box(
                    Modifier.size(40.dp).clip(CircleShape).background(pal.card)
                        .border(BorderStroke(1.dp, pal.cardBorder), CircleShape).clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = pal.ink, modifier = Modifier.size(20.dp)) }
            }
            Box(Modifier.weight(1f)) { Title(title) }
            trailing()
        }
        content()
        Spacer(Modifier.height(24.dp).navigationBarsPadding())
    }
}

@Composable
fun Field(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    number: Boolean = false,
    singleLine: Boolean = true,
    password: Boolean = false,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = singleLine,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        keyboardOptions = KeyboardOptions(keyboardType = if (number) KeyboardType.Decimal else if (password) KeyboardType.Password else KeyboardType.Text),
        visualTransformation = if (password) androidx.compose.ui.text.input.PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = pal.field, unfocusedContainerColor = pal.field,
            focusedTextColor = pal.ink, unfocusedTextColor = pal.ink,
            focusedBorderColor = pal.teal, unfocusedBorderColor = pal.line,
            focusedLabelColor = pal.teal, unfocusedLabelColor = pal.sub, cursorColor = pal.teal,
        ),
    )
}

@Composable
fun ToggleRow(title: String, detail: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Body(title, bold = true); Sub(detail, 12) }
        androidx.compose.material3.Switch(checked = on, onCheckedChange = onChange)
    }
}

@Composable
fun KeyValue(k: String, v: String) {
    Row(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Sub(k, 13); Body(v, bold = true)
    }
}

/** One entry in a list. Tap to edit. */
@Composable
fun TxnRow(l: Ledger, t: Txn, hide: Boolean = false, onClick: () -> Unit) {
    val c = l.cat(t.categoryId)
    val s = l.sub(t.subCategoryId)
    val title = s?.name ?: c?.name ?: "Entry"
    val subtitle = buildString {
        append(fmtDay(t.day))
        if (s != null && c != null) append(" · ").append(c.name)
        if (t.method.isNotBlank()) append(" · ").append(t.method)
        if (t.party.isNotBlank()) append(" · ").append(t.party)
        if (t.room.isNotBlank()) append(" · Room ").append(t.room)
        if (t.stage.isNotBlank()) append(" · ").append(t.stage)
        if (t.unpaid) append(" · not paid")
        if (t.recurringId != null) append(" · repeats")
        if (t.note.isNotBlank() && t.note != title) append(" · ").append(t.note)
    }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(pal.card)
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconTile(c?.icon ?: "other", 40)
        Column(Modifier.weight(1f)) {
            Body(title, bold = true)
            androidx.compose.material3.Text(subtitle, fontSize = 12.sp, color = pal.sub, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        }
        val inc = t.type == INCOME
        Text(
            if (hide) "••••" else if (inc) money(t.amount, true) else money(-t.amount),
            fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = if (inc) pal.green else pal.ink,
        )
    }
}

@Composable
fun EmptyState(title: String, text: String) {
    Column(Modifier.fillMaxWidth().padding(top = 48.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy((-14).dp), verticalAlignment = Alignment.CenterVertically) {
            IconTile("food", 56); IconTile("pocket", 68); IconTile("trip", 52)
        }
        Spacer(Modifier.height(8.dp))
        Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = pal.ink)
        Text(text, fontSize = 14.sp, color = pal.sub, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(horizontal = 24.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickDialog(initialDay: Long, onPick: (Long) -> Unit, onDismiss: () -> Unit) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = LocalDate.ofEpochDay(initialDay).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()) }
                onDismiss()
            }) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    ) { DatePicker(state = state) }
}

