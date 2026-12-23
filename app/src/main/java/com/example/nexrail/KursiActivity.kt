package com.example.nexrail

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.auth.FirebaseAuth

class KursiActivity : AppCompatActivity() {

    private val kursiDipilih = arrayListOf<String>()

    private var posisiGerbongDipilih = 0
    private var nomorPermintaanKursi = 0
    private var muatKursiSaatResume: (() -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_kursi)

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

        val tvPerjalanan: TextView =
            findViewById(R.id.kursi_tv_perjalanan)

        val tvKeterangan: TextView =
            findViewById(R.id.kursi_tv_keterangan)

        val tvDipilih: TextView =
            findViewById(R.id.kursi_tv_dipilih)

        val kursiContainer: LinearLayout =
            findViewById(R.id.kursi_container)

        val btnLanjut: Button =
            findViewById(R.id.kursi_btn_lanjut)

        val btnKembali: Button =
            findViewById(R.id.kursi_btn_kembali)

        val nomorKereta =
            intent.getStringExtra("nomor_kereta") ?: ""

        val kelas =
            intent.getStringExtra("kelas") ?: ""

        val tanggal =
            intent.getStringExtra("tanggal") ?: ""

        val asal =
            intent.getStringExtra("asal") ?: ""

        val tujuan =
            intent.getStringExtra("tujuan") ?: ""

        val jumlahPenumpang = intent.getIntExtra(
            "jumlah_penumpang",
            0
        )

        val namaPenumpang = intent.getStringArrayListExtra(
            "nama_penumpang"
        )

        if (
            nomorKereta.isBlank() ||
            kelas.isBlank() ||
            jumlahPenumpang !in 1..6 ||
            namaPenumpang == null ||
            namaPenumpang.size != jumlahPenumpang
        ) {
            Toast.makeText(
                this,
                "Data perjalanan atau penumpang belum lengkap.",
                Toast.LENGTH_SHORT
            ).show()

            finish()
            return
        }

        val uidKursi = FirebaseAuth.getInstance().currentUser?.uid
        if (uidKursi == null) {
            Toast.makeText(this, "Silakan masuk kembali.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        val kursiTerpakaiAkun = mutableSetOf<String>()
        val kursiTerpakaiBersama = mutableSetOf<String>()
        val kursiNonaktif = mutableSetOf<String>()
        val alasanGerbongDitutup = mutableMapOf<Int, String>()
        kursiContainer.visibility = View.INVISIBLE
        btnLanjut.isEnabled = false
        tvKeterangan.text = "Memuat tiket akun..."

        // Pembagian gerbong sesuai kelas.
        val daftarGerbong = when (kelas) {
            "First Class" -> listOf(1)
            "Bisnis" -> listOf(2)
            "Ekonomi Premium", "Ekonomi" -> listOf(3, 4, 5, 6, 7, 8)
            else -> emptyList()
        }

        if (daftarGerbong.isEmpty()) {
            Toast.makeText(
                this,
                "Kelas perjalanan tidak ditemukan.",
                Toast.LENGTH_SHORT
            ).show()

            finish()
            return
        }

        val warnaKelas = when (kelas) {
            "First Class" -> 0xFF9A7236.toInt()
            "Bisnis" -> 0xFF355F7D.toInt()
            else -> 0xFF426F5A.toInt()
        }
        val warnaLembut = when (kelas) {
            "First Class" -> 0xFFFBF3E4.toInt()
            "Bisnis" -> 0xFFEAF1F6.toInt()
            else -> 0xFFEBF3EE.toInt()
        }
        val infoKelas = when (kelas) {
            "First Class" -> "Gerbong 1 · First Class · Formasi 1–2"
            "Bisnis" -> "Gerbong 2 · Bisnis · Formasi 2–2"
            else -> "Gerbong 3–8 · Ekonomi Premium · Formasi 3–2"
        }
        findViewById<TextView>(R.id.kursi_tv_kelas).apply {
            text = kelas.uppercase(java.util.Locale("id", "ID"))
            setTextColor(warnaKelas)
            background = GradientDrawable().apply { setColor(warnaLembut); cornerRadius = dp(14).toFloat() }
        }

        // Mengembalikan pilihan saat layar diputar.
        val kursiTersimpan = savedInstanceState
            ?.getStringArrayList("kursi_terpilih")

        if (kursiTersimpan != null) {
            kursiDipilih.clear()
            kursiDipilih.addAll(kursiTersimpan)
        }

        posisiGerbongDipilih = savedInstanceState
            ?.getInt("posisi_gerbong", 0)
            ?: 0

        if (posisiGerbongDipilih !in daftarGerbong.indices) {
            posisiGerbongDipilih = 0
        }

        tvPerjalanan.text = "$nomorKereta · $kelas"

        tvKeterangan.text =
            "Pilih $jumlahPenumpang kursi sesuai urutan penumpang."

        kursiContainer.removeAllViews()

        kursiContainer.addView(TextView(this).apply {
            text = infoKelas
            textSize = 13f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(warnaKelas)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = GradientDrawable().apply { setColor(warnaLembut); cornerRadius = dp(14).toFloat() }
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(14) }
        })

        val tvPilihGerbong = TextView(this).apply {
            text = "Pilih Gerbong"
            textSize = 15f
            setTextColor(0xFF151D28.toInt())
            setTypeface(null, android.graphics.Typeface.BOLD)
        }

        kursiContainer.addView(tvPilihGerbong)

        if (daftarGerbong.size > 1) {
            kursiContainer.addView(TextView(this).apply {
                text = "Ketuk nomor gerbong · geser untuk melihat lainnya"
                textSize = 12f
                setTextColor(0xFF64748B.toInt())
                setPadding(0, dp(5), 0, dp(4))
            })
        }
        val daftarTombolGerbong = mutableListOf<com.google.android.material.button.MaterialButton>()
        val barisGerbong = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val gulirGerbong = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            isFillViewport = false
            addView(barisGerbong)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6); bottomMargin = dp(4) }
        }
        kursiContainer.addView(gulirGerbong)
        daftarGerbong.forEachIndexed { posisi, nomor ->
            val tombol = com.google.android.material.button.MaterialButton(this).apply {
                text = nomor.toString().padStart(2, '0')
                contentDescription = "Gerbong $nomor, $kelas"
                textSize = 14f
                isAllCaps = false
                insetTop = 0
                insetBottom = 0
                minWidth = 0
                minimumWidth = 0
                setPadding(0, 0, 0, 0)
                cornerRadius = dp(14)
                layoutParams = LinearLayout.LayoutParams(dp(48), dp(48)).apply { marginEnd = dp(8) }
            }
            daftarTombolGerbong.add(tombol)
            barisGerbong.addView(tombol)
        }

        val formasi = when (kelas) {
            "First Class" -> "1–2"
            "Bisnis" -> "2–2"
            else -> "3–2"
        }

        val tvPanduan = TextView(this).apply {
            text =
                "Garis emas di sisi luar adalah jendela. " +
                        "Bagian tengah adalah lorong ($formasi). " +
                        "X = terpakai berdasarkan data yang dapat dimuat. " +
                        "Kursi dikunci saat menuju pembayaran."

            textSize = 12f
            setTextColor(0xFF64748B.toInt())
            setPadding(0, dp(8), 0, dp(8))
        }

        kursiContainer.addView(tvPanduan)

        val denahContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        kursiContainer.addView(denahContainer)

        fun perbaruiKeteranganPilihan() {
            if (kursiDipilih.isEmpty()) {
                tvDipilih.text = "Kursi Dipilih: Belum Ada"
                return
            }

            val hasil = StringBuilder()

            for (i in kursiDipilih.indices) {
                hasil.append(
                    "${namaPenumpang[i]}: ${kursiDipilih[i]}"
                )

                if (i < kursiDipilih.size - 1) {
                    hasil.append("\n")
                }
            }

            tvDipilih.text = hasil.toString()
        }

        fun tampilkanDenah(nomorGerbong: Int) {
            denahContainer.removeAllViews()

            val kursiTerpakai = kursiTerpakaiAkun + kursiTerpakaiBersama + kursiNonaktif + TiketSementara.kursiTerpakaiSimulasi(
                tanggal,
                nomorKereta,
                asal,
                tujuan
            )

            val tvGerbong = TextView(this).apply {
                text = "GERBONG $nomorGerbong  ·  ${kelas.uppercase(java.util.Locale("id", "ID"))}"
                textSize = 13f
                gravity = Gravity.CENTER
                setTextColor(warnaKelas)
                setTypeface(null, android.graphics.Typeface.BOLD)
                setPadding(dp(10), dp(10), dp(10), dp(10))
                background = GradientDrawable().apply { setColor(warnaLembut); cornerRadius = dp(12).toFloat() }
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) }
            }

            denahContainer.addView(tvGerbong)
            val alasanDitutup = alasanGerbongDitutup[nomorGerbong]
            if (alasanDitutup != null) {
                denahContainer.addView(TextView(this).apply {
                    text = "Gerbong belum tersedia untuk pemesanan baru\n\n$alasanDitutup\n\nSilakan pilih gerbong atau jadwal lain."
                    textSize = 14f
                    setTextColor(0xFF475569.toInt())
                    setLineSpacing(dp(4).toFloat(), 1f)
                    setPadding(dp(16), dp(16), dp(16), dp(16))
                    background = GradientDrawable().apply { setColor(0xFFFBF6EE.toInt()); cornerRadius = dp(16).toFloat() }
                    layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) }
                })
                return
            }

            val hurufKursi = when (kelas) {
                "First Class" -> listOf("A", "D", "E")
                "Bisnis" -> listOf("A", "B", "D", "E")
                else -> listOf("A", "B", "C", "D", "E")
            }

            val jumlahKursiKiri = when (kelas) {
                "First Class" -> 1
                "Bisnis" -> 2
                else -> 3
            }

            for (baris in 1..6) {
                val barisKursi = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                }

                // Jendela kiri.
                val jendelaKiri = View(this).apply {
                    setBackgroundColor(0xFFD4AF6A.toInt())
                    layoutParams = LinearLayout.LayoutParams(
                        dp(3),
                        dp(36)
                    ).apply {
                        marginEnd = dp(3)
                    }
                }

                barisKursi.addView(jendelaKiri)

                for (i in hurufKursi.indices) {
                    // Lorong berada di antara kelompok kursi kiri dan kanan.
                    if (i == jumlahKursiKiri) {
                        val lorong = TextView(this).apply {
                            text = "│"
                            textSize = 15f
                            gravity = Gravity.CENTER
                            setTextColor(0xFFCBD5E1.toInt())
                            layoutParams = LinearLayout.LayoutParams(
                                dp(20),
                                dp(44)
                            )
                        }

                        barisKursi.addView(lorong)
                    }

                    val nomorKursi = "$baris${hurufKursi[i]}"
                    val kodeKursi = "G$nomorGerbong-$nomorKursi"
                    val sudahTerpakai = kodeKursi in kursiTerpakai

                    val tombolKursi = com.google.android.material.button.MaterialButton(this).apply {
                        text = if (sudahTerpakai) "X" else nomorKursi
                        textSize = 11.5f
                        isAllCaps = false
                        isEnabled = !sudahTerpakai

                        if (sudahTerpakai) {
                            contentDescription = "$kodeKursi terpakai"
                        }

                        minWidth = 0
                        minimumWidth = 0
                        setPadding(0, 0, 0, 0)
                        insetTop = 0
                        insetBottom = 0
                        cornerRadius = dp(12)

                        layoutParams = LinearLayout.LayoutParams(
                            0,
                            dp(44),
                            1f
                        ).apply {
                            setMargins(
                                dp(1.5f),
                                dp(2.5f),
                                dp(1.5f),
                                dp(2.5f)
                            )
                        }
                    }

                    fun perbaruiWarnaTombol() {
                        when {
                            sudahTerpakai -> {
                                tombolKursi.backgroundTintList =
                                    ColorStateList.valueOf(0xFF94A3B8.toInt())
                                tombolKursi.setTextColor(0xFFFFFFFF.toInt())
                            }
                            kursiDipilih.contains(kodeKursi) -> {
                                tombolKursi.backgroundTintList =
                                    ColorStateList.valueOf(warnaKelas)
                                tombolKursi.setTextColor(0xFFFFFFFF.toInt())
                            }
                            else -> {
                                tombolKursi.backgroundTintList =
                                    ColorStateList.valueOf(warnaLembut)
                                tombolKursi.setTextColor(0xFF151D28.toInt())
                            }
                        }
                    }

                    perbaruiWarnaTombol()

                    if (!sudahTerpakai) {
                        tombolKursi.setOnClickListener {
                            if (kursiDipilih.contains(kodeKursi)) {
                                kursiDipilih.remove(kodeKursi)
                            } else if (kursiDipilih.size < jumlahPenumpang) {
                                kursiDipilih.add(kodeKursi)
                            } else {
                                Toast.makeText(
                                    this,
                                    "Jumlah kursi sudah sesuai jumlah penumpang.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }

                            perbaruiWarnaTombol()
                            perbaruiKeteranganPilihan()
                        }
                    }

                    barisKursi.addView(tombolKursi)
                }

                // Jendela kanan.
                val jendelaKanan = View(this).apply {
                    setBackgroundColor(0xFFD4AF6A.toInt())
                    layoutParams = LinearLayout.LayoutParams(
                        dp(3),
                        dp(36)
                    ).apply {
                        marginStart = dp(3)
                    }
                }

                barisKursi.addView(jendelaKanan)

                denahContainer.addView(barisKursi)
            }
        }

        fun perbaruiTombolGerbong() {
            daftarTombolGerbong.forEachIndexed { posisi, tombol ->
                val dipilih = posisi == posisiGerbongDipilih
                tombol.backgroundTintList = ColorStateList.valueOf(if (dipilih) warnaKelas else warnaLembut)
                tombol.setTextColor(if (dipilih) 0xFFFFFFFF.toInt() else warnaKelas)
                tombol.isSelected = dipilih
                tombol.contentDescription = "Gerbong ${daftarGerbong[posisi]}, $kelas" + if (dipilih) ", dipilih" else ""
            }
        }
        daftarTombolGerbong.forEachIndexed { posisi, tombol ->
            tombol.setOnClickListener {
                posisiGerbongDipilih = posisi
                perbaruiTombolGerbong()
                tampilkanDenah(daftarGerbong[posisi])
            }
        }
        perbaruiTombolGerbong()
        tampilkanDenah(daftarGerbong[posisiGerbongDipilih])

        perbaruiKeteranganPilihan()

        fun muatKursiAkun() {
            val permintaan = ++nomorPermintaanKursi
            kursiContainer.visibility = View.INVISIBLE
            btnLanjut.isEnabled = false
            tvKeterangan.text = "Memuat tiket akun..."
            PesananFirebase.ambilSemua { daftar, kesalahan ->
                if (!isFinishing && !isDestroyed && permintaan == nomorPermintaanKursi) {
                    if (FirebaseAuth.getInstance().currentUser?.uid != uidKursi) {
                        Toast.makeText(this, "Sesi akun berubah. Silakan masuk lagi.", Toast.LENGTH_LONG).show()
                        finish()
                    } else if (daftar == null) {
                        com.google.android.material.dialog.MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_NexRail_Dialog)
                            .setTitle("Tiket belum dapat dimuat")
                            .setMessage(kesalahan ?: "Periksa koneksi internet.")
                            .setCancelable(false)
                            .setPositiveButton("Coba lagi") { _, _ -> muatKursiAkun() }
                            .setNegativeButton("Kembali") { _, _ -> finish() }
                            .show()
                    } else {
                        kursiTerpakaiAkun.clear()
                        val stasiun = JadwalDasar.stasiun
                        val mulai = stasiun.indexOf(asal)
                        val akhir = stasiun.indexOf(tujuan)
                        for (item in daftar) {
                            val status = item["status"] as? String
                            val batas = (item["batas_bayar_epoch"] as? Number)?.toLong() ?: 0L
                            val masihMenunggu = status == "dalam_proses" && batas > System.currentTimeMillis()
                            if (status != "lunas" && status != "selesai" && !masihMenunggu) continue
                            if (item["tanggal"] != tanggal || item["nomor_kereta"] != nomorKereta) continue
                            val dari = stasiun.indexOf(item["asal"] as? String ?: "")
                            val ke = stasiun.indexOf(item["tujuan"] as? String ?: "")
                            if (mulai < 0 || akhir < 0 || dari < 0 || ke < 0 || mulai == akhir || dari == ke) continue
                            val bertumpuk = maxOf(minOf(mulai, akhir), minOf(dari, ke)) <
                                    minOf(maxOf(mulai, akhir), maxOf(dari, ke))
                            if (bertumpuk) {
                                val kursi = item["kursi_dipilih"] as? List<*> ?: emptyList<Any>()
                                kursiTerpakaiAkun.addAll(kursi.filterIsInstance<String>())
                            }
                        }
                        KursiBersamaFirebase.bacaTerpakai(tanggal, nomorKereta, asal, tujuan) { bersama, errorBersama ->
                            if (!isFinishing && !isDestroyed && permintaan == nomorPermintaanKursi) {
                                if (FirebaseAuth.getInstance().currentUser?.uid != uidKursi) {
                                    Toast.makeText(this, "Sesi akun berubah. Silakan masuk lagi.", Toast.LENGTH_LONG).show()
                                    finish()
                                } else if (bersama == null) {
                                    com.google.android.material.dialog.MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_NexRail_Dialog)
                                        .setTitle("Kursi bersama belum dapat dimuat")
                                        .setMessage(errorBersama ?: "Periksa koneksi internet.")
                                        .setCancelable(false)
                                        .setPositiveButton("Coba lagi") { _, _ -> muatKursiAkun() }
                                        .setNegativeButton("Kembali") { _, _ -> finish() }
                                        .show()
                                } else {
                                    com.google.firebase.database.FirebaseDatabase.getInstance().getReference("operasional/master").get()
                                        .addOnSuccessListener { konfigurasi ->
                                    if (isFinishing || isDestroyed || permintaan != nomorPermintaanKursi || FirebaseAuth.getInstance().currentUser?.uid != uidKursi) return@addOnSuccessListener
                                    kursiNonaktif.clear()
                                    val tanggalKunci = JadwalHarian.kunci(tanggal)
                                    val gerbongDitutup = konfigurasi.child("gerbong_nonaktif")
                                        .child(tanggalKunci ?: "tanggal_tidak_valid").child(nomorKereta)
                                    val alasan = konfigurasi.child("gerbong_alasan")
                                        .child(tanggalKunci ?: "tanggal_tidak_valid").child(nomorKereta)
                                    alasanGerbongDitutup.clear()
                                    for (gerbong in 1..8) {
                                        if (gerbongDitutup.child("G$gerbong").getValue(Boolean::class.java) == true) {
                                            alasanGerbongDitutup[gerbong] = alasan.child("G$gerbong").getValue(String::class.java)
                                                ?.trim()?.take(120)?.takeIf { it.isNotEmpty() } ?: "Penyesuaian operasional."
                                            for (baris in 1..6) for (huruf in "ABCDE") kursiNonaktif.add("G$gerbong-$baris$huruf")
                                        }
                                    }
                                    kursiTerpakaiBersama.clear()
                                    kursiTerpakaiBersama.addAll(bersama)
                                    val semuaTerpakai = kursiTerpakaiAkun + kursiTerpakaiBersama + kursiNonaktif
                                    val dihapus = kursiDipilih.removeAll(semuaTerpakai)
                                    if (dihapus) Toast.makeText(this, "Pilihan kursi yang sudah terpakai dihapus.", Toast.LENGTH_LONG).show()
                                    perbaruiKeteranganPilihan()
                                    tampilkanDenah(daftarGerbong[posisiGerbongDipilih])
                                    kursiContainer.visibility = View.VISIBLE
                                    tvKeterangan.text = "Pilih $jumlahPenumpang kursi. Kursi akan ditahan saat menuju pembayaran."
                                    btnLanjut.isEnabled = true
                                        }.addOnFailureListener {
                                            if (!isFinishing && !isDestroyed && permintaan == nomorPermintaanKursi) {
                                                com.google.android.material.dialog.MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_NexRail_Dialog)
                                                    .setTitle("Ketersediaan kursi belum dapat dimuat")
                                                    .setMessage("Periksa koneksi internet lalu coba lagi.")
                                                    .setCancelable(false)
                                                    .setPositiveButton("Coba lagi") { _, _ -> muatKursiAkun() }
                                                    .setNegativeButton("Kembali") { _, _ -> finish() }.show()
                                            }
                                        }
                                }
                            }
                        }
                    }
                }
            }
        }
        muatKursiSaatResume = { muatKursiAkun() }

        btnLanjut.setOnClickListener {
            if (kursiDipilih.size != jumlahPenumpang) {
                Toast.makeText(
                    this,
                    "Pilih satu kursi untuk setiap penumpang.",
                    Toast.LENGTH_SHORT
                ).show()

                return@setOnClickListener
            }

            val isiKonfirmasi = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(20), dp(4), dp(20), dp(4))
            }
            isiKonfirmasi.addView(TextView(this).apply {
                text = "$kelas · $nomorKereta\nPeriksa nama dan kursi sebelum melanjutkan."
                textSize = 14f
                setTextColor(0xFF475569.toInt())
                setLineSpacing(dp(3).toFloat(), 1f)
            })
            for (i in 0 until jumlahPenumpang) {
                isiKonfirmasi.addView(TextView(this).apply {
                    text = "${i + 1}. ${namaPenumpang[i]}\nKursi ${kursiDipilih[i]}"
                    textSize = 14f
                    setTextColor(0xFF151D28.toInt())
                    setLineSpacing(dp(3).toFloat(), 1f)
                    setPadding(dp(14), dp(10), dp(14), dp(10))
                    background = GradientDrawable().apply { setColor(warnaLembut); cornerRadius = dp(12).toFloat() }
                    layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
                })
            }
            val gulirKonfirmasi = android.widget.ScrollView(this).apply {
                addView(isiKonfirmasi)
            }

            com.google.android.material.dialog.MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_NexRail_Dialog)
                .setTitle("Konfirmasi Kursi")
                .setView(gulirKonfirmasi)
                .setNegativeButton("Periksa Lagi", null)
                .setPositiveButton("Konfirmasi") { _, _ ->
                    val intentRingkasan = Intent(
                        this,
                        RingkasanActivity::class.java
                    )

                    intent.extras?.let { dataSebelumnya ->
                        intentRingkasan.putExtras(dataSebelumnya)
                    }

                    intentRingkasan.putStringArrayListExtra(
                        "kursi_dipilih",
                        ArrayList(kursiDipilih)
                    )

                    startActivity(intentRingkasan)
                }
                .show()
        }

        btnKembali.setOnClickListener {
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        muatKursiSaatResume?.invoke()
    }

    override fun onPause() {
        // Abaikan jawaban permintaan lama ketika layar tidak aktif.
        nomorPermintaanKursi++
        super.onPause()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)

        outState.putStringArrayList(
            "kursi_terpilih",
            ArrayList(kursiDipilih)
        )

        outState.putInt(
            "posisi_gerbong",
            posisiGerbongDipilih
        )
    }

    private fun dp(angka: Int): Int {
        return (angka * resources.displayMetrics.density).toInt()
    }

    private fun dp(angka: Float): Int {
        return (angka * resources.displayMetrics.density).toInt()
    }
}
