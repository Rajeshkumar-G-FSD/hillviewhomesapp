package com.hillviewhomes.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.hillviewhomes.*

// Ids are fixed by the website's rules.
private val CANCEL_REASONS = listOf("guest-cancelled" to "Guest cancelled", "no-show" to "Guest not coming (no-show)", "other" to "Other reason")

/** One existing entry: message the guest, confirm, cancel or unblock. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailSheet(vm: MainViewModel, detail: Detail, busy: Boolean) {
    val b = detail.booking
    val context = LocalContext.current
    var cancelling by remember { mutableStateOf(false) }
    val wide = Modifier.fillMaxWidth().height(50.dp)
    ModalBottomSheet({ vm.detail.value = null }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 24.dp), Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(b.title, Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
                StatusPill(b.status)
            }
            Fact("Dates", b.dateText())
            Fact(if (b.rooms.size == 1) "Room" else "Rooms", b.roomText)
            if (b.status != Status.BLOCKED) {
                Fact("Phone", b.phone)
                Fact("Guests", "${b.guests}")
                if (b.meals.isNotBlank()) Fact("Meals", b.meals)
                if (b.notes.isNotBlank()) Fact("Requests", b.notes)
            }
            Spacer(Modifier.height(4.dp))
            if (b.status == Status.BLOCKED) {
                val day = detail.day
                if (day != null && b.nights > 1) OutlinedButton({ vm.unblock(b.copy(checkIn = day, checkOut = day.plusDays(1))) }, wide, enabled = !busy) {
                    Text("Unblock only ${day.short()}")
                }
                Button({ vm.unblock(b) }, wide, enabled = !busy) { Text(if (b.nights == 1L) "Unblock" else "Unblock all ${nightsText(b.nights)}") }
            } else {
                if (b.status == Status.PENDING) Button({ vm.confirm(b) }, wide, enabled = !busy) { Text("Confirm booking") }
                if (whatsAppNumber(b.phone) != null) OutlinedButton({ openWhatsApp(context, b) }, wide) {
                    Icon(Icons.AutoMirrored.Rounded.Chat, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Message on WhatsApp")
                }
                TextButton({ cancelling = true }, wide, enabled = !busy) { Text("Cancel booking", color = MaterialTheme.colorScheme.error) }
            }
        }
    }
    if (cancelling) {
        var reason by remember { mutableStateOf(CANCEL_REASONS[0].first) }
        AlertDialog(
            onDismissRequest = { cancelling = false },
            title = { Text("Cancel this booking?") },
            text = {
                Column {
                    Text("The dates open up again on the website. This can't be undone.")
                    Spacer(Modifier.height(8.dp))
                    CANCEL_REASONS.forEach { (id, label) ->
                        Row(
                            Modifier.fillMaxWidth().height(48.dp).selectable(reason == id, role = Role.RadioButton) { reason = id },
                            verticalAlignment = Alignment.CenterVertically,
                        ) { RadioButton(reason == id, null); Spacer(Modifier.width(12.dp)); Text(label) }
                    }
                }
            },
            confirmButton = { TextButton({ cancelling = false; vm.cancel(b, reason) }) { Text("Cancel booking", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton({ cancelling = false }) { Text("Keep it") } },
        )
    }
}

@Composable
private fun Fact(label: String, value: String) = Column {
    Text(label, color = Muted, style = MaterialTheme.typography.labelMedium)
    Text(value)
}
