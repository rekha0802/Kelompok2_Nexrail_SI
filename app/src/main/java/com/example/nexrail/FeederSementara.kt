package com.example.nexrail

import android.os.Bundle
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

data class DataAksesFeeder(
    val idPesanan: String,
    val nomorPenumpang: Int,
    val tujuanFeeder: String,
    val waktuTibaFeeder: Long,
    val waktuBerangkatFeeder: Long,
    var sudahDipakai: Boolean = false
)

object FeederSementara {

    // Feeder berada di Padalarang selama 12 menit.
    private const val WAKTU_SIAP_FEEDER =
        12 * 60 * 1000L

    private val aksesPengguna =
        mutableMapOf<String, MutableList<DataAksesFeeder>>()

    /*
     * Mencari tiket lunas atau perjalanan selesai milik akun.
     * Tiket yang dibatalkan tidak diterima.
     */
    private fun cariTiket(
        uid: String,
        idPesanan: String
    ): Bundle? {

        val tiketLunas = TiketSementara
            .ambilSemua(uid)
            .firstOrNull { tiket ->
                tiket.getString("id_pesanan") == idPesanan
            }

        if (tiketLunas != null) {
            return tiketLunas
        }

        return TiketSementara
            .ambilRiwayat(uid)
            .firstOrNull { tiket ->
                val status =
                    tiket.getString("status_riwayat") ?: ""

                tiket.getString("id_pesanan") == idPesanan &&
                        status.startsWith("Perjalanan selesai")
            }
    }

    /*
     * Membaca tanggal dan jam dalam WIB menjadi milidetik.
     */
    private fun bacaWaktuWib(
        tanggal: String,
        jam: String
    ): Long? {

        val format = SimpleDateFormat(
            "dd/MM/yyyy HH:mm",
            Locale("id", "ID")
        )

        format.timeZone =
            TimeZone.getTimeZone("Asia/Jakarta")

        format.isLenient = false

        return try {
            format.parse("$tanggal $jam")?.time
        } catch (e: Exception) {
            null
        }
    }

    /*
     * Membuat satu akses untuk satu penumpang.
     *
     * tanggalFeeder contoh: 05/12/2026
     * jamBerangkat contoh: 10:12
     *
     * Semua jadwal feeder menggunakan WIB.
     */
    fun pilihJadwal(
        uid: String,
        idPesanan: String,
        nomorPenumpang: Int,
        tujuanFeeder: String,
        tanggalFeeder: String,
        jamBerangkat: String
    ): String {

        val tiket = cariTiket(
            uid,
            idPesanan
        ) ?: return "Tiket lunas simulasi tidak ditemukan."

        val tujuanNexRail =
            tiket.getString("tujuan") ?: ""

        if (
            !tujuanNexRail.equals(
                "Padalarang",
                ignoreCase = true
            )
        ) {
            return "Akses feeder hanya tersedia untuk tiket tujuan Padalarang."
        }

        val jumlahPenumpang = tiket.getInt(
            "jumlah_penumpang",
            0
        )

        if (nomorPenumpang !in 1..jumlahPenumpang) {
            return "Nomor penumpang tidak valid."
        }

        if (
            tujuanFeeder != "Cimahi" &&
            tujuanFeeder != "Bandung"
        ) {
            return "Tujuan feeder harus Cimahi atau Bandung."
        }

        val waktuBerangkatFeeder = bacaWaktuWib(
            tanggalFeeder,
            jamBerangkat
        ) ?: return "Tanggal atau jam feeder tidak valid."

        if (
            waktuBerangkatFeeder <=
            System.currentTimeMillis()
        ) {
            return "Feeder yang dipilih sudah berangkat."
        }

        val tanggalNexRail =
            tiket.getString("tanggal")
                ?: return "Tanggal tiket NexRail tidak tersedia."

        val jamBerangkatNexRail =
            tiket.getString("waktu_berangkat")
                ?: return "Waktu tiket NexRail tidak tersedia."

        val durasiMenit = tiket.getInt(
            "durasi_menit",
            0
        )

        if (durasiMenit <= 0) {
            return "Durasi perjalanan NexRail tidak tersedia."
        }

        val waktuBerangkatNexRail = bacaWaktuWib(
            tanggalNexRail,
            jamBerangkatNexRail
        ) ?: return "Tanggal atau waktu NexRail tidak valid."

        val waktuTibaNexRail =
            waktuBerangkatNexRail +
                    (durasiMenit.toLong() * 60_000L)

        if (waktuBerangkatFeeder < waktuTibaNexRail) {
            return "Pilih feeder yang berangkat setelah NexRail tiba di Padalarang."
        }

        val daftarAkses = aksesPengguna.getOrPut(uid) {
            mutableListOf()
        }

        val sudahAda = daftarAkses.any { akses ->
            akses.idPesanan == idPesanan &&
                    akses.nomorPenumpang == nomorPenumpang
        }

        if (sudahAda) {
            return "Penumpang ini sudah memiliki akses feeder untuk tiket tersebut."
        }

        val waktuTibaFeeder =
            waktuBerangkatFeeder - WAKTU_SIAP_FEEDER

        val akses = DataAksesFeeder(
            idPesanan = idPesanan,
            nomorPenumpang = nomorPenumpang,
            tujuanFeeder = tujuanFeeder,
            waktuTibaFeeder = waktuTibaFeeder,
            waktuBerangkatFeeder = waktuBerangkatFeeder
        )

        daftarAkses.add(akses)

        return "Jadwal feeder simulasi berhasil dipilih."
    }

    /*
     * Menentukan status akses setiap kali data dibuka.
     */
    fun statusAkses(
        uid: String,
        akses: DataAksesFeeder
    ): String {

        if (akses.sudahDipakai) {
            return "Sudah digunakan"
        }

        // Jika tiket utama dibatalkan, akses tidak berlaku.
        val tiketMasihBerlaku = cariTiket(
            uid,
            akses.idPesanan
        ) != null

        if (!tiketMasihBerlaku) {
            return "Tidak berlaku"
        }

        if (
            System.currentTimeMillis() >=
            akses.waktuBerangkatFeeder
        ) {
            return "Kedaluwarsa"
        }

        return "Belum digunakan"
    }

    /*
     * Simulasi satu kali scan.
     * Ini belum terhubung dengan pemindai gerbang.
     */
    fun simulasikanScan(
        uid: String,
        idPesanan: String,
        nomorPenumpang: Int
    ): String {

        val daftar = aksesPengguna[uid]
            ?: return "Akses feeder tidak ditemukan."

        val akses = daftar.find { data ->
            data.idPesanan == idPesanan &&
                    data.nomorPenumpang == nomorPenumpang
        } ?: return "Akses feeder tidak ditemukan."

        return when (statusAkses(uid, akses)) {
            "Sudah digunakan" ->
                "QR feeder simulasi sudah pernah digunakan."

            "Kedaluwarsa" ->
                "QR feeder simulasi kedaluwarsa karena feeder sudah berangkat."

            "Tidak berlaku" ->
                "Akses feeder tidak berlaku karena tiket tidak tersedia."

            else -> {
                akses.sudahDipakai = true
                "Scan feeder simulasi berhasil."
            }
        }
    }

    /*
     * Akses yang masih bisa digunakan.
     */
    fun ambilAktif(
        uid: String
    ): List<DataAksesFeeder> {

        val daftar = aksesPengguna[uid]
            ?: return emptyList()

        return daftar
            .filter { akses ->
                statusAkses(uid, akses) == "Belum digunakan"
            }
            .map { akses ->
                akses.copy()
            }
    }

    /*
     * Akses yang sudah dipakai, kedaluwarsa,
     * atau tidak berlaku.
     */
    fun ambilRiwayat(
        uid: String
    ): List<DataAksesFeeder> {

        val daftar = aksesPengguna[uid]
            ?: return emptyList()

        return daftar
            .filter { akses ->
                statusAkses(uid, akses) != "Belum digunakan"
            }
            .map { akses ->
                akses.copy()
            }
    }
}