package com.example.nexrail

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class BerandaActivity : AppCompatActivity() {

    private var uidBeranda: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Status/navigation areas are light on these screens; keep system icons visible.
        androidx.core.view.WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = !NexRailTampilan.gelap(this@BerandaActivity)
            isAppearanceLightNavigationBars = !NexRailTampilan.gelap(this@BerandaActivity)
        }
        setContentView(R.layout.activity_beranda)
        findViewById<View>(R.id.beranda_btn_tema).setOnClickListener {
            NexRailTampilan.pilih(this)
        }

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

        val tvSapaan: TextView =
            findViewById(R.id.beranda_tv_sapaan)

        val spinnerAsal: Spinner =
            findViewById(R.id.beranda_spinner_asal)

        val spinnerTujuan: Spinner =
            findViewById(R.id.beranda_spinner_tujuan)

        val spinnerPenumpang: Spinner =
            findViewById(R.id.beranda_spinner_penumpang)

        val etTanggal: EditText =
            findViewById(R.id.beranda_et_tanggal)

        val btnCari: Button =
            findViewById(R.id.beranda_btn_cari)

        val btnTukar: View =
            findViewById(R.id.beranda_btn_tukar)

        val btnFeeder: View =
            findViewById(R.id.beranda_btn_feeder)

        val btnKetentuan: View =
            findViewById(R.id.beranda_btn_ketentuan)

        // Inisialisasi menu Bottom Navigation Bar di bawah
        val menuKotakMasuk = findViewById<LinearLayout>(R.id.menu_kotak_masuk)
        val menuAkun = findViewById<LinearLayout>(R.id.menu_akun)

        val auth = FirebaseAuth.getInstance()
        val uid = auth.currentUser?.uid
        if (uid == null) {
            kembaliKeLogin()
            return
        }
        uidBeranda = uid

        // Mengambil nama pengguna dari Firebase.
        if (uid != null) {
            FirebaseDatabase.getInstance()
                .getReference("users")
                .child(uid)
                .get()
                .addOnSuccessListener { data ->
                    if (isFinishing || isDestroyed || auth.currentUser?.uid != uid) return@addOnSuccessListener
                    val nama = data.child("nama")
                        .getValue(String::class.java)

                    if (!nama.isNullOrBlank()) {
                        tvSapaan.text = "Halo, $nama!"
                    }
                }
                .addOnFailureListener {
                    if (isFinishing || isDestroyed || auth.currentUser?.uid != uid) return@addOnFailureListener
                    Toast.makeText(
                        this,
                        "Nama pengguna belum bisa dimuat.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
        }

        // Pengumuman bergerak; ketuk untuk membaca ketentuan lengkap.
        findViewById<TextView>(R.id.beranda_tv_ticker).apply {
            isSelected = true
            setOnClickListener {
                startActivity(Intent(this@BerandaActivity, InfoPerjalananActivity::class.java)
                    .putExtra("jenis_info", "ketentuan"))
            }
        }

        // Fungsi tombol tukar stasiun asal & tujuan (⇄)
        btnTukar.setOnClickListener {
            val posisiAsal = spinnerAsal.selectedItemPosition
            val posisiTujuan = spinnerTujuan.selectedItemPosition

            spinnerAsal.setSelection(posisiTujuan)
            spinnerTujuan.setSelection(posisiAsal)
        }

        // Membuka informasi jadwal feeder.
        btnFeeder.setOnClickListener {
            val intentInfo = Intent(
                this,
                InfoPerjalananActivity::class.java
            )

            intentInfo.putExtra(
                "jenis_info",
                "feeder"
            )

            startActivity(intentInfo)
        }

        // Membuka informasi ketentuan perjalanan.
        btnKetentuan.setOnClickListener {
            val intentInfo = Intent(
                this,
                InfoPerjalananActivity::class.java
            )

            intentInfo.putExtra(
                "jenis_info",
                "ketentuan"
            )

            startActivity(intentInfo)
        }

        // Navigasi dari Bottom Nav: Kotak Masuk
        menuKotakMasuk?.setOnClickListener {
            startActivity(Intent(this, KotakMasukActivity::class.java))
        }

        // Navigasi dari Bottom Nav: Akun Saya
        menuAkun?.setOnClickListener {
            startActivity(Intent(this, AkunActivity::class.java))
        }

        // Urutan stasiun sesuai rute simulasi NexRail.
        val daftarStasiun = listOf(
            "Jakarta",
            "Padalarang",
            "Surabaya",
            "Denpasar"
        )

        // Warna pilihan stasiun mengikuti tema kartu pencarian.
        val adapterStasiun = object : ArrayAdapter<String>(
            this, android.R.layout.simple_spinner_item, daftarStasiun
        ) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                return super.getView(position, convertView, parent).also {
                    (it as TextView).setTextColor(
                        if (NexRailTampilan.gelap(this@BerandaActivity)) 0xFFF5F7FA.toInt() else 0xFF151D28.toInt()
                    )
                }
            }
            override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View {
                return super.getDropDownView(position, convertView, parent).also {
                    val gelap = NexRailTampilan.gelap(this@BerandaActivity)
                    (it as TextView).setTextColor(if (gelap) 0xFFF5F7FA.toInt() else 0xFF151D28.toInt())
                    it.setBackgroundColor(if (gelap) 0xFF263649.toInt() else 0xFFFFFFFF.toInt())
                    val density = resources.displayMetrics.density
                    it.setPadding((14 * density).toInt(), (12 * density).toInt(),
                        (14 * density).toInt(), (12 * density).toInt())
                }
            }
        }

        spinnerAsal.adapter = adapterStasiun
        spinnerTujuan.adapter = adapterStasiun

        // Pilihan awal Jakarta → Padalarang.
        spinnerAsal.setSelection(0)
        spinnerTujuan.setSelection(1)

        // Jumlah penumpang dipilih di halaman pemesanan.
        spinnerPenumpang.visibility = View.GONE

        // Menyembunyikan label lama pada XML beranda.
        val indukSpinner =
            spinnerPenumpang.parent as? ViewGroup

        if (indukSpinner != null) {
            val posisiSpinner = indukSpinner.indexOfChild(
                spinnerPenumpang
            )

            if (posisiSpinner > 0) {
                val label = indukSpinner.getChildAt(
                    posisiSpinner - 1
                )

                if (
                    label is TextView &&
                    label.text.toString() == "Jumlah Penumpang"
                ) {
                    label.visibility = View.GONE
                }
            }
        }

        val formatTanggal = SimpleDateFormat(
            "dd/MM/yyyy",
            Locale("id", "ID")
        )

        formatTanggal.isLenient = false

        // Tanggal dipilih dari kalender.
        etTanggal.isFocusable = false
        etTanggal.isClickable = true
        etTanggal.hint = "Pilih tanggal keberangkatan"

        etTanggal.setOnClickListener {
            val hariIni = Calendar.getInstance()

            val awalHariIni = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            // Batas pemesanan adalah 30 hari ke depan.
            val batasAkhir =
                (awalHariIni.clone() as Calendar).apply {
                    add(Calendar.DAY_OF_YEAR, 30)
                    set(Calendar.HOUR_OF_DAY, 23)
                    set(Calendar.MINUTE, 59)
                    set(Calendar.SECOND, 59)
                    set(Calendar.MILLISECOND, 999)
                }

            // Saat dibuka kembali, tampilkan tanggal yang sudah dipilih jika masih berlaku.
            val tanggalSebelumnya = try {
                formatTanggal.parse(etTanggal.text.toString().trim())
            } catch (_: Exception) {
                null
            }
            val tanggalAwal = (hariIni.clone() as Calendar).apply {
                if (tanggalSebelumnya != null &&
                    !tanggalSebelumnya.before(awalHariIni.time) &&
                    !tanggalSebelumnya.after(batasAkhir.time)) {
                    time = tanggalSebelumnya
                }
            }

            val kalender = DatePickerDialog(
                this,
                { _, tahun, bulan, hari ->

                    val tanggalDipilih =
                        Calendar.getInstance().apply {
                            set(Calendar.YEAR, tahun)
                            set(Calendar.MONTH, bulan)
                            set(Calendar.DAY_OF_MONTH, hari)
                            set(Calendar.HOUR_OF_DAY, 0)
                            set(Calendar.MINUTE, 0)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }

                    etTanggal.setText(
                        formatTanggal.format(
                            tanggalDipilih.time
                        )
                    )
                },
                tanggalAwal.get(Calendar.YEAR),
                tanggalAwal.get(Calendar.MONTH),
                tanggalAwal.get(Calendar.DAY_OF_MONTH)
            )

            kalender.datePicker.minDate =
                awalHariIni.timeInMillis

            kalender.datePicker.maxDate =
                batasAkhir.timeInMillis

            kalender.show()
        }

        btnCari.setOnClickListener {
            val asal = spinnerAsal.selectedItem.toString()
            val tujuan = spinnerTujuan.selectedItem.toString()
            val tanggal = etTanggal.text.toString().trim()

            if (asal == tujuan) {
                Toast.makeText(
                    this,
                    "Stasiun asal dan tujuan harus berbeda.",
                    Toast.LENGTH_SHORT
                ).show()

                return@setOnClickListener
            }

            if (tanggal.isEmpty()) {
                Toast.makeText(
                    this,
                    "Pilih tanggal keberangkatan.",
                    Toast.LENGTH_SHORT
                ).show()

                return@setOnClickListener
            }

            val tanggalPilihan = try {
                formatTanggal.parse(tanggal)
            } catch (e: Exception) {
                null
            }

            val awalHariIni = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            val batasAkhir =
                (awalHariIni.clone() as Calendar).apply {
                    add(Calendar.DAY_OF_YEAR, 30)
                    set(Calendar.HOUR_OF_DAY, 23)
                    set(Calendar.MINUTE, 59)
                    set(Calendar.SECOND, 59)
                    set(Calendar.MILLISECOND, 999)
                }

            if (
                tanggalPilihan == null ||
                tanggalPilihan.before(awalHariIni.time) ||
                tanggalPilihan.after(batasAkhir.time)
            ) {
                Toast.makeText(
                    this,
                    "Pilih tanggal dari hari ini sampai 30 hari ke depan.",
                    Toast.LENGTH_LONG
                ).show()

                return@setOnClickListener
            }

            val intentJadwal = Intent(
                this,
                JadwalActivity::class.java
            )

            intentJadwal.putExtra("asal", asal)
            intentJadwal.putExtra("tujuan", tujuan)
            intentJadwal.putExtra("tanggal", tanggal)

            intentJadwal.putExtra(
                "jumlah_penumpang",
                1
            )

            btnCari.isEnabled = false
            FirebaseDatabase.getInstance().getReference("operasional/master").get()
                .addOnSuccessListener { data ->
                    if (isFinishing || isDestroyed || auth.currentUser?.uid != uid) return@addOnSuccessListener
                    btnCari.isEnabled = true
                    val tanggalWib = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.US).apply {
                        timeZone = java.util.TimeZone.getTimeZone("Asia/Jakarta"); isLenient = false
                    }.let { try { it.parse(tanggal)?.time } catch (_: Exception) { null } }
                    if (tanggalWib == null) {
                        Toast.makeText(this, "Tanggal perjalanan tidak valid.", Toast.LENGTH_LONG).show()
                        return@addOnSuccessListener
                    }
                    fun stasiunDitutup(stasiun: String): Boolean {
                        if (data.child("stasiun_nonaktif").child(stasiun).getValue(Boolean::class.java) == true) return true
                        val periode = data.child("stasiun_periode").child(stasiun)
                        val mulai = (periode.child("mulai").value as? Number)?.toLong() ?: return false
                        val akhir = (periode.child("akhir").value as? Number)?.toLong() ?: return false
                        return tanggalWib >= mulai && tanggalWib < akhir
                    }
                    if (stasiunDitutup(asal) || stasiunDitutup(tujuan)) {
                        Toast.makeText(this, "Stasiun asal atau tujuan sedang tidak tersedia.", Toast.LENGTH_LONG).show()
                    } else startActivity(intentJadwal)
                }.addOnFailureListener {
                    if (!isFinishing && !isDestroyed) {
                        btnCari.isEnabled = true
                        Toast.makeText(this, "Status stasiun belum dapat dimuat. Periksa koneksi.", Toast.LENGTH_LONG).show()
                    }
                }
        }
    }
    override fun onResume() {
        super.onResume()
        val badge = findViewById<TextView>(R.id.beranda_notif_badge)
        val belumDibaca = PemberitahuanLokal.belumDibaca(this)
        badge.visibility = if (belumDibaca > 0) View.VISIBLE else View.GONE
        badge.text = if (belumDibaca > 99) "99+" else belumDibaca.toString()
        badge.contentDescription = "$belumDibaca pemberitahuan baru"
        val uid = uidBeranda
        if (!isFinishing && uid != null && FirebaseAuth.getInstance().currentUser?.uid != uid) {
            kembaliKeLogin()
        }
    }

    private fun kembaliKeLogin() {
        val intentLogin = Intent(this, LoginActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        }
        startActivity(intentLogin)
        finish()
    }
}
