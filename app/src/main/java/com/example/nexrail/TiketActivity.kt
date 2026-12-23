package com.example.nexrail

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.oned.Code128Writer
import java.text.NumberFormat
import java.util.Locale

class TiketActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Status/navigation areas are light on these screens; keep system icons visible.
        androidx.core.view.WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = !NexRailTampilan.gelap(this@TiketActivity)
            isAppearanceLightNavigationBars = !NexRailTampilan.gelap(this@TiketActivity)
        }
        setContentView(R.layout.activity_tiket)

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
            findViewById(R.id.tiket_tv_rute)

        val tvDetail: TextView =
            findViewById(R.id.tiket_tv_detail)

        val tvPenumpang: TextView =
            findViewById(R.id.tiket_tv_penumpang)

        val tvPembayaran: TextView =
            findViewById(R.id.tiket_tv_pembayaran)

        val tvTotal: TextView =
            findViewById(R.id.tiket_tv_total)

        val btnSelesai: Button =
            findViewById(R.id.tiket_btn_selesai)

        val asal = intent.getStringExtra("asal") ?: ""
        val tujuan = intent.getStringExtra("tujuan") ?: ""
        val tanggal = intent.getStringExtra("tanggal") ?: ""

        val nomorKereta =
            intent.getStringExtra("nomor_kereta") ?: ""

        val kelas =
            intent.getStringExtra("kelas") ?: ""

        // Waktu dari halaman jadwal disimpan dalam WIB.
        val waktuBerangkat =
            intent.getStringExtra("waktu_berangkat") ?: ""

        val waktuTiba =
            intent.getStringExtra("waktu_tiba") ?: ""

        val idPesanan =
            intent.getStringExtra("id_pesanan") ?: ""

        val durasiMenit = intent.getIntExtra(
            "durasi_menit",
            0
        )

        val jumlahPenumpang = intent.getIntExtra(
            "jumlah_penumpang",
            0
        )

        val hargaPerOrang = intent.getIntExtra(
            "harga_per_orang",
            0
        )

        val metodePembayaran =
            intent.getStringExtra("metode_pembayaran")

        val bankPembayaran =
            intent.getStringExtra("bank_pembayaran")

        val namaPenumpang = intent.getStringArrayListExtra(
            "nama_penumpang"
        )

        val kursiDipilih = intent.getStringArrayListExtra(
            "kursi_dipilih"
        )
        // Tiket lama mungkin belum memiliki identitas tersamar.
        val identitasTersamar = intent.getStringArrayListExtra("identitas_tersamarkan")

        if (
            asal.isBlank() ||
            tujuan.isBlank() ||
            tanggal.isBlank() ||
            nomorKereta.isBlank() ||
            kelas.isBlank() ||
            waktuBerangkat.isBlank() ||
            waktuTiba.isBlank() ||
            durasiMenit <= 0 ||
            jumlahPenumpang !in 1..6 ||
            hargaPerOrang <= 0 ||
            namaPenumpang == null ||
            kursiDipilih == null ||
            namaPenumpang.size != jumlahPenumpang ||
            kursiDipilih.size != jumlahPenumpang
        ) {
            Toast.makeText(
                this,
                "Data tiket belum lengkap.",
                Toast.LENGTH_SHORT
            ).show()

            finish()
            return
        }

        val uid = FirebaseAuth.getInstance()
            .currentUser?.uid

        if (uid == null) {
            Toast.makeText(
                this,
                "Sesi akun tidak ditemukan.",
                Toast.LENGTH_SHORT
            ).show()

            finish()
            return
        }

        /*
         * Memeriksa status tiket sementara milik akun ini.
         * Tiket yang dibatalkan tidak dianggap aktif.
         */
        fun statusTiket(): String {
            if (idPesanan.isBlank()) {
                return "tidak_tersedia"
            }

            val masihLunas = TiketSementara
                .ambilSemua(uid)
                .any { tiket ->
                    tiket.getString("id_pesanan") == idPesanan
                }

            if (masihLunas) {
                return "lunas"
            }

            val perjalananSelesai = TiketSementara
                .ambilRiwayat(uid)
                .any { tiket ->
                    val status =
                        tiket.getString("status_riwayat") ?: ""

                    tiket.getString("id_pesanan") == idPesanan &&
                            status.startsWith("Perjalanan selesai")
                }

            return if (perjalananSelesai) {
                "selesai"
            } else {
                "tidak_tersedia"
            }
        }

        val waktuAsal = formatWaktuUntukStasiun(
            waktuBerangkat,
            asal
        )

        val waktuTujuan = formatWaktuUntukStasiun(
            waktuTiba,
            tujuan
        )

        val kodePertama = "NEXRAIL-TIKET-SIM|$idPesanan|P1"
        val barcodeUtama = findViewById<ImageView>(R.id.tiket_barcode_utama)
        val gambarKode = buatBarcode(kodePertama)
        if (gambarKode != null) barcodeUtama.setImageBitmap(gambarKode)
        else barcodeUtama.visibility = View.GONE

        findViewById<TextView>(R.id.tiket_tv_asal).text = asal
        findViewById<TextView>(R.id.tiket_tv_tujuan).text = tujuan
        findViewById<TextView>(R.id.tiket_tv_berangkat).text = waktuAsal
        findViewById<TextView>(R.id.tiket_tv_tiba).text = waktuTujuan
        findViewById<TextView>(R.id.tiket_tv_kereta).text = nomorKereta
        tvRute.text = "$asal → $tujuan"

        tvDetail.text = "$tanggal   •   ${formatDurasi(durasiMenit)}\n$kelas   •   $jumlahPenumpang penumpang"

        JadwalHarian.ambil(tanggal) { jadwal, _ ->
            if (!isFinishing && !isDestroyed) {
                val peron = jadwal?.firstOrNull { it.nomor == nomorKereta }?.peron?.toString() ?: "belum tersedia"
                tvDetail.append("\nPeron $peron · dapat berubah")
            }
        }

        val daftarPenumpang = StringBuilder()

        for (i in 0 until jumlahPenumpang) {
            daftarPenumpang.append(
                "${i + 1}. ${namaPenumpang[i]}\n"
            )

            val identitas = identitasTersamar?.getOrNull(i) ?: "Belum tersedia pada tiket lama"
            daftarPenumpang.append("Identitas: $identitas\n")
            daftarPenumpang.append(
                "Kursi: ${kursiDipilih[i]}"
            )

            val waktuBerangkatEpoch = PesananFirebase.waktuTibaEpoch(tanggal, waktuBerangkat, 1)?.minus(60_000L)
            if (waktuBerangkatEpoch != null && System.currentTimeMillis() >= waktuBerangkatEpoch &&
                GerbangSementara.ambilStatus(uid, idPesanan, i + 1) == 0) {
                daftarPenumpang.append("\nTidak melakukan gate in (simulasi)")
            }

            if (i < jumlahPenumpang - 1) {
                daftarPenumpang.append("\n\n")
            }
        }

        tvPenumpang.text = daftarPenumpang.toString()

        val metodeTampil =
            if (metodePembayaran.isNullOrBlank()) {
                "Belum tersedia"
            } else {
                metodePembayaran
            }

        val bankTampil =
            if (bankPembayaran.isNullOrBlank()) {
                "Belum tersedia"
            } else {
                bankPembayaran
            }

        fun perbaruiStatusPembayaran() {
            val statusTampil = when (statusTiket()) {
                "lunas" -> "Lunas simulasi"
                "selesai" -> "Perjalanan selesai — simulasi"
                else -> "Tiket tidak tersedia pada sesi ini"
            }

            tvPembayaran.text = if (metodeTampil == "Virtual Account") {
                "Metode: $metodeTampil\nBank: $bankTampil\nStatus: $statusTampil"
            } else {
                "Metode: $metodeTampil\nStatus: $statusTampil"
            }
        }
        perbaruiStatusPembayaran()

        val total =
            hargaPerOrang.toLong() * jumlahPenumpang

        val formatRupiah = NumberFormat.getNumberInstance(
            Locale("id", "ID")
        )

        tvTotal.text = "Rp${formatRupiah.format(total)}"

        val wadahTombol =
            btnSelesai.parent as? LinearLayout

        if (wadahTombol != null) {

            val catatanRiwayat = TextView(this).apply {
                text = "Perjalanan selesai. Tiket ini disimpan sebagai riwayat perjalanan."
                textSize = 13f
                setTextColor(0xFF64748B.toInt())
                gravity = Gravity.CENTER
                setPadding(dp(18), dp(14), dp(18), dp(4))
                visibility = View.GONE
            }
            wadahTombol.addView(catatanRiwayat, wadahTombol.indexOfChild(btnSelesai))

            val menuAksi = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundResource(R.drawable.bg_card_putih)
                setPadding(dp(8), dp(4), dp(8), dp(4))
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply {
                    setMargins(dp(18), dp(16), dp(18), 0)
                }
            }
            wadahTombol.addView(menuAksi, wadahTombol.indexOfChild(btnSelesai))

            fun buatTombol(judul: String, warnaLatar: Int): MaterialButton {
                return MaterialButton(this).apply {
                    text = judul
                    textSize = 14f
                    isAllCaps = false
                    setTextColor(0xFF151D28.toInt())
                    backgroundTintList = ColorStateList.valueOf(0xFFFFFFFF.toInt())
                    cornerRadius = dp(18)
                    icon = androidx.appcompat.content.res.AppCompatResources.getDrawable(
                        this@TiketActivity,
                        when {
                            judul.contains("Barcode") -> R.drawable.ic_nexrail_qr
                            judul.contains("Feeder") -> R.drawable.ic_nexrail_train
                            else -> R.drawable.ic_nexrail_track
                        }
                    )
                    iconTint = ColorStateList.valueOf(0xFF9A7236.toInt())
                    iconGravity = MaterialButton.ICON_GRAVITY_START
                    iconPadding = dp(16)
                    gravity = Gravity.START or Gravity.CENTER_VERTICAL
                    elevation = 0f
                    layoutParams = LinearLayout.LayoutParams(-1, dp(56))
                }
            }
            fun tambahSebelumSelesai(view: View) {
                if (view is MaterialButton) {
                    menuAksi.addView(view)
                } else {
                    wadahTombol.addView(view, wadahTombol.indexOfChild(btnSelesai))
                }
            }

            // Tombol pelacakan perjalanan.
            val btnLacak = buatTombol(
                "Lihat Pelacakan Perjalanan",
                0xFFFFFFFF.toInt()
            )

            tambahSebelumSelesai(btnLacak)

            btnLacak.setOnClickListener {
                val intentLacak = Intent(
                    this,
                    PelacakanActivity::class.java
                )

                intent.extras?.let { dataTiket ->
                    intentLacak.putExtras(dataTiket)
                }

                startActivity(intentLacak)
            }

            // Tombol QR tiket NexRail.
            val btnQrTiket = buatTombol(
                "Tampilkan Barcode & Tiket Fisik",
                0xFFC59B5F.toInt()
            )

            tambahSebelumSelesai(btnQrTiket)

            val wadahQr = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                visibility = View.GONE

                setBackgroundResource(R.drawable.bg_card_putih)

                val ruang = dp(16)

                setPadding(
                    ruang,
                    ruang,
                    ruang,
                    ruang
                )

                layoutParams =
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply {
                        setMargins(
                            dp(16),
                            dp(12),
                            dp(16),
                            0
                        )
                    }
            }

            tambahSebelumSelesai(wadahQr)

            fun tampilkanStatusRiwayat() {
                val selesai = statusTiket() == "selesai"
                catatanRiwayat.visibility = if (selesai) View.VISIBLE else View.GONE
                menuAksi.visibility = View.VISIBLE
                btnQrTiket.visibility = View.VISIBLE
                if (selesai) {
                    wadahQr.visibility = View.GONE
                    btnLacak.visibility = View.GONE
                }
            }
            tampilkanStatusRiwayat()

            /*
             * Menggambar QR dan tombol simulasi gate
             * untuk setiap penumpang.
             */
            var penumpangTerpilih = 0
            fun tampilkanQrDanGate() {
                wadahQr.removeAllViews()

                // Perjalanan yang sudah selesai (gate out lengkap atau waktu tiba
                // terlewat) tidak lagi menampilkan QR maupun tombol gate.
                val perjalananSelesai = statusTiket() == "selesai"

                val tvJudul = TextView(this).apply {
                    text = "BARCODE BOARDING PASS"
                    textSize = 16f
                    gravity = Gravity.CENTER

                    setTextColor(
                        0xFF151D28.toInt()
                    )

                    setTypeface(
                        null,
                        android.graphics.Typeface.BOLD
                    )
                }

                wadahQr.addView(tvJudul)

                val tvCatatan = TextView(this).apply {
                    text =
                        "Tombol gate hanya simulasi. " +
                                "Barcode belum terhubung ke pemindai gerbang."

                    textSize = 12f
                    gravity = Gravity.CENTER

                    setTextColor(
                        0xFF64748B.toInt()
                    )

                    setPadding(
                        0,
                        dp(8),
                        0,
                        dp(8)
                    )
                }

                wadahQr.addView(tvCatatan)

                val halaman = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                val geser = android.widget.HorizontalScrollView(this).apply {
                    isHorizontalScrollBarEnabled = false
                    isFillViewport = true
                    overScrollMode = View.OVER_SCROLL_NEVER
                    addView(halaman, android.widget.FrameLayout.LayoutParams(-2, -2))
                }
                val indikator = TextView(this).apply {
                    textSize = 13f; gravity = Gravity.CENTER
                    setTextColor(0xFF8B682F.toInt())
                    setPadding(0, dp(8), 0, dp(6))
                    text = "Penumpang ${penumpangTerpilih + 1} / $jumlahPenumpang"
                }
                if (jumlahPenumpang > 1) wadahQr.addView(indikator)
                wadahQr.addView(geser, LinearLayout.LayoutParams(-1, -2))

                for (i in 0 until jumlahPenumpang) {
                    val nomorPenumpang = i + 1
                    val panel = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = Gravity.CENTER_HORIZONTAL
                        setPadding(dp(4), 0, dp(4), 0)
                        layoutParams = LinearLayout.LayoutParams(1, -2)
                    }
                    halaman.addView(panel)

                    val statusGate =
                        GerbangSementara.ambilStatus(
                            uid,
                            idPesanan,
                            nomorPenumpang
                        )

                    val waktuBerangkatEpoch = PesananFirebase.waktuTibaEpoch(tanggal, waktuBerangkat, 1)?.minus(60_000L)
                    val tidakGateIn = statusGate == 0 && waktuBerangkatEpoch != null && System.currentTimeMillis() >= waktuBerangkatEpoch

                    val statusPenumpang = when (statusGate) {
                        1 -> if (perjalananSelesai) "Gate in, tidak gate out (perjalanan selesai)" else "Sudah gate in"
                        2 -> "Sudah gate out"
                        else -> if (tidakGateIn || perjalananSelesai) "Tidak melakukan gate in" else "Belum gate in"
                    }

                    val tvNama = TextView(this).apply {
                        text =
                            "${namaPenumpang[i]}\n" +
                                    "Kursi: ${kursiDipilih[i]}\n" +
                                    "Status: $statusPenumpang"

                        textSize = 14f
                        gravity = Gravity.CENTER

                        setTextColor(
                            0xFF151D28.toInt()
                        )

                        setTypeface(
                            null,
                            android.graphics.Typeface.BOLD
                        )

                        setPadding(
                            0,
                            dp(16),
                            0,
                            dp(8)
                        )
                    }

                    panel.addView(tvNama)

                    // QR yang sama ditampilkan untuk gate in/out.
                    if (statusGate != 2 && !perjalananSelesai && !tidakGateIn) {
                        val isiQr =
                            "NEXRAIL-TIKET-SIM|" +
                                    "$idPesanan|P$nomorPenumpang"

                        val bitmapQr = buatBarcode(isiQr)

                        if (bitmapQr == null) {
                            val tvGagal = TextView(this).apply {
                                text = "Barcode belum dapat dibuat."
                                gravity = Gravity.CENTER

                                setTextColor(
                                    0xFFB91C1C.toInt()
                                )
                            }

                            panel.addView(tvGagal)
                        } else {
                            val gambarQr = ImageView(this).apply {
                                setImageBitmap(bitmapQr)

                                contentDescription =
                                    "Barcode tiket simulasi penumpang $nomorPenumpang"

                                layoutParams =
                                    LinearLayout.LayoutParams(
                                        dp(280),
                                        dp(80)
                                    )
                            }

                            panel.addView(gambarQr)
                        }
                    }

                    if (statusGate != 2 && !perjalananSelesai && !tidakGateIn) {
                        val btnGate = MaterialButton(this).apply {
                            text = if (statusGate == 0) {
                                "Simulasikan Gate In"
                            } else {
                                "Simulasikan Gate Out"
                            }

                            textSize = 13f
                            isAllCaps = false

                            setTextColor(
                                0xFF151D28.toInt()
                            )

                            backgroundTintList =
                                ColorStateList.valueOf(
                                    0xFFFBF6EE.toInt()
                                )

                            cornerRadius = dp(10)

                            layoutParams =
                                LinearLayout.LayoutParams(
                                    LinearLayout.LayoutParams.MATCH_PARENT,
                                    dp(48)
                                ).apply {
                                    topMargin = dp(8)
                                }
                        }

                        btnGate.setOnClickListener {
                            val statusPerjalanan = statusTiket()

                            if (statusPerjalanan == "tidak_tersedia") {
                                Toast.makeText(
                                    this,
                                    "Tiket tidak tersedia atau sudah dibatalkan.",
                                    Toast.LENGTH_LONG
                                ).show()

                                return@setOnClickListener
                            }

                            if (
                                statusGate == 0 &&
                                statusPerjalanan != "lunas"
                            ) {
                                Toast.makeText(
                                    this,
                                    "Gate in tidak tersedia karena " +
                                            "perjalanan simulasi sudah selesai.",
                                    Toast.LENGTH_LONG
                                ).show()

                                return@setOnClickListener
                            }

                            val target = if (statusGate == 0) 1 else 2
                            val berangkat = PesananFirebase.waktuTibaEpoch(tanggal, waktuBerangkat, 1)?.minus(60_000L)
                            val tiba = PesananFirebase.waktuTibaEpoch(tanggal, waktuBerangkat, durasiMenit)
                            val kini = System.currentTimeMillis()
                            if (berangkat == null || tiba == null) {
                                Toast.makeText(this, "Waktu perjalanan belum tersedia.", Toast.LENGTH_LONG).show(); return@setOnClickListener
                            }
                            if (target == 1 && (kini < berangkat - 30 * 60_000L || kini >= berangkat)) {
                                Toast.makeText(this, "Gate in dibuka 30 menit sebelum keberangkatan hingga sebelum kereta berangkat.", Toast.LENGTH_LONG).show(); return@setOnClickListener
                            }
                            if (target == 2 && kini < tiba) {
                                Toast.makeText(this, "Gate out tersedia setelah waktu tiba di stasiun tujuan.", Toast.LENGTH_LONG).show(); return@setOnClickListener
                            }
                            btnGate.isEnabled = false
                            PesananFirebase.ubahGateSimulasi(idPesanan, nomorPenumpang, target) { berhasil, pesan ->
                                if (berhasil) {
                                    GerbangSementara.pulihkanStatus(uid, idPesanan, nomorPenumpang, target)
                                }
                                if (!isFinishing && !isDestroyed) {
                                    btnGate.isEnabled = true
                                    val semuaGateOut = berhasil && target == 2 &&
                                            (1..jumlahPenumpang).all { nomor ->
                                                GerbangSementara.ambilStatus(uid, idPesanan, nomor) == 2
                                            }
                                    val pesanTampil = if (semuaGateOut) {
                                        "Semua penumpang sudah gate out. Tiket masuk ke Riwayat."
                                    } else pesan
                                    Toast.makeText(this, pesanTampil, Toast.LENGTH_LONG).show()
                                    if (berhasil) {
                                        perbaruiStatusPembayaran()
                                        tampilkanQrDanGate()
                                        tampilkanStatusRiwayat()
                                    }
                                }
                            }
                        }

                        panel.addView(btnGate)
                    }
                }
                geser.post {
                    val lebar = geser.width.coerceAtLeast(1)
                    for (i in 0 until halaman.childCount) {
                        halaman.getChildAt(i).layoutParams = LinearLayout.LayoutParams(lebar, -2)
                    }
                    geser.post { geser.scrollTo(penumpangTerpilih * lebar, 0) }
                }
                geser.setOnScrollChangeListener { v, scrollX, _, _, _ ->
                    val lebar = v.width.coerceAtLeast(1)
                    penumpangTerpilih = ((scrollX + lebar / 2) / lebar).coerceIn(0, jumlahPenumpang - 1)
                    indikator.text = "Penumpang ${penumpangTerpilih + 1} / $jumlahPenumpang  •  Geser untuk melihat"
                }
                if (jumlahPenumpang > 1) {
                    val navigasi = LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
                    }
                    fun tombolPindah(teks: String, arah: Int): MaterialButton = MaterialButton(this).apply {
                        text = teks; isAllCaps = false; textSize = 12f
                        setTextColor(0xFF8B682F.toInt())
                        backgroundTintList = ColorStateList.valueOf(0xFFFBF6EE.toInt())
                        cornerRadius = dp(14)
                        layoutParams = LinearLayout.LayoutParams(0, dp(48), 1f).apply { setMargins(dp(3), 0, dp(3), 0) }
                        setOnClickListener {
                            penumpangTerpilih = (penumpangTerpilih + arah).coerceIn(0, jumlahPenumpang - 1)
                            geser.smoothScrollTo(penumpangTerpilih * geser.width, 0)
                            indikator.text = "Penumpang ${penumpangTerpilih + 1} / $jumlahPenumpang  •  Geser untuk melihat"
                        }
                    }
                    navigasi.addView(tombolPindah("‹ Sebelumnya", -1))
                    navigasi.addView(tombolPindah("Selanjutnya ›", 1))
                    wadahQr.addView(navigasi)
                }
                val btnCetakSemua = MaterialButton(this).apply {
                    text = if (jumlahPenumpang > 1) "Cetak semua tiket • 1 PDF" else "Cetak tiket fisik • QR"
                    textSize = 13f; isAllCaps = false
                    setTextColor(0xFF8B682F.toInt())
                    backgroundTintList = ColorStateList.valueOf(0xFFFBF6EE.toInt())
                    cornerRadius = dp(14)
                    layoutParams = LinearLayout.LayoutParams(-1, dp(48)).apply { topMargin = dp(8) }
                    setOnClickListener {
                        cetakTiketFisik(namaPenumpang, kursiDipilih, asal, tujuan, tanggal,
                            waktuAsal, waktuTujuan, nomorKereta, kelas, idPesanan)
                    }
                }
                wadahQr.addView(btnCetakSemua)
            }

            btnQrTiket.setOnClickListener {
                if (wadahQr.visibility == View.VISIBLE) {
                    wadahQr.visibility = View.GONE

                    btnQrTiket.text =
                        "Tampilkan Barcode & Tiket Fisik"

                    return@setOnClickListener
                }

                val status = statusTiket()

                if (status == "tidak_tersedia") {
                    Toast.makeText(
                        this,
                        "Tiket tidak ditemukan atau sudah dibatalkan.",
                        Toast.LENGTH_LONG
                    ).show()

                    return@setOnClickListener
                }

                tampilkanQrDanGate()

                wadahQr.visibility = View.VISIBLE

                btnQrTiket.text =
                    "Tutup Barcode & Tiket Fisik"
            }

            // Feeder tersedia jika asal atau tujuan Padalarang.
            val terkaitPadalarang =
                asal.equals("Padalarang", ignoreCase = true) ||
                        tujuan.equals("Padalarang", ignoreCase = true)

            if (terkaitPadalarang) {
                val btnFeeder = buatTombol(
                    "Informasi Koneksi Feeder",
                    0xFFFBF6EE.toInt()
                )

                if (statusTiket() == "selesai") btnFeeder.visibility = View.GONE

                tambahSebelumSelesai(btnFeeder)

                btnFeeder.setOnClickListener {
                    val status = statusTiket()

                    if (
                        status != "lunas" &&
                        status != "selesai"
                    ) {
                        Toast.makeText(
                            this,
                            "Informasi feeder tidak tersedia karena " +
                                    "tiket tidak ditemukan atau dibatalkan.",
                            Toast.LENGTH_LONG
                        ).show()

                        return@setOnClickListener
                    }

                    val intentFeeder = Intent(
                        this,
                        FeederActivity::class.java
                    )

                    intent.extras?.let { dataTiket ->
                        intentFeeder.putExtras(dataTiket)
                    }

                    startActivity(intentFeeder)
                }
            }
        }

        fun keBeranda() {
            if (intent.getBooleanExtra("dari_riwayat", false)) {
                finish()
                return
            }
            val intentBeranda = Intent(
                this,
                BerandaActivity::class.java
            )

            intentBeranda.addFlags(
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
            )

            startActivity(intentBeranda)
            finish()
        }

        if (intent.getBooleanExtra("dari_riwayat", false)) btnSelesai.text = "Kembali ke Riwayat"
        btnSelesai.setOnClickListener { keBeranda() }

        // Setelah membayar, tombol Back tidak kembali ke Ringkasan/Pembayaran,
        // tetapi langsung ke Beranda. Dari Kotak Masuk, Back tetap normal.
        if (intent.getBooleanExtra("dari_pembayaran", false)) {
            onBackPressedDispatcher.addCallback(
                this,
                object : androidx.activity.OnBackPressedCallback(true) {
                    override fun handleOnBackPressed() {
                        keBeranda()
                    }
                }
            )
        }
    }

    private fun buatBarcode(isi: String): Bitmap? = try {
        val width = 900
        val height = 220
        val matrix = Code128Writer().encode(isi, BarcodeFormat.CODE_128, width, height)
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            for (x in 0 until width) for (y in 0 until height)
                setPixel(x, y, if (matrix[x, y]) Color.BLACK else Color.WHITE)
        }
    } catch (_: Exception) { null }

    private fun cetakTiketFisik(nama: List<String>, kursi: List<String>, asal: String, tujuan: String,
        tanggal: String, berangkat: String, tiba: String, kereta: String, kelas: String, idPesanan: String) {
        if (nama.isEmpty() || nama.size != kursi.size) {
            Toast.makeText(this, "Data tiket belum lengkap.", Toast.LENGTH_LONG).show()
            return
        }
        val manager = getSystemService(android.content.Context.PRINT_SERVICE) as android.print.PrintManager
        manager.print("Tiket NexRail", object : android.print.PrintDocumentAdapter() {
            override fun onLayout(oldAttributes: android.print.PrintAttributes?, newAttributes: android.print.PrintAttributes,
                cancellationSignal: android.os.CancellationSignal, callback: LayoutResultCallback, extras: Bundle?) {
                if (cancellationSignal.isCanceled) { callback.onLayoutCancelled(); return }
                callback.onLayoutFinished(android.print.PrintDocumentInfo.Builder("Tiket_NexRail.pdf")
                    .setContentType(android.print.PrintDocumentInfo.CONTENT_TYPE_DOCUMENT).setPageCount(nama.size).build(), true)
            }
            override fun onWrite(pages: Array<out android.print.PageRange>, destination: android.os.ParcelFileDescriptor,
                cancellationSignal: android.os.CancellationSignal, callback: WriteResultCallback) {
                if (cancellationSignal.isCanceled) { callback.onWriteCancelled(); return }
                val doc = android.graphics.pdf.PdfDocument()
                try {
                    for (i in nama.indices) {
                    if (cancellationSignal.isCanceled) { callback.onWriteCancelled(); return }
                    if (pages.none { it == android.print.PageRange.ALL_PAGES || (i >= it.start && i <= it.end) }) continue
                    val qr = buatQr("NEXRAIL-TIKET-SIM|$idPesanan|P${i + 1}")
                        ?: throw IllegalStateException("QR belum dapat dibuat")
                    val page = doc.startPage(android.graphics.pdf.PdfDocument.PageInfo.Builder(595, 842, i + 1).create())
                    val c = page.canvas
                    val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
                    p.color = Color.WHITE; c.drawColor(Color.WHITE)
                    p.color = 0xFF121C29.toInt(); c.drawRoundRect(38f, 48f, 557f, 720f, 25f, 25f, p)
                    p.color = 0xFFFFFCF7.toInt(); c.drawRoundRect(52f, 113f, 543f, 705f, 18f, 18f, p)
                    fun label(value: String, x: Float, y: Float, size: Float, color: Int, bold: Boolean = false) {
                        p.color = color; p.textSize = size
                        p.typeface = if (bold) android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD) else android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.NORMAL)
                        val text = android.text.TextUtils.ellipsize(value, android.text.TextPaint(p), 420f, android.text.TextUtils.TruncateAt.END).toString()
                        c.drawText(text, x, y, p)
                    }
                    val ink = 0xFF151D28.toInt(); val muted = 0xFF64748B.toInt(); val gold = 0xFFC59B5F.toInt()
                    label("N E X R A I L", 76f, 91f, 20f, gold, true)
                    label("TIKET FISIK  •  SIMULASI", 75f, 154f, 12f, 0xFF99743B.toInt(), true)
                    label("$asal  →  $tujuan", 75f, 194f, 24f, ink, true)
                    label("$tanggal   •   $kereta", 75f, 224f, 14f, muted)
                    label(berangkat, 75f, 270f, 20f, ink, true)
                    label(tiba, 345f, 270f, 20f, ink, true)
                    label("BERANGKAT", 75f, 290f, 10f, muted)
                    label("TIBA", 345f, 290f, 10f, muted)
                    p.color = 0xFFE8E1D6.toInt(); p.strokeWidth = 1f; c.drawLine(75f, 316f, 520f, 316f, p)
                    label("PENUMPANG", 75f, 350f, 10f, muted, true)
                    label(nama[i], 75f, 375f, 18f, ink, true)
                    label("$kelas   •   Kursi ${kursi[i]}", 75f, 403f, 14f, muted)
                    c.drawBitmap(qr, null, android.graphics.Rect(211, 426, 384, 599), p)
                    label("QR tiket fisik NexRail", 211f, 626f, 12f, ink, true)
                    label("Tiket dan gate adalah simulasi, bukan tiket perjalanan resmi.", 75f, 664f, 10f, muted)
                    doc.finishPage(page)
                    }
                    if (cancellationSignal.isCanceled) { callback.onWriteCancelled(); return }
                    java.io.FileOutputStream(destination.fileDescriptor).use { doc.writeTo(it) }
                    callback.onWriteFinished(pages)
                } catch (_: Exception) { callback.onWriteFailed("Tiket belum dapat dicetak.") }
                finally { doc.close() }
            }
        }, android.print.PrintAttributes.Builder().setMediaSize(android.print.PrintAttributes.MediaSize.ISO_A4).build())
    }

    private fun buatQr(isi: String): Bitmap? {
        return try {
            val ukuran = 400

            val matriks = QRCodeWriter().encode(
                isi,
                BarcodeFormat.QR_CODE,
                ukuran,
                ukuran
            )

            val bitmap = Bitmap.createBitmap(
                ukuran,
                ukuran,
                Bitmap.Config.ARGB_8888
            )

            for (x in 0 until ukuran) {
                for (y in 0 until ukuran) {
                    val warna = if (matriks[x, y]) {
                        Color.BLACK
                    } else {
                        Color.WHITE
                    }

                    bitmap.setPixel(
                        x,
                        y,
                        warna
                    )
                }
            }

            bitmap
        } catch (e: Exception) {
            null
        }
    }

    private fun formatWaktuUntukStasiun(
        waktuWib: String,
        stasiun: String
    ): String {
        val bagian = waktuWib.split(":")

        if (bagian.size != 2) {
            return waktuWib
        }

        val jam = bagian[0].toIntOrNull()
            ?: return waktuWib

        val menit = bagian[1].toIntOrNull()
            ?: return waktuWib

        val totalMenitWib = (jam * 60) + menit

        val totalMenitLokal =
            if (stasiun == "Denpasar") {
                totalMenitWib + 60
            } else {
                totalMenitWib
            }

        val jamLokal = (totalMenitLokal / 60) % 24
        val menitLokal = totalMenitLokal % 60

        val zona = if (stasiun == "Denpasar") {
            "WITA"
        } else {
            "WIB"
        }

        return String.format(
            Locale("id", "ID"),
            "%02d:%02d %s",
            jamLokal,
            menitLokal,
            zona
        )
    }

    private fun formatDurasi(
        totalMenit: Int
    ): String {
        val jam = totalMenit / 60
        val menit = totalMenit % 60

        return when {
            jam == 0 -> "$menit menit"
            menit == 0 -> "$jam jam"
            else -> "$jam jam $menit menit"
        }
    }

    private fun dp(angka: Int): Int {
        return (
                angka * resources.displayMetrics.density
                ).toInt()
    }
}
