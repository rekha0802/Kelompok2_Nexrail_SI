package com.example.nexrail

import org.junit.Assert.assertTrue
import org.junit.Test

class JadwalPeronTest {
    private data class Kunjungan(val kereta: String, val stasiun: String, val peron: Int, val tiba: Int, val berangkat: Int)

    @Test fun peronTidakBertumpukPadaBatasPergeseranAdmin() {
        val kunjungan = mutableListOf<Kunjungan>()
        for (maju in listOf(true, false)) {
            val tiba = if (maju) JadwalDasar.tibaMaju else JadwalDasar.tibaBalik
            val berangkat = if (maju) JadwalDasar.berangkatMaju else JadwalDasar.berangkatBalik
            for (indeks in JadwalDasar.urutanKereta) {
                val nomor = "NR-${if (maju) 101 + indeks else 201 + indeks}"
                val offset = JadwalDasar.offset(indeks)
                for (i in JadwalDasar.stasiun.indices) {
                    kunjungan.add(Kunjungan(nomor, JadwalDasar.stasiun[i], JadwalDasar.peron(indeks, maju), tiba[i] + offset, berangkat[i] + offset))
                }
            }
        }
        for ((_, kelompok) in kunjungan.groupBy { it.stasiun to it.peron }) {
            val urut = kelompok.sortedBy { it.tiba }
            for (i in 1 until urut.size) {
                val sebelumnya = urut[i - 1]
                val berikutnya = urut[i]
                // Kondisi terdekat: kereta pertama mundur 20 menit dan kereta kedua maju 20 menit.
                assertTrue(
                    "Peron ${berikutnya.peron} di ${berikutnya.stasiun}: ${sebelumnya.kereta} dan ${berikutnya.kereta} bertumpuk",
                    sebelumnya.berangkat + 20 < berikutnya.tiba - 20
                )
            }
        }
    }
}