package com.hillviewhomes.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hillviewhomes.*
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun CalendarScreen(vm: MainViewModel, s: UiState, today: LocalDate, modifier: Modifier) {
    var month by rememberSaveable { mutableStateOf(YearMonth.from(today)) }
    var day by rememberSaveable { mutableStateOf(today) }
    var roomId by rememberSaveable { mutableStateOf<String?>(null) }
    val shown = ROOMS.filter { roomId == null || it.id == roomId }.ifEmpty { ROOMS }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 20.dp)) {
        Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)),
                Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall,
            )
            if (month != YearMonth.from(today) || day != today)
                TextButton({ month = YearMonth.from(today); day = today }) { Text("Today") }
            IconButton({ month = month.minusMonths(1) }, enabled = month > YearMonth.from(today).minusMonths(11)) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Previous month")
            }
            IconButton({ month = month.plusMonths(1) }) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Next month")
            }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
            FilterChip(roomId == null, { roomId = null }, { Text("All rooms") })
            ROOMS.forEach { FilterChip(roomId == it.id, { roomId = it.id }, { Text(it.name) }) }
        }
        Spacer(Modifier.height(8.dp))
        Surface(shape = MaterialTheme.shapes.large) {
            Column(Modifier.padding(10.dp)) {
                Row {
                    listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach {
                        Text(it, Modifier.weight(1f), textAlign = TextAlign.Center, color = Muted, style = MaterialTheme.typography.labelMedium)
                    }
                }
                val first = month.atDay(1).let { it.minusDays((it.dayOfWeek.value - 1).toLong()) }
                generateSequence(first) { it.plusDays(7) }.takeWhile { it <= month.atEndOfMonth() }.forEach { week ->
                    Row {
                        (0L..6).map(week::plusDays).forEach { d ->
                            if (YearMonth.from(d) != month) Spacer(Modifier.weight(1f))
                            else DayCell(d, d == today, d == day, shown.map { s.on(it.id, d) }, Modifier.weight(1f)) { day = d }
                        }
                    }
                }
            }
        }
        Legend(Modifier.padding(top = 12.dp))

        SectionTitle(if (day == today) "Today, ${day.short()}" else day.full())
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            shown.forEach { room ->
                val b = s.on(room.id, day)
                Surface(
                    Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).then(if (b != null) Modifier.clickable { vm.open(b, day) } else Modifier),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Row(Modifier.heightIn(min = 68.dp).padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(room.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                b?.let { "${it.title}\n${it.dateText()}" } ?: "Free",
                                color = if (b == null) Hill else Muted, style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        if (b != null) StatusPill(b.status) else {
                            TextButton({ vm.startNew(Status.BLOCKED, room, day) }) { Text("Block", color = Status.BLOCKED.color) }
                            FilledTonalButton({ vm.startNew(Status.PENDING, room, day) }) { Text("Book") }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(96.dp))
    }
}

@Composable
private fun DayCell(d: LocalDate, isToday: Boolean, selected: Boolean, entries: List<Booking?>, modifier: Modifier, onClick: () -> Unit) {
    // One room: colour the whole day. Several rooms: one dot per status in use.
    val single = entries.singleOrNull()?.status
    val statuses = entries.mapNotNull { it?.status }.distinct().sorted()
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier.padding(2.dp).height(46.dp).clip(shape)
            .background(single?.color ?: Color.Transparent)
            .then(if (selected) Modifier.border(2.dp, Forest, shape) else Modifier)
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) {
                this.selected = selected
                contentDescription = d.full() + ": " + statuses.joinToString { it.label }.ifEmpty { "free" }
            },
        Arrangement.Center, Alignment.CenterHorizontally,
    ) {
        Text(
            "${d.dayOfMonth}",
            color = single?.onColor ?: if (isToday) Hill else Ink,
            fontWeight = if (isToday) FontWeight.Black else FontWeight.Normal,
        )
        if (single == null) Row(Modifier.height(8.dp), Arrangement.spacedBy(3.dp), Alignment.CenterVertically) {
            statuses.forEach { Box(Modifier.size(7.dp).background(it.color, CircleShape)) }
        }
    }
}
