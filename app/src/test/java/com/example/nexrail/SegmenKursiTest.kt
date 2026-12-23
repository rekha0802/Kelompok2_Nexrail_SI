package com.example.nexrail

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SegmenKursiTest {
    private fun bertumpuk(asalA: String, tujuanA: String, asalB: String, tujuanB: String): Boolean {
        val pertama = KursiBersamaFirebase.segmen(asalA, tujuanA).toSet()
        val kedua = KursiBersamaFirebase.segmen(asalB, tujuanB).toSet()
        return pertama.intersect(kedua).isNotEmpty()
    }

    @Test fun kursiDapatDipakaiLagiSetelahPenumpangTurun() {
        assertFalse(bertumpuk("Jakarta", "Padalarang", "Padalarang", "Surabaya"))
        assertFalse(bertumpuk("Denpasar", "Surabaya", "Surabaya", "Padalarang"))
    }

    @Test fun kursiTidakDapatDipakaiUntukSegmenYangBertumpuk() {
        assertTrue(bertumpuk("Jakarta", "Surabaya", "Padalarang", "Denpasar"))
        assertTrue(bertumpuk("Denpasar", "Padalarang", "Surabaya", "Jakarta"))
    }

    @Test fun arahBalikMemakaiSegmenYangSama() {
        assertEquals(listOf(0, 1, 2), KursiBersamaFirebase.segmen("Jakarta", "Denpasar"))
        assertEquals(listOf(0, 1, 2), KursiBersamaFirebase.segmen("Denpasar", "Jakarta"))
    }

    @Test fun ruteTidakValidTidakMenghasilkanSegmen() {
        assertTrue(KursiBersamaFirebase.segmen("Jakarta", "Jakarta").isEmpty())
        assertTrue(KursiBersamaFirebase.segmen("Bandung", "Surabaya").isEmpty())
    }
}