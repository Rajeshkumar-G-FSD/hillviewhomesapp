package com.hillviewhomes

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

enum class Status(val label: String) { CONFIRMED("Confirmed"), PENDING("Pending"), BLOCKED("Blocked") }

data class Room(val id: String, val name: String)

/** Same ids as the website (src/data/siteConfig.js) and its Firestore rules. */
val ROOMS = listOf(
    Room("three-ground", "3 Sharing, Ground Floor"),
    Room("three-terrace-1", "3 Sharing, Terrace 1"),
    Room("three-terrace-2", "3 Sharing, Terrace 2"),
    Room("two-terrace-1", "Family, Terrace 1"),
    Room("two-terrace-2", "Family, Terrace 2"),
)

/** [checkOut] is the morning the room becomes free again, so it is not an occupied night. */
data class Booking(
    val id: String = "",
    val rooms: List<String> = emptyList(),
    val guestName: String = "",
    val phone: String = "",
    val guests: Int = 2,
    val checkIn: LocalDate = LocalDate.now(),
    val checkOut: LocalDate = checkIn.plusDays(1),
    val status: Status = Status.PENDING,
    val meals: String = "",
    val notes: String = "",
) {
    val key: String get() = id.ifEmpty { "block_${rooms}_$checkIn" }
    val nights: Long get() = ChronoUnit.DAYS.between(checkIn, checkOut)
    fun covers(day: LocalDate) = !day.isBefore(checkIn) && day.isBefore(checkOut)
    /** Every room and night this entry holds. */
    fun slots(): List<Pair<String, LocalDate>> = rooms.flatMap { r -> (0 until nights).map { r to checkIn.plusDays(it) } }
    val title: String get() = if (status == Status.BLOCKED) "Blocked" else guestName
    val roomText: String get() = rooms.joinToString("\n") { id -> ROOMS.find { it.id == id }?.name ?: id }
}

/** The website stores one document per blocked night. Joins them into stretches of nights. */
fun joinBlocks(nights: List<Pair<String, LocalDate>>): List<Booking> = nights.groupBy({ it.first }, { it.second }).flatMap { (room, days) ->
    val out = mutableListOf<Booking>()
    days.sorted().forEach { d ->
        val last = out.lastOrNull()
        if (last?.checkOut == d) out[out.lastIndex] = last.copy(checkOut = d.plusDays(1))
        else out += Booking(rooms = listOf(room), checkIn = d, status = Status.BLOCKED)
    }
    out
}

const val MAX_SLOTS = 200

/** Returns what the user must fix, or null when the entry can be saved. Limits match the website's rules. */
fun Booking.problem(): String? = when {
    rooms.isEmpty() -> "Choose a room."
    nights < 1 -> "Check-out must be after check-in."
    nights * rooms.size > MAX_SLOTS -> "That is too many nights for one entry. Split it into shorter ones."
    status == Status.BLOCKED -> null
    guestName.trim().length !in 2..60 -> "Enter the guest's name."
    storedPhone(phone) == null -> "Check the phone number. Use 10 digits, or + and the country code."
    guests !in 1..60 -> "Enter how many guests, from 1 to 60."
    else -> null
}

/** The website's format: "+91 9876543210". */
fun storedPhone(raw: String): String? {
    val digits = whatsAppNumber(raw) ?: return null
    val code = Regex("^\\+(\\d{1,4})[ -]").find(raw.trim())?.groupValues?.get(1)
        ?: if (digits.startsWith("1") || digits.startsWith("7")) digits.take(1) else digits.take(2)
    return "+$code ${digits.drop(code.length)}".takeIf { it.matches(Regex("^\\+[0-9]{1,4} [0-9]{5,14}$")) }
}

/** Digits in the form wa.me expects. Ten-digit numbers are treated as Indian. */
fun whatsAppNumber(raw: String): String? {
    val international = raw.trim().startsWith("+") || raw.trim().startsWith("00")
    val digits = raw.filter(Char::isDigit).trimStart('0')
    return when {
        international -> digits.takeIf { it.length in 8..15 }
        digits.length == 10 -> "91$digits"
        digits.length in 11..15 -> digits
        else -> null
    }
}

private val dayMonth = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
private val fullDay = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.ENGLISH)
fun LocalDate.short(): String = format(dayMonth)
fun LocalDate.full(): String = format(fullDay)
fun nightsText(n: Long) = if (n == 1L) "1 night" else "$n nights"

fun Booking.whatsAppText(): String {
    val opening = if (status == Status.CONFIRMED)
        "Your stay at Hillview Homes, Coonoor is confirmed."
    else "Thank you for your booking request at Hillview Homes, Coonoor. It is pending and we will confirm it soon."
    return "Hello $guestName,\n\n$opening\n\n${if (rooms.size == 1) "Room" else "Rooms"}: ${roomText.replace("\n", "; ")}\nCheck-in: ${checkIn.full()}\n" +
        "Check-out: ${checkOut.full()} (${nightsText(nights)})\n\nHillview Homes"
}

/** Same as the website: the username "admin" means admin@<project>.firebaseapp.com. */
fun loginEmail(name: String, domain: String): String =
    name.trim().lowercase().let { if ('@' in it) it else it + domain }
