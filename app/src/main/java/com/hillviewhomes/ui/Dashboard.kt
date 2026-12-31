package com.hillviewhomes.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hillviewhomes.*
import com.hillviewhomes.R
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun DashboardScreen(vm: MainViewModel, s: UiState, today: LocalDate, busy: Boolean, modifier: Modifier) {
    val tonight = ROOMS.map { s.on(it.id, today) }
    val pending = s.bookings.filter { it.status == Status.PENDING && it.checkOut.isAfter(today) }
    val guests = s.bookings.filter { it.status == Status.CONFIRMED } // pending ones have their own list
    val arrivals = guests.filter { it.checkIn == today }
    val departures = guests.filter { it.checkOut == today }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Column(
            Modifier.fillMaxWidth()
                .background(Forest, RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                .statusBarsPadding().padding(20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(R.drawable.logo), null, Modifier.size(56.dp))
                Spacer(Modifier.width(14.dp))
                Column {
                    Text("Hillview Homes", color = Color.White, style = MaterialTheme.typography.titleLarge)
                    Text(today.full(), color = Color(0xFFC5D9CB), style = MaterialTheme.typography.bodyMedium)
                }
            }
            Spacer(Modifier.height(22.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text("${tonight.count { it == null }}", color = Gold, style = MaterialTheme.typography.displayLarge, fontWeight = FontWeight.Bold)
                Text(
                    "of ${ROOMS.size} ${if (ROOMS.size == 1) "room" else "rooms"}\nfree tonight", Modifier.padding(start = 12.dp, bottom = 10.dp),
                    color = Color.White, style = MaterialTheme.typography.titleMedium,
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Status.entries.forEach { st ->
                    Column(
                        Modifier.weight(1f).clip(MaterialTheme.shapes.medium).background(st.tint).padding(12.dp),
                    ) {
                        Text("${tonight.count { it?.status == st }}", color = st.onTint, style = MaterialTheme.typography.headlineSmall)
                        Text(st.label, color = st.onTint, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        Column(Modifier.padding(horizontal = 20.dp)) {
            SectionTitle("Next 14 nights")
            TapeChart(s, today, onEmpty = { r, d -> vm.startNew(room = r, day = d) }, onBooking = vm::open)
            Legend(Modifier.padding(top = 12.dp))

            @Composable
            fun cards(list: List<Booking>) = Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                list.forEach { b -> BookingCard(b, busy, { vm.open(b) }, { vm.confirm(b) }) }
            }
            SectionTitle("Waiting for confirmation")
            if (pending.isEmpty()) Text("No pending bookings.", color = Muted) else cards(pending)
            SectionTitle("Arriving today")
            if (arrivals.isEmpty()) Text("No arrivals today.", color = Muted) else cards(arrivals)
            if (departures.isNotEmpty()) {
                SectionTitle("Leaving today")
                cards(departures)
            }
            Spacer(Modifier.height(96.dp))
        }
    }
}

private val Cell = 40.dp

/** Rooms down, nights across. Room names stay put while the nights scroll. */
@Composable
private fun TapeChart(s: UiState, today: LocalDate, onEmpty: (Room, LocalDate) -> Unit, onBooking: (Booking, LocalDate) -> Unit) {
    val days = (0L until 14).map(today::plusDays)
    Surface(shape = MaterialTheme.shapes.medium) {
        Row(Modifier.padding(vertical = 10.dp)) {
            Column(Modifier.width(108.dp).padding(start = 14.dp)) {
                Spacer(Modifier.height(44.dp))
                ROOMS.forEach {
                    Box(Modifier.height(Cell), Alignment.CenterStart) {
                        Text(it.name, Modifier.padding(end = 6.dp), maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            Column(Modifier.horizontalScroll(rememberScrollState())) {
                Row(Modifier.height(44.dp)) {
                    days.forEach { d ->
                        Column(Modifier.width(Cell), horizontalAlignment = Alignment.CenterHorizontally) {
                            val c = if (d == today) Hill else Muted
                            Text(d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH), color = c, style = MaterialTheme.typography.labelSmall)
                            Text("${d.dayOfMonth}", color = if (d == today) Hill else Ink, fontWeight = if (d == today) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
                ROOMS.forEach { room ->
                    Row {
                        days.forEach { d ->
                            val b = s.on(room.id, d)
                            val start = b?.checkIn == d
                            val end = b?.checkOut == d.plusDays(1)
                            Box(
                                Modifier.size(Cell)
                                    .clickable { if (b == null) onEmpty(room, d) else onBooking(b, d) }
                                    .semantics { contentDescription = "${room.name}, ${d.short()}: ${b?.let { "${it.status.label}, ${it.title}" } ?: "free"}" }
                                    .padding(top = 5.dp, bottom = 5.dp, start = if (b == null || start) 2.dp else 0.dp, end = if (b == null || end) 2.dp else 0.dp)
                                    .background(
                                        b?.status?.color ?: Mist,
                                        if (b == null) RoundedCornerShape(6.dp) else RoundedCornerShape(
                                            topStart = if (start) 9.dp else 0.dp, bottomStart = if (start) 9.dp else 0.dp,
                                            topEnd = if (end) 9.dp else 0.dp, bottomEnd = if (end) 9.dp else 0.dp,
                                        ),
                                    ),
                                Alignment.Center,
                            ) {
                                if (b != null && (start || d == today))
                                    Text(b.title.take(1).uppercase(), color = b.status.onColor, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }
}
