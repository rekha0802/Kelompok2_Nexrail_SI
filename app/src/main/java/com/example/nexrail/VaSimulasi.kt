package com.example.nexrail

import java.math.BigInteger
import java.security.MessageDigest
import java.util.Locale

/** Kode contoh lokal; tidak terhubung ke bank atau payment gateway. */
object VaSimulasi {
    fun kode(bank: String, idPesanan: String): String {
        val bankSimulasi = when (bank) {
            "BCA" -> "1"
            "BSI" -> "2"
            "Mandiri" -> "3"
            else -> return ""
        }
        if (idPesanan.isBlank()) return ""
        val hash = MessageDigest.getInstance("SHA-256")
            .digest(idPesanan.toByteArray(Charsets.UTF_8))
        val angka = BigInteger(1, hash).mod(BigInteger("1000000000000")).toLong()
        return "000" + bankSimulasi + String.format(Locale.US, "%012d", angka)
    }
}
