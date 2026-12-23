package com.example.nexrail

object GerbangSementara {

    /*
     * Data disimpan sementara selama proses aplikasi berjalan.
     * Urutan status:
     * 0 = belum gate in
     * 1 = sudah gate in
     * 2 = sudah gate out
     */
    private val statusPengguna =
        mutableMapOf<String, MutableMap<String, Int>>()

    private fun buatKunci(
        idPesanan: String,
        nomorPenumpang: Int
    ): String {
        return "$idPesanan|P$nomorPenumpang"
    }

    // Menyesuaikan tampilan sesi dengan status yang diterima dari Firebase.
    fun pulihkanStatus(uid: String, idPesanan: String, nomorPenumpang: Int, status: Int) {
        if (status !in 0..2 || nomorPenumpang !in 1..6 || idPesanan.isBlank()) return
        val daftar = statusPengguna.getOrPut(uid) { mutableMapOf() }
        daftar[buatKunci(idPesanan, nomorPenumpang)] = status
    }
    fun ambilStatus(
        uid: String,
        idPesanan: String,
        nomorPenumpang: Int
    ): Int {
        val kunci = buatKunci(
            idPesanan,
            nomorPenumpang
        )

        return statusPengguna[uid]?.get(kunci) ?: 0
    }

    fun simulasikanGateIn(
        uid: String,
        idPesanan: String,
        nomorPenumpang: Int
    ): Boolean {
        val kunci = buatKunci(
            idPesanan,
            nomorPenumpang
        )

        val daftar = statusPengguna.getOrPut(uid) {
            mutableMapOf()
        }

        val statusSekarang = daftar[kunci] ?: 0

        if (statusSekarang != 0) {
            return false
        }

        daftar[kunci] = 1
        return true
    }

    fun simulasikanGateOut(
        uid: String,
        idPesanan: String,
        nomorPenumpang: Int
    ): Boolean {
        val kunci = buatKunci(
            idPesanan,
            nomorPenumpang
        )

        val daftar = statusPengguna.getOrPut(uid) {
            mutableMapOf()
        }

        val statusSekarang = daftar[kunci] ?: 0

        if (statusSekarang != 1) {
            return false
        }

        daftar[kunci] = 2
        return true
    }
}
