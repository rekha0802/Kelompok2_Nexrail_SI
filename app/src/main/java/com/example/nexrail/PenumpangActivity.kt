package com.example.nexrail

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputFilter
import android.text.InputType
import android.view.Gravity
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.auth.FirebaseAuth
import java.text.NumberFormat
import java.util.Locale

class PenumpangActivity : AppCompatActivity() {

    private val kolomNamaAktif = mutableListOf<EditText>()
    private val kolomNikAktif = mutableListOf<EditText>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Status/navigation areas are light on these screens; keep system icons visible.
        androidx.core.view.WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = !NexRailTampilan.gelap(this@PenumpangActivity)
            isAppearanceLightNavigationBars = !NexRailTampilan.gelap(this@PenumpangActivity)
        }
        setContentView(R.layout.activity_penumpang)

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

        val tvPerjalanan: TextView = findViewById(R.id.penumpang_tv_perjalanan)
        val tvDetail: TextView = findViewById(R.id.penumpang_tv_detail)
        val tvKelas: TextView = findViewById(R.id.penumpang_tv_kelas)
        val tvHarga: TextView = findViewById(R.id.penumpang_tv_harga)
        val tvJumlah: TextView = findViewById(R.id.penumpang_tv_jumlah)
        val formContainer: LinearLayout = findViewById(R.id.penumpang_form_container)
        val checkSetuju: CheckBox = findViewById(R.id.penumpang_check_setuju)
        checkSetuju.buttonTintList = null
        checkSetuju.setButtonDrawable(R.drawable.cb_persetujuan_selector)
        val btnTambah: Button = findViewById(R.id.penumpang_btn_tambah)
        val btnLanjut: Button = findViewById(R.id.penumpang_btn_lanjut)
        val btnKembali: Button = findViewById(R.id.penumpang_btn_kembali)

        val uid = FirebaseAuth.getInstance().currentUser?.uid

        if (uid == null) {
            Toast.makeText(
                this,
                "Sesi akun tidak ditemukan. Silakan masuk kembali.",
                Toast.LENGTH_LONG
            ).show()
            finish()
            return
        }

        val asal = intent.getStringExtra("asal") ?: ""
        val tujuan = intent.getStringExtra("tujuan") ?: ""
        val tanggal = intent.getStringExtra("tanggal") ?: ""
        val nomorKereta = intent.getStringExtra("nomor_kereta") ?: ""
        val kelas = intent.getStringExtra("kelas") ?: ""
        val waktuBerangkat = intent.getStringExtra("waktu_berangkat") ?: ""
        val waktuTiba = intent.getStringExtra("waktu_tiba") ?: ""
        val durasiMenit = intent.getIntExtra("durasi_menit", 0)
        val hargaPerOrang = intent.getIntExtra("harga_per_orang", 0)

        if (
            asal.isBlank() ||
            tujuan.isBlank() ||
            tanggal.isBlank() ||
            nomorKereta.isBlank() ||
            kelas.isBlank() ||
            waktuBerangkat.isBlank() ||
            waktuTiba.isBlank() ||
            durasiMenit <= 0 ||
            hargaPerOrang <= 0
        ) {
            Toast.makeText(
                this,
                "Data perjalanan belum lengkap. Pilih jadwal kembali.",
                Toast.LENGTH_LONG
            ).show()
            finish()
            return
        }

        val waktuAsalTampil = formatWaktuUntukStasiun(waktuBerangkat, asal)
        val waktuTujuanTampil = formatWaktuUntukStasiun(waktuTiba, tujuan)

        tvPerjalanan.text = "$asal → $tujuan"
        PerjalananTampilan.pasang(tvDetail, tanggal, formatDurasi(durasiMenit),
            nomorKereta, asal, tujuan, waktuAsalTampil, waktuTujuanTampil)
        tvDetail.visibility = android.view.View.GONE

        tvKelas.text = "Kelas: $kelas"
        tvHarga.text = "${formatRupiah(hargaPerOrang)} / orang"

        val daftarCard = mutableListOf<LinearLayout>()
        val daftarJudul = mutableListOf<TextView>()
        val daftarTombolHapus = mutableListOf<TextView>()
        val daftarKolomNama = kolomNamaAktif
        val daftarKolomNik = kolomNikAktif

        fun perbaruiDaftar() {
            tvJumlah.text = "${daftarCard.size} / 6"

            for (i in daftarJudul.indices) {
                daftarJudul[i].text = "Penumpang ${i + 1}"
                daftarTombolHapus[i].visibility = if (daftarCard.size > 1) android.view.View.VISIBLE else android.view.View.GONE
                daftarTombolHapus[i].contentDescription = "Hapus penumpang ${i + 1}"
            }
        }

        fun buatPillAksi(
            teks: String,
            warnaBg: Int,
            warnaTeks: Int,
            warnaBorder: Int
        ): TextView {
            return TextView(this).apply {
                text = teks
                textSize = 12.5f
                gravity = Gravity.CENTER
                setTextColor(warnaTeks)
                setTypeface(null, android.graphics.Typeface.BOLD)
                val ikon = androidx.appcompat.content.res.AppCompatResources.getDrawable(
                    this@PenumpangActivity,
                    when {
                        teks.contains("Hapus", ignoreCase = true) -> R.drawable.ic_penumpang_hapus
                        teks.contains("Kelola", ignoreCase = true) -> R.drawable.ic_penumpang_edit
                        else -> R.drawable.ic_nexrail_passenger
                    }
                )
                ikon?.mutate()?.setTint(warnaTeks)
                ikon?.setBounds(0, 0, dp(18), dp(18))
                setCompoundDrawablesRelative(ikon, null, null, null)
                compoundDrawablePadding = if (teks == "Hapus") 0 else dp(6)
                if (teks == "Hapus") text = ""
                background = GradientDrawable().apply {
                    setColor(warnaBg)
                    cornerRadius = dp(20).toFloat()
                }
                setPadding(dp(10), dp(6), dp(10), dp(6))
                minHeight = dp(48)
                if (teks == "Hapus") minWidth = dp(48)
                isClickable = true
                isFocusable = true
            }
        }

        fun tambahFormPenumpang(dataAwal: DataPenumpangSementara? = null) {
            if (daftarCard.size >= 6) {
                Toast.makeText(
                    this,
                    "Maksimal 6 penumpang dalam satu pesanan.",
                    Toast.LENGTH_SHORT
                ).show()
                return
            }

            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = GradientDrawable().apply {
                    setColor(0xFFFFFFFF.toInt())
                    cornerRadius = dp(18).toFloat()
                }

                setPadding(0, 0, 0, 0)

                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = dp(8)
                    bottomMargin = dp(8)
                }
            }

            val barisJudul = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val judul = TextView(this).apply {
                text = "Penumpang"
                textSize = 15.5f
                setTextColor(0xFF151D28.toInt())
                setTypeface(null, android.graphics.Typeface.BOLD)
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                )
            }

            val btnHapus = buatPillAksi(
                "Hapus",
                0xFFFBF6EE.toInt(),
                0xFF9A7236.toInt(),
                0xFFE5D5B5.toInt()
            )

            val kolomNama = EditText(this).apply {
                hint = "Nama lengkap"
                background = GradientDrawable().apply {
                    setColor(0xFFF3F5F7.toInt())
                    cornerRadius = dp(16).toFloat()
                }
                setPadding(dp(14), dp(10), dp(14), dp(10))
                minHeight = dp(48)
                textSize = 14f
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PERSON_NAME
                setSingleLine(true)
                setTextColor(0xFF151D28.toInt())
                setHintTextColor(0xFF64748B.toInt())
            }

            val kolomNik = EditText(this).apply {
                hint = "NIK contoh (16 angka)"
                background = GradientDrawable().apply {
                    setColor(0xFFF3F5F7.toInt())
                    cornerRadius = dp(16).toFloat()
                }
                setPadding(dp(14), dp(10), dp(14), dp(10))
                minHeight = dp(48)
                textSize = 14f
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
                inputType = InputType.TYPE_CLASS_NUMBER
                setSingleLine(true)
                setTextColor(0xFF151D28.toInt())
                setHintTextColor(0xFF64748B.toInt())
                filters = arrayOf(InputFilter.LengthFilter(16))
            }

            barisJudul.addView(judul)
            barisJudul.addView(btnHapus)

            card.addView(barisJudul)
            card.addView(kolomNama)
            card.addView(kolomNik)

            btnHapus.setOnClickListener {
                if (daftarCard.size <= 1) {
                    Toast.makeText(
                        this,
                        "Pesanan harus memiliki minimal 1 penumpang.",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@setOnClickListener
                }

                val posisi = daftarCard.indexOf(card)

                if (posisi >= 0) {
                    formContainer.removeView(card)
                    daftarCard.removeAt(posisi)
                    daftarJudul.removeAt(posisi)
                    daftarTombolHapus.removeAt(posisi)
                    daftarKolomNama.removeAt(posisi)
                    daftarKolomNik.removeAt(posisi)
                    perbaruiDaftar()
                }
            }

            formContainer.addView(card)
            daftarCard.add(card)
            daftarJudul.add(judul)
            daftarTombolHapus.add(btnHapus)
            daftarKolomNama.add(kolomNama)
            daftarKolomNik.add(kolomNik)

            if (dataAwal != null) {
                kolomNama.setText(dataAwal.nama)
                kolomNik.setText(dataAwal.nik)
            }

            perbaruiDaftar()
        }

        fun tampilkanDialogPilihPenumpang(tersedia: List<DataPenumpangFirebase>) {
            val wadahUtama = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundColor(0xFFFFFFFF.toInt())
            }

            val headerDialog = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundColor(0xFF151D28.toInt())
                setPadding(dp(20), dp(16), dp(20), dp(16))
            }

            val tvJudulDialog = TextView(this).apply {
                text = "Pilih Penumpang Tersimpan"
                textSize = 17f
                setTextColor(0xFFD4AF6A.toInt())
                setTypeface(null, android.graphics.Typeface.BOLD)
            }

            val tvSubDialog = TextView(this).apply {
                text = "Centang penumpang untuk dimasukkan ke form pemesanan."
                textSize = 12f
                setTextColor(0xFFCBD5E1.toInt())
                setPadding(0, dp(3), 0, 0)
            }

            headerDialog.addView(tvJudulDialog)
            headerDialog.addView(tvSubDialog)
            wadahUtama.addView(headerDialog)

            val scrollDaftar = ScrollView(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(260)
                )
            }

            val listContainer = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(16), dp(12), dp(16), dp(12))
            }

            val daftarCheckBox = mutableListOf<CheckBox>()

            tersedia.forEach { data ->
                val itemCard = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    background = GradientDrawable().apply {
                        setColor(0xFFFAFAFA.toInt())
                        cornerRadius = dp(14).toFloat()
                        setStroke(dp(1), 0xFFE2E8F0.toInt())
                    }
                    setPadding(dp(12), dp(10), dp(12), dp(10))
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply {
                        bottomMargin = dp(8)
                    }
                }

                val infoTeks = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1f
                    ).apply {
                        marginEnd = dp(8)
                    }
                }

                val tvNama = TextView(this).apply {
                    text = data.nama
                    textSize = 14f
                    setTextColor(0xFF151D28.toInt())
                    setTypeface(null, android.graphics.Typeface.BOLD)
                }

                val tvNik = TextView(this).apply {
                    text = "NIK · ${samarkanNik(data.nik)}"
                    textSize = 12f
                    setTextColor(0xFF64748B.toInt())
                    setPadding(0, dp(2), 0, 0)
                }

                infoTeks.addView(tvNama)
                infoTeks.addView(tvNik)

                val cb = CheckBox(this).apply {
                    buttonTintList = null
                    setButtonDrawable(R.drawable.cb_setuju_selector)
                    contentDescription = "Pilih ${data.nama}"
                }

                itemCard.setOnClickListener {
                    cb.isChecked = !cb.isChecked
                }

                itemCard.addView(infoTeks)
                itemCard.addView(cb)
                listContainer.addView(itemCard)
                daftarCheckBox.add(cb)
            }

            scrollDaftar.addView(listContainer)
            wadahUtama.addView(scrollDaftar)

            val dialog = com.google.android.material.dialog.MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_NexRail_Dialog)
                .setView(wadahUtama)
                .setNegativeButton("Batal", null)
                .setPositiveButton("Tambahkan", null)
                .create()

            dialog.setOnShowListener {
                dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.apply {
                    setTextColor(0xFF9A7236.toInt())
                    setTypeface(null, android.graphics.Typeface.BOLD)
                    setOnClickListener {
                        val pilihan = tersedia.filterIndexed { index, _ ->
                            daftarCheckBox[index].isChecked
                        }

                        val kosong = daftarKolomNama.indices.filter { index ->
                            daftarKolomNama[index].text.toString().isBlank() &&
                                    daftarKolomNik[index].text.toString().isBlank()
                        }

                        val kapasitas = kosong.size + 6 - daftarCard.size

                        if (pilihan.isEmpty()) {
                            Toast.makeText(
                                this@PenumpangActivity,
                                "Pilih minimal satu penumpang.",
                                Toast.LENGTH_SHORT
                            ).show()
                        } else if (pilihan.size > kapasitas) {
                            Toast.makeText(
                                this@PenumpangActivity,
                                "Maksimal 6 penumpang dalam satu pesanan.",
                                Toast.LENGTH_LONG
                            ).show()
                        } else {
                            pilihan.forEachIndexed { index, data ->
                                if (index < kosong.size) {
                                    val formIndex = kosong[index]
                                    daftarKolomNama[formIndex].setText(data.nama)
                                    daftarKolomNik[formIndex].setText(data.nik)
                                } else {
                                    tambahFormPenumpang(
                                        DataPenumpangSementara(data.nama, data.nik)
                                    )
                                }
                            }
                            dialog.dismiss()
                        }
                    }
                }

                dialog.getButton(AlertDialog.BUTTON_NEGATIVE)?.apply {
                    setTextColor(0xFF64748B.toInt())
                }
            }

            dialog.show()
        }

        // Chip pill aksi penumpang
        val wadahTombol = btnTambah.parent as? LinearLayout
        if (wadahTombol != null) {
            val barisChipPenumpang = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.START
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    setMargins(0, dp(4), 0, 0)
                }
            }

            val chipPilihTersimpan = buatPillAksi(
                "Pilih Tersimpan",
                0xFFFFFFFF.toInt(),
                0xFF151D28.toInt(),
                0xFFD4AF6A.toInt()
            ).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    marginEnd = dp(8)
                }
            }

            val chipKelola = buatPillAksi(
                "Kelola Daftar",
                0xFFFBF6EE.toInt(),
                0xFF9A7236.toInt(),
                0xFFE5D5B5.toInt()
            )

            barisChipPenumpang.addView(chipPilihTersimpan)
            barisChipPenumpang.addView(chipKelola)

            wadahTombol.addView(barisChipPenumpang, wadahTombol.indexOfChild(btnTambah))

            chipPilihTersimpan.setOnClickListener {
                chipPilihTersimpan.isEnabled = false
                PenumpangFirebase.ambilSemua firebase@{ daftar, error ->
                    if (isFinishing || isDestroyed) return@firebase
                    chipPilihTersimpan.isEnabled = true
                    if (FirebaseAuth.getInstance().currentUser?.uid != uid) {
                        Toast.makeText(
                            this,
                            "Sesi akun berubah. Silakan masuk kembali.",
                            Toast.LENGTH_LONG
                        ).show()
                        return@firebase
                    }
                    if (daftar == null) {
                        Toast.makeText(
                            this,
                            error ?: "Data penumpang belum dapat dimuat.",
                            Toast.LENGTH_LONG
                        ).show()
                        return@firebase
                    }
                    if (daftar.isEmpty()) {
                        Toast.makeText(
                            this,
                            "Belum ada data. Tambahkan di Akun → Daftar Penumpang.",
                            Toast.LENGTH_LONG
                        ).show()
                        return@firebase
                    }
                    val nikTerisi = daftarKolomNik.map { it.text.toString().trim() }.toSet()
                    val tersedia = daftar.filter { it.nik !in nikTerisi }
                    if (tersedia.isEmpty()) {
                        Toast.makeText(
                            this,
                            "Semua penumpang tersimpan sudah ditambahkan.",
                            Toast.LENGTH_SHORT
                        ).show()
                        return@firebase
                    }

                    tampilkanDialogPilihPenumpang(tersedia)
                }
            }

            chipKelola.setOnClickListener {
                startActivity(Intent(this, AkunActivity::class.java))
            }
        }

        val namaTersimpan = savedInstanceState?.getStringArrayList("form_nama")
        val nikTersimpan = savedInstanceState?.getStringArrayList("form_nik")
        if (namaTersimpan != null && nikTersimpan != null &&
            namaTersimpan.size == nikTersimpan.size && namaTersimpan.size in 1..6
        ) {
            for (i in namaTersimpan.indices) {
                tambahFormPenumpang(DataPenumpangSementara(namaTersimpan[i], nikTersimpan[i]))
            }
        } else {
            tambahFormPenumpang()
        }

        btnTambah.setOnClickListener {
            tambahFormPenumpang()
        }

        btnLanjut.setOnClickListener {
            val namaPenumpang = ArrayList<String>()
            val nikPenumpang = ArrayList<String>()
            var dataLengkap = true

            for (i in daftarKolomNama.indices) {
                val nama = daftarKolomNama[i].text.toString().trim()
                val nik = daftarKolomNik[i].text.toString().trim()

                if (nama.isEmpty()) {
                    daftarKolomNama[i].error = "Masukkan nama lengkap"
                    dataLengkap = false
                }

                if (nik.length != 16 || nik.any { karakter -> !karakter.isDigit() }) {
                    daftarKolomNik[i].error = "NIK harus terdiri dari 16 angka"
                    dataLengkap = false
                }

                namaPenumpang.add(nama)
                nikPenumpang.add(nik)
            }

            if (!dataLengkap) {
                Toast.makeText(
                    this,
                    "Periksa kembali data penumpang.",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            if (nikPenumpang.toSet().size != nikPenumpang.size) {
                val nikDuplikat = nikPenumpang.groupingBy { it }.eachCount()
                    .filterValues { it > 1 }.keys
                for (i in nikPenumpang.indices) {
                    if (nikPenumpang[i] in nikDuplikat) {
                        daftarKolomNik[i].error = "NIK ini dipakai lebih dari satu penumpang"
                    }
                }
                Toast.makeText(
                    this,
                    "NIK setiap penumpang harus berbeda.",
                    Toast.LENGTH_LONG
                ).show()
                return@setOnClickListener
            }

            if (!checkSetuju.isChecked) {
                Toast.makeText(
                    this,
                    "Baca dan setujui persyaratan terlebih dahulu.",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            val intentKursi = Intent(this, KursiActivity::class.java).apply {
                intent.extras?.let { dataPerjalanan ->
                    putExtras(dataPerjalanan)
                }
                putExtra("jumlah_penumpang", namaPenumpang.size)
                putStringArrayListExtra("nama_penumpang", namaPenumpang)
                putStringArrayListExtra("nik_penumpang", nikPenumpang)
            }

            startActivity(intentKursi)
        }

        btnKembali.setOnClickListener {
            finish()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putStringArrayList(
            "form_nama",
            ArrayList(kolomNamaAktif.map { it.text.toString() })
        )
        outState.putStringArrayList(
            "form_nik",
            ArrayList(kolomNikAktif.map { it.text.toString() })
        )
        super.onSaveInstanceState(outState)
    }

    private fun samarkanNik(nik: String): String {
        if (nik.length < 8) {
            return "********"
        }
        return nik.take(4) + "********" + nik.takeLast(4)
    }

    private fun formatWaktuUntukStasiun(
        waktuWib: String,
        stasiun: String
    ): String {
        val bagian = waktuWib.split(":")
        if (bagian.size != 2) {
            return waktuWib
        }

        val jam = bagian[0].toIntOrNull() ?: return waktuWib
        val menit = bagian[1].toIntOrNull() ?: return waktuWib

        val totalMenitWib = (jam * 60) + menit
        val totalMenitLokal = if (stasiun == "Denpasar") {
            totalMenitWib + 60
        } else {
            totalMenitWib
        }

        val jamLokal = (totalMenitLokal / 60) % 24
        val menitLokal = totalMenitLokal % 60
        val zona = if (stasiun == "Denpasar") "WITA" else "WIB"

        return String.format(
            Locale("id", "ID"),
            "%02d:%02d %s",
            jamLokal,
            menitLokal,
            zona
        )
    }

    private fun formatDurasi(totalMenit: Int): String {
        val jam = totalMenit / 60
        val menit = totalMenit % 60

        return when {
            jam == 0 -> "$menit menit"
            menit == 0 -> "$jam jam"
            else -> "$jam jam $menit menit"
        }
    }

    private fun formatRupiah(harga: Int): String {
        val format = NumberFormat.getNumberInstance(Locale("id", "ID"))
        return "Rp${format.format(harga)}"
    }

    private fun dp(angka: Int): Int {
        return (angka * resources.displayMetrics.density).toInt()
    }
}
