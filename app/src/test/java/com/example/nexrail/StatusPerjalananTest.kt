package com.example.nexrail

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StatusPerjalananTest {
    @Test fun semuaTidakNaikMasukRiwayatSaatBerangkat() {
        assertFalse(StatusPerjalanan.tidakNaikSaatBerangkat(listOf(0, 0), 1000L, 999L))
        assertTrue(StatusPerjalanan.tidakNaikSaatBerangkat(listOf(0, 0), 1000L, 1000L))
        assertFalse(StatusPerjalanan.tidakNaikSaatBerangkat(emptyList(), 1000L, 1000L))
        assertFalse(StatusPerjalanan.tidakNaikSaatBerangkat(listOf(0), null, 1000L))
    }
    @Test fun penumpangNaikTidakMenutupPesananCampuran() {
        assertFalse(StatusPerjalanan.tidakNaikSaatBerangkat(listOf(1, 0), 1000L, 1000L))
        assertEquals("Perjalanan selesai — 1 penumpang tidak melakukan gate in", StatusPerjalanan.keteranganSelesai(listOf(2, 0), true))
        assertEquals("Perjalanan selesai — gate out simulasi", StatusPerjalanan.keteranganSelesai(listOf(2, 2), true))
    }
}
