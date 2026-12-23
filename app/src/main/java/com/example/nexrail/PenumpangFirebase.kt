package com.example.nexrail

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

/*
 * Satu data penumpang yang disimpan di Firebase.
 * id adalah kunci data dari Firebase.
 */
data class DataPenumpangFirebase(
    val id: String,
    val nama: String,
    val nik: String
)

object PenumpangFirebase {

    /*
     * Lokasi data:
     *
     * users
     *   └── UID pengguna
     *       └── penumpang
     *           └── ID penumpang
     *               ├── nama
     *               └── nik
     */

    private fun uidPengguna(): String? {
        return FirebaseAuth.getInstance()
            .currentUser?.uid
    }

    fun ambilSemua(
        selesai: (List<DataPenumpangFirebase>?, String?) -> Unit
    ) {
        val uid = uidPengguna()

        if (uid == null) {
            selesai(null, "Silakan masuk kembali.")
            return
        }

        FirebaseDatabase.getInstance()
            .getReference("users")
            .child(uid)
            .child("penumpang")
            .get()
            .addOnSuccessListener { hasil ->

                val daftar =
                    mutableListOf<DataPenumpangFirebase>()

                for (data in hasil.children) {
                    val id = data.key ?: continue

                    val nama = data.child("nama")
                        .getValue(String::class.java)
                        ?: continue

                    val nik = data.child("nik")
                        .getValue(String::class.java)
                        ?: continue

                    daftar.add(
                        DataPenumpangFirebase(
                            id = id,
                            nama = nama,
                            nik = nik
                        )
                    )
                }

                selesai(daftar, null)
            }
            .addOnFailureListener {
                selesai(
                    null,
                    "Data penumpang belum dapat dimuat. " +
                            "Periksa koneksi internet."
                )
            }
    }

    fun tambah(
        nama: String,
        nik: String,
        selesai: (Boolean, String?) -> Unit
    ) {
        val uid = uidPengguna()

        if (uid == null) {
            selesai(false, "Silakan masuk kembali.")
            return
        }

        if (!dataValid(nama, nik)) {
            selesai(
                false,
                "Isi nama dan NIK yang terdiri dari 16 angka."
            )
            return
        }

        val lokasi = FirebaseDatabase.getInstance()
            .getReference("users")
            .child(uid)
            .child("penumpang")
            .push()

        val data = mapOf(
            "nama" to nama.trim(),
            "nik" to nik.trim()
        )

        lokasi.setValue(data)
            .addOnSuccessListener {
                selesai(true, null)
            }
            .addOnFailureListener {
                selesai(
                    false,
                    "Data penumpang belum dapat disimpan. " +
                            "Periksa koneksi internet."
                )
            }
    }

    fun ubah(
        id: String,
        nama: String,
        nik: String,
        selesai: (Boolean, String?) -> Unit
    ) {
        val uid = uidPengguna()

        if (uid == null) {
            selesai(false, "Silakan masuk kembali.")
            return
        }

        if (id.isBlank() || !dataValid(nama, nik)) {
            selesai(
                false,
                "Periksa kembali nama dan NIK penumpang."
            )
            return
        }

        val data = mapOf(
            "nama" to nama.trim(),
            "nik" to nik.trim()
        )

        FirebaseDatabase.getInstance()
            .getReference("users")
            .child(uid)
            .child("penumpang")
            .child(id)
            .setValue(data)
            .addOnSuccessListener {
                selesai(true, null)
            }
            .addOnFailureListener {
                selesai(
                    false,
                    "Data penumpang belum dapat diubah. " +
                            "Periksa koneksi internet."
                )
            }
    }

    fun hapus(
        id: String,
        selesai: (Boolean, String?) -> Unit
    ) {
        val uid = uidPengguna()

        if (uid == null) {
            selesai(false, "Silakan masuk kembali.")
            return
        }

        if (id.isBlank()) {
            selesai(false, "Data penumpang tidak ditemukan.")
            return
        }

        FirebaseDatabase.getInstance()
            .getReference("users")
            .child(uid)
            .child("penumpang")
            .child(id)
            .removeValue()
            .addOnSuccessListener {
                selesai(true, null)
            }
            .addOnFailureListener {
                selesai(
                    false,
                    "Data penumpang belum dapat dihapus. " +
                            "Periksa koneksi internet."
                )
            }
    }

    private fun dataValid(
        nama: String,
        nik: String
    ): Boolean {
        val namaBersih = nama.trim()
        val nikBersih = nik.trim()

        return namaBersih.isNotEmpty() &&
                nikBersih.length == 16 &&
                nikBersih.all { karakter ->
                    karakter in '0'..'9'
                }
    }
}