package com.example.nexrail

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

class KelasActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_kelas)

        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById(R.id.main)
        ) { view, insets ->
            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )

            val jarak = (20 * resources.displayMetrics.density).toInt()

            view.setPadding(
                systemBars.left + jarak,
                systemBars.top + jarak,
                systemBars.right + jarak,
                systemBars.bottom + jarak
            )

            insets
        }

        val tvPerjalanan: TextView =
            findViewById(R.id.kelas_tv_perjalanan)

        val tvPenumpang: TextView =
            findViewById(R.id.kelas_tv_penumpang)

        val tvHargaEkonomi: TextView =
            findViewById(R.id.kelas_tv_harga_ekonomi)

        val tvHargaBisnis: TextView =
            findViewById(R.id.kelas_tv_harga_bisnis)

        val tvHargaFirst: TextView =
            findViewById(R.id.kelas_tv_harga_first)

        val btnEkonomi: Button =
            findViewById(R.id.kelas_btn_ekonomi)

        val btnBisnis: Button =
            findViewById(R.id.kelas_btn_bisnis)

        val btnFirst: Button =
            findViewById(R.id.kelas_btn_first)

        val btnKembali: Button =
            findViewById(R.id.kelas_btn_kembali)

        val asal = intent.getStringExtra("asal") ?: ""
        val tujuan = intent.getStringExtra("tujuan") ?: ""
        val nomorKereta = intent.getStringExtra("nomor_kereta") ?: ""

        val jumlahPenumpang = intent.getIntExtra(
            "jumlah_penumpang",
            1
        )

        tvPerjalanan.text = "$nomorKereta · $asal → $tujuan"
        tvPenumpang.text = "$jumlahPenumpang penumpang"

        val daftarStasiun = listOf(
            "Padalarang",
            "Jakarta",
            "Surabaya",
            "Denpasar"
        )

        val posisiAsal = daftarStasiun.indexOf(asal)
        val posisiTujuan = daftarStasiun.indexOf(tujuan)

        if (
            posisiAsal == -1 ||
            posisiTujuan == -1 ||
            posisiAsal == posisiTujuan
        ) {
            Toast.makeText(
                this,
                "Data perjalanan tidak ditemukan.",
                Toast.LENGTH_SHORT
            ).show()

            finish()
            return
        }

        // Harga contoh berdasarkan jumlah segmen yang dilewati.
        val jumlahSegmen = abs(posisiTujuan - posisiAsal)

        val hargaEkonomi = jumlahSegmen * 150000
        val hargaBisnis = jumlahSegmen * 225000
        val hargaFirst = jumlahSegmen * 300000

        tvHargaEkonomi.text = "${formatRupiah(hargaEkonomi)} / orang"
        tvHargaBisnis.text = "${formatRupiah(hargaBisnis)} / orang"
        tvHargaFirst.text = "${formatRupiah(hargaFirst)} / orang"

        btnEkonomi.setOnClickListener {
            Toast.makeText(
                this,
                "Kelas Ekonomi dipilih. Form penumpang dibuat berikutnya.",
                Toast.LENGTH_SHORT
            ).show()
        }

        btnBisnis.setOnClickListener {
            Toast.makeText(
                this,
                "Kelas Bisnis dipilih. Form penumpang dibuat berikutnya.",
                Toast.LENGTH_SHORT
            ).show()
        }

        btnFirst.setOnClickListener {
            Toast.makeText(
                this,
                "First Class dipilih. Form penumpang dibuat berikutnya.",
                Toast.LENGTH_SHORT
            ).show()
        }

        btnKembali.setOnClickListener {
            finish()
        }
    }

    private fun formatRupiah(harga: Int): String {
        val format = NumberFormat.getNumberInstance(
            Locale("id", "ID")
        )

        return "Rp ${format.format(harga)}"
    }
}