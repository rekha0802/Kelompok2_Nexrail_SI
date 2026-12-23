package com.example.nexrail

import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.webkit.WebView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class InfoPerjalananActivity : AppCompatActivity() {
    private var gambarUntukDisimpan: Int = 0
    private val simpanGambar = registerForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
        if (uri != null && gambarUntukDisimpan != 0) {
            try {
                val output = contentResolver.openOutputStream(uri) ?: error("Tidak bisa membuka berkas")
                output.use { tujuan -> resources.openRawResource(gambarUntukDisimpan).use { asal -> asal.copyTo(tujuan) } }
                Toast.makeText(this, "Gambar berhasil disimpan", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(this, "Gambar belum berhasil disimpan", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun simpanJadwal(gambar: Int) {
        gambarUntukDisimpan = gambar
        simpanGambar.launch(if (gambar == R.drawable.nexrailjadwal) "jadwal-nexrail.png" else "jadwal-feeder.png")
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt("gambar_untuk_disimpan", gambarUntukDisimpan)
        super.onSaveInstanceState(outState)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        gambarUntukDisimpan = savedInstanceState?.getInt("gambar_untuk_disimpan") ?: 0
        enableEdgeToEdge()
        androidx.core.view.WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = !NexRailTampilan.gelap(this@InfoPerjalananActivity)
            isAppearanceLightNavigationBars = !NexRailTampilan.gelap(this@InfoPerjalananActivity)
        }
        setContentView(R.layout.activity_info_perjalanan)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        val judul = findViewById<TextView>(R.id.info_tv_judul)
        val subjudul = findViewById<TextView>(R.id.info_tv_subjudul)
        val content = findViewById<LinearLayout>(R.id.info_content)
        fun teks(isi: String, ukuran: Float, warna: Int, tebal: Boolean = false) = TextView(this).apply {
            text = isi
            textSize = ukuran
            setTextColor(warna)
            if (tebal) setTypeface(null, Typeface.BOLD)
        }
        fun section(title: String, items: List<String>, gambar: Int? = null) {
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(20), dp(20), dp(20), dp(20))
                background = GradientDrawable().apply {
                    setColor(0xFFFFFFFF.toInt())
                    cornerRadius = dp(22).toFloat()
                }
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) }
            }
            card.addView(teks(title, 17f, 0xFF151D28.toInt(), true))
            items.forEachIndexed { index, value ->
                val row = RelativeLayout(this).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    )
                    setPadding(0, dp(16), 0, 0)
                }
                val nomorId = View.generateViewId()
                row.addView(teks("${index + 1}", 12f, 0xFF9A7236.toInt(), true).apply {
                    id = nomorId
                    gravity = Gravity.CENTER
                    background = GradientDrawable().apply {
                        setColor(0xFFFBF6EE.toInt())
                        cornerRadius = dp(14).toFloat()
                    }
                    layoutParams = RelativeLayout.LayoutParams(dp(28), dp(28)).apply {
                        addRule(RelativeLayout.ALIGN_PARENT_START)
                        addRule(RelativeLayout.ALIGN_PARENT_TOP)
                    }
                })
                row.addView(teks(value, 14f, 0xFF475569.toInt()).apply {
                    setLineSpacing(dp(4).toFloat(), 1f)
                    layoutParams = RelativeLayout.LayoutParams(
                        RelativeLayout.LayoutParams.MATCH_PARENT,
                        RelativeLayout.LayoutParams.WRAP_CONTENT
                    ).apply {
                        addRule(RelativeLayout.END_OF, nomorId)
                        addRule(RelativeLayout.ALIGN_PARENT_TOP)
                        marginStart = dp(12)
                    }
                })
                card.addView(row)
            }
            if (gambar != null) {
                val petunjuk = teks("Ketuk gambar untuk zoom dan simpan", 12f, 0xFF64748B.toInt()).apply {
                    setPadding(0, dp(18), 0, dp(8))
                }
                card.addView(petunjuk)
                val gambarJadwal = ImageView(this).apply {
                    setImageResource(gambar)
                    adjustViewBounds = true
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    contentDescription = "$title. Ketuk untuk memperbesar gambar jadwal simulasi."
                    isClickable = true
                    isFocusable = true
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    )
                    setOnClickListener {
                        val namaBerkas = if (gambar == R.drawable.nexrailjadwal) "nexrailjadwal.png" else "feederjadwal.png"
                        val tampilan = WebView(this@InfoPerjalananActivity).apply {
                            settings.builtInZoomControls = true
                            settings.displayZoomControls = false
                            settings.loadWithOverviewMode = true
                            settings.useWideViewPort = true
                            settings.allowFileAccess = true
                            setBackgroundColor(0xFFFFFFFF.toInt())
                            contentDescription = "Jadwal $title. Cubit untuk memperbesar, tekan lama untuk menyimpan."
                            loadDataWithBaseURL(
                                "file:///android_res/drawable/",
                                "<html><head><meta name=\"viewport\" content=\"width=device-width, initial-scale=1, maximum-scale=5, user-scalable=yes\"></head>" +
                                    "<body style=\"margin:0;background:white\"><img src=\"$namaBerkas\" style=\"width:100%;height:auto\"></body></html>",
                                "text/html", "UTF-8", null
                            )
                            setOnLongClickListener {
                                simpanJadwal(gambar)
                                true
                            }
                        }
                        val dialog = MaterialAlertDialogBuilder(this@InfoPerjalananActivity, R.style.ThemeOverlay_NexRail_Dialog)
                            .setTitle(title)
                            .setMessage("Cubit gambar dengan dua jari untuk zoom. Tekan lama atau pilih Simpan untuk menyimpan gambar.")
                            .setView(tampilan)
                            .setNeutralButton("Simpan") { _, _ -> simpanJadwal(gambar) }
                            .setPositiveButton("Tutup", null)
                            .create()
                        dialog.setOnDismissListener { tampilan.destroy() }
                        dialog.show()
                        dialog.window?.setLayout(
                            (resources.displayMetrics.widthPixels * 0.94f).toInt(),
                            (resources.displayMetrics.heightPixels * 0.85f).toInt()
                        )
                    }
                }
                card.addView(gambarJadwal)
            }
            content.addView(card)
        }

        when (intent.getStringExtra("jenis_info")) {
            "layanan" -> {
                judul.text = "Layanan NexRail"
                subjudul.text = "Kenali layanan perjalanan simulasi"
                section("Rute dan kelas", listOf(
                    "Rute simulasi menghubungkan Jakarta, Padalarang, Surabaya, dan Denpasar, dengan perjalanan dua arah.",
                    "Pilih First Class, Bisnis, atau Ekonomi Premium sesuai kebutuhan perjalanan."
                ))
                section("Koneksi dan informasi", listOf(
                    "Informasi feeder Bandung – Cimahi – Padalarang tersedia pada tiket yang berkaitan dengan Padalarang.",
                    "Jadwal, tarif, pembayaran, dan penggunaan gerbang merupakan simulasi untuk proyek pembelajaran."
                ))
            }
            "feeder" -> {
                judul.text = "Jadwal & feeder"
                subjudul.text = "Panduan perjalanan dan koneksi Padalarang"
                section("Jadwal NexRail", listOf(
                    "Untuk melihat pilihan kereta, kembali ke Beranda lalu pilih stasiun asal, tujuan, dan tanggal perjalanan. Tekan Cari Tiket.",
                    "Halaman jadwal menampilkan nomor kereta, jam keberangkatan dan kedatangan, kelas, harga, serta peron simulasi.",
                    "Gambar berikut adalah jadwal dasar simulasi. Jadwal yang berlaku dapat berubah sesuai pengaturan admin; periksa kembali pada pencarian tiket."
                ), R.drawable.nexrailjadwal)
                section("Rute feeder", listOf(
                    "Bandung → Cimahi → Padalarang",
                    "Padalarang → Cimahi → Bandung"
                ))
                section("Sebelum dan sesudah perjalanan", listOf(
                    "Untuk keberangkatan dari Padalarang, informasi feeder tersedia dari Bandung melalui Cimahi menuju Padalarang.",
                    "Untuk kedatangan di Padalarang, informasi feeder tersedia menuju Cimahi dan Bandung."
                ))
                section("Jadwal dan akses", listOf(
                    "Jadwal simulasi ditampilkan otomatis pada tiket yang berkaitan dengan Padalarang. Tidak perlu memilih jadwal atau membuat boarding pass feeder terpisah.",
                    "Ikuti petunjuk ke area feeder dan tunjukkan tiket NexRail kepada petugas jika diminta.",
                    "Gambar berikut merupakan contoh jadwal feeder simulasi. Waktu koneksi mengikuti jadwal pada tiket."
                ), R.drawable.feederjadwal)
            }
            "ketentuan" -> {
                judul.text = "Ketentuan perjalanan"
                subjudul.text = "Baca sebelum memesan tiket"
                section("Pemesanan", listOf(
                    "Pilih stasiun asal, tujuan, tanggal, jadwal, dan kelas perjalanan.",
                    "Setiap penumpang menggunakan satu tiket dan satu identitas.",
                    "Satu pesanan dapat berisi maksimal 6 penumpang."
                ))
                section("Pembatalan dan perubahan", listOf(
                    "Pembatalan tiket lunas dilayani oleh petugas CS di stasiun, paling lambat 20 menit sebelum keberangkatan. Pembatalan tidak tersedia secara online di aplikasi.",
                    "Perubahan jadwal (reschedule) tidak dapat dilakukan secara online di aplikasi. Datang langsung ke layanan customer service (CS) di stasiun untuk mendapatkan bantuan.",
                    "Seluruh ketentuan digunakan untuk simulasi proyek pembelajaran."
                ))
            }
            else -> {
                judul.text = "Informasi perjalanan"
                section("Informasi", listOf("Informasi belum tersedia."))
            }
        }
        findViewById<Button>(R.id.info_btn_kembali).setOnClickListener { finish() }
    }
}
