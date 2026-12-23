package com.example.nexrail

/** Jadwal dasar simulasi harian; seluruh waktu dalam menit WIB. */
object JadwalDasar {
    val stasiun = listOf("Jakarta", "Padalarang", "Surabaya", "Denpasar")
    val tibaMaju = listOf(300, 329, 514, 624)
    val berangkatMaju = listOf(300, 334, 519, 624)
    val tibaBalik = listOf(654, 620, 435, 330)
    val berangkatBalik = listOf(654, 625, 440, 330)
    // Lima nomor awal mempertahankan jam lama. Tiga nomor baru disisipkan.
    val urutanKereta = listOf(0, 5, 1, 6, 2, 7, 3, 4)
    fun offset(indeks: Int): Int = when (indeks) {
        in 0..4 -> indeks * 180
        5 -> 90
        6 -> 270
        7 -> 450
        else -> throw IllegalArgumentException("Nomor kereta tidak dikenal")
    }
    // Contoh peron simulasi: dua peron untuk tiap arah.
    fun peron(indeks: Int, maju: Boolean): Int =
        (if (maju) 1 else 3) + (offset(indeks) / 90 % 2)

}
