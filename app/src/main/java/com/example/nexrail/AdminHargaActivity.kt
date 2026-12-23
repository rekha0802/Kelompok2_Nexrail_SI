package com.example.nexrail

import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

class AdminHargaActivity : AppCompatActivity() {

    private var adminTerverifikasi = false
    private var nomorPermintaan = 0
    private var sedangMenyimpan = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_admin_harga)

        val halaman: View =
            findViewById(R.id.main)

        ViewCompat.setOnApplyWindowInsetsListener(
            halaman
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

        val spinnerAsal: Spinner =
            findViewById(R.id.admin_harga_spinner_asal)

        val spinnerTujuan: Spinner =
            findViewById(R.id.admin_harga_spinner_tujuan)

        val tvKeterangan: TextView =
            findViewById(R.id.admin_harga_tv_keterangan)

        val btnCobaLagi: Button =
            findViewById(R.id.admin_harga_btn_coba_lagi)

        val etFirst: EditText =
            findViewById(R.id.admin_harga_et_first)

        val etBisnis: EditText =
            findViewById(R.id.admin_harga_et_bisnis)

        val etEkonomi: EditText =
            findViewById(R.id.admin_harga_et_ekonomi)

        val btnSimpan: Button =
            findViewById(R.id.admin_harga_btn_simpan)

        val btnKembali: Button =
            findViewById(R.id.admin_harga_btn_kembali)

        btnSimpan.text = "Simpan tarif dasar rute"
        val btnJadwal = com.google.android.material.button.MaterialButton(this).apply {
            text = "Atur harga untuk tanggal tertentu"
            isAllCaps = false
            setTextColor(0xFF795725.toInt())
            backgroundTintList = android.content.res.ColorStateList.valueOf(0xFFFBF6EE.toInt())
            cornerRadius = (16 * resources.displayMetrics.density).toInt()
            icon = androidx.appcompat.content.res.AppCompatResources.getDrawable(this@AdminHargaActivity, android.R.drawable.ic_menu_my_calendar)
        }
        (btnSimpan.parent as? android.widget.LinearLayout)?.let { it.addView(btnJadwal, it.indexOfChild(btnSimpan) + 1) }
        btnJadwal.setOnClickListener {
            if (!adminTerverifikasi || sedangMenyimpan) return@setOnClickListener
            val asal = spinnerAsal.selectedItem?.toString().orEmpty()
            val tujuan = spinnerTujuan.selectedItem?.toString().orEmpty()
            if (asal == tujuan) { pesan("Pilih rute yang berbeda."); return@setOnClickListener }
            val first = etFirst.text.toString().trim().toIntOrNull()
            val bisnis = etBisnis.text.toString().trim().toIntOrNull()
            val ekonomi = etEkonomi.text.toString().trim().toIntOrNull()
            if (first == null || bisnis == null || ekonomi == null || ekonomi < 1 || first > 100_000_000 || first <= bisnis || bisnis <= ekonomi) {
                pesan("Isi harga tiap kelas: First lebih tinggi dari Bisnis, lalu Ekonomi."); return@setOnClickListener
            }
            val harga = DataTarif(first, bisnis, ekonomi)
            val zona = java.util.TimeZone.getTimeZone("Asia/Jakarta")
            val hari = java.util.Calendar.getInstance(zona)
            android.app.DatePickerDialog(this, { _, y, m, d ->
                val tanggal = String.format(java.util.Locale.US, "%02d/%02d/%04d", d, m + 1, y)
                btnJadwal.isEnabled = false
                JadwalHarian.ambil(tanggal) { jadwal, error ->
                    if (isFinishing || isDestroyed) return@ambil
                    btnJadwal.isEnabled = true
                    if (jadwal == null) { pesan(error ?: "Jadwal belum tersedia."); return@ambil }
                    val maju = JadwalDasar.stasiun.indexOf(asal) < JadwalDasar.stasiun.indexOf(tujuan)
                    val pilihan = jadwal.filter { it.aktif && it.maju == maju }
                    if (pilihan.isEmpty()) { pesan("Tidak ada kereta aktif untuk rute dan tanggal ini."); return@ambil }
                    val semua = jadwal.filter { it.aktif }.map { it.nomor }.distinct()
                    val daftarPilihan = listOf("Semua kereta aktif · kedua arah") + pilihan.map { "${it.nomor} · arah $asal → $tujuan" }
                    com.google.android.material.dialog.MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_NexRail_Dialog)
                        .setTitle("Pilih kereta · $tanggal")
                        .setItems(daftarPilihan.toTypedArray()) { _, index ->
                            if (index == 0) {
                                com.google.android.material.dialog.MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_NexRail_Dialog)
                                    .setTitle("Terapkan ke semua kereta?")
                                    .setMessage("Rute $asal ↔ $tujuan · $tanggal\n${semua.size} kereta aktif, kedua arah\n\nFirst: Rp$first\nBisnis: Rp$bisnis\nEkonomi Premium: Rp$ekonomi\n\nHarga khusus yang sudah ada untuk rute dan tanggal ini akan diganti. Rute lain dan pesanan yang sudah dibuat tidak berubah.")
                                    .setNegativeButton("Batal", null)
                                    .setPositiveButton("Terapkan") { _, _ ->
                                        btnJadwal.isEnabled = false
                                        TarifFirebase.simpanJadwalBanyak(tanggal, semua, asal, tujuan, harga) { berhasil, kesalahan ->
                                            if (!isFinishing && !isDestroyed) {
                                                btnJadwal.isEnabled = true
                                                pesan(if (berhasil) "Tarif rute diterapkan ke ${semua.size} kereta aktif." else kesalahan ?: "Tarif belum tersimpan.")
                                            }
                                        }
                                    }.show()
                                return@setItems
                            }
                            val nomor = pilihan[index - 1].nomor
                            com.google.android.material.dialog.MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_NexRail_Dialog)
                                .setTitle("Simpan tarif $nomor?")
                                .setMessage("$asal → $tujuan · $tanggal\n\nFirst: Rp$first\nBisnis: Rp$bisnis\nEkonomi Premium: Rp$ekonomi\n\nTarif ini hanya berlaku untuk jadwal dan rute tersebut.")
                                .setNegativeButton("Batal", null)
                                .setPositiveButton("Simpan") { _, _ ->
                                    btnJadwal.isEnabled = false
                                    TarifFirebase.simpanJadwal(tanggal, nomor, asal, tujuan, harga) { berhasil, kesalahan ->
                                        if (!isFinishing && !isDestroyed) {
                                            btnJadwal.isEnabled = true
                                            pesan(if (berhasil) "Tarif jadwal berhasil disimpan." else kesalahan ?: "Tarif belum tersimpan.")
                                        }
                                    }
                                }.show()
                        }.setNegativeButton("Batal", null).show()
                }
            }, hari.get(java.util.Calendar.YEAR), hari.get(java.util.Calendar.MONTH), hari.get(java.util.Calendar.DAY_OF_MONTH)).show()
        }

        val daftarStasiun = listOf(
            "Jakarta",
            "Padalarang",
            "Surabaya",
            "Denpasar"
        )

        val adapterStasiun = NexRailSpinnerAdapter(this, daftarStasiun)

        adapterStasiun.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        spinnerAsal.adapter = adapterStasiun
        spinnerTujuan.adapter = adapterStasiun

        // Pilihan awal: Jakarta → Padalarang.
        spinnerAsal.setSelection(0)
        spinnerTujuan.setSelection(1)

        // Halaman disembunyikan selama hak admin diperiksa.
        halaman.visibility = View.INVISIBLE

        fun aturKolomAktif(aktif: Boolean) {
            etFirst.isEnabled = aktif
            etBisnis.isEnabled = aktif
            etEkonomi.isEnabled = aktif
            btnSimpan.isEnabled = aktif
        }

        aturKolomAktif(false)

        fun kosongkanHarga() {
            etFirst.setText("")
            etBisnis.setText("")
            etEkonomi.setText("")
        }

        fun muatTarif() {
            if (!adminTerverifikasi || sedangMenyimpan) {
                return
            }

            val asal =
                spinnerAsal.selectedItem?.toString() ?: ""

            val tujuan =
                spinnerTujuan.selectedItem?.toString() ?: ""

            // Permintaan lama tidak boleh menimpa rute baru.
            val permintaan = ++nomorPermintaan
            btnCobaLagi.visibility = View.GONE

            kosongkanHarga()
            aturKolomAktif(false)

            if (asal == tujuan) {
                tvKeterangan.text =
                    "Stasiun asal dan tujuan harus berbeda."

                return
            }

            tvKeterangan.text = "Memuat harga..."

            TarifFirebase.ambil(
                asal,
                tujuan
            ) tarif@{ data, error ->

                if (
                    isFinishing ||
                    isDestroyed ||
                    permintaan != nomorPermintaan
                ) {
                    return@tarif
                }

                if (data == null) {
                    tvKeterangan.text =
                        error ?: "Harga belum dapat dimuat."
                    btnCobaLagi.visibility = View.VISIBLE
                    return@tarif
                }

                etFirst.setText(data.first.toString())
                etBisnis.setText(data.bisnis.toString())
                etEkonomi.setText(data.ekonomi.toString())

                tvKeterangan.text =
                    "$asal ↔ $tujuan\n" +
                            "Harga berlaku sama untuk kedua arah."

                aturKolomAktif(true)
            }
        }

        btnCobaLagi.setOnClickListener {
            muatTarif()
        }

        val pemilihRute =
            object : AdapterView.OnItemSelectedListener {

                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    muatTarif()
                }

                override fun onNothingSelected(
                    parent: AdapterView<*>?
                ) {
                    aturKolomAktif(false)
                }
            }

        spinnerAsal.onItemSelectedListener = pemilihRute
        spinnerTujuan.onItemSelectedListener = pemilihRute

        btnSimpan.setOnClickListener {
            val asal =
                spinnerAsal.selectedItem?.toString() ?: ""

            val tujuan =
                spinnerTujuan.selectedItem?.toString() ?: ""

            if (asal == tujuan) {
                pesan("Stasiun asal dan tujuan harus berbeda.")
                return@setOnClickListener
            }

            val first =
                etFirst.text.toString().trim().toIntOrNull()

            val bisnis =
                etBisnis.text.toString().trim().toIntOrNull()

            val ekonomi =
                etEkonomi.text.toString().trim().toIntOrNull()

            val batasHarga = 100_000_000

            if (
                first == null ||
                bisnis == null ||
                ekonomi == null ||
                first !in 1..batasHarga ||
                bisnis !in 1..batasHarga ||
                ekonomi !in 1..batasHarga
            ) {
                pesan(
                    "Isi harga ketiga kelas dengan angka " +
                            "antara 1 dan 100.000.000."
                )

                return@setOnClickListener
            }

            val tarif = DataTarif(
                first = first,
                bisnis = bisnis,
                ekonomi = ekonomi
            )

            sedangMenyimpan = true

            spinnerAsal.isEnabled = false
            spinnerTujuan.isEnabled = false
            aturKolomAktif(false)

            tvKeterangan.text = "Menyimpan harga..."

            TarifFirebase.simpan(
                asal,
                tujuan,
                tarif
            ) { berhasil, error ->

                if (!isFinishing && !isDestroyed) {
                    sedangMenyimpan = false

                    spinnerAsal.isEnabled = true
                    spinnerTujuan.isEnabled = true

                    if (berhasil) {
                        pesan("Harga berhasil disimpan di Firebase.")
                        muatTarif()
                    } else {
                        tvKeterangan.text =
                            error ?: "Harga belum dapat disimpan."

                        // Nilai yang sudah diketik tetap terlihat.
                        aturKolomAktif(true)
                    }
                }
            }
        }

        btnKembali.setOnClickListener {
            finish()
        }

        val auth = FirebaseAuth.getInstance()
        val pengguna = auth.currentUser

        if (pengguna == null) {
            pesan("Silakan masuk sebagai admin terlebih dahulu.")
            finish()
            return
        }

        val uid = pengguna.uid

        // Periksa email dan hak admin sebelum halaman dibuka.
        pengguna.reload()
            .addOnSuccessListener akun@{

                if (isFinishing || isDestroyed) {
                    return@akun
                }

                if (
                    auth.currentUser?.uid != uid ||
                    !pengguna.isEmailVerified
                ) {
                    pesan("Sesi admin tidak tersedia.")
                    finish()
                    return@akun
                }

                FirebaseDatabase.getInstance()
                    .getReference("admins")
                    .child(uid)
                    .get()
                    .addOnSuccessListener admin@{ data ->

                        if (isFinishing || isDestroyed) {
                            return@admin
                        }

                        if (auth.currentUser?.uid != uid) {
                            pesan("Sesi akun berubah.")
                            finish()
                            return@admin
                        }

                        val adminAktif =
                            data.getValue(
                                Boolean::class.java
                            ) == true

                        if (!adminAktif) {
                            pesan(
                                "Akun ini tidak memiliki akses admin."
                            )

                            finish()
                            return@admin
                        }

                        adminTerverifikasi = true
                        halaman.visibility = View.VISIBLE
                        muatTarif()
                    }
                    .addOnFailureListener {
                        if (!isFinishing && !isDestroyed) {
                            pesan(
                                "Hak admin belum dapat diperiksa. " +
                                        "Periksa koneksi internet."
                            )

                            finish()
                        }
                    }
            }
            .addOnFailureListener {
                if (!isFinishing && !isDestroyed) {
                    pesan(
                        "Status akun belum dapat diperiksa. " +
                                "Periksa koneksi internet."
                    )

                    finish()
                }
            }
    }

    private fun pesan(teks: String) {
        Toast.makeText(
            this,
            teks,
            Toast.LENGTH_LONG
        ).show()
    }
}
