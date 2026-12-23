package com.example.nexrail

data class DataPenumpangSementara(
    val nama: String,
    val nik: String
)

object PenumpangSementara {

    private val dataPengguna =
        mutableMapOf<String, MutableList<DataPenumpangSementara>>()

    fun simpan(
        uid: String,
        nama: String,
        nik: String
    ) {
        val daftar = dataPengguna.getOrPut(uid) {
            mutableListOf()
        }

        // Jika NIK sudah ada, nama diperbarui.
        val posisi = daftar.indexOfFirst { penumpang ->
            penumpang.nik == nik
        }

        val data = DataPenumpangSementara(
            nama = nama,
            nik = nik
        )

        if (posisi >= 0) {
            daftar[posisi] = data
        } else {
            daftar.add(data)
        }
    }

    fun ambilSemua(
        uid: String
    ): List<DataPenumpangSementara> {
        return dataPengguna[uid]?.toList() ?: emptyList()
    }

    fun hapus(
        uid: String,
        nik: String
    ): Boolean {
        val daftar = dataPengguna[uid]
            ?: return false

        return daftar.removeAll { penumpang ->
            penumpang.nik == nik
        }
    }
}