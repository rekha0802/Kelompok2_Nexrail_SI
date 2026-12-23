package com.example.nexrail

/** Status simulasi untuk satu pesanan; status gate disimpan per penumpang. */
object StatusPerjalanan {
    fun tidakNaikSaatBerangkat(gate: List<Int>, berangkat: Long?, sekarang: Long): Boolean =
        gate.isNotEmpty() && gate.all { it == 0 } && berangkat != null && sekarang >= berangkat

    fun keteranganSelesai(gate: List<Int>, setelahBerangkat: Boolean): String {
        if (gate.isNotEmpty() && gate.all { it == 2 }) return "Perjalanan selesai — gate out simulasi"
        val tidakNaik = if (setelahBerangkat) gate.count { it == 0 } else 0
        return if (tidakNaik > 0) "Perjalanan selesai — $tidakNaik penumpang tidak melakukan gate in"
        else "Perjalanan selesai — waktu tiba terlewati (simulasi)"
    }
}
