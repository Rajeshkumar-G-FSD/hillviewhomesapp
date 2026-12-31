package com.hillviewhomes

import com.google.android.gms.tasks.Task
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Transaction
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.suspendCancellableCoroutine
import java.time.LocalDate
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { c ->
    addOnCompleteListener { t ->
        val e = t.exception
        if (e != null) c.resumeWithException(e) else c.resume(t.result)
    }
}

private const val OWNER = "admin" // bookingId of dates blocked by the owner

class Repository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    val auth: FirebaseAuth = FirebaseAuth.getInstance(),
) {
    // Shared with the Hillview Homes website. Its firestore.rules decide what is allowed here.
    private val bookings = db.collection("bookings")
    private val nights = db.collection("blockedDates")

    fun userEmail(): Flow<String?> = callbackFlow {
        val l = FirebaseAuth.AuthStateListener { trySend(it.currentUser?.let { u -> u.email ?: "Signed in" }) }
        auth.addAuthStateListener(l)
        awaitClose { auth.removeAuthStateListener(l) }
    }

    /** Dates the owner blocked, in this app or on the website's admin page. */
    fun blocks(): Flow<List<Booking>> = nights.whereEqualTo("bookingId", OWNER).listen { d ->
        runCatching { d.getString("roomId")!! to LocalDate.parse(d.getString("date")) }.getOrNull()
    }.map(::joinBlocks)

    fun bookings(since: LocalDate): Flow<List<Booking>> =
        bookings.whereGreaterThanOrEqualTo("checkOut", since.toString()).listen(::toBooking)

    private fun <T : Any> Query.listen(map: (DocumentSnapshot) -> T?): Flow<List<T>> = callbackFlow {
        val reg = addSnapshotListener { snap, e ->
            if (e != null) close(e) else if (snap != null) trySend(snap.documents.mapNotNull(map))
        }
        awaitClose { reg.remove() }
    }

    /** Null for cancelled bookings: they no longer hold any dates. */
    private fun toBooking(d: DocumentSnapshot): Booking? = runCatching {
        fun list(k: String) = (d.get(k) as? List<*>).orEmpty().joinToString { it.toString() }
        Booking(
            id = d.id,
            rooms = (d.get("rooms") as List<*>).map { it as String },
            guestName = d.getString("name").orEmpty(),
            phone = d.getString("phone").orEmpty(),
            guests = d.getLong("guests")?.toInt() ?: 0,
            checkIn = LocalDate.parse(d.getString("checkIn")),
            checkOut = LocalDate.parse(d.getString("checkOut")),
            status = when (d.getString("status")) {
                "confirmed" -> Status.CONFIRMED
                "pending" -> Status.PENDING
                else -> return null
            },
            meals = list("meals"),
            notes = list("requests"),
        )
    }.getOrNull()

    private fun night(slot: Pair<String, LocalDate>) = nights.document("${slot.first}_${slot.second}")
    private fun nightData(slot: Pair<String, LocalDate>, owner: String) = mapOf(
        "roomId" to slot.first, "date" to slot.second.toString(),
        "bookingId" to owner, "createdAt" to FieldValue.serverTimestamp(),
    )
    private fun taken(slot: Pair<String, LocalDate>) =
        "${ROOMS.find { it.id == slot.first }?.name} is already taken on ${slot.second.short()}. Choose other dates or another room."

    /** Books every night in one transaction, exactly like the website, so neither can double-book the other. */
    suspend fun book(b: Booking): String? {
        val ref = bookings.document()
        val refused = transact { tx ->
            val slots = b.slots()
            slots.firstOrNull { tx.get(night(it)).exists() }?.let { return@transact taken(it) }
            slots.forEach { tx.set(night(it), nightData(it, ref.id)) }
            tx.set(
                ref, mapOf(
                    "name" to b.guestName.trim(), "phone" to storedPhone(b.phone), "rooms" to b.rooms,
                    "checkIn" to b.checkIn.toString(), "checkOut" to b.checkOut.toString(),
                    "guests" to b.guests, "adults" to b.guests, "childAges" to emptyList<Int>(),
                    "plan" to "room", "campfire" to false, "meals" to emptyList<String>(),
                    "requests" to listOf(b.notes.trim()).filter { it.isNotEmpty() },
                    "estimatedTotal" to 0, "source" to "form", "status" to "pending",
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            null
        }
        // The rules only accept new bookings as pending, so confirming is a second step.
        if (refused != null || b.status != Status.CONFIRMED) return refused
        return try { confirm(ref.id) } catch (e: Exception) {
            "The booking was saved as pending, but couldn't be confirmed. Confirm it from the list."
        }
    }

    suspend fun confirm(id: String): String? = transact { tx ->
        val ref = bookings.document(id)
        if (tx.get(ref).getString("status") == "cancelled") return@transact "This booking has already been cancelled."
        tx.update(ref, "status", "confirmed", "updatedAt", FieldValue.serverTimestamp())
        null
    }

    /** Marks the booking cancelled and frees the nights it still holds. */
    suspend fun cancel(b: Booking, reason: String): String? = transact { tx ->
        val mine = b.slots().map(::night).filter { tx.get(it).getString("bookingId") == b.id }
        mine.forEach { tx.delete(it) }
        tx.update(
            bookings.document(b.id), "status", "cancelled", "cancelReason", reason,
            "cancelNote", "", "updatedAt", FieldValue.serverTimestamp(),
        )
        null
    }

    suspend fun block(b: Booking): String? = transact { tx ->
        val held = b.slots().associateWith { tx.get(night(it)).getString("bookingId") }
        held.entries.firstOrNull { it.value != null && it.value != OWNER }?.let { return@transact taken(it.key) }
        held.filterValues { it == null }.keys.forEach { tx.set(night(it), nightData(it, OWNER)) }
        null
    }

    suspend fun unblock(b: Booking): String? = transact { tx ->
        b.slots().map(::night).filter { tx.get(it).getString("bookingId") == OWNER }.forEach { tx.delete(it) }
        null
    }

    // Transactions need the server, so a save never looks finished while it is only on this phone.
    private suspend fun transact(body: (Transaction) -> String?): String? =
        db.runTransaction<String?> { body(it) }.await()
}
