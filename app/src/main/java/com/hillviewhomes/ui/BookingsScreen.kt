package com.hillviewhomes.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hillviewhomes.*
import java.time.LocalDate

@Composable
fun BookingsScreen(vm: MainViewModel, s: UiState, today: LocalDate, busy: Boolean, modifier: Modifier) {
    var filter by rememberSaveable { mutableStateOf<Status?>(null) }
    var past by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    val inPeriod = s.bookings.filter { it.checkOut.isBefore(today) == past }
    val list = inPeriod.filter { b ->
        (filter == null || b.status == filter) && (query.isBlank() ||
            listOf(b.guestName, b.phone, b.notes, b.roomText).any { it.contains(query.trim(), ignoreCase = true) })
    }.let { if (past) it.reversed() else it }

    Column(modifier.fillMaxSize().statusBarsPadding()) {
        Text("Bookings", Modifier.padding(start = 20.dp, top = 16.dp, bottom = 12.dp), style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(
            query, { query = it }, Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            placeholder = { Text("Search guest, phone or room") }, singleLine = true,
            leadingIcon = { Icon(Icons.Rounded.Search, null) }, shape = MaterialTheme.shapes.medium,
        )
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp), Arrangement.spacedBy(8.dp)) {
            FilterChip(filter == null, { filter = null }, { Text("All ${inPeriod.size}") })
            Status.entries.forEach { st ->
                FilterChip(filter == st, { filter = st }, { Text("${st.label} ${inPeriod.count { it.status == st }}") })
            }
            FilterChip(past, { past = !past }, { Text("Past") })
        }
        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (list.isEmpty()) item { Text(if (query.isBlank()) "Nothing here yet." else "No match for \"${query.trim()}\".", color = Muted) }
            items(list, key = { it.key }) { b -> BookingCard(b, busy, { vm.open(b) }, { vm.confirm(b) }) }
        }
    }
}
