package com.example.nexrail

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.MutableData
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.Transaction
import java.text.SimpleDateFormat
import java.util.Locale

/** Dasar penguncian kursi SIMULASI per segmen rute. Belum dipanggil dari layar. */
object KursiBersamaFirebase {
    private val db get() = FirebaseDatabase.getInstance()
    private val stasiun = listOf("Jakarta", "Padalarang", "Surabaya", "Denpasar")

    fun segmen(asal: String, tujuan: String): List<Int> {
        val a = stasiun.indexOf(asal)
        val b = stasiun.indexOf(tujuan)
        if (a < 0 || b < 0 || a == b) return emptyList()
        return (minOf(a, b) until maxOf(a, b)).toList()
    }

    private fun tanggalAman(tanggal: String): String? {
        if (!tanggal.matches(Regex("[0-9]{2}/[0-9]{2}/[0-9]{4}"))) return null
        val format = SimpleDateFormat("dd/MM/yyyy", Locale.US).apply { isLenient = false }
        val nilai = try { format.parse(tanggal) } catch (_: Exception) { null } ?: return null
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(nilai)
    }

    private fun slot(tanggal: String, kereta: String, kursi: String, segmen: Int) =
        db.getReference("kursi_bersama").child(tanggal).child(kereta)
            .child(kursi).child("s$segmen")

    /**
     * Mengajukan semua slot secara berurutan. Slot yang gagal dibersihkan kembali.
     * Kunci yang tertinggal karena aplikasi tertutup dianggap kedaluwarsa setelah batas.
     * Ini belum menangani pembayaran atau pembatalan dan belum boleh dipakai di layar.
     */
    fun ajukan(
        tanggal: String,
        kereta: String,
        asal: String,
        tujuan: String,
        kursi: List<String>,
        idPesanan: String,
        batasEpoch: Long,
        selesai: (Boolean, String) -> Unit
    ) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        val tgl = tanggalAman(tanggal)
        val bagian = segmen(asal, tujuan)
        if (uid == null || tgl == null || !kereta.matches(Regex("NR-[0-9]{3}")) ||
            bagian.isEmpty() || kursi.isEmpty() || kursi.size > 6 ||
            kursi.distinct().size != kursi.size ||
            kursi.any { !it.matches(Regex("G[1-8]-[1-6][A-E]")) } ||
            !idPesanan.matches(Regex("[A-Za-z0-9_-]{1,128}")) ||
            batasEpoch <= System.currentTimeMillis()) {
            selesai(false, "Data kursi atau sesi tidak valid.")
            return
        }
        val targets = kursi.sorted().flatMap { k -> bagian.map { k to it } }
        val diperoleh = mutableListOf<Pair<String, Int>>()

        fun bersihkan(posisi: Int, pesan: String) {
            if (posisi >= diperoleh.size) {
                selesai(false, pesan)
                return
            }
            val (k, g) = diperoleh[posisi]
            slot(tgl, kereta, k, g).runTransaction(object : Transaction.Handler {
                override fun doTransaction(data: MutableData): Transaction.Result {
                    if (data.child("uid").getValue(String::class.java) == uid &&
                        data.child("pesanan").getValue(String::class.java) == idPesanan &&
                        data.child("lunas").getValue(Boolean::class.java) != true) {
                        data.value = null
                    }
                    return Transaction.success(data)
                }
                override fun onComplete(error: DatabaseError?, committed: Boolean, snapshot: DataSnapshot?) {
                    bersihkan(posisi + 1, pesan)
                }
            }, false)
        }

        fun proses(posisi: Int) {
            if (posisi == targets.size) {
                selesai(true, "Kursi sementara diajukan.")
                return
            }
            if (FirebaseAuth.getInstance().currentUser?.uid != uid || System.currentTimeMillis() >= batasEpoch) {
                bersihkan(0, "Sesi berubah atau waktu pemesanan habis.")
                return
            }
            val (k, g) = targets[posisi]
            slot(tgl, kereta, k, g).runTransaction(object : Transaction.Handler {
                override fun doTransaction(data: MutableData): Transaction.Result {
                    val ada = data.value != null
                    val pemilik = data.child("uid").getValue(String::class.java)
                    val idLama = data.child("pesanan").getValue(String::class.java)
                    val lunas = data.child("lunas").getValue(Boolean::class.java) == true
                    val batasLama = data.child("batas").getValue(Long::class.java) ?: 0L
                    val milikSendiri = pemilik == uid && idLama == idPesanan
                    if (ada && !milikSendiri && (lunas || batasLama > System.currentTimeMillis())) {
                        return Transaction.abort()
                    }
                    if (milikSendiri && lunas) return Transaction.abort()
                    data.value = mapOf("uid" to uid, "pesanan" to idPesanan, "batas" to batasEpoch, "lunas" to false)
                    return Transaction.success(data)
                }
                override fun onComplete(error: DatabaseError?, committed: Boolean, snapshot: DataSnapshot?) {
                    if (error != null || !committed) {
                        bersihkan(0, if (error != null) "Kursi belum dapat ditahan. Mungkin sudah diambil, waktu habis, atau koneksi bermasalah." else "Kursi sudah dipilih pengguna lain. Pilih kursi lain.")
                    } else {
                        diperoleh.add(k to g)
                        proses(posisi + 1)
                    }
                }
            }, false)
        }
        proses(0)
    }
    /** Membaca daftar kursi bersama yang bertumpuk dengan rute yang dipilih. */
    fun bacaTerpakai(
        tanggal: String,
        kereta: String,
        asal: String,
        tujuan: String,
        selesai: (Set<String>?, String?) -> Unit
    ) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        val tgl = tanggalAman(tanggal)
        val bagian = segmen(asal, tujuan)
        if (uid == null || tgl == null || bagian.isEmpty() ||
            !kereta.matches(Regex("NR-[0-9]{3}"))) {
            selesai(null, "Data perjalanan atau sesi tidak valid.")
            return
        }
        db.getReference("kursi_bersama").child(tgl).child(kereta).get()
            .addOnSuccessListener { snapshot ->
                if (FirebaseAuth.getInstance().currentUser?.uid != uid) {
                    selesai(null, "Sesi akun berubah. Silakan masuk kembali.")
                } else {
                    val terpakai = mutableSetOf<String>()
                    val sekarang = System.currentTimeMillis()
                    for (kursi in snapshot.children) {
                        val kode = kursi.key ?: continue
                        if (!kode.matches(Regex("G[1-8]-[1-6][A-E]"))) continue
                        val digunakan = bagian.any { g ->
                            val data = kursi.child("s$g")
                            val lunas = data.child("lunas").getValue(Boolean::class.java) == true
                            val batas = data.child("batas").getValue(Long::class.java) ?: 0L
                            data.exists() && (lunas || batas > sekarang)
                        }
                        if (digunakan) terpakai.add(kode)
                    }
                    selesai(terpakai, null)
                }
            }
            .addOnFailureListener {
                selesai(null, "Kursi bersama belum dapat dimuat. Periksa koneksi dan Rules.")
            }
    }


    private fun epochBerangkat(tanggal: String, jam: String): Long? {
        return try {
            val format = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US).apply {
                isLenient = false
                timeZone = java.util.TimeZone.getTimeZone("Asia/Jakarta")
            }
            format.parse("$tanggal $jam")?.time
        } catch (_: Exception) { null }
    }

    private fun jalurSlot(tgl: String, kereta: String, kursi: String, bagian: Int): String =
        "kursi_bersama/$tgl/$kereta/$kursi/s$bagian"

    /** Menahan kursi lalu membuat pesanan serta pencatat transaksi secara atomik. */
    fun buatPesanan(
        tanggal: String, kereta: String, asal: String, tujuan: String,
        kursi: List<String>, id: String, data: Map<String, Any>, selesai: (Boolean, String) -> Unit
    ) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        val tgl = tanggalAman(tanggal)
        val jam = data["waktu_berangkat"] as? String ?: ""
        val berangkat = epochBerangkat(tanggal, jam)
        val batas = (data["batas_bayar_epoch"] as? Number)?.toLong()
        if (uid == null || tgl == null || berangkat == null || batas == null ||
            berangkat <= System.currentTimeMillis() || batas <= System.currentTimeMillis()) {
            selesai(false, "Waktu perjalanan atau sesi akun tidak valid.")
            return
        }
        if (berangkat <= System.currentTimeMillis() + 10 * 60_000L) {
            selesai(false, "Pemesanan ditutup 10 menit sebelum keberangkatan. Pilih jadwal lain.")
            return
        }
        ajukan(tanggal, kereta, asal, tujuan, kursi, id, batas) { berhasil, pesan ->
            if (!berhasil) {
                selesai(false, pesan)
            } else {
                val pesanan = data.toMutableMap()
                pesanan["versi_kursi_bersama"] = 1
                // Metadata ini membantu rules mencocokkan seluruh kursi dan segmen pesanan.
                val bagian = segmen(asal, tujuan)
                val gerbang = mapOf(
                    "status" to "held",
                    "batas" to batas,
                    "berangkat" to berangkat,
                    "tanggal_kunci" to tgl,
                    "hari" to tanggal.substring(0, 2),
                    "bulan" to tanggal.substring(3, 5),
                    "tahun" to tanggal.substring(6, 10),
                    "kereta" to kereta,
                    "s0" to (0 in bagian),
                    "s1" to (1 in bagian),
                    "s2" to (2 in bagian)
                )
                val perubahan = mutableMapOf<String, Any?>(
                    "users/$uid/pesanan/$id" to pesanan,
                    "transaksi_kursi/$uid/$id" to gerbang
                )
                db.reference.updateChildren(perubahan)
                    .addOnSuccessListener {
                        db.getReference("indeks_pengguna").child(uid).setValue(true)
                        selesai(true, "Pesanan dan kursi berhasil ditahan.")
                    }
                    .addOnFailureListener {
                        selesai(false, "Pesanan belum dapat dipastikan. Periksa Kotak Masuk. Kursi sementara akan dilepas setelah batas waktu.")
                    }
            }
        }
    }

    /** Pemeriksaan awal sebelum pembayaran simulasi dikirim ke database. */
    fun bayarPesanan(
        tanggal: String, kereta: String, asal: String, tujuan: String,
        kursi: List<String>, id: String, metode: String, bank: String,
        selesai: (Boolean, String) -> Unit
    ) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        val tgl = tanggalAman(tanggal)
        val bagian = segmen(asal, tujuan)
        val metodeValid = (metode == "Virtual Account" && bank in listOf("BCA", "BSI", "Mandiri")) ||
            (metode == "QRIS" && bank.isBlank())
        if (uid == null || tgl == null || bagian.isEmpty() || kursi.isEmpty() || kursi.size > 6 ||
            kursi.distinct().size != kursi.size || !metodeValid ||
            !kereta.matches(Regex("NR-[0-9]{3}")) ||
            !id.matches(Regex("[A-Za-z0-9_-]{1,128}")) ||
            kursi.any { !it.matches(Regex("G[1-8]-[1-6][A-E]")) }) {
            selesai(false, "Data pembayaran atau kursi tidak valid.")
            return
        }
        db.getReference("users").child(uid).child("pesanan").child(id).get()
            .addOnSuccessListener pesanan@{ data ->
                if (FirebaseAuth.getInstance().currentUser?.uid != uid) {
                    selesai(false, "Sesi akun berubah. Silakan masuk kembali.")
                    return@pesanan
                }
                val batas = data.child("batas_bayar_epoch").getValue(Long::class.java) ?: 0L
                val kursiTersimpan = data.child("kursi_dipilih").children.mapNotNull { it.getValue(String::class.java) }
                if (data.child("status").getValue(String::class.java) != "dalam_proses" ||
                    data.child("versi_kursi_bersama").getValue(Long::class.java) != 1L ||
                    batas <= System.currentTimeMillis() ||
                    data.child("tanggal").getValue(String::class.java) != tanggal ||
                    data.child("nomor_kereta").getValue(String::class.java) != kereta ||
                    data.child("asal").getValue(String::class.java) != asal ||
                    data.child("tujuan").getValue(String::class.java) != tujuan || kursiTersimpan != kursi) {
                    selesai(false, "Pesanan tidak aktif, sudah berubah, atau waktu pembayaran habis. Periksa Kotak Masuk.")
                    return@pesanan
                }
                db.getReference("kursi_bersama").child(tgl).child(kereta).get()
                    .addOnSuccessListener kursi@{ snapshot ->
                        if (FirebaseAuth.getInstance().currentUser?.uid != uid || batas <= System.currentTimeMillis()) {
                            selesai(false, "Sesi berubah atau waktu pembayaran sudah habis.")
                            return@kursi
                        }
                        for (k in kursi) for (g in bagian) {
                            val slot = snapshot.child(k).child("s$g")
                            val pemilik = slot.child("uid").getValue(String::class.java)
                            val pemesanan = slot.child("pesanan").getValue(String::class.java)
                            val batasSlot = slot.child("batas").getValue(Long::class.java) ?: 0L
                            if (pemilik != uid || pemesanan != id || batasSlot <= System.currentTimeMillis() ||
                                slot.child("lunas").getValue(Boolean::class.java) == true) {
                                selesai(false, "Kursi tidak lagi ditahan untuk pesanan ini. Silakan pilih kembali.")
                                return@kursi
                            }
                        }
                        val perubahan = mutableMapOf<String, Any?>(
                            "transaksi_kursi/$uid/$id/status" to "paid",
                            "users/$uid/pesanan/$id/status" to "lunas",
                            "users/$uid/pesanan/$id/dibayar_epoch" to com.google.firebase.database.ServerValue.TIMESTAMP,
                            "users/$uid/pesanan/$id/metode_pembayaran" to metode,
                            "users/$uid/pesanan/$id/bank_pembayaran" to bank
                        )
                        for (k in kursi) for (g in bagian) {
                            perubahan[jalurSlot(tgl, kereta, k, g) + "/lunas"] = true
                        }
                        db.reference.updateChildren(perubahan)
                            .addOnSuccessListener { selesai(true, "Pembayaran simulasi berhasil.") }
                            .addOnFailureListener { selesai(false, "Pembayaran tidak dapat dipastikan. Periksa Kotak Masuk dan status kursi.") }
                    }
                    .addOnFailureListener { selesai(false, "Kursi belum dapat diperiksa. Periksa koneksi internet.") }
            }
            .addOnFailureListener { selesai(false, "Pesanan belum dapat diperiksa. Periksa koneksi internet.") }
    }

    /** Mengubah status pesanan dan melepaskan semua slot dalam satu pembaruan. */
    fun batalkanPesanan(id: String, selesai: (Boolean, String) -> Unit) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null || !id.matches(Regex("[A-Za-z0-9_-]{1,128}"))) {
            selesai(false, "Sesi akun atau pesanan tidak valid.")
            return
        }
        db.getReference("users").child(uid).child("pesanan").child(id).get()
            .addOnSuccessListener { data ->
                if (FirebaseAuth.getInstance().currentUser?.uid != uid) {
                    selesai(false, "Sesi akun berubah.")
                    return@addOnSuccessListener
                }
                val versi = data.child("versi_kursi_bersama").getValue(Long::class.java) ?: 0L
                if (versi != 1L) {
                    selesai(false, "Pesanan lama belum memakai kursi bersama.")
                    return@addOnSuccessListener
                }
                val tanggal = data.child("tanggal").getValue(String::class.java).orEmpty()
                val kereta = data.child("nomor_kereta").getValue(String::class.java).orEmpty()
                val asal = data.child("asal").getValue(String::class.java).orEmpty()
                val tujuan = data.child("tujuan").getValue(String::class.java).orEmpty()
                val kursi = data.child("kursi_dipilih").children.mapNotNull { it.getValue(String::class.java) }
                // Pemeriksaan awal untuk pembatalan simulasi di aplikasi.
                val statusPesanan = data.child("status").getValue(String::class.java)
                val sekarang = System.currentTimeMillis()
                when (statusPesanan) {
                    "dalam_proses" -> {
                        val batas = data.child("batas_bayar_epoch").getValue(Long::class.java) ?: 0L
                        if (batas <= sekarang) {
                            selesai(false, "Waktu pembayaran sudah habis. Pesanan ada di Riwayat.")
                            return@addOnSuccessListener
                        }
                    }
                    "lunas" -> {
                        val jam = data.child("waktu_berangkat").getValue(String::class.java).orEmpty()
                        val berangkat = epochBerangkat(tanggal, jam)
                        if (berangkat == null) {
                            selesai(false, "Tanggal atau waktu keberangkatan tidak valid.")
                            return@addOnSuccessListener
                        }
                        if (berangkat - sekarang < 20 * 60 * 1000L) {
                            selesai(false, "Pembatalan paling lambat 20 menit sebelum keberangkatan.")
                            return@addOnSuccessListener
                        }
                        if (data.child("gate").children.any { (it.getValue(Long::class.java) ?: 0L) > 0L }) {
                            selesai(false, "Tiket yang sudah digunakan untuk gate in tidak dapat dibatalkan.")
                            return@addOnSuccessListener
                        }
                    }
                    else -> {
                        selesai(false, "Pesanan tidak aktif atau sudah diproses.")
                        return@addOnSuccessListener
                    }
                }
                val tgl = tanggalAman(tanggal)
                val bagian = segmen(asal, tujuan)
                if (tgl == null || bagian.isEmpty() || kursi.isEmpty() ||
                    !kereta.matches(Regex("NR-[0-9]{3}")) ||
                    kursi.any { !it.matches(Regex("G[1-8]-[1-6][A-E]")) }) {
                    selesai(false, "Data pesanan tidak lengkap.")
                    return@addOnSuccessListener
                }
                val perubahan = mutableMapOf<String, Any?>(
                    "transaksi_kursi/$uid/$id/status" to "cancelled",
                    "users/$uid/pesanan/$id/status" to "dibatalkan",
                    "users/$uid/pesanan/$id/status_riwayat" to "Pesanan dibatalkan — simulasi"
                )
                db.reference.updateChildren(perubahan)
                    .addOnSuccessListener {
                        lepaskanSetelahBatal(tgl, kereta, kursi, bagian, uid, id) { bersih ->
                            selesai(true, if (bersih) "Pesanan dibatalkan dan kursi dilepas." else "Pesanan dibatalkan. Buka Kotak Masuk lagi saat tersambung untuk memperbarui kursi.")
                        }
                    }
                    .addOnFailureListener { selesai(false, "Pembatalan belum berhasil. Periksa status dan batas waktunya.") }
            }
            .addOnFailureListener { selesai(false, "Pesanan belum dapat dimuat. Periksa koneksi internet.") }
    }


    private fun lepaskanSetelahBatal(
        tgl: String, kereta: String, kursi: List<String>, bagian: List<Int>,
        uid: String, id: String, selesai: (Boolean) -> Unit
    ) {
        val target = kursi.sorted().flatMap { k -> bagian.map { k to it } }
        var gagal = false
        fun proses(posisi: Int) {
            if (posisi >= target.size) {
                selesai(!gagal)
                return
            }
            val (k, g) = target[posisi]
            val ref = slot(tgl, kereta, k, g)
            // Muat dulu: transaksi dapat menerima null jika cache belum berisi data.
            ref.get().addOnSuccessListener { awal ->
                if (!awal.exists() || awal.child("uid").getValue(String::class.java) != uid ||
                    awal.child("pesanan").getValue(String::class.java) != id) {
                    proses(posisi + 1)
                } else {
                    ref.runTransaction(object : Transaction.Handler {
                        override fun doTransaction(data: MutableData): Transaction.Result {
                            if (data.child("uid").getValue(String::class.java) != uid ||
                                data.child("pesanan").getValue(String::class.java) != id) return Transaction.abort()
                            data.value = null
                            return Transaction.success(data)
                        }
                        override fun onComplete(error: DatabaseError?, committed: Boolean, snapshot: DataSnapshot?) {
                            if (error != null || !committed) gagal = true
                            proses(posisi + 1)
                        }
                    }, false)
                }
            }.addOnFailureListener {
                gagal = true
                proses(posisi + 1)
            }
        }
        proses(0)
    }

    /** Mengulangi pelepasan jika aplikasi tertutup setelah pembatalan tersimpan. */
    fun pulihkanKursiBatal(id: String) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        if (!id.matches(Regex("[A-Za-z0-9_-]{1,128}"))) return
        db.getReference("users").child(uid).child("pesanan").child(id).get()
            .addOnSuccessListener { data ->
                if (FirebaseAuth.getInstance().currentUser?.uid != uid ||
                    data.child("status").getValue(String::class.java) != "dibatalkan" ||
                    data.child("versi_kursi_bersama").getValue(Long::class.java) != 1L) return@addOnSuccessListener
                val tgl = tanggalAman(data.child("tanggal").getValue(String::class.java).orEmpty()) ?: return@addOnSuccessListener
                val kereta = data.child("nomor_kereta").getValue(String::class.java).orEmpty()
                val asal = data.child("asal").getValue(String::class.java).orEmpty()
                val tujuan = data.child("tujuan").getValue(String::class.java).orEmpty()
                val kursi = data.child("kursi_dipilih").children.mapNotNull { it.getValue(String::class.java) }
                val bagian = segmen(asal, tujuan)
                if (!kereta.matches(Regex("NR-[0-9]{3}")) || bagian.isEmpty() ||
                    kursi.isEmpty() || kursi.any { !it.matches(Regex("G[1-8]-[1-6][A-E]")) }) return@addOnSuccessListener
                lepaskanSetelahBatal(tgl, kereta, kursi, bagian, uid, id) { }
            }
    }

}
