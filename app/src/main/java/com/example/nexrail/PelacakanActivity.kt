package com.example.nexrail

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.util.Locale
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener

class PelacakanActivity : AppCompatActivity() {

    private var refStatus: DatabaseReference? = null
    private var pendengarStatus: ValueEventListener? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_pelacakan)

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
            findViewById(R.id.lacak_tv_rute)

        val tvDetail: TextView =
            findViewById(R.id.lacak_tv_detail)

        val tvDaftarStasiun: TextView =
            findViewById(R.id.lacak_tv_stasiun)

        val btnKembali: Button =
            findViewById(R.id.lacak_btn_kembali)

        val asal =
            intent.getStringExtra("asal") ?: ""

        val tujuan =
            intent.getStringExtra("tujuan") ?: ""

        val tanggal =
            intent.getStringExtra("tanggal") ?: ""

        val nomorKereta =
            intent.getStringExtra("nomor_kereta") ?: ""

        // Waktu diterima dalam WIB.
        val waktuBerangkat =
            intent.getStringExtra("waktu_berangkat") ?: ""
        val durasiPerjalanan = intent.getIntExtra("durasi_menit", 0)

        val daftarStasiun = listOf(
            "Jakarta",
            "Padalarang",
            "Surabaya",
            "Denpasar"
        )

        val posisiAsal = daftarStasiun.indexOf(asal)
        val posisiTujuan = daftarStasiun.indexOf(tujuan)

        val bagianWaktu = waktuBerangkat.split(":")

        if (
            posisiAsal == -1 ||
            posisiTujuan == -1 ||
            posisiAsal == posisiTujuan ||
            tanggal.isBlank() ||
            nomorKereta.isBlank() ||
            bagianWaktu.size != 2
        ) {
            tampilkanError(
                "Data perjalanan belum lengkap."
            )
            return
        }

        val jam = bagianWaktu[0].toIntOrNull()
        val menit = bagianWaktu[1].toIntOrNull()

        if (
            jam == null ||
            menit == null ||
            jam !in 0..23 ||
            menit !in 0..59
        ) {
            tampilkanError(
                "Waktu perjalanan tidak valid."
            )
            return
        }

        tvRute.text = "$asal → $tujuan"

        val berangkatEpoch = PesananFirebase.waktuTibaEpoch(tanggal, waktuBerangkat, 1)?.minus(60_000L)
        val durasi = intent.getIntExtra("durasi_menit", 0)
        val tibaEpoch = PesananFirebase.waktuTibaEpoch(tanggal, waktuBerangkat, durasi)
        val kini = System.currentTimeMillis()
        val status = when {
            berangkatEpoch == null || tibaEpoch == null || durasi <= 0 -> "Jadwal belum tersedia"
            kini < berangkatEpoch -> "Menunggu keberangkatan"
            kini < tibaEpoch -> "Dalam perjalanan"
            else -> "Tiba di tujuan"
        }
        tvDetail.text = "Kereta: $nomorKereta\nTanggal keberangkatan: $tanggal\n\n$status (berdasarkan jadwal simulasi)"

        /*
         * Durasi simulasi antarsatu stasiun:
         *
         * Jakarta – Padalarang: 29 menit
         * Padalarang – Surabaya: 180 menit
         * Surabaya – Denpasar: 105 menit
         *
         * Berhenti 5 menit di stasiun perantara.
         */
        val durasiSegmen = listOf(
            29,
            180,
            105
        )

        val langkah =
            if (posisiAsal < posisiTujuan) 1 else -1

        var posisi = posisiAsal

        // Menit dihitung dari pukul 00.00 WIB pada
        // tanggal keberangkatan yang dipilih.
        var waktu = (jam * 60) + menit

        val hasil = StringBuilder()

        hasil.append(
            "● $asal\n" +
                    "   Berangkat ${formatWaktu(waktu, asal)}"
        )

        while (posisi != posisiTujuan) {
            val posisiBerikutnya =
                posisi + langkah

            val indeksSegmen = minOf(
                posisi,
                posisiBerikutnya
            )

            waktu += durasiSegmen[indeksSegmen]

            val namaStasiun =
                daftarStasiun[posisiBerikutnya]

            hasil.append("\n\n│\n\n")
            hasil.append("● $namaStasiun\n")

            hasil.append(
                "   Tiba ${formatWaktu(waktu, namaStasiun)}"
            )

            if (posisiBerikutnya != posisiTujuan) {
                waktu += 5

                hasil.append(
                    "\n   Berangkat " +
                            formatWaktu(waktu, namaStasiun)
                )

                hasil.append(
                    "\n   Berhenti 5 menit"
                )
            }

            posisi = posisiBerikutnya
        }

        tvDaftarStasiun.text = hasil.toString()

        btnKembali.setOnClickListener {
            finish()
        }
    }

    override fun onDestroy() {
        val ref = refStatus
        val pendengar = pendengarStatus
        if (ref != null && pendengar != null) ref.removeEventListener(pendengar)
        refStatus = null
        pendengarStatus = null
        super.onDestroy()
    }

    private fun tampilkanError(pesan: String) {
        Toast.makeText(
            this,
            pesan,
            Toast.LENGTH_SHORT
        ).show()

        finish()
    }

    private fun formatWaktu(
        menitWib: Int,
        stasiun: String
    ): String {
        // Denpasar menggunakan WITA, satu jam
        // lebih cepat daripada WIB.
        val menitLokal =
            if (stasiun == "Denpasar") {
                menitWib + 60
            } else {
                menitWib
            }

        val hariKe = menitLokal / (24 * 60)
        val menitDalamHari = menitLokal % (24 * 60)

        val jam = menitDalamHari / 60
        val menit = menitDalamHari % 60

        val zona =
            if (stasiun == "Denpasar") {
                "WITA"
            } else {
                "WIB"
            }

        val keteranganHari = when (hariKe) {
            1 -> " (hari berikutnya)"
            in 2..Int.MAX_VALUE -> " ($hariKe hari kemudian)"
            else -> ""
        }

        return String.format(
            Locale("id", "ID"),
            "%02d:%02d %s%s",
            jam,
            menit,
            zona,
            keteranganHari
        )
    }
}
