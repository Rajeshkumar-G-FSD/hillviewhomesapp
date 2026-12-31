package com.hillviewhomes.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.dp
import com.hillviewhomes.*
import com.hillviewhomes.R

@OptIn(ExperimentalLayoutApi::class)
/** The logo tab: login when signed out, rooms and sign-out when signed in. */
@Composable
fun AccountScreen(vm: MainViewModel, s: UiState, busy: Boolean, modifier: Modifier) {
    val typing = WindowInsets.isImeVisible // make room for the login fields
    Column(modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState())) {
        Box(
            Modifier.fillMaxWidth()
                .background(Forest, RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                .statusBarsPadding().padding(vertical = 24.dp),
            Alignment.Center,
        ) { Image(painterResource(R.drawable.logo), "Hillview Homes, Coonoor, Nilgiris", Modifier.size(if (typing) 88.dp else if (s.signedIn) 168.dp else 232.dp)) }
        Column(Modifier.padding(20.dp)) { if (s.signedIn) Manage(vm, s, busy) else Login(vm, busy) }
    }
}

@Composable
private fun Login(vm: MainViewModel, busy: Boolean) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var show by remember { mutableStateOf(false) }
    val ready = email.isNotBlank() && password.isNotBlank() && !busy
    Text("Sign in", style = MaterialTheme.typography.headlineSmall)
    Text("Use your login from the website's admin page.", color = Muted)
    Spacer(Modifier.height(16.dp))
    OutlinedTextField(
        email, { email = it }, Modifier.fillMaxWidth(), label = { Text("Username or email") }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
    )
    Spacer(Modifier.height(10.dp))
    OutlinedTextField(
        password, { password = it }, Modifier.fillMaxWidth(), label = { Text("Password") }, singleLine = true,
        visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { if (ready) vm.signIn(email, password) }),
        trailingIcon = {
            IconButton({ show = !show }) {
                Icon(if (show) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, if (show) "Hide password" else "Show password")
            }
        },
    )
    Spacer(Modifier.height(18.dp))
    Button({ vm.signIn(email, password) }, Modifier.fillMaxWidth().height(52.dp), enabled = ready) {
        if (busy) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp) else Text("Sign in")
    }
}

@Composable
private fun Manage(vm: MainViewModel, s: UiState, busy: Boolean) {
    if (s.error != null) {
        Text(s.error, color = MaterialTheme.colorScheme.error)
        TextButton(vm::retry) { Text("Try again") }
        Spacer(Modifier.height(12.dp))
    }
    Text("Signed in as", color = Muted, style = MaterialTheme.typography.labelMedium)
    Text(s.email.orEmpty(), style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(10.dp))
    OutlinedButton(vm::signOut, enabled = !busy) { Text("Sign out") }
    SectionTitle("Rooms")
    Surface(shape = MaterialTheme.shapes.medium) {
        Column(Modifier.fillMaxWidth()) {
            ROOMS.forEachIndexed { i, r ->
                if (i > 0) HorizontalDivider(color = Line)
                Text(r.name, Modifier.padding(16.dp))
            }
        }
    }
}
