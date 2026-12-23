package com.example.nexrail

import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

class AdminPesananActivity : AppCompatActivity() {
    private var csvUntukDisimpan: String? = null
    private val simpanCsv = registerForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        val isi = csvUntukDisimpan
        if (uri != null && isi != null) {
            try {
                val output = contentResolver.openOutputStream(uri) ?: error("Tidak dapat membuka file")
                output.bufferedWriter(Charsets.UTF_8).use { it.write(isi) }
                pesan("CSV berhasil disimpan.")
            } catch (e: Exception) {
                pesan("CSV belum berhasil disimpan. Coba lagi.")
            }
        } else if (uri != null) {
            pesan("Data ekspor sudah tidak tersedia. Silakan ekspor kembali.")
        }
        csvUntukDisimpan = null
    }


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_admin_pesanan)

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

        val spinnerStatus: Spinner =
            findViewById(R.id.admin_pesanan_spinner_status)

        val tvKeterangan: TextView =
            findViewById(R.id.admin_pesanan_tv_keterangan)

        val container: LinearLayout =
            findViewById(R.id.admin_pesanan_container)

        val btnKembali: Button =
            findViewById(R.id.admin_pesanan_btn_kembali)

        val daftarStatus = listOf(
            "Semua",
            "Dalam Proses",
            "Lunas",
            "Riwayat"
        )

        val adapter = NexRailSpinnerAdapter(this, daftarStatus)

        adapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        spinnerStatus.adapter = adapter

        val kolomUid = EditText(this).apply {
            hint = "Masukkan UID pengguna"
            setSingleLine(true)
            setTextColor(0xFF151D28.toInt())
            setHintTextColor(0xFF64748B.toInt())
            val d = resources.displayMetrics.density
            setPadding((16*d).toInt(), (12*d).toInt(), (16*d).toInt(), (12*d).toInt())
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(0xFFF3F5F7.toInt()); cornerRadius = 16*d
            }
        }
        val tombolCari = com.google.android.material.button.MaterialButton(this).apply {
            text = "Cari pesanan"; isAllCaps = false; cornerRadius = (22*resources.displayMetrics.density).toInt()
            backgroundTintList = android.content.res.ColorStateList.valueOf(0xFFC59B5F.toInt())
            setTextColor(0xFF151D28.toInt())
            icon = androidx.appcompat.content.res.AppCompatResources.getDrawable(this@AdminPesananActivity, android.R.drawable.ic_menu_search)
            iconTint = android.content.res.ColorStateList.valueOf(0xFF151D28.toInt())
            iconGravity = com.google.android.material.button.MaterialButton.ICON_GRAVITY_TEXT_START
        }
        val tombolSemua = com.google.android.material.button.MaterialButton(this).apply {
            text = "Lihat semua pesanan"; isAllCaps = false; cornerRadius = (22*resources.displayMetrics.density).toInt()
            backgroundTintList = android.content.res.ColorStateList.valueOf(0xFFFBF6EE.toInt())
            setTextColor(0xFF795725.toInt())
            icon = androidx.appcompat.content.res.AppCompatResources.getDrawable(this@AdminPesananActivity, R.drawable.ic_nexrail_info)
            iconTint = android.content.res.ColorStateList.valueOf(0xFF795725.toInt())
            iconGravity = com.google.android.material.button.MaterialButton.ICON_GRAVITY_TEXT_START
        }
        val filterTanggal = EditText(this).apply {
            hint = "Pilih tanggal perjalanan"
            val d = resources.displayMetrics.density
            setPadding((16*d).toInt(), (12*d).toInt(), (16*d).toInt(), (12*d).toInt())
            background = android.graphics.drawable.GradientDrawable().apply { setColor(0xFFF3F5F7.toInt()); cornerRadius = 16*d }
            isFocusable = false
            setTextColor(0xFF151D28.toInt())
            setHintTextColor(0xFF64748B.toInt())
            setOnClickListener {
                val hari = java.util.Calendar.getInstance()
                android.app.DatePickerDialog(this@AdminPesananActivity, { _, y, m, d ->
                    setText(String.format(java.util.Locale.US, "%02d/%02d/%04d", d, m + 1, y))
                }, hari.get(java.util.Calendar.YEAR), hari.get(java.util.Calendar.MONTH), hari.get(java.util.Calendar.DAY_OF_MONTH)).show()
            }
        }
        var bulanDipilih: Int? = null
        var tahunDipilih: Int? = null
        val filterBulan = com.google.android.material.button.MaterialButton(this).apply {
            text = "Semua bulan"
            isAllCaps = false
            cornerRadius = (18 * resources.displayMetrics.density).toInt()
            backgroundTintList = android.content.res.ColorStateList.valueOf(0xFFF3F5F7.toInt())
            setTextColor(0xFF151D28.toInt())
            icon = androidx.appcompat.content.res.AppCompatResources.getDrawable(this@AdminPesananActivity, android.R.drawable.ic_menu_my_calendar)
            iconTint = android.content.res.ColorStateList.valueOf(0xFF9A7236.toInt())
            iconGravity = com.google.android.material.button.MaterialButton.ICON_GRAVITY_TEXT_START
        }
        filterTanggal.setOnClickListener {
            val hari = java.util.Calendar.getInstance()
            android.app.DatePickerDialog(this, { _, y, m, d ->
                bulanDipilih = null; tahunDipilih = null; filterBulan.text = "Semua bulan"
                filterTanggal.setText(String.format(java.util.Locale.US, "%02d/%02d/%04d", d, m + 1, y))
            }, hari.get(java.util.Calendar.YEAR), hari.get(java.util.Calendar.MONTH), hari.get(java.util.Calendar.DAY_OF_MONTH)).show()
        }
        val filterKereta = EditText(this).apply {
            hint = "Cari nomor kereta"
            val d = resources.displayMetrics.density
            setPadding((16*d).toInt(), (12*d).toInt(), (16*d).toInt(), (12*d).toInt())
            background = android.graphics.drawable.GradientDrawable().apply { setColor(0xFFF3F5F7.toInt()); cornerRadius = 16*d }
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = (8*d).toInt() }
            setSingleLine(true)
            setTextColor(0xFF151D28.toInt())
            setHintTextColor(0xFF64748B.toInt())
        }
        val resetFilter = com.google.android.material.button.MaterialButton(this).apply {
            text = "Reset filter"
            isAllCaps = false
            backgroundTintList = android.content.res.ColorStateList.valueOf(0xFFFBF6EE.toInt())
            setTextColor(0xFF795725.toInt())
            icon = androidx.appcompat.content.res.AppCompatResources.getDrawable(this@AdminPesananActivity, android.R.drawable.ic_menu_close_clear_cancel)
        }
        val hasil = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val d = resources.displayMetrics.density
        fun dpUi(n: Int) = (n * d).toInt()
        val filterPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dpUi(16), dpUi(14), dpUi(16), dpUi(14))
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(0xFFFFFFFF.toInt()); cornerRadius = dpUi(22).toFloat()
            }
        }
        filterPanel.addView(TextView(this).apply {
            text = "SARING PESANAN"; textSize = 11f; setTextColor(0xFF9A7236.toInt())
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, 0, 0, dpUi(6))
        })
        filterPanel.addView(filterBulan)
        filterPanel.addView(filterTanggal)
        filterPanel.addView(TextView(this).apply {
            text = "Hapus pilihan tanggal"; textSize = 12f; setTextColor(0xFF795725.toInt())
            gravity = android.view.Gravity.END; setPadding(dpUi(8), dpUi(8), dpUi(8), dpUi(8))
            isClickable = true; isFocusable = true
            setOnClickListener { filterTanggal.text.clear() }
        })
        filterPanel.addView(filterKereta)
        val aksiFilter = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
        }
        resetFilter.text = "Reset"
        resetFilter.cornerRadius = dpUi(18)
        tombolSemua.text = "Muat ulang"
        tombolSemua.cornerRadius = dpUi(18)
        aksiFilter.addView(resetFilter, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dpUi(8) })
        aksiFilter.addView(tombolSemua, LinearLayout.LayoutParams(0, -2, 1f))
        filterPanel.addView(aksiFilter)
        container.addView(filterPanel)
        val tombolCsv = com.google.android.material.button.MaterialButton(this).apply {
            text = "Unduh CSV"; isAllCaps = false; cornerRadius = dpUi(20)
            backgroundTintList = android.content.res.ColorStateList.valueOf(0xFFC59B5F.toInt())
            setTextColor(0xFF151D28.toInt())
            icon = androidx.appcompat.content.res.AppCompatResources.getDrawable(this@AdminPesananActivity, android.R.drawable.stat_sys_download_done)
            iconTint = android.content.res.ColorStateList.valueOf(0xFF151D28.toInt())
            iconGravity = com.google.android.material.button.MaterialButton.ICON_GRAVITY_TEXT_START
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dpUi(12); bottomMargin = dpUi(12) }
        }
        container.addView(tombolCsv)
        container.addView(hasil)
        var daftar = emptyList<com.google.firebase.database.DataSnapshot>()
        var siap = false
        var catatan = ""
        // Hanya untuk tampilan: status Firebase tidak diubah.
        fun statusTampilan(item: com.google.firebase.database.DataSnapshot): String {
            val status = item.child("status").getValue(String::class.java) ?: ""
            val batas = item.child("batas_bayar_epoch").getValue(Long::class.java) ?: 0L
            if (status == "lunas") {
                // Tampilan saja: perjalanan yang waktu tibanya lewat dianggap selesai.
                val tiba = PesananFirebase.waktuTibaEpoch(
                    item.child("tanggal").getValue(String::class.java),
                    item.child("waktu_berangkat").getValue(String::class.java),
                    (item.child("durasi_menit").value as? Number)?.toInt() ?: 0
                )
                if (tiba != null && tiba <= System.currentTimeMillis()) return "selesai"
            }
            return if (status == "dalam_proses" && batas <= System.currentTimeMillis()) "kedaluwarsa" else status
        }
        fun pesananTersaring(): List<com.google.firebase.database.DataSnapshot> {
            val pilihan = spinnerStatus.selectedItem.toString()
            return daftar.filter {
                val status = statusTampilan(it)
                val tanggalCocok = filterTanggal.text.toString().isBlank() ||
                    it.child("tanggal").value?.toString() == filterTanggal.text.toString()
                val keretaCocok = filterKereta.text.toString().isBlank() ||
                    it.child("nomor_kereta").value?.toString()?.contains(filterKereta.text.toString().trim(), true) == true
                val tanggal = it.child("tanggal").value?.toString().orEmpty()
                val tanggalBagian = tanggal.split("/")
                val cocokBulan = bulanDipilih == null || (tanggalBagian.size == 3 &&
                    tanggalBagian[1].toIntOrNull() == bulanDipilih && tanggalBagian[2].toIntOrNull() == tahunDipilih)
                tanggalCocok && keretaCocok && cocokBulan && when (pilihan) {
                    "Dalam Proses" -> status == "dalam_proses"
                    "Lunas" -> status == "lunas"
                    "Riwayat" -> status == "selesai" || status == "dibatalkan" || status == "kedaluwarsa"
                    else -> true
                }
            }
        }
        fun tampilkan() {
            hasil.removeAllViews()
            val cocok = pesananTersaring()
            tvKeterangan.text = "Jumlah pesanan: " + cocok.size + catatan
            for (item in cocok) {
                fun nilai(kunci: String): String = item.child(kunci).value?.toString() ?: "-"
                val harga = (item.child("harga_per_orang").value as? Number)?.toLong()
                val jumlah = (item.child("jumlah_penumpang").value as? Number)?.toLong()
                val total = if (harga != null && jumlah != null && harga >= 0 && jumlah in 1L..6L) {
                    "Rp" + java.text.NumberFormat.getNumberInstance(java.util.Locale("id", "ID")).format(harga * jumlah)
                } else "Belum tersedia"
                val status = when (statusTampilan(item)) {
                    "dalam_proses" -> "Dalam proses"
                    "lunas" -> "Lunas"
                    "selesai" -> "Selesai"
                    "dibatalkan" -> "Dibatalkan"
                    "kedaluwarsa" -> "Waktu pembayaran habis"
                    else -> "Belum diketahui"
                }
                val namaPenumpang = item.child("nama_penumpang").children
                    .map { it.getValue(String::class.java) ?: "Belum tersedia" }.take(6)
                val kursiPenumpang = item.child("kursi_dipilih").children
                    .map { it.getValue(String::class.java) ?: "Belum tersedia" }.take(6)
                val identitasPenumpang = item.child("identitas_tersamarkan").children
                    .map { it.getValue(String::class.java) ?: "Belum tersedia" }.take(6)
                val rincian = if (namaPenumpang.isEmpty()) {
                    "\nRincian penumpang belum tersedia."
                } else {
                    namaPenumpang.mapIndexed { i, nama ->
                        val kursi = kursiPenumpang.getOrNull(i) ?: "Belum tersedia"
                        val identitas = identitasPenumpang.getOrNull(i) ?: "Belum tersedia"
                        val gate = (item.child("gate").child("p${i + 1}").value as? Number)?.toInt()
                        val checkIn = when (gate) { 1 -> "Sudah check-in"; 2 -> "Sudah gate out"; else -> "Belum check-in" }
                        "${i + 1}. $nama · $kursi\n   Identitas: $identitas\n   $checkIn"
                    }.joinToString(separator = "\n", prefix = "\nRincian penumpang:\n")
                }
                val uidPemesan = item.ref.parent?.parent?.key ?: "Tidak tersedia"
                val density = resources.displayMetrics.density
                fun dp(n: Int) = (n * density).toInt()
                fun label(teks: String, ukuran: Float, warna: Int, tebal: Boolean = false) =
                    TextView(this).apply {
                        text = teks
                        textSize = ukuran
                        setTextColor(warna)
                        if (tebal) setTypeface(null, android.graphics.Typeface.BOLD)
                        setLineSpacing(dp(4).toFloat(), 1f)
                    }
                val kartu = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(18), dp(18), dp(18), dp(18))
                    background = android.graphics.drawable.GradientDrawable().apply {
                        setColor(android.graphics.Color.WHITE)
                        cornerRadius = dp(22).toFloat()
                        setStroke(dp(1), 0xFFE8EDF1.toInt())
                    }
                    layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) }
                }
                val header = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = android.view.Gravity.CENTER_VERTICAL
                }
                header.addView(label("PESANAN", 11f, 0xFF9A7236.toInt(), true).apply {
                    layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
                })
                header.addView(label(status, 11f, 0xFF8E6A35.toInt(), true).apply {
                    setPadding(dp(10), dp(5), dp(10), dp(5))
                    background = android.graphics.drawable.GradientDrawable().apply {
                        setColor(0xFFF7F1E7.toInt()); cornerRadius = dp(14).toFloat()
                    }
                })
                kartu.addView(header)
                kartu.addView(label(nilai("asal") + "  →  " + nilai("tujuan"), 18f, 0xFF151D28.toInt(), true).apply {
                    setPadding(0, dp(12), 0, 0)
                })
                kartu.addView(label(nilai("tanggal") + "   •   " + nilai("nomor_kereta") + "   •   " + nilai("kelas"),
                    13f, 0xFF64748B.toInt()).apply { setPadding(0, dp(8), 0, 0) })
                kartu.addView(label("Total  " + total + "   •   " + nilai("jumlah_penumpang") + " penumpang",
                    14f, 0xFF151D28.toInt(), true).apply { setPadding(0, dp(14), 0, 0) })
                kartu.addView(label(rincian.trim(), 13f, 0xFF475569.toInt()).apply {
                    setPadding(0, dp(10), 0, 0)
                })
                if (statusTampilan(item) == "lunas") {
                    namaPenumpang.forEachIndexed { index, nama ->
                        val gate = item.child("gate").child("p${index + 1}")
                        if (!gate.exists()) {
                            val checkIn = com.google.android.material.button.MaterialButton(this).apply {
                                text = "Check-in ${index + 1} · $nama"
                                isAllCaps = false
                                setTextColor(0xFF795725.toInt())
                                backgroundTintList = android.content.res.ColorStateList.valueOf(0xFFFBF6EE.toInt())
                                cornerRadius = dp(14)
                                icon = androidx.appcompat.content.res.AppCompatResources.getDrawable(this@AdminPesananActivity, android.R.drawable.checkbox_on_background)
                                iconTint = android.content.res.ColorStateList.valueOf(0xFF795725.toInt())
                            }
                            checkIn.setOnClickListener {
                                com.google.android.material.dialog.MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_NexRail_Dialog)
                                    .setTitle("Validasi tiket")
                                    .setMessage("Pastikan identitas dan tiket $nama sesuai. Tandai penumpang ini sudah check-in?")
                                    .setNegativeButton("Batal", null)
                                    .setPositiveButton("Check-in") { _, _ ->
                                        checkIn.isEnabled = false
                                        gate.ref.runTransaction(object : com.google.firebase.database.Transaction.Handler {
                                            override fun doTransaction(current: com.google.firebase.database.MutableData): com.google.firebase.database.Transaction.Result {
                                                if (current.value != null) return com.google.firebase.database.Transaction.abort()
                                                current.value = 1
                                                return com.google.firebase.database.Transaction.success(current)
                                            }
                                            override fun onComplete(error: com.google.firebase.database.DatabaseError?, committed: Boolean, snapshot: com.google.firebase.database.DataSnapshot?) {
                                                if (isFinishing || isDestroyed) return
                                                checkIn.isEnabled = true
                                                if (error != null) { pesan("Check-in gagal. Pastikan tiket lunas, belum berangkat, dan aturan Firebase sudah diperbarui."); return }
                                                if (!committed) { pesan("Penumpang sudah check-in atau status berubah."); return }
                                                pesan("Check-in berhasil.")
                                                item.ref.get().addOnSuccessListener { baru ->
                                                    if (!isFinishing && !isDestroyed) {
                                                        daftar = daftar.map { if (it.ref == item.ref) baru else it }
                                                        tampilkan()
                                                    }
                                                }
                                            }
                                        })
                                    }.show()
                            }
                            kartu.addView(checkIn)
                        }
                    }
                }
                val idLengkap = item.key.orEmpty()
                val kodeRingkas = if (idLengkap.length > 12) {
                    idLengkap.take(12).uppercase() + "…"
                } else idLengkap.ifBlank { "-" }
                kartu.addView(label("Kode ringkas: $kodeRingkas  ›\nKetuk untuk ID lengkap",
                    12f, 0xFF795725.toInt(), true).apply {
                    setPadding(0, dp(14), 0, dp(4))
                    isClickable = true
                    isFocusable = true
                    setOnClickListener {
                        com.google.android.material.dialog.MaterialAlertDialogBuilder(
                            this@AdminPesananActivity, R.style.ThemeOverlay_NexRail_Dialog
                        ).setTitle("Identitas pesanan")
                            .setMessage("Kode ringkas: $kodeRingkas\n\nID lengkap:\n$idLengkap\n\nUID akun:\n$uidPemesan")
                            .setNegativeButton("Tutup", null)
                            .setPositiveButton("Salin ID") { _, _ ->
                                val clipboard = this@AdminPesananActivity.getSystemService(
                                    android.content.Context.CLIPBOARD_SERVICE
                                ) as android.content.ClipboardManager
                                clipboard.setPrimaryClip(android.content.ClipData.newPlainText("ID pesanan", idLengkap))
                                pesan("ID pesanan disalin.")
                            }
                            .show()
                    }
                })
                hasil.addView(kartu)
            }
        }
        filterBulan.setOnClickListener {
            val sekarang = java.util.Calendar.getInstance()
            val namaBulan = java.text.DateFormatSymbols(java.util.Locale("id", "ID")).months.take(12).toTypedArray()
            val pilihanBulan = android.widget.NumberPicker(this).apply {
                minValue = 1; maxValue = 12; displayedValues = namaBulan
                value = bulanDipilih ?: (sekarang.get(java.util.Calendar.MONTH) + 1)
                wrapSelectorWheel = false
            }
            val pilihanTahun = android.widget.NumberPicker(this).apply {
                minValue = 2000; maxValue = 2100
                value = tahunDipilih ?: sekarang.get(java.util.Calendar.YEAR)
                wrapSelectorWheel = false
            }
            val picker = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = android.view.Gravity.CENTER
                addView(pilihanBulan); addView(pilihanTahun)
            }
            com.google.android.material.dialog.MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_NexRail_Dialog)
                .setTitle("Pilih bulan perjalanan").setView(picker)
                .setNeutralButton("Semua bulan") { _, _ ->
                    bulanDipilih = null; tahunDipilih = null; filterBulan.text = "Semua bulan"
                    filterTanggal.text.clear()
                    if (siap) tampilkan()
                }
                .setNegativeButton("Batal", null)
                .setPositiveButton("Terapkan") { _, _ ->
                    pilihanBulan.clearFocus(); pilihanTahun.clearFocus()
                    bulanDipilih = pilihanBulan.value; tahunDipilih = pilihanTahun.value
                    filterTanggal.text.clear()
                    filterBulan.text = "${namaBulan[pilihanBulan.value - 1]} ${pilihanTahun.value}"
                    if (siap) tampilkan()
                }.show()
        }
        tombolCsv.setOnClickListener {
            if (!siap) { pesan("Tunggu sampai daftar pesanan selesai dimuat."); return@setOnClickListener }
            if (catatan.contains("Sebagian data gagal")) {
                pesan("Sebagian data gagal dimuat. Muat ulang sebelum mengunduh.")
                return@setOnClickListener
            }
            val data = pesananTersaring()
            if (data.isEmpty()) { pesan("Tidak ada pesanan untuk filter ini."); return@setOnClickListener }
            fun sel(value: Any?): String {
                var text = value?.toString().orEmpty().replace("\r", " ").replace("\n", " ")
                if (text.trimStart().firstOrNull() in listOf('=', '+', '-', '@')) text = "'" + text
                return "\"" + text.replace("\"", "\"\"") + "\""
            }
            val baris = mutableListOf<List<Any?>>()
            baris.add(listOf("ID Pesanan", "UID Pemesan", "Tanggal Perjalanan", "Nomor Kereta", "Asal", "Tujuan", "Berangkat", "Tiba", "Kelas", "Nama Penumpang", "Identitas Tersamarkan", "Kursi", "Check-in", "Jumlah Penumpang", "Harga per Orang", "Total Pesanan", "Status Tersimpan", "Status Tampilan", "Metode Simulasi", "Bank Simulasi"))
            for (item in data) {
                fun nilai(kunci: String): Any? = item.child(kunci).value
                val nama = item.child("nama_penumpang").children.map { it.value?.toString().orEmpty() }
                val kursi = item.child("kursi_dipilih").children.map { it.value?.toString().orEmpty() }
                val identitas = item.child("identitas_tersamarkan").children.map { it.value?.toString().orEmpty() }
                val jumlah = (nilai("jumlah_penumpang") as? Number)?.toLong()
                val harga = (nilai("harga_per_orang") as? Number)?.toLong()
                val total = if (jumlah != null && harga != null && jumlah in 1L..6L && harga >= 0) jumlah * harga else null
                for (i in 0 until maxOf(nama.size, 1)) {
                    val gate = (item.child("gate").child("p${i + 1}").value as? Number)?.toInt()
                    val checkIn = when (gate) { 1 -> "Sudah check-in"; 2 -> "Sudah gate out"; else -> "Belum check-in" }
                    baris.add(listOf(item.key, item.ref.parent?.parent?.key, nilai("tanggal"), nilai("nomor_kereta"), nilai("asal"), nilai("tujuan"), nilai("waktu_berangkat"), nilai("waktu_tiba"), nilai("kelas"), nama.getOrNull(i), identitas.getOrNull(i), kursi.getOrNull(i), checkIn, jumlah, harga, total, nilai("status"), statusTampilan(item), nilai("metode_pembayaran"), nilai("bank_pembayaran")))
                }
            }
            csvUntukDisimpan = "\uFEFF" + baris.joinToString("\r\n", postfix = "\r\n") { row -> row.joinToString(",") { sel(it) } }
            val periode = if (bulanDipilih != null && tahunDipilih != null) "-${tahunDipilih}-${bulanDipilih.toString().padStart(2, '0')}" else "-semua"
            simpanCsv.launch("pesanan-nexrail$periode.csv")
        }
        val penyaring = object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { if (siap) tampilkan() }
            override fun afterTextChanged(s: android.text.Editable?) {}
        }
        filterTanggal.addTextChangedListener(penyaring)
        filterKereta.addTextChangedListener(penyaring)
        resetFilter.setOnClickListener {
            bulanDipilih = null; tahunDipilih = null; filterBulan.text = "Semua bulan"
            filterTanggal.text.clear(); filterKereta.text.clear(); spinnerStatus.setSelection(0)
            if (siap) tampilkan()
        }
        spinnerStatus.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) { if (siap) tampilkan() }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        tombolCari.setOnClickListener {
            val uidTarget = kolomUid.text.toString().trim()
            if (!uidTarget.matches(Regex("[A-Za-z0-9_-]{1,128}"))) {
                pesan("Masukkan UID pengguna yang benar.")
                return@setOnClickListener
            }
            siap = false
            catatan = ""
            hasil.removeAllViews()
            tvKeterangan.text = "Memuat pesanan..."
            tombolCari.isEnabled = false
            tombolSemua.isEnabled = false
            FirebaseDatabase.getInstance().getReference("users").child(uidTarget).child("pesanan").get()
                .addOnSuccessListener { data ->
                    if (!isFinishing && !isDestroyed) {
                        tombolCari.isEnabled = true
                        tombolSemua.isEnabled = true
                        daftar = data.children.toList()
                        siap = true
                        tampilkan()
                    }
                }.addOnFailureListener {
                    if (!isFinishing && !isDestroyed) {
                        tombolCari.isEnabled = true
                        tombolSemua.isEnabled = true
                        tvKeterangan.text = "Pesanan belum dapat dimuat. Periksa koneksi dan Rules Firebase."
                    }
                }
        }

        tombolSemua.setOnClickListener {
            siap = false
            catatan = ""
            hasil.removeAllViews()
            tvKeterangan.text = "Memuat daftar pengguna..."
            tombolCari.isEnabled = false
            tombolSemua.isEnabled = false
            val db = FirebaseDatabase.getInstance()
            db.getReference("indeks_pengguna").get()
                .addOnSuccessListener { indeks ->
                    if (isFinishing || isDestroyed) return@addOnSuccessListener
                    val pengguna = indeks.children.mapNotNull { it.key }
                    if (pengguna.isEmpty()) {
                        tombolCari.isEnabled = true
                        tombolSemua.isEnabled = true
                        tvKeterangan.text = "Belum ada pengguna terindeks. Akun pengguna perlu masuk ulang agar tercatat."
                    } else {
                        val kumpulan = mutableListOf<com.google.firebase.database.DataSnapshot>()
                        var sisa = pengguna.size
                        var gagal = 0
                        fun selesaiSatu() {
                            sisa--
                            if (sisa == 0 && !isFinishing && !isDestroyed) {
                                tombolCari.isEnabled = true
                                tombolSemua.isEnabled = true
                                daftar = kumpulan.toList()
                                catatan = if (gagal > 0) "\nSebagian data gagal dimuat: $gagal akun." else "\nHanya akun yang sudah terindeks yang ditampilkan."
                                siap = true
                                tampilkan()
                            }
                        }
                        for (uidTarget in pengguna) {
                            db.getReference("users").child(uidTarget).child("pesanan").get()
                                .addOnSuccessListener { data ->
                                    kumpulan.addAll(data.children.toList())
                                    selesaiSatu()
                                }.addOnFailureListener {
                                    gagal++
                                    selesaiSatu()
                                }
                        }
                    }
                }.addOnFailureListener {
                    if (!isFinishing && !isDestroyed) {
                        tombolCari.isEnabled = true
                        tombolSemua.isEnabled = true
                        tvKeterangan.text = "Daftar pengguna belum dapat dimuat. Periksa koneksi dan Rules Firebase."
                    }
                }
        }

        btnKembali.setOnClickListener {
            finish()
        }

        /*
         * Sembunyikan halaman sampai akun dan hak admin
         * selesai diperiksa.
         */
        halaman.visibility = View.INVISIBLE

        val auth = FirebaseAuth.getInstance()
        val pengguna = auth.currentUser

        if (pengguna == null) {
            pesan("Silakan masuk sebagai admin terlebih dahulu.")
            finish()
            return
        }

        val uid = pengguna.uid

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

                        halaman.visibility = View.VISIBLE
                        tombolSemua.performClick()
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
