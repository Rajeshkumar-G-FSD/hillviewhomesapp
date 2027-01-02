package com.hillviewhomes

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class ModelsTest {
    private val b = Booking(
        rooms = listOf("r1"), guestName = "Asha", phone = "9876543210",
        checkIn = LocalDate.of(2026, 12, 30), checkOut = LocalDate.of(2027, 1, 2),
    )

    @Test fun nightsExcludeCheckoutDay() {
        assertEquals(listOf("2026-12-30", "2026-12-31", "2027-01-01"), b.slots().map { "${it.second}" })
        assertTrue(b.covers(LocalDate.of(2027, 1, 1)))
        assertFalse(b.covers(LocalDate.of(2027, 1, 2)))
    }

    @Test fun phoneNumbers() {
        assertEquals("919876543210", whatsAppNumber("98765 43210"))
        assertEquals("919876543210", whatsAppNumber("098765-43210"))
        assertEquals("919876543210", whatsAppNumber("+91 98765 43210"))
        assertEquals("6591234567", whatsAppNumber("+65 9123 4567"))
        assertNull(whatsAppNumber("12345"))
    }

    @Test fun validation() {
        assertNull(b.problem())
        assertNotNull(b.copy(guestName = "").problem())
        assertNull(b.copy(guestName = "", status = Status.BLOCKED).problem())
        assertNotNull(b.copy(checkOut = b.checkIn).problem())
        assertNotNull(b.copy(rooms = emptyList()).problem())
    }

    @Test fun phonesMatchWebsiteFormat() {
        assertEquals("+91 9876543210", storedPhone("098765 43210"))
        assertEquals("+65 91234567", storedPhone("+65 9123 4567"))
        assertEquals("+971 501234567", storedPhone("+971 50 123 4567"))
        assertNull(storedPhone(""))
    }

    @Test fun blockedNightsJoinIntoStretches() {
        val d = LocalDate.of(2026, 12, 31)
        val out = joinBlocks(listOf("a" to d.plusDays(1), "a" to d, "a" to d.plusDays(3), "b" to d))
        assertEquals(listOf(2L, 1L, 1L), out.map { it.nights })
    }

    @Test fun usernamesBecomeEmails() {
        assertEquals("admin@p.firebaseapp.com", loginEmail(" Admin ", "@p.firebaseapp.com"))
        assertEquals("a@gmail.com", loginEmail("A@gmail.com", "@p.firebaseapp.com"))
    }
}
