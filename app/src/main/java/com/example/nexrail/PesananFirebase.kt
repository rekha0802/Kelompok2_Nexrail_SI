package com.example.nexrail

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

/*
 * Penghubung data pesanan ke Firebase.
 *
 * Lokasi:
 * users
 *   └── UID pengguna
 *       └── pesanan
 *           └── ID pesanan
 *
 * File ini belum langsung mengubah alur pembayaran.
 * Halaman lain akan disambungkan pada langkah berikutnya.
 */
object PesananFirebase {

    // Transaksi ini mencegah status bukan dalam_proses dibayar ulang.
    // Jam dan pembayaran masih simulasi; belum mengunci kursi antarperangkat.
    fun bayarSimulasi(
        idPesanan: String,
        metode: String,
        bank: String,
        selesai: (Boolean, String?) -> Unit
    ) {
        val uid = uidPengguna()
        if (uid == null || idPesanan.isBlank()) {
            selesai(false, "Sesi akun atau ID pesanan tidak tersedia.")
            return
        }
        val ref = FirebaseDatabase.getInstance().getReference("users")
            .child(uid).child("pesanan").child(idPesanan)
        ref.runTransaction(object : com.google.firebase.database.Transaction.Handler {
            override fun doTransaction(data: com.google.firebase.database.MutableData): com.google.firebase.database.Transaction.Result {
                val status = data.child("status").getValue(String::class.java)
                val batas = data.child("batas_bayar_epoch").getValue(Long::class.java) ?: 0L
                if (status != "dalam_proses" || batas <= System.currentTimeMillis()) {
                    return com.google.firebase.database.Transaction.abort()
                }
                data.child("status").value = "lunas"
                data.child("dibayar_epoch").value = com.google.firebase.database.ServerValue.TIMESTAMP
                data.child("metode_pembayaran").value = metode
                data.child("bank_pembayaran").value = bank
                return com.google.firebase.database.Transaction.success(data)
            }
            override fun onComplete(
                error: com.google.firebase.database.DatabaseError?,
                committed: Boolean,
                snapshot: com.google.firebase.database.DataSnapshot?
            ) {
                if (error != null) {
                    selesai(false, "Pembayaran belum dapat disimpan. Periksa koneksi internet.")
                } else if (!committed) {
                    selesai(false, "Pesanan tidak tersedia atau waktu pembayaran habis.")
                } else {
                    selesai(true, null)
                }
            }
        })
    }
    // Waktu tiba (epoch) = waktu berangkat (WIB) + durasi perjalanan.
    // Dipakai agar perjalanan otomatis selesai walau gate tidak disimulasikan.
    fun waktuTibaEpoch(tanggal: String?, waktuBerangkat: String?, durasiMenit: Int): Long? {
        if (tanggal.isNullOrBlank() || waktuBerangkat.isNullOrBlank() || durasiMenit <= 0) return null
        val format = java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale("id", "ID"))
        format.timeZone = java.util.TimeZone.getTimeZone("Asia/Jakarta")
        format.isLenient = false
        val berangkat = try {
            format.parse("$tanggal $waktuBerangkat")?.time
        } catch (e: Exception) {
            null
        } ?: return null
        return berangkat + durasiMenit * 60_000L
    }

    // Tiket lunas yang waktu tibanya sudah lewat otomatis menjadi "selesai"
    // (masuk Riwayat) walau gate in/out tidak pernah disimulasikan.
    fun selesaikanOtomatis(idPesanan: String, selesai: (Boolean) -> Unit = {}) {
        val uid = uidPengguna()
        if (uid == null || idPesanan.isBlank()) {
            selesai(false)
            return
        }
        FirebaseDatabase.getInstance().getReference("users")
            .child(uid).child("pesanan").child(idPesanan)
            .runTransaction(object : com.google.firebase.database.Transaction.Handler {
                override fun doTransaction(data: com.google.firebase.database.MutableData): com.google.firebase.database.Transaction.Result {
                    if (data.child("status").getValue(String::class.java) != "lunas") {
                        return com.google.firebase.database.Transaction.abort()
                    }
                    val durasi = data.child("durasi_menit").getValue(Long::class.java)?.toInt() ?: 0
                    val tiba = waktuTibaEpoch(
                        data.child("tanggal").getValue(String::class.java),
                        data.child("waktu_berangkat").getValue(String::class.java),
                        durasi
                    ) ?: return com.google.firebase.database.Transaction.abort()
                    if (tiba > System.currentTimeMillis()) {
                        return com.google.firebase.database.Transaction.abort()
                    }
                    val jumlah = data.child("jumlah_penumpang").getValue(Long::class.java)?.toInt() ?: 0
                    if (jumlah !in 1..6 || (1..jumlah).any { (data.child("gate").child("p$it").getValue(Long::class.java)?.toInt() ?: 0) == 1 }) {
                        return com.google.firebase.database.Transaction.abort()
                    }
                    data.child("status").value = "selesai"
                    data.child("status_riwayat").value = "Perjalanan selesai — waktu tiba terlewati (simulasi)"
                    return com.google.firebase.database.Transaction.success(data)
                }
                override fun onComplete(error: com.google.firebase.database.DatabaseError?, committed: Boolean, snapshot: com.google.firebase.database.DataSnapshot?) {
                    selesai(error == null && committed)
                }
            }, false)
    }

    // Pembatalan simulasi diperiksa pada data pesanan yang sama
    // dengan transaksi pembayaran, agar status tidak saling menimpa.
    fun batalkanSimulasi(idPesanan: String, selesai: (Boolean, String) -> Unit) {
        val uid = uidPengguna()
        if (uid == null || idPesanan.isBlank()) {
            selesai(false, "Sesi akun atau pesanan tidak tersedia.")
            return
        }
        FirebaseDatabase.getInstance().getReference("users").child(uid)
            .child("pesanan").child(idPesanan).get()
            .addOnSuccessListener { data ->
                if (FirebaseAuth.getInstance().currentUser?.uid != uid) {
                    selesai(false, "Sesi akun berubah.")
                } else if (data.child("versi_kursi_bersama").getValue(Long::class.java) == 1L) {
                    KursiBersamaFirebase.batalkanPesanan(idPesanan, selesai)
                } else {
                    batalkanLama(idPesanan, selesai)
                }
            }
            .addOnFailureListener { selesai(false, "Pesanan belum dapat dimuat. Periksa koneksi.") }
    }

    private fun batalkanLama(idPesanan: String, selesai: (Boolean, String) -> Unit) {
        val uid = uidPengguna()
        if (uid == null || idPesanan.isBlank()) {
            selesai(false, "Sesi akun atau pesanan tidak tersedia.")
            return
        }
        FirebaseDatabase.getInstance().getReference("users")
            .child(uid).child("pesanan").child(idPesanan)
            .runTransaction(object : com.google.firebase.database.Transaction.Handler {
                override fun doTransaction(data: com.google.firebase.database.MutableData): com.google.firebase.database.Transaction.Result {
                    val status = data.child("status").getValue(String::class.java)
                    val sekarang = System.currentTimeMillis()
                    val keterangan: String
                    when (status) {
                        "dalam_proses" -> {
                            val batas = data.child("batas_bayar_epoch").getValue(Long::class.java) ?: 0L
                            if (batas <= sekarang) return com.google.firebase.database.Transaction.abort()
                            keterangan = "Dibatalkan sebelum pembayaran"
                        }
                        "lunas" -> {
                            val tanggal = data.child("tanggal").getValue(String::class.java) ?: return com.google.firebase.database.Transaction.abort()
                            val jam = data.child("waktu_berangkat").getValue(String::class.java) ?: return com.google.firebase.database.Transaction.abort()
                            val format = java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale("id", "ID"))
                            format.timeZone = java.util.TimeZone.getTimeZone("Asia/Jakarta")
                            format.isLenient = false
                            val berangkat = try { format.parse("$tanggal $jam")?.time } catch (e: Exception) { null }
                                ?: return com.google.firebase.database.Transaction.abort()
                            if (berangkat - sekarang < 20 * 60 * 1000L) return com.google.firebase.database.Transaction.abort()
                            keterangan = "Tiket lunas dibatalkan — simulasi"
                        }
                        else -> return com.google.firebase.database.Transaction.abort()
                    }
                    data.child("status").value = "dibatalkan"
                    data.child("status_riwayat").value = keterangan
                    return com.google.firebase.database.Transaction.success(data)
                }
                override fun onComplete(error: com.google.firebase.database.DatabaseError?, committed: Boolean, snapshot: com.google.firebase.database.DataSnapshot?) {
                    when {
                        error != null -> selesai(false, "Pembatalan belum tersimpan. Periksa koneksi internet.")
                        !committed -> selesai(false, "Pesanan tidak aktif, sudah dibatalkan, atau melewati batas pembatalan.")
                        else -> selesai(true, "Pesanan simulasi berhasil dibatalkan.")
                    }
                }
            }, false)
    }
    // Gate hanya simulasi. Transaksi mencegah urutan status dilompati.
    fun ubahGateSimulasi(idPesanan: String, nomor: Int, target: Int, selesai: (Boolean, String) -> Unit) {
        val uid = uidPengguna()
        if (uid == null || idPesanan.isBlank() || nomor !in 1..6 || target !in 1..2) {
            selesai(false, "Data akun, tiket, atau penumpang tidak tersedia.")
            return
        }
        FirebaseDatabase.getInstance().getReference("users")
            .child(uid).child("pesanan").child(idPesanan)
            .runTransaction(object : com.google.firebase.database.Transaction.Handler {
                override fun doTransaction(data: com.google.firebase.database.MutableData): com.google.firebase.database.Transaction.Result {
                    val status = data.child("status").getValue(String::class.java)
                    val jumlah = data.child("jumlah_penumpang").getValue(Long::class.java)?.toInt() ?: 0
                    if (status != "lunas" || jumlah !in 1..6 || nomor > jumlah) return com.google.firebase.database.Transaction.abort()
                    val gate = data.child("gate").child("p$nomor")
                    val sekarang = gate.getValue(Long::class.java)?.toInt() ?: 0
                    if (sekarang != target - 1) return com.google.firebase.database.Transaction.abort()
                    val berangkat = waktuTibaEpoch(
                        data.child("tanggal").getValue(String::class.java),
                        data.child("waktu_berangkat").getValue(String::class.java), 1
                    )?.minus(60_000L) ?: return com.google.firebase.database.Transaction.abort()
                    val durasi = data.child("durasi_menit").getValue(Long::class.java)?.toInt() ?: 0
                    val tiba = waktuTibaEpoch(data.child("tanggal").getValue(String::class.java),
                        data.child("waktu_berangkat").getValue(String::class.java), durasi)
                        ?: return com.google.firebase.database.Transaction.abort()
                    val kini = System.currentTimeMillis()
                    if (target == 1 && (kini < berangkat - 30 * 60_000L || kini >= berangkat)) return com.google.firebase.database.Transaction.abort()
                    if (target == 2 && kini < tiba) return com.google.firebase.database.Transaction.abort()
                    gate.value = target
                    var semuaKeluar = true
                    for (i in 1..jumlah) {
                        val nilai = data.child("gate").child("p$i").getValue(Long::class.java)?.toInt() ?: 0
                        if (nilai != 2 && !(nilai == 0 && kini >= berangkat)) semuaKeluar = false
                    }
                    if (semuaKeluar) {
                        data.child("status").value = "selesai"
                        data.child("status_riwayat").value = "Perjalanan selesai — gate out simulasi"
                    }
                    return com.google.firebase.database.Transaction.success(data)
                }
                override fun onComplete(error: com.google.firebase.database.DatabaseError?, committed: Boolean, snapshot: com.google.firebase.database.DataSnapshot?) {
                    when {
                        error != null -> selesai(false, "Status gate belum tersimpan. Periksa koneksi internet.")
                        !committed -> selesai(false, "Status tiket atau gate sudah berubah. Buka kembali tiket dari Kotak Masuk.")
                        else -> {
                            val jumlah = snapshot?.child("jumlah_penumpang")?.getValue(Long::class.java)?.toInt() ?: 0
                            if (jumlah in 1..6) {
                                for (i in 1..jumlah) {
                                    val statusGate = snapshot?.child("gate")?.child("p$i")
                                        ?.getValue(Long::class.java)?.toInt() ?: 0
                                    GerbangSementara.pulihkanStatus(uid, idPesanan, i, statusGate)
                                }
                            }
                            val semuaSelesai = snapshot?.child("status")?.getValue(String::class.java) == "selesai"
                            val pesan = when {
                                semuaSelesai -> "Semua penumpang sudah gate out. Tiket masuk ke Riwayat."
                                target == 1 -> "Gate in simulasi berhasil."
                                else -> "Gate out simulasi berhasil."
                            }
                            selesai(true, pesan)
                        }
                    }
                }
            }, false)
    }
    private fun uidPengguna(): String? {
        return FirebaseAuth.getInstance()
            .currentUser?.uid
    }

    /*
     * Menyimpan atau memperbarui data satu pesanan.
     *
     * Gunakan hanya untuk data simulasi NexRail.
     * Jangan memasukkan NIK ke dalam data pesanan.
     */
    fun simpan(
        idPesanan: String,
        data: Map<String, Any>,
        selesai: (Boolean, String?) -> Unit
    ) {
        val uid = uidPengguna()

        if (uid == null) {
            selesai(false, "Silakan masuk kembali.")
            return
        }

        if (idPesanan.isBlank()) {
            selesai(false, "ID pesanan tidak tersedia.")
            return
        }

        val ref = FirebaseDatabase.getInstance()
            .getReference("users").child(uid).child("pesanan").child(idPesanan)
        ref.runTransaction(object : com.google.firebase.database.Transaction.Handler {
            override fun doTransaction(current: com.google.firebase.database.MutableData): com.google.firebase.database.Transaction.Result {
                if (current.value == null) {
                    current.value = data
                    return com.google.firebase.database.Transaction.success(current)
                }
                // Jangan menimpa pesanan yang sudah dibuat atau statusnya berubah.
                return com.google.firebase.database.Transaction.abort()
            }
            override fun onComplete(
                error: com.google.firebase.database.DatabaseError?,
                committed: Boolean,
                snapshot: com.google.firebase.database.DataSnapshot?
            ) {
                if (error != null) {
                    selesai(false, "Pesanan belum dapat disimpan. Periksa koneksi internet.")
                } else if (committed) {
                    // Membantu admin menemukan pesanan, termasuk dari sesi lama.
                    // Pesanan sudah tersimpan; kegagalan indeks tidak membatalkannya.
                    FirebaseDatabase.getInstance().getReference("indeks_pengguna")
                        .child(uid).setValue(true)
                        .addOnFailureListener { kesalahan ->
                            android.util.Log.w("NexRail", "Indeks pengguna belum tersimpan", kesalahan)
                        }
                    selesai(true, null)
                } else {
                    selesai(false, "Pesanan sudah ada atau statusnya berubah. Buka dari Kotak Masuk.")
                }
            }
        }, false)
    }

    /*
     * Membaca semua pesanan milik akun yang sedang masuk.
     */
    fun ambilSemua(
        selesai: (List<Map<String, Any?>>?, String?) -> Unit
    ) {
        val uid = uidPengguna()

        if (uid == null) {
            selesai(null, "Silakan masuk kembali.")
            return
        }

        FirebaseDatabase.getInstance()
            .getReference("users")
            .child(uid)
            .child("pesanan")
            .get()
            .addOnSuccessListener { hasil ->

                val daftar =
                    mutableListOf<Map<String, Any?>>()

                for (pesanan in hasil.children) {
                    val id = pesanan.key ?: continue

                    val data =
                        mutableMapOf<String, Any?>(
                            "id_pesanan" to id
                        )

                    for (kolom in pesanan.children) {
                        val namaKolom = kolom.key ?: continue
                        data[namaKolom] = kolom.value
                    }

                    daftar.add(data)
                }

                selesai(daftar, null)
            }
            .addOnFailureListener {
                selesai(
                    null,
                    "Daftar pesanan belum dapat dimuat. " +
                            "Periksa koneksi internet."
                )
            }
    }
}
