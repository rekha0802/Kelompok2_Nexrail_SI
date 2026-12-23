package com.example.nexrail

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

/*
 * Harga satu tiket untuk setiap kelas.
 * Semua angka menggunakan satuan rupiah.
 */
data class DataTarif(
    val first: Int,
    val bisnis: Int,
    val ekonomi: Int
)

object TarifFirebase {

    /** Tarif khusus tanggal dan nomor kereta; jika tidak ada gunakan tarif rute. */
    fun ambilJadwal(tanggal: String, asal: String, tujuan: String, selesai: (Map<String, DataTarif>?, String?) -> Unit) {
        val key = JadwalHarian.kunci(tanggal)
        val rute = kunciRute(asal, tujuan)
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (key == null || rute == null || uid == null) { selesai(null, "Jadwal atau sesi tidak valid."); return }
        FirebaseDatabase.getInstance().getReference("operasional/tarif_jadwal").child(key).get()
            .addOnSuccessListener { data ->
                if (FirebaseAuth.getInstance().currentUser?.uid != uid) { selesai(null, "Sesi akun berubah."); return@addOnSuccessListener }
                val hasil = mutableMapOf<String, DataTarif>()
                for (kereta in data.children) {
                    val nilai = kereta.child(rute)
                    if (!nilai.exists()) continue
                    val first = (nilai.child("first").value as? Number)?.toLong()
                    val bisnis = (nilai.child("bisnis").value as? Number)?.toLong()
                    val ekonomi = (nilai.child("ekonomi").value as? Number)?.toLong()
                    if (first == null || bisnis == null || ekonomi == null || first !in 1..HARGA_MAKSIMAL.toLong() || bisnis !in 1..HARGA_MAKSIMAL.toLong() || ekonomi !in 1..HARGA_MAKSIMAL.toLong()) {
                        selesai(null, "Tarif khusus jadwal tidak valid. Hubungi admin."); return@addOnSuccessListener
                    }
                    hasil[kereta.key.orEmpty()] = DataTarif(first.toInt(), bisnis.toInt(), ekonomi.toInt())
                }
                selesai(hasil, null)
            }.addOnFailureListener { selesai(null, "Tarif jadwal belum dapat dimuat. Periksa koneksi.") }
    }

    fun simpanJadwal(tanggal: String, nomor: String, asal: String, tujuan: String, tarif: DataTarif, selesai: (Boolean, String?) -> Unit) {
        val key = JadwalHarian.kunci(tanggal)
        val rute = kunciRute(asal, tujuan)
        if (key == null || rute == null || !nomor.matches(Regex("NR-[12][0-9]{2}")) ||
            tarif.ekonomi !in 1..HARGA_MAKSIMAL || tarif.bisnis !in 1..HARGA_MAKSIMAL || tarif.first !in 1..HARGA_MAKSIMAL ||
            tarif.first <= tarif.bisnis || tarif.bisnis <= tarif.ekonomi) {
            selesai(false, "Periksa tanggal, nomor kereta, dan harga setiap kelas."); return
        }
        FirebaseDatabase.getInstance().getReference("operasional/tarif_jadwal").child(key).child(nomor).child(rute)
            .setValue(mapOf("first" to tarif.first, "bisnis" to tarif.bisnis, "ekonomi" to tarif.ekonomi))
            .addOnSuccessListener { selesai(true, null) }
            .addOnFailureListener { selesai(false, "Tarif jadwal belum dapat disimpan. Periksa koneksi dan hak admin.") }
    }

    /** Simpan tarif satu rute untuk semua kereta terpilih dalam satu pembaruan. */
    fun simpanJadwalBanyak(tanggal: String, nomor: List<String>, asal: String, tujuan: String, tarif: DataTarif, selesai: (Boolean, String?) -> Unit) {
        val key = JadwalHarian.kunci(tanggal)
        val rute = kunciRute(asal, tujuan)
        val kereta = nomor.distinct()
        if (key == null || rute == null || kereta.isEmpty() || kereta.any { !it.matches(Regex("NR-[12][0-9]{2}")) } ||
            tarif.ekonomi !in 1..HARGA_MAKSIMAL || tarif.bisnis !in 1..HARGA_MAKSIMAL || tarif.first !in 1..HARGA_MAKSIMAL ||
            tarif.first <= tarif.bisnis || tarif.bisnis <= tarif.ekonomi) {
            selesai(false, "Periksa tanggal, rute, kereta, dan harga setiap kelas."); return
        }
        val data = mapOf("first" to tarif.first, "bisnis" to tarif.bisnis, "ekonomi" to tarif.ekonomi)
        val pembaruan = kereta.associate { "$it/$rute" to data as Any }
        FirebaseDatabase.getInstance().getReference("operasional/tarif_jadwal").child(key)
            .updateChildren(pembaruan)
            .addOnSuccessListener { selesai(true, null) }
            .addOnFailureListener { selesai(false, "Tarif belum dapat disimpan. Periksa koneksi dan hak admin.") }
    }

    private val daftarStasiun = listOf(
        "Jakarta",
        "Padalarang",
        "Surabaya",
        "Denpasar"
    )

    /*
     * Harga dasar per segmen, sesuai harga yang
     * sebelumnya digunakan di JadwalActivity.
     */
    private val hargaFirstSegmen = listOf(
        800000,
        2400000,
        2000000
    )

    private val hargaBisnisSegmen = listOf(
        600000,
        1800000,
        1500000
    )

    private val hargaEkonomiSegmen = listOf(
        400000,
        1200000,
        1000000
    )

    private const val HARGA_MAKSIMAL = 100_000_000

    /*
     * Menentukan kunci rute.
     *
     * Contoh:
     * Jakarta → Padalarang = rute_0_1
     * Padalarang → Jakarta = rute_0_1
     *
     * Dengan begitu, harganya sama untuk kedua arah.
     */
    private fun kunciRute(
        asal: String,
        tujuan: String
    ): String? {
        val indeksAsal = daftarStasiun.indexOf(asal)
        val indeksTujuan = daftarStasiun.indexOf(tujuan)

        if (
            indeksAsal == -1 ||
            indeksTujuan == -1 ||
            indeksAsal == indeksTujuan
        ) {
            return null
        }

        val awal = minOf(indeksAsal, indeksTujuan)
        val akhir = maxOf(indeksAsal, indeksTujuan)

        return "rute_${awal}_$akhir"
    }

    /*
     * Menghitung harga dasar jika admin belum pernah
     * menyimpan tarif untuk rute tersebut.
     */
    private fun tarifDasar(
        asal: String,
        tujuan: String
    ): DataTarif? {
        val indeksAsal = daftarStasiun.indexOf(asal)
        val indeksTujuan = daftarStasiun.indexOf(tujuan)

        if (
            indeksAsal == -1 ||
            indeksTujuan == -1 ||
            indeksAsal == indeksTujuan
        ) {
            return null
        }

        val awal = minOf(indeksAsal, indeksTujuan)
        val akhir = maxOf(indeksAsal, indeksTujuan)

        var first = 0
        var bisnis = 0
        var ekonomi = 0

        for (indeks in awal until akhir) {
            first += hargaFirstSegmen[indeks]
            bisnis += hargaBisnisSegmen[indeks]
            ekonomi += hargaEkonomiSegmen[indeks]
        }

        return DataTarif(
            first = first,
            bisnis = bisnis,
            ekonomi = ekonomi
        )
    }

    /*
     * Membaca tarif rute dari Firebase.
     *
     * Jika data rute belum ada, tarif dasar simulasi
     * dikembalikan. Jika pembacaan gagal, fungsi
     * mengirim pesan error.
     */
    fun ambil(
        asal: String,
        tujuan: String,
        selesai: (DataTarif?, String?) -> Unit
    ) {
        val pengguna =
            FirebaseAuth.getInstance().currentUser

        if (pengguna == null) {
            selesai(
                null,
                "Silakan masuk terlebih dahulu."
            )
            return
        }

        val kunci = kunciRute(asal, tujuan)

        if (kunci == null) {
            selesai(
                null,
                "Pilih stasiun asal dan tujuan yang berbeda."
            )
            return
        }

        val uid = pengguna.uid

        FirebaseDatabase.getInstance()
            .getReference("operasional")
            .child("tarif")
            .child(kunci)
            .get()
            .addOnSuccessListener { data ->

                if (
                    FirebaseAuth.getInstance()
                        .currentUser?.uid != uid
                ) {
                    selesai(
                        null,
                        "Sesi akun berubah. Silakan masuk lagi."
                    )
                    return@addOnSuccessListener
                }

                if (!data.exists()) {
                    selesai(
                        tarifDasar(asal, tujuan),
                        null
                    )
                    return@addOnSuccessListener
                }

                val first = data.child("first")
                    .getValue(Long::class.java)

                val bisnis = data.child("bisnis")
                    .getValue(Long::class.java)

                val ekonomi = data.child("ekonomi")
                    .getValue(Long::class.java)

                if (
                    first == null ||
                    bisnis == null ||
                    ekonomi == null ||
                    first !in 1L..HARGA_MAKSIMAL.toLong() ||
                    bisnis !in 1L..HARGA_MAKSIMAL.toLong() ||
                    ekonomi !in 1L..HARGA_MAKSIMAL.toLong()
                ) {
                    selesai(
                        null,
                        "Data tarif di Firebase belum lengkap atau tidak valid."
                    )
                    return@addOnSuccessListener
                }

                selesai(
                    DataTarif(
                        first = first.toInt(),
                        bisnis = bisnis.toInt(),
                        ekonomi = ekonomi.toInt()
                    ),
                    null
                )
            }
            .addOnFailureListener {
                selesai(
                    null,
                    "Tarif belum dapat dimuat. Periksa koneksi " +
                            "dan aturan akses Firebase."
                )
            }
    }

    /*
     * Menyimpan harga rute ke Firebase.
     *
     * Akses tulis harus dibatasi oleh Firebase Rules
     * untuk akun admin. Pemeriksaan tombol di aplikasi
     * saja tidak cukup.
     */
    fun simpan(
        asal: String,
        tujuan: String,
        tarif: DataTarif,
        selesai: (Boolean, String?) -> Unit
    ) {
        val pengguna =
            FirebaseAuth.getInstance().currentUser

        if (pengguna == null) {
            selesai(
                false,
                "Silakan masuk terlebih dahulu."
            )
            return
        }

        val kunci = kunciRute(asal, tujuan)

        if (kunci == null) {
            selesai(
                false,
                "Pilih stasiun asal dan tujuan yang berbeda."
            )
            return
        }

        if (
            tarif.first !in 1..HARGA_MAKSIMAL ||
            tarif.bisnis !in 1..HARGA_MAKSIMAL ||
            tarif.ekonomi !in 1..HARGA_MAKSIMAL
        ) {
            selesai(
                false,
                "Isi harga setiap kelas dengan angka " +
                        "antara 1 dan 100.000.000."
            )
            return
        }

        if (tarif.first <= tarif.bisnis || tarif.bisnis <= tarif.ekonomi) {
            selesai(
                false,
                "Harga First Class harus lebih tinggi dari Bisnis, dan Bisnis lebih tinggi dari Ekonomi Premium."
            )
            return
        }

        val data = mapOf(
            "first" to tarif.first,
            "bisnis" to tarif.bisnis,
            "ekonomi" to tarif.ekonomi
        )

        FirebaseDatabase.getInstance()
            .getReference("operasional")
            .child("tarif")
            .child(kunci)
            .setValue(data)
            .addOnSuccessListener {
                selesai(true, null)
            }
            .addOnFailureListener {
                selesai(
                    false,
                    "Tarif belum dapat disimpan. " +
                            "Periksa koneksi dan hak admin."
                )
            }
    }
}
