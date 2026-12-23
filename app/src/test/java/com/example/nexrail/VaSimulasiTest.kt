package com.example.nexrail

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VaSimulasiTest {
    @Test fun kodeStabilPanjangDanBerbedaMenurutBank() {
        val bca = VaSimulasi.kode("BCA", "pesanan-contoh")
        assertEquals(bca, VaSimulasi.kode("BCA", "pesanan-contoh"))
        assertTrue(bca.matches(Regex("[0-9]{16}")))
        assertNotEquals(bca, VaSimulasi.kode("BSI", "pesanan-contoh"))
        assertNotEquals(bca, VaSimulasi.kode("Mandiri", "pesanan-contoh"))
        assertNotEquals(bca, VaSimulasi.kode("BCA", "pesanan-lain"))
    }
    @Test fun kodeKosongUntukMasukanTidakLengkap() {
        assertEquals("", VaSimulasi.kode("Pilih bank", "pesanan"))
        assertEquals("", VaSimulasi.kode("BCA", ""))
    }
}
