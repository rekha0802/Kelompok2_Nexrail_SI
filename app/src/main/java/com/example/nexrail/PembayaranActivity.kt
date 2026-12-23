package com.example.nexrail

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Bundle
import android.os.CountDownTimer
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RadioGroup
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import java.text.NumberFormat
import java.util.Locale

class PembayaranActivity : AppCompatActivity() {

    private var timer: CountDownTimer? = null

    private lateinit var tvSisaWaktu: TextView
    private lateinit var btnBayar: Button
    private lateinit var pilihanMetode: RadioGroup
    private lateinit var bagianVa: LinearLayout
    private lateinit var bagianQris: LinearLayout
    private lateinit var tombolSalinVa: Button

    private var uidPengguna = ""
    private var idPesanan = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_pembayaran)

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

        val tvTotal: TextView =
            findViewById(R.id.pembayaran_tv_total)

        tvSisaWaktu =
            findViewById(R.id.pembayaran_tv_waktu)

        val metode: RadioGroup =
            findViewById(R.id.pembayaran_metode)

        val layoutVa: LinearLayout =
            findViewById(R.id.pembayaran_layout_va)

        val layoutQris: LinearLayout =
            findViewById(R.id.pembayaran_layout_qris)

        val spinnerBank: Spinner =
            findViewById(R.id.pembayaran_spinner_bank)

        val tvKodeVa: TextView =
            findViewById(R.id.pembayaran_tv_kode_va)

        val gambarQris: ImageView =
            findViewById(R.id.pembayaran_iv_qris)

        btnBayar =
            findViewById(R.id.pembayaran_btn_bayar)

        val btnKembali: Button =
            findViewById(R.id.pembayaran_btn_kembali)

        val uid = FirebaseAuth.getInstance()
            .currentUser?.uid

        val id =
            intent.getStringExtra("id_pesanan")

        if (uid.isNullOrBlank() || id.isNullOrBlank()) {
            Toast.makeText(
                this,
                "Data pesanan atau sesi akun tidak ditemukan.",
                Toast.LENGTH_LONG
            ).show()

            finish()
            return
        }

        uidPengguna = uid
        idPesanan = id

        val jumlahPenumpang = intent.getIntExtra(
            "jumlah_penumpang",
            0
        )

        val hargaPerOrang = intent.getIntExtra(
            "harga_per_orang",
            0
        )

        if (
            jumlahPenumpang !in 1..6 ||
            hargaPerOrang <= 0
        ) {
            Toast.makeText(
                this,
                "Data pembayaran belum lengkap.",
                Toast.LENGTH_LONG
            ).show()

            finish()
            return
        }

        val total =
            hargaPerOrang.toLong() * jumlahPenumpang

        val formatRupiah = NumberFormat.getNumberInstance(
            Locale("id", "ID")
        )

        tvTotal.text = "Rp${formatRupiah.format(total)}"

        val daftarBank = listOf(
            "Pilih bank",
            "BCA",
            "BSI",
            "Mandiri"
        )

        val adapterBank = NexRailSpinnerAdapter(this, daftarBank)

        adapterBank.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        spinnerBank.adapter = adapterBank

        val btnSalinVa = com.google.android.material.button.MaterialButton(this).apply {
            text = "Salin kode virtual account"
            icon = androidx.appcompat.content.res.AppCompatResources.getDrawable(
                this@PembayaranActivity, android.R.drawable.ic_menu_save
            )
            iconTint = android.content.res.ColorStateList.valueOf(0xFF151D28.toInt())
            iconGravity = com.google.android.material.button.MaterialButton.ICON_GRAVITY_TEXT_START
            cornerRadius = (24 * resources.displayMetrics.density).toInt()
            isAllCaps = false
            isEnabled = false
            backgroundTintList = android.content.res.ColorStateList.valueOf(0xFFC59B5F.toInt())
            setTextColor(0xFF151D28.toInt())
        }
        pilihanMetode = metode
        bagianVa = layoutVa
        bagianQris = layoutQris
        tombolSalinVa = btnSalinVa
        layoutVa.addView(btnSalinVa)
        btnSalinVa.setOnClickListener {
            if (TiketSementara.sisaWaktu(uidPengguna, idPesanan) <= 0L) {
                tampilkanWaktuHabis()
                Toast.makeText(this, "Waktu pembayaran simulasi sudah habis.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val bank = spinnerBank.selectedItem?.toString().orEmpty()
            val kode = kodeVaSimulasi(bank)
            if (kode.isBlank()) {
                Toast.makeText(this, "Pilih bank terlebih dahulu.", Toast.LENGTH_SHORT).show()
            } else {
                val clipboard = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
                clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Kode VA simulasi", kode))
                Toast.makeText(this, "Kode virtual account simulasi disalin.", Toast.LENGTH_SHORT).show()
            }
        }

        spinnerBank.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {

                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    val namaBank = daftarBank[position]
                    val kode = kodeVaSimulasi(namaBank)
                    btnSalinVa.isEnabled = kode.isNotBlank()

                    tvKodeVa.text =
                        if (kode.isBlank()) {
                            "Pilih bank untuk melihat kode simulasi."
                        } else {
                            "Virtual Account $namaBank\n\n" +
                                    "$kode\n\n" +
                                    "Kode contoh — bukan nomor pembayaran asli."
                        }
                }

                override fun onNothingSelected(
                    parent: AdapterView<*>?
                ) {
                    btnSalinVa.isEnabled = false
                    tvKodeVa.text =
                        "Pilih bank untuk melihat kode simulasi."
                }
            }

        // QR ini hanya berisi teks simulasi, bukan QRIS pembayaran.
        try {
            val isiQr =
                "NEXRAIL SIMULASI - BUKAN QR PEMBAYARAN - $idPesanan"

            gambarQris.setImageBitmap(
                buatQrSimulasi(isiQr)
            )
        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Gambar QR simulasi belum dapat dibuat.",
                Toast.LENGTH_LONG
            ).show()
        }

        fun tampilkanMetode(idTerpilih: Int) {
            layoutVa.visibility =
                if (idTerpilih == R.id.pembayaran_radio_va) {
                    View.VISIBLE
                } else {
                    View.GONE
                }

            layoutQris.visibility =
                if (idTerpilih == R.id.pembayaran_radio_qris) {
                    View.VISIBLE
                } else {
                    View.GONE
                }
        }

        metode.setOnCheckedChangeListener { _, idTerpilih ->
            tampilkanMetode(idTerpilih)
        }

        // Mengikuti pilihan yang sudah ada jika layar dibuat ulang.
        tampilkanMetode(metode.checkedRadioButtonId)

        btnBayar.setOnClickListener {
            val sisaWaktu = TiketSementara.sisaWaktu(
                uidPengguna,
                idPesanan
            )

            if (sisaWaktu <= 0L) {
                tampilkanWaktuHabis()

                Toast.makeText(
                    this,
                    "Waktu pembayaran simulasi sudah habis.",
                    Toast.LENGTH_LONG
                ).show()

                return@setOnClickListener
            }

            val metodeTerpilih = metode.checkedRadioButtonId

            if (metodeTerpilih == -1) {
                Toast.makeText(
                    this,
                    "Pilih metode pembayaran terlebih dahulu.",
                    Toast.LENGTH_SHORT
                ).show()

                return@setOnClickListener
            }

            var namaMetode = ""
            var namaBank = ""
            var kodeVa = ""

            when (metodeTerpilih) {
                R.id.pembayaran_radio_va -> {
                    if (spinnerBank.selectedItemPosition <= 0) {
                        Toast.makeText(
                            this,
                            "Pilih bank terlebih dahulu.",
                            Toast.LENGTH_SHORT
                        ).show()

                        return@setOnClickListener
                    }

                    namaBank = spinnerBank.selectedItem.toString()
                    kodeVa = kodeVaSimulasi(namaBank)
                    namaMetode = "Virtual Account"
                }

                R.id.pembayaran_radio_qris -> {
                    namaMetode = "QRIS"
                }

                else -> {
                    Toast.makeText(
                        this,
                        "Metode pembayaran tidak ditemukan.",
                        Toast.LENGTH_SHORT
                    ).show()

                    return@setOnClickListener
                }
            }

            val dataTiket = Bundle()

            intent.extras?.let { dataPesanan ->
                dataTiket.putAll(dataPesanan)
            }

            dataTiket.putString(
                "metode_pembayaran",
                namaMetode
            )

            dataTiket.putString(
                "bank_pembayaran",
                namaBank
            )

            dataTiket.putString(
                "kode_va_simulasi",
                kodeVa
            )

            // Periksa kembali kursi tepat sebelum pembayaran simulasi.
            val kursiPesanan = dataTiket.getStringArrayList("kursi_dipilih")
            val kursiTerpakai = TiketSementara.kursiTerpakaiSimulasi(
                dataTiket.getString("tanggal") ?: "",
                dataTiket.getString("nomor_kereta") ?: "",
                dataTiket.getString("asal") ?: "",
                dataTiket.getString("tujuan") ?: ""
            )
            if (kursiPesanan == null || kursiPesanan.size != jumlahPenumpang) {
                Toast.makeText(this, "Data kursi belum lengkap. Kembali dan pilih kursi lagi.", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }
            if (kursiPesanan.any { it in kursiTerpakai }) {
                Toast.makeText(this, "Kursi sudah terpakai dalam simulasi. Kembali dan pilih kursi lain.", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }

            btnBayar.isEnabled = false
            if (dataTiket.getInt("versi_kursi_bersama", 0) != 1) {
                btnBayar.isEnabled = true
                Toast.makeText(this, "Pesanan lama belum mendukung kursi bersama. Buat pesanan baru.", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }
            KursiBersamaFirebase.bayarPesanan(
                dataTiket.getString("tanggal") ?: "",
                dataTiket.getString("nomor_kereta") ?: "",
                dataTiket.getString("asal") ?: "",
                dataTiket.getString("tujuan") ?: "",
                kursiPesanan,
                idPesanan,
                namaMetode,
                namaBank
            ) { berhasil, error ->
                if (berhasil) {
                    // Catat di sesi agar e-ticket yang sekarang dapat dibuka.
                    TiketSementara.catatLunasFirebase(uidPengguna, dataTiket)
                    if (!isFinishing && !isDestroyed) {
                        PemberitahuanLokal.simpan(this, "Pembayaran berhasil", "Pembayaran simulasi berhasil. E-ticket sudah tersedia.")
                        val intentTiket = Intent(this, TiketActivity::class.java)
                        intentTiket.putExtras(dataTiket)
                        intentTiket.putExtra("dari_pembayaran", true)
                        Toast.makeText(this, "Pembayaran simulasi berhasil.", Toast.LENGTH_SHORT).show()
                        startActivity(intentTiket)
                        finish()
                    }
                } else if (!isFinishing && !isDestroyed) {
                    PemberitahuanLokal.simpan(this, "Pembayaran belum berhasil", error ?: "Pembayaran simulasi belum berhasil. Silakan coba lagi.")
                    val sisaSekarang = TiketSementara.sisaWaktu(uidPengguna, idPesanan)
                    btnBayar.isEnabled = sisaSekarang > 0L
                    if (sisaSekarang <= 0L) tampilkanWaktuHabis()
                    Toast.makeText(this, error ?: "Pembayaran belum berhasil.", Toast.LENGTH_LONG).show()
                }
            }
        }
        btnKembali.setOnClickListener {
            finish()
        }
    }

    private fun kodeVaSimulasi(namaBank: String): String {
        return VaSimulasi.kode(namaBank, idPesanan)
    }

    private fun buatQrSimulasi(isi: String): Bitmap {
        val ukuran = 400

        val matrix = MultiFormatWriter().encode(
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
                val warna =
                    if (matrix[x, y]) Color.BLACK else Color.WHITE

                bitmap.setPixel(x, y, warna)
            }
        }

        return bitmap
    }

    override fun onResume() {
        super.onResume()

        if (
            !::tvSisaWaktu.isInitialized ||
            !::btnBayar.isInitialized ||
            uidPengguna.isBlank() ||
            idPesanan.isBlank()
        ) {
            return
        }

        mulaiTimer()
    }

    override fun onPause() {
        timer?.cancel()
        timer = null

        super.onPause()
    }

    private fun mulaiTimer() {
        timer?.cancel()

        val sisa = TiketSementara.sisaWaktu(
            uidPengguna,
            idPesanan
        )

        if (sisa <= 0L) {
            tampilkanWaktuHabis()
            return
        }

        btnBayar.isEnabled = true
        tampilkanSisaWaktu(sisa)

        timer = object : CountDownTimer(sisa, 1000L) {

            override fun onTick(
                millisUntilFinished: Long
            ) {
                tampilkanSisaWaktu(millisUntilFinished)
            }

            override fun onFinish() {
                tampilkanWaktuHabis()
            }
        }.start()
    }

    private fun tampilkanSisaWaktu(
        sisaMilidetik: Long
    ) {
        val totalDetik =
            (sisaMilidetik + 999L) / 1000L

        val menit = totalDetik / 60
        val detik = totalDetik % 60

        tvSisaWaktu.text = String.format(
            Locale("id", "ID"),
            "Sisa waktu pembayaran: %02d:%02d",
            menit,
            detik
        )
    }

    private fun tampilkanWaktuHabis() {
        timer?.cancel()
        timer = null

        tvSisaWaktu.text =
            "Waktu pembayaran simulasi sudah habis."

        btnBayar.isEnabled = false
        if (::pilihanMetode.isInitialized) {
            findViewById<View>(R.id.pembayaran_radio_va).isEnabled = false
            findViewById<View>(R.id.pembayaran_radio_qris).isEnabled = false
        }
        if (::bagianVa.isInitialized) bagianVa.visibility = View.GONE
        if (::bagianQris.isInitialized) bagianQris.visibility = View.GONE
        if (::tombolSalinVa.isInitialized) tombolSalinVa.isEnabled = false
    }
}