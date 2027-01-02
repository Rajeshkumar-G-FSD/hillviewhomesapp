package com.hillviewhomes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreException.Code
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.time.LocalDate

/** An open entry, and the day it was tapped on. */
data class Detail(val booking: Booking, val day: LocalDate? = null)

data class UiState(
    val authKnown: Boolean = false,
    val email: String? = null,
    val loading: Boolean = true,
    val error: String? = null,
    val bookings: List<Booking> = emptyList(),
) {
    val signedIn get() = email != null
    fun on(roomId: String, day: LocalDate) = bookings.find { roomId in it.rooms && it.covers(day) }
}

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel : ViewModel() {
    private val repo = Repository()
    private val userDomain = "@${FirebaseApp.getInstance().options.projectId}.firebaseapp.com"
    private val retry = MutableStateFlow(0)

    val today = MutableStateFlow(LocalDate.now())
    val draft = MutableStateFlow<Booking?>(null)
    val detail = MutableStateFlow<Detail?>(null)
    val busy = MutableStateFlow(false)
    private val messageChannel = Channel<String>(Channel.BUFFERED)
    val messages = messageChannel.receiveAsFlow()

    val state = combine(repo.userEmail(), retry) { email, _ -> email }
        .flatMapLatest { email -> if (email == null) flowOf(UiState(authKnown = true, loading = false)) else data(email) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, UiState())

    private fun data(email: String): Flow<UiState> =
        combine(repo.blocks(), repo.bookings(LocalDate.now().minusYears(1))) { blocks, bookings ->
            UiState(true, email.removeSuffix(userDomain), false, null, (blocks + bookings).sortedBy { it.checkIn })
        }.onStart { emit(UiState(authKnown = true, email = email)) }
            .catch { emit(UiState(true, email, false, explain(it))) }

    fun refreshToday() { today.value = LocalDate.now() }
    fun retry() = retry.update { it + 1 }

    fun startNew(status: Status = Status.PENDING, room: Room? = null, day: LocalDate = today.value) {
        draft.value = Booking(rooms = listOfNotNull(room?.id), checkIn = day, status = status)
    }

    fun open(b: Booking, day: LocalDate? = null) { detail.value = Detail(b, day) }

    fun signIn(username: String, password: String) = run(null) {
        repo.auth.signInWithEmailAndPassword(loginEmail(username, userDomain), password).await(); null
    }

    fun signOut() { draft.value = null; detail.value = null; repo.auth.signOut() }

    fun saveDraft() {
        val b = draft.value ?: return
        b.problem()?.let { messageChannel.trySend(it); return }
        val done = if (b.status == Status.BLOCKED) "Dates blocked" else "${b.status.label} booking saved"
        run(done, onDone = { draft.value = null }) { if (b.status == Status.BLOCKED) repo.block(b) else repo.book(b) }
    }

    fun confirm(b: Booking) = run("${b.guestName}'s booking is confirmed", { detail.value = null }) { repo.confirm(b.id) }

    fun cancel(b: Booking, reason: String) = run("Booking cancelled. The dates are free again.", { detail.value = null }) { repo.cancel(b, reason) }

    fun unblock(b: Booking) = run("Dates unblocked", { detail.value = null }) { repo.unblock(b) }

    /** [work] returns a message when it could not go ahead, or null on success. */
    private fun run(success: String?, onDone: () -> Unit = {}, work: suspend () -> String?) {
        if (busy.value) return
        busy.value = true
        viewModelScope.launch {
            try {
                val refused = withTimeout(25_000) { work() }
                if (refused == null) onDone()
                (refused ?: success)?.let { messageChannel.send(it) }
            } catch (e: Exception) {
                messageChannel.send(explain(e))
            } finally {
                busy.value = false
            }
        }
    }

    private fun explain(e: Throwable): String = if ("Permission denied on the service" in e.message.orEmpty())
        "Google has blocked this app's Firebase project. The owner should check the Firebase console."
    else when (e) {
        is TimeoutCancellationException ->
            "No reply from the server. Check your connection, then check the calendar before trying again."
        is FirebaseNetworkException -> "No internet connection. Connect and try again."
        is FirebaseTooManyRequestsException -> "Too many attempts. Wait a few minutes and try again."
        is FirebaseAuthException -> when (e.errorCode) {
            "ERROR_INVALID_EMAIL" -> "That username isn't valid."
            "ERROR_USER_DISABLED" -> "This login has been disabled."
            else -> "Wrong username or password."
        }
        is FirebaseFirestoreException -> when (e.code) {
            Code.PERMISSION_DENIED -> "This login isn't an admin. Use the same username and password as the admin page on your website."
            Code.UNAVAILABLE -> "No internet connection. Nothing was saved."
            else -> "Firebase error: ${e.message}"
        }
        else -> e.message ?: "Something went wrong."
    }
}
