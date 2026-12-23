package com.example.nexrail

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class JadwalHarianTest {
    @Test fun tanggalLintasTahunDanBulan() {
        assertEquals("2027-01-01", JadwalHarian.kunci(JadwalHarian.tanggalKe("31/12/2026", 1)!!))
        assertEquals("01/03/2028", JadwalHarian.tanggalKe("29/02/2028", 1))
        assertEquals("14/01/2027", JadwalHarian.tanggalKe("16/12/2026", 29))
    }
    @Test fun tanggalTidakValidDitolak() {
        assertNull(JadwalHarian.kunci("31/02/2026"))
        assertNull(JadwalHarian.kunci("2026-12-16"))
        assertNull(JadwalHarian.tanggalKe("31/02/2026", 1))
    }
}
