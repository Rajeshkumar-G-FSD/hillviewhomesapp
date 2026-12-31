package com.hillviewhomes.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.hillviewhomes.*
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BookingForm(vm: MainViewModel, b: Booking, busy: Boolean) {
    val blocked = b.status == Status.BLOCKED
    var picking by remember { mutableStateOf<String?>(null) }
    fun set(x: Booking) { if (!busy) vm.draft.value = x }
    fun close() { if (!busy) vm.draft.value = null }
    BackHandler { close() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (blocked) "Block dates" else "New booking") },
                navigationIcon = { IconButton(::close) { Icon(Icons.Rounded.Close, "Close") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Mist),
            )
        },
        bottomBar = {
            Surface(shadowElevation = 6.dp) {
                Button(
                    vm::saveDraft, enabled = !busy,
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(16.dp).height(52.dp),
                ) {
                    if (busy) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                    else Text(if (blocked) "Block ${nightsText(b.nights)}" else "Save ${b.status.label.lowercase()} booking")
                }
            }
        },
    ) { pad ->
        Column(
            Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            Arrangement.spacedBy(16.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(Status.PENDING, Status.CONFIRMED, Status.BLOCKED).forEach { st ->
                    val on = st == b.status
                    Box(
                        Modifier.weight(1f).height(48.dp).clip(MaterialTheme.shapes.medium)
                            .background(if (on) st.color else MaterialTheme.colorScheme.surface)
                            .clickable(enabled = !busy) { set(b.copy(status = st)) },
                        Alignment.Center,
                    ) { Text(st.label, color = if (on) st.onColor else Ink, style = MaterialTheme.typography.labelLarge) }
                }
            }

            Column {
                Text("Rooms", style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ROOMS.forEach { r ->
                        FilterChip(r.id in b.rooms, { set(b.copy(rooms = if (r.id in b.rooms) b.rooms - r.id else b.rooms + r.id)) }, { Text(r.name) })
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DateBox(if (blocked) "First day" else "Check-in", b.checkIn, Modifier.weight(1f)) { picking = "in" }
                DateBox(if (blocked) "Last day" else "Check-out", if (blocked) b.checkOut.minusDays(1) else b.checkOut, Modifier.weight(1f)) { picking = "out" }
            }
            Text(nightsText(b.nights), color = Muted)

            if (!blocked) {
                OutlinedTextField(
                    b.guestName, { set(b.copy(guestName = it)) }, Modifier.fillMaxWidth(), label = { Text("Guest name") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                )
                OutlinedTextField(
                    b.phone, { set(b.copy(phone = it)) }, Modifier.fillMaxWidth(), label = { Text("WhatsApp number") }, singleLine = true,
                    supportingText = { Text("Outside India, start with + and the country code") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                )
                OutlinedTextField(
                    if (b.guests == 0) "" else "${b.guests}", { v -> if (v.length <= 2 && v.all(Char::isDigit)) set(b.copy(guests = v.toIntOrNull() ?: 0)) },
                    Modifier.fillMaxWidth(), label = { Text("Number of guests") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                OutlinedTextField(
                    b.notes, { set(b.copy(notes = it)) }, Modifier.fillMaxWidth(), label = { Text("Requests (optional)") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                )
            }
        }
    }

    picking?.let { which ->
        val lastDay = b.checkOut.minusDays(1)
        val initial = if (which == "in") b.checkIn else if (blocked) lastDay else b.checkOut
        val earliest = if (which == "in") null else if (blocked) b.checkIn else b.checkIn.plusDays(1)
        PickDate(initial, earliest, { picking = null }) { d ->
            picking = null
            set(
                when {
                    which == "in" -> b.copy(checkIn = d, checkOut = if (b.checkOut.isAfter(d)) b.checkOut else d.plusDays(1))
                    blocked -> b.copy(checkOut = d.plusDays(1))
                    else -> b.copy(checkOut = d)
                }
            )
        }
    }
}

@Composable
private fun DateBox(label: String, date: LocalDate, modifier: Modifier, onClick: () -> Unit) {
    Surface(modifier.clip(MaterialTheme.shapes.medium).clickable(onClick = onClick), shape = MaterialTheme.shapes.medium) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, Modifier.weight(1f), color = Muted, style = MaterialTheme.typography.labelMedium)
                Icon(Icons.Rounded.CalendarMonth, null, Modifier.size(18.dp), tint = Hill)
            }
            Text(date.short(), style = MaterialTheme.typography.titleLarge)
            Text(date.full().substringBefore(","), color = Muted, style = MaterialTheme.typography.bodySmall)
        }
    }
}

// The Material date picker works in UTC midnights.
private fun LocalDate.millis() = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PickDate(initial: LocalDate, earliest: LocalDate?, onDismiss: () -> Unit, onPick: (LocalDate) -> Unit) {
    val st = rememberDatePickerState(
        initialSelectedDateMillis = initial.millis(),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = earliest == null || utcTimeMillis >= earliest.millis()
        },
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton({ st.selectedDateMillis?.let { onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) } }) { Text("Choose") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } },
    ) { DatePicker(st) }
}
