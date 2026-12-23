package com.example.nexrail

import android.os.Bundle
import android.os.SystemClock
import com.google.firebase.auth.FirebaseAuth
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

object TiketSementara {

    // Batas pembayaran simulasi VA dan QRIS: 3 menit sejak pesanan dibuat.
    private const val BATAS_BAYAR = 3 * 60 * 1000L

    // Tiket lunas dapat dibatalkan sampai 20 menit
    // sebelum keberangkatan.
    private const val BATAS_BATAL = 20 * 60 * 1000L

    private val pesananProses =
        mutableMapOf<String, MutableList<Bundle>>()

    private val tiketLunas =
        mutableMapOf<String, MutableList<Bundle>>()

    private val riwayat =
        mutableMapOf<String, MutableList<Bundle>>()

    private val pesananDitutup =
        mutableMapOf<String, MutableSet<String>>()

    // Pesanan yang sudah dikirim ke Firebase sebagai "selesai otomatis".
    private val sudahDisinkron = mutableSetOf<String>()

    fun buatProses(
        uid: String,
        data: Bundle
    ): Bundle {
        perbaruiPesananKedaluwarsa(uid)

        val salinan = Bundle(data)

        // Simpan hanya bentuk tersamar untuk ringkasan dan e-ticket.
        val nikAsli = salinan.getStringArrayList("nik_penumpang")
        if (nikAsli != null) {
            val identitas = nikAsli.map { nik ->
                if (nik.length == 16 && nik.all { it in '0'..'9' }) {
                    nik.take(4) + "********" + nik.takeLast(4)
                } else {
                    "Tidak tersedia"
                }
            }
            salinan.putStringArrayList("identitas_tersamarkan", ArrayList(identitas))
        }
        salinan.remove("nik_penumpang")

        var idPesanan =
            salinan.getString("id_pesanan")

        if (idPesanan.isNullOrBlank()) {
            idPesanan = UUID.randomUUID().toString()

            salinan.putString(
                "id_pesanan",
                idPesanan
            )
        }

        val daftar = pesananProses.getOrPut(uid) {
            mutableListOf()
        }

        val pesananLama = daftar.find { pesanan ->
            pesanan.getString("id_pesanan") == idPesanan
        }

        if (pesananLama != null) {
            return Bundle(pesananLama)
        }

        val sudahLunas = tiketLunas[uid]?.any { tiket ->
            tiket.getString("id_pesanan") == idPesanan
        } ?: false

        val sudahDitutup =
            pesananDitutup[uid]?.contains(idPesanan)
                ?: false

        if (sudahLunas || sudahDitutup) {
            return salinan
        }

        val batasWaktu =
            SystemClock.elapsedRealtime() + BATAS_BAYAR

        salinan.putLong(
            "batas_bayar",
            batasWaktu
        )

        daftar.add(Bundle(salinan))

        return Bundle(salinan)
    }

    fun sisaWaktu(
        uid: String,
        idPesanan: String
    ): Long {
        val pesanan = pesananProses[uid]?.find { data ->
            data.getString("id_pesanan") == idPesanan
        } ?: return 0L

        val batasWaktu = pesanan.getLong(
            "batas_bayar",
            0L
        )

        return (
                batasWaktu - SystemClock.elapsedRealtime()
                ).coerceAtLeast(0L)
    }

    // Jangan memperpanjang batas saat membuka kembali pesanan yang sudah tersimpan.
    fun sinkronkanBatasPembayaran(uid: String, idPesanan: String, batasEpoch: Long): Long {
        val pesanan = pesananProses[uid]?.find { it.getString("id_pesanan") == idPesanan } ?: return 0L
        val sekarangLokal = SystemClock.elapsedRealtime()
        val sisaLokal = (pesanan.getLong("batas_bayar", 0L) - sekarangLokal).coerceAtLeast(0L)
        val sisaTersimpan = (batasEpoch - System.currentTimeMillis()).coerceAtLeast(0L)
        val sisa = minOf(sisaLokal, sisaTersimpan)
        pesanan.putLong("batas_bayar", sekarangLokal + sisa)
        return sisa
    }

    // Memindahkan pesanan yang belum dibayar dan
    // sudah melewati batas waktu ke Riwayat.
    private fun perbaruiPesananKedaluwarsa(uid: String) {
        val daftar = pesananProses[uid] ?: return

        val waktuSekarang =
            SystemClock.elapsedRealtime()

        val iterator = daftar.iterator()

        while (iterator.hasNext()) {
            val pesanan = iterator.next()

            val batasWaktu = pesanan.getLong(
                "batas_bayar",
                0L
            )

            if (batasWaktu <= waktuSekarang) {
                val salinan = Bundle(pesanan)

                salinan.putString(
                    "status_riwayat",
                    "Waktu pembayaran habis — simulasi"
                )

                val idPesanan =
                    pesanan.getString("id_pesanan") ?: ""

                iterator.remove()

                if (idPesanan.isNotBlank()) {
                    tandaiDitutup(uid, idPesanan)
                }

                tambahRiwayat(uid, salinan)
            }
        }
    }

    // Membatalkan pesanan yang belum dibayar.
    fun batalkanProses(
        uid: String,
        idPesanan: String
    ): Boolean {
        perbaruiPesananKedaluwarsa(uid)

        val daftar =
            pesananProses[uid] ?: return false

        val pesanan = daftar.find { data ->
            data.getString("id_pesanan") == idPesanan
        } ?: return false

        val salinan = Bundle(pesanan)

        salinan.putString(
            "status_riwayat",
            "Dibatalkan sebelum pembayaran"
        )

        daftar.remove(pesanan)

        tandaiDitutup(uid, idPesanan)
        tambahRiwayat(uid, salinan)

        return true
    }

    // Dipanggil setelah pengguna menekan Bayar Simulasi.
    fun simpan(
        uid: String,
        data: Bundle
    ): Boolean {
        perbaruiPesananKedaluwarsa(uid)

        val idPesanan =
            data.getString("id_pesanan") ?: return false

        if (sisaWaktu(uid, idPesanan) <= 0L) {
            return false
        }

        val salinan = Bundle(data)
        salinan.remove("nik_penumpang")

        val daftarLunas = tiketLunas.getOrPut(uid) {
            mutableListOf()
        }

        val sudahLunas = daftarLunas.any { tiket ->
            tiket.getString("id_pesanan") == idPesanan
        }

        if (sudahLunas) {
            return false
        }

        pesananProses[uid]?.removeAll { pesanan ->
            pesanan.getString("id_pesanan") == idPesanan
        }

        daftarLunas.add(salinan)

        return true
    }

    // Sinkronkan sesi setelah Firebase mengonfirmasi pembayaran simulasi.
    fun catatLunasFirebase(uid: String, data: Bundle) {
        val id = data.getString("id_pesanan") ?: return
        val salinan = Bundle(data)
        salinan.remove("nik_penumpang")
        pesananProses[uid]?.removeAll { it.getString("id_pesanan") == id }
        riwayat[uid]?.removeAll {
            it.getString("id_pesanan") == id &&
                    (it.getString("status_riwayat") ?: "").startsWith("Waktu pembayaran habis")
        }
        pesananDitutup[uid]?.remove(id)
        val lunas = tiketLunas.getOrPut(uid) { mutableListOf() }
        lunas.removeAll { it.getString("id_pesanan") == id }
        lunas.add(salinan)
    }
    // Membatalkan tiket lunas simulasi.
    fun batalkanTiketLunas(
        uid: String,
        idPesanan: String
    ): String {
        pindahkanPerjalananSelesai(uid)

        val daftar = tiketLunas[uid]
            ?: return "Tiket tidak ditemukan."

        val tiket = daftar.find { data ->
            data.getString("id_pesanan") == idPesanan
        } ?: return "Tiket tidak ditemukan atau perjalanan sudah selesai."

        val waktuBerangkat = ambilWaktuBerangkat(tiket)
            ?: return "Tanggal atau waktu tiket tidak valid."

        val sisaSebelumBerangkat =
            waktuBerangkat - System.currentTimeMillis()

        if (sisaSebelumBerangkat < BATAS_BATAL) {
            return "Pembatalan hanya bisa dilakukan paling lambat 20 menit sebelum keberangkatan."
        }

        val salinan = Bundle(tiket)

        salinan.putString(
            "status_riwayat",
            "Tiket lunas dibatalkan — simulasi"
        )

        daftar.remove(tiket)

        tandaiDitutup(uid, idPesanan)
        tambahRiwayat(uid, salinan)

        return "Tiket simulasi berhasil dibatalkan."
    }

    private fun ambilWaktuBerangkat(
        data: Bundle
    ): Long? {
        val tanggal =
            data.getString("tanggal") ?: return null

        // Waktu keberangkatan pada data tiket disimpan
        // dalam WIB.
        val waktuWib =
            data.getString("waktu_berangkat") ?: return null

        val format = SimpleDateFormat(
            "dd/MM/yyyy HH:mm",
            Locale("id", "ID")
        )

        format.timeZone =
            TimeZone.getTimeZone("Asia/Jakarta")

        format.isLenient = false

        return try {
            format.parse("$tanggal $waktuWib")?.time
        } catch (e: Exception) {
            null
        }
    }

    private fun ambilWaktuTiba(data: Bundle): Long? {
        return PesananFirebase.waktuTibaEpoch(
            data.getString("tanggal"),
            data.getString("waktu_berangkat"),
            data.getInt("durasi_menit", 0)
        )
    }

    // Semua penumpang tidak gate in: tampilkan di Riwayat sejak keberangkatan.
    // Jika ada yang naik, pesanan tetap aktif hingga tiba atau semua gate out.
    private fun pindahkanPerjalananSelesai(uid: String) {
        val daftar = tiketLunas[uid] ?: return
        val iterator = daftar.iterator()
        while (iterator.hasNext()) {
            val tiket = iterator.next()
            val idPesanan = tiket.getString("id_pesanan").orEmpty()
            val jumlahPenumpang = tiket.getInt("jumlah_penumpang", 0)
            val gate = if (idPesanan.isNotBlank() && jumlahPenumpang in 1..6)
                (1..jumlahPenumpang).map { GerbangSementara.ambilStatus(uid, idPesanan, it) }
            else emptyList()
            val semuaSudahGateOut = idPesanan.isNotBlank() &&
                    jumlahPenumpang in 1..6 &&
                    (1..jumlahPenumpang).all { nomor ->
                        GerbangSementara.ambilStatus(uid, idPesanan, nomor) == 2
                    }
            val waktuTiba = ambilWaktuTiba(tiket)
            val waktuTerlewati = waktuTiba != null && waktuTiba <= System.currentTimeMillis()
            val waktuBerangkat = ambilWaktuBerangkat(tiket)
            val tidakNaik = StatusPerjalanan.tidakNaikSaatBerangkat(gate, waktuBerangkat, System.currentTimeMillis())

            val masihDiDalam = gate.any { it == 1 }
            if (semuaSudahGateOut || (waktuTerlewati && !masihDiDalam) || tidakNaik) {
                val salinan = Bundle(tiket)
                salinan.putString(
                    "status_riwayat",
                    StatusPerjalanan.keteranganSelesai(gate, waktuBerangkat != null && waktuBerangkat <= System.currentTimeMillis())
                )
                iterator.remove()
                tandaiDitutup(uid, idPesanan)
                tambahRiwayat(uid, salinan)

                // Samakan status di Firebase (sekali per pesanan dalam sesi ini).
                if (!semuaSudahGateOut && waktuTerlewati &&
                    idPesanan.isNotBlank() &&
                    FirebaseAuth.getInstance().currentUser?.uid == uid &&
                    sudahDisinkron.add("$uid|$idPesanan")
                ) {
                    PesananFirebase.selesaikanOtomatis(idPesanan) { berhasil ->
                        // Jika gagal (misalnya offline), coba lagi pada muat berikutnya.
                        if (!berhasil) sudahDisinkron.remove("$uid|$idPesanan")
                    }
                }
            }
        }
    }

    private fun tandaiDitutup(
        uid: String,
        idPesanan: String
    ) {
        val daftarDitutup =
            pesananDitutup.getOrPut(uid) {
                mutableSetOf()
            }

        daftarDitutup.add(idPesanan)
    }

    private fun tambahRiwayat(
        uid: String,
        data: Bundle
    ) {
        val daftarRiwayat =
            riwayat.getOrPut(uid) {
                mutableListOf()
            }

        daftarRiwayat.add(Bundle(data))
    }

    // Kursi yang telah lunas pada sesi aplikasi ini saja.
    // Dua rute bertabrakan bila memakai segmen rel yang sama.
    fun kursiTerpakaiSimulasi(
        tanggal: String,
        nomorKereta: String,
        asal: String,
        tujuan: String
    ): Set<String> {
        val stasiun = listOf("Jakarta", "Padalarang", "Surabaya", "Denpasar")
        val awal = stasiun.indexOf(asal)
        val akhir = stasiun.indexOf(tujuan)
        if (awal < 0 || akhir < 0 || awal == akhir) return emptySet()

        val hasil = mutableSetOf<String>()
        // Tiket selesai tetap dihitung, sedangkan tiket yang
        // dibatalkan tidak lagi menempati kursi.
        val tiketSelesai = riwayat.values.flatMap { daftar ->
            daftar.filter { tiket ->
                (tiket.getString("status_riwayat") ?: "")
                    .startsWith("Perjalanan selesai")
            }
        }
        val daftarTiket = tiketLunas.values.flatten() + tiketSelesai
        for (daftar in listOf(daftarTiket)) {
            for (tiket in daftar) {
                if (tiket.getString("tanggal") != tanggal ||
                    tiket.getString("nomor_kereta") != nomorKereta) continue
                val dari = stasiun.indexOf(tiket.getString("asal"))
                val ke = stasiun.indexOf(tiket.getString("tujuan"))
                if (dari < 0 || ke < 0 || dari == ke) continue
                val bertumpuk = maxOf(minOf(awal, akhir), minOf(dari, ke)) <
                        minOf(maxOf(awal, akhir), maxOf(dari, ke))
                if (bertumpuk) {
                    hasil.addAll(tiket.getStringArrayList("kursi_dipilih") ?: emptyList())
                }
            }
        }
        return hasil
    }
    // Mengisi ulang data sesi setelah membaca pesanan milik akun dari Firebase.
    // Pembatalan dan status gerbang masih perlu disambungkan ke Firebase.
    fun muatDariFirebase(uid: String, data: List<Map<String, Any?>>) {
        val proses = mutableListOf<Bundle>()
        val lunas = mutableListOf<Bundle>()
        // Bangun ulang riwayat dari hasil Firebase agar status lama
        // di memori tidak menutupi perubahan terbaru.
        val riwayatLokal = mutableListOf<Bundle>()
        riwayat[uid] = riwayatLokal
        val idRiwayat = riwayatLokal.mapNotNull { it.getString("id_pesanan") }.toMutableSet()
        val teks = listOf("id_pesanan", "asal", "tujuan", "tanggal", "nomor_kereta", "kelas", "waktu_berangkat", "waktu_tiba", "metode_pembayaran", "bank_pembayaran")
        val angka = listOf("durasi_menit", "jumlah_penumpang", "harga_per_orang", "versi_kursi_bersama")
        for (item in data) {
            val id = item["id_pesanan"] as? String ?: continue
            // Pulihkan status gate sebelum menentukan kategori tiket.
            val statusGate = item["gate"] as? Map<*, *>
            val jumlahGate = (item["jumlah_penumpang"] as? Number)?.toInt() ?: 0
            if (jumlahGate in 1..6) {
                for (nomor in 1..jumlahGate) {
                    val nilai = (statusGate?.get("p$nomor") as? Number)?.toInt() ?: 0
                    GerbangSementara.pulihkanStatus(uid, id, nomor, nilai)
                }
            }
            if (id in idRiwayat) continue
            val b = Bundle()
            for (key in teks) (item[key] as? String)?.let { b.putString(key, it) }
            for (key in angka) (item[key] as? Number)?.let { b.putInt(key, it.toInt()) }
            for (key in listOf("nama_penumpang", "kursi_dipilih", "identitas_tersamarkan")) {
                val isi = (item[key] as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                b.putStringArrayList(key, ArrayList(isi))
            }
            when (item["status"] as? String) {
                "dalam_proses" -> {
                    val batas = (item["batas_bayar_epoch"] as? Number)?.toLong() ?: 0L
                    val sisa = (batas - System.currentTimeMillis()).coerceAtLeast(0L)
                    if (sisa > 0L) {
                        b.putLong("batas_bayar", SystemClock.elapsedRealtime() + sisa)
                        proses.add(b)
                    } else {
                        b.putString("status_riwayat", "Waktu pembayaran habis — simulasi")
                        riwayatLokal.add(b)
                        idRiwayat.add(id)
                    }
                }
                "lunas" -> lunas.add(b)
                "selesai" -> {
                    val gate = if (jumlahGate in 1..6) (1..jumlahGate).map { GerbangSementara.ambilStatus(uid, id, it) } else emptyList()
                    val berangkat = ambilWaktuBerangkat(b)
                    val statusTersimpan = (item["status_riwayat"] as? String) ?: "Perjalanan selesai — simulasi"
                    val statusTampil = if (gate.any { it == 0 } && berangkat != null && berangkat <= System.currentTimeMillis())
                        StatusPerjalanan.keteranganSelesai(gate, true) else statusTersimpan
                    b.putString("status_riwayat", statusTampil)
                    riwayatLokal.add(b)
                    idRiwayat.add(id)
                }
                "dibatalkan" -> {
                    b.putString("status_riwayat", (item["status_riwayat"] as? String) ?: "Pesanan dibatalkan — simulasi")
                    riwayatLokal.add(b)
                    idRiwayat.add(id)
                }
            }
        }
        pesananProses[uid] = proses
        tiketLunas[uid] = lunas
        pindahkanPerjalananSelesai(uid)
    }
    fun ambilProses(uid: String): List<Bundle> {
        perbaruiPesananKedaluwarsa(uid)

        val daftar =
            pesananProses[uid] ?: return emptyList()

        return daftar.map { pesanan ->
            Bundle(pesanan)
        }
    }

    fun ambilSemua(uid: String): List<Bundle> {
        pindahkanPerjalananSelesai(uid)

        val daftar =
            tiketLunas[uid] ?: return emptyList()

        return daftar.map { tiket ->
            Bundle(tiket)
        }
    }

    fun ambilRiwayat(uid: String): List<Bundle> {
        perbaruiPesananKedaluwarsa(uid)
        pindahkanPerjalananSelesai(uid)

        val daftar =
            riwayat[uid] ?: return emptyList()

        return daftar.map { data ->
            Bundle(data)
        }
    }
}
