package com.hillviewhomes.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.HolidayVillage
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hillviewhomes.Booking
import com.hillviewhomes.MainViewModel

enum class Tab(val label: String, val icon: ImageVector) {
    HOME("Dashboard", Icons.Rounded.Dashboard),
    CALENDAR("Calendar", Icons.Rounded.CalendarMonth),
    BOOKINGS("Bookings", Icons.Rounded.ViewAgenda),
    ACCOUNT("Hillview", Icons.Rounded.HolidayVillage),
}

@Composable
fun HillviewRoot(vm: MainViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val today by vm.today.collectAsStateWithLifecycle()
    val draft by vm.draft.collectAsStateWithLifecycle()
    val detail by vm.detail.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(Tab.HOME) }
    val snackbar = remember { SnackbarHostState() }
    if (!state.authKnown) return

    // Signed out: land on the logo and login tab. Signing in moves on to the dashboard.
    var wasSignedIn by rememberSaveable { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(state.signedIn) {
        if (wasSignedIn != state.signedIn) tab = if (state.signedIn) Tab.HOME else Tab.ACCOUNT
        wasSignedIn = state.signedIn
    }
    LaunchedEffect(Unit) {
        vm.messages.collect { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar(it) }
    }

    // White status bar icons over the green headers, dark ones everywhere else.
    val greenHeader = draft == null && (tab == Tab.ACCOUNT ||
        tab == Tab.HOME && state.signedIn && !state.loading && state.error == null)
    val window = LocalActivity.current?.window
    LaunchedEffect(greenHeader, window) {
        window?.let { WindowCompat.getInsetsController(it, it.decorView).isAppearanceLightStatusBars = !greenHeader }
    }

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    Tab.entries.forEach {
                        NavigationBarItem(
                            selected = tab == it, onClick = { tab = it },
                            icon = { Icon(it.icon, null) }, label = { Text(it.label) },
                        )
                    }
                }
            },
            floatingActionButton = {
                if (state.signedIn && !state.loading && state.error == null && tab != Tab.ACCOUNT)
                    ExtendedFloatingActionButton(
                        onClick = { vm.startNew() },
                        containerColor = Gold, contentColor = Forest,
                        icon = { Icon(Icons.Rounded.Add, "New booking") }, text = { Text("New booking") },
                    )
            },
        ) { pad ->
            val m = PaddingValues(bottom = pad.calculateBottomPadding()).let { Modifier.padding(it).consumeWindowInsets(it) }
            when {
                tab == Tab.ACCOUNT -> AccountScreen(vm, state, busy, m)
                !state.signedIn -> Notice(m, "Sign in to see bookings", "Guest details are only shown to people with a login.", "Go to login") { tab = Tab.ACCOUNT }
                state.loading -> Box(m.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
                state.error != null -> Notice(m, "Bookings couldn't be loaded", state.error!!, "Try again", vm::retry)
                tab == Tab.HOME -> DashboardScreen(vm, state, today, busy, m)
                tab == Tab.CALENDAR -> CalendarScreen(vm, state, today, m)
                else -> BookingsScreen(vm, state, today, busy, m)
            }
        }

        if (greenHeader) Box(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(Forest))

        var last by remember { mutableStateOf<Booking?>(null) }
        if (draft != null) last = draft
        AnimatedVisibility(draft != null, enter = slideInVertically { it }, exit = slideOutVertically { it }) {
            last?.let { BookingForm(vm, it, busy) }
        }
        detail?.let { DetailSheet(vm, it, busy) }
        SnackbarHost(
            snackbar,
            Modifier.align(Alignment.BottomCenter).imePadding().navigationBarsPadding().padding(bottom = 80.dp),
        )
    }
}
