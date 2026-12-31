package com.hillviewhomes.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hillviewhomes.*

@Composable
fun Notice(modifier: Modifier, title: String, body: String, action: String, onClick: () -> Unit) {
    Column(
        modifier.fillMaxSize().padding(32.dp),
        Arrangement.Center, Alignment.CenterHorizontally,
    ) {
        Text(title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(body, color = Muted, textAlign = TextAlign.Center)
        Spacer(Modifier.height(20.dp))
        Button(onClick) { Text(action) }
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier.padding(top = 24.dp, bottom = 10.dp), style = MaterialTheme.typography.titleLarge)

@Composable
fun StatusPill(status: Status) {
    Row(
        Modifier.clip(CircleShape).background(status.tint).padding(horizontal = 10.dp, vertical = 4.dp),
        Arrangement.spacedBy(6.dp), Alignment.CenterVertically,
    ) {
        Box(Modifier.size(8.dp).background(status.color, CircleShape))
        Text(status.label, color = status.onTint, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
fun Legend(modifier: Modifier = Modifier) {
    Row(modifier, Arrangement.spacedBy(16.dp)) {
        Status.entries.forEach {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).background(it.color, RoundedCornerShape(3.dp)))
                Spacer(Modifier.width(6.dp))
                Text(it.label, style = MaterialTheme.typography.labelMedium, color = Muted)
            }
        }
    }
}

@Composable
fun BookingCard(b: Booking, busy: Boolean, onOpen: () -> Unit, onConfirm: () -> Unit) {
    val context = LocalContext.current
    Surface(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable(onClick = onOpen),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    b.title, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.width(8.dp))
                StatusPill(b.status)
            }
            Spacer(Modifier.height(4.dp))
            Text(b.roomText, fontWeight = FontWeight.Medium)
            Text(b.dateText(), color = Muted, style = MaterialTheme.typography.bodyMedium)
            val chat = b.status != Status.BLOCKED && whatsAppNumber(b.phone) != null
            if (chat || b.status == Status.PENDING) {
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (b.status == Status.PENDING) Button(onConfirm, enabled = !busy) {
                        Icon(Icons.Rounded.Check, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Confirm")
                    }
                    if (chat) OutlinedButton({ openWhatsApp(context, b) }) {
                        Icon(Icons.AutoMirrored.Rounded.Chat, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("WhatsApp")
                    }
                }
            }
        }
    }
}

fun Booking.dateText(): String =
    if (status == Status.BLOCKED) {
        if (nights == 1L) checkIn.full() else "${checkIn.short()} to ${checkOut.minusDays(1).short()}, ${nightsText(nights)}"
    } else "${checkIn.short()} to ${checkOut.short()}, ${nightsText(nights)}"

/** Opens the guest's WhatsApp chat with a message ready to edit and send. */
fun openWhatsApp(context: Context, b: Booking) {
    val number = whatsAppNumber(b.phone) ?: return
    val uri = Uri.parse("https://wa.me/$number?text=" + Uri.encode(b.whatsAppText()))
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "Install WhatsApp to message guests.", Toast.LENGTH_LONG).show()
    }
}
