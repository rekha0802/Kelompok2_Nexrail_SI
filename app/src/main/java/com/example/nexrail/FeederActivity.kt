package com.example.nexrail

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.auth.FirebaseAuth
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class FeederActivity : AppCompatActivity() {

    private val handlerFeeder = Handler(Looper.getMainLooper())
    private var pembaruanFeeder: Runnable? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_feeder)

        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById(R.id.main)
        ) { view, insets ->

            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )

            view.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )

            insets
        }

        val tvRute: TextView =
            findViewById(R.id.feeder_tv_rute)

        val tvDetail: TextView =
            findViewById(R.id.feeder_tv_detail)

        val tvJadwal: TextView =
            findViewById(R.id.feeder_tv_jadwal)

        val tvKeterangan: TextView =
            findViewById(R.id.feeder_tv_keterangan)

        val btnKembali: Button =
            findViewById(R.id.feeder_btn_kembali)

        val uid = FirebaseAuth.getInstance()
            .currentUser?.uid

        val idPesanan =
            intent.getStringExtra("id_pesanan") ?: ""

        val asal = intent.getStringExtra("asal") ?: ""
        val tujuan = intent.getStringExtra("tujuan") ?: ""

        if (
            uid == null ||
            idPesanan.isBlank() ||
            (
                    !asal.equals("Padalarang", ignoreCase = true) &&
                            !tujuan.equals("Padalarang", ignoreCase = true)
                    )
        ) {
            Toast.makeText(
                this,
                "Informasi feeder tidak tersedia untuk tiket ini.",
                Toast.LENGTH_LONG
            ).show()

            finish()
            return
        }

        /*
         * Ambil data dari tiket milik akun yang masih lunas
         * atau sudah selesai menurut jadwal simulasi.
         */
        val tiketLunas = TiketSementara
            .ambilSemua(uid)
            .firstOrNull { tiket ->
                tiket.getString("id_pesanan") == idPesanan
            }

        val tiketSelesai = TiketSementara
            .ambilRiwayat(uid)
            .firstOrNull { tiket ->
                val status =
                    tiket.getString("status_riwayat") ?: ""

                tiket.getString("id_pesanan") == idPesanan &&
                        status.startsWith("Perjalanan selesai")
            }

        val tiket = tiketLunas ?: tiketSelesai

        if (tiket == null) {
            Toast.makeText(
                this,
                "Tiket tidak ditemukan atau sudah dibatalkan.",
                Toast.LENGTH_LONG
            ).show()

            finish()
            return
        }

        val tanggal =
            tiket.getString("tanggal") ?: ""

        // Waktu pada data tiket disimpan dalam WIB.
        val waktuBerangkat =
            tiket.getString("waktu_berangkat") ?: ""

        val nomorKereta =
            tiket.getString("nomor_kereta") ?: ""

        val durasiMenit = tiket.getInt(
            "durasi_menit",
            0
        )

        val waktuNexRail = bacaWaktuWib(
            tanggal,
            waktuBerangkat
        )

        if (
            waktuNexRail == null ||
            nomorKereta.isBlank() ||
            durasiMenit <= 0
        ) {
            Toast.makeText(
                this,
                "Jadwal pada tiket belum lengkap.",
                Toast.LENGTH_LONG
            ).show()

            finish()
            return
        }

        val satuMenit = 60_000L

        if (tujuan.equals("Padalarang", ignoreCase = true)) {
            /*
             * Contoh simulasi:
             * feeder tiba bersamaan dengan jadwal tiba NexRail,
             * lalu berangkat 12 menit kemudian.
             */
            val tibaNexRail =
                waktuNexRail + durasiMenit.toLong() * satuMenit

            val tibaFeederPadalarang = tibaNexRail

            val berangkatFeeder =
                tibaFeederPadalarang + 12 * satuMenit

            val tibaCimahi =
                berangkatFeeder + 13 * satuMenit

            val tibaBandung =
                berangkatFeeder + 25 * satuMenit

            tvRute.text =
                "Padalarang → Cimahi → Bandung"

            tvDetail.text =
                "Koneksi setelah perjalanan NexRail\n" +
                        "Kereta: $nomorKereta\n" +
                        "NexRail tiba di Padalarang:\n" +
                        formatWaktu(tibaNexRail)

            tvJadwal.text =
                "PADALARANG\n" +
                        "Feeder tiba: ${formatWaktu(tibaFeederPadalarang)}\n" +
                        "Feeder berangkat: ${formatWaktu(berangkatFeeder)}\n\n" +

                        "CIMAHI\n" +
                        "Perkiraan tiba: ${formatWaktu(tibaCimahi)}\n\n" +

                        "BANDUNG\n" +
                        "Perkiraan tiba: ${formatWaktu(tibaBandung)}"

            val keteranganDasar =
                "Ikuti petunjuk menuju area kereta feeder apabila ingin melanjutkan " +
                    "perjalanan ke Cimahi atau Bandung. Tunjukkan tiket NexRail " +
                    "kepada petugas jika diminta.\n\n" +
                    "Jadwal ini adalah contoh simulasi, bukan jadwal feeder sebenarnya.\n\n" +
                    "Tidak ada QR feeder terpisah.\n\n"

            pembaruanFeeder = object : Runnable {
                override fun run() {
                    val sekarang = System.currentTimeMillis()
                    val batasBerikutnya: Long?
                    val status: String
                    when {
                        sekarang < tibaFeederPadalarang -> {
                            status = "Feeder simulasi belum tiba di Padalarang."
                            batasBerikutnya = tibaFeederPadalarang
                        }
                        sekarang < berangkatFeeder -> {
                            status = "Feeder simulasi sudah tiba dan bersiap berangkat. " +
                                "Waktu persiapan 12 menit sejak feeder tiba."
                            batasBerikutnya = berangkatFeeder
                        }
                        else -> {
                            status = "Feeder simulasi sudah berangkat; jadwal koneksi ini telah lewat."
                            batasBerikutnya = null
                        }
                    }
                    tvKeterangan.text = keteranganDasar + status
                    if (batasBerikutnya != null) {
                        val jeda = (batasBerikutnya - sekarang).coerceAtMost(24 * 60 * 60 * 1000L)
                        handlerFeeder.postDelayed(this, jeda.coerceAtLeast(1L))
                    }
                }
            }
        } else {
            /*
             * Contoh simulasi:
             * feeder tiba di Padalarang 20 menit sebelum
             * keberangkatan NexRail.
             */
            val tibaFeederPadalarang =
                waktuNexRail - 20 * satuMenit

            val berangkatBandung =
                tibaFeederPadalarang - 25 * satuMenit

            val tibaCimahi =
                berangkatBandung + 12 * satuMenit

            tvRute.text =
                "Bandung → Cimahi → Padalarang"

            tvDetail.text =
                "Koneksi sebelum perjalanan NexRail\n" +
                        "Kereta: $nomorKereta\n" +
                        "NexRail berangkat dari Padalarang:\n" +
                        formatWaktu(waktuNexRail)

            tvJadwal.text =
                "BANDUNG\n" +
                        "Feeder berangkat: ${formatWaktu(berangkatBandung)}\n\n" +

                        "CIMAHI\n" +
                        "Perkiraan tiba: ${formatWaktu(tibaCimahi)}\n\n" +

                        "PADALARANG\n" +
                        "Feeder tiba: ${formatWaktu(tibaFeederPadalarang)}"

            tvKeterangan.text =
                "Gunakan informasi ini untuk merencanakan " +
                        "perjalanan menuju Stasiun Padalarang. " +
                        "Tunjukkan tiket NexRail kepada petugas " +
                        "feeder jika diminta.\n\n" +
                        "Jadwal ini adalah contoh simulasi, bukan " +
                        "jadwal feeder sebenarnya.\n\n" +
                        "Tidak ada QR feeder terpisah."
        }

        btnKembali.setOnClickListener {
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        pembaruanFeeder?.let {
            handlerFeeder.removeCallbacks(it)
            handlerFeeder.post(it)
        }
    }

    override fun onPause() {
        pembaruanFeeder?.let { handlerFeeder.removeCallbacks(it) }
        super.onPause()
    }

    private fun bacaWaktuWib(
        tanggal: String,
        jam: String
    ): Long? {
        val format = SimpleDateFormat(
            "dd/MM/yyyy HH:mm",
            Locale("id", "ID")
        )

        format.timeZone = TimeZone.getTimeZone(
            "Asia/Jakarta"
        )

        format.isLenient = false

        return try {
            format.parse("$tanggal $jam")?.time
        } catch (e: Exception) {
            null
        }
    }

    private fun formatWaktu(waktu: Long): String {
        val format = SimpleDateFormat(
            "dd MMM yyyy, HH:mm",
            Locale("id", "ID")
        )

        format.timeZone = TimeZone.getTimeZone(
            "Asia/Jakarta"
        )

        return "${format.format(Date(waktu))} WIB"
    }
}