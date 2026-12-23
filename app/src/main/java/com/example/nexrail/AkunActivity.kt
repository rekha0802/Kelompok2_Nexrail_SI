package com.example.nexrail

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.os.Bundle
import android.text.InputFilter
import android.text.InputType
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

class AkunActivity : AppCompatActivity() {

    private lateinit var wadahPenumpang: LinearLayout
    private lateinit var btnDaftarPenumpang: MaterialButton

    private var daftarTerbaru =
        emptyList<DataPenumpangFirebase>()

    private var daftarTerbuka = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_akun)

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

        val tvNama: TextView =
            findViewById(R.id.akun_tv_nama)

        val tvEmail: TextView =
            findViewById(R.id.akun_tv_email)

        val tvTelepon: TextView =
            findViewById(R.id.akun_tv_telepon)

        val btnKembali: Button =
            findViewById(R.id.akun_btn_kembali)

        val pengguna =
            FirebaseAuth.getInstance().currentUser

        if (pengguna == null) {
            pesan("Silakan masuk terlebih dahulu.")
            finish()
            return
        }

        val uid = pengguna.uid

        tvEmail.text =
            pengguna.email ?: "Email belum tersedia"

        // Membaca profil pengguna dari Firebase.
        FirebaseDatabase.getInstance()
            .getReference("users")
            .child(uid)
            .get()
            .addOnSuccessListener { data ->

                val nama = data.child("nama")
                    .getValue(String::class.java)

                val telepon = data.child("telepon")
                    .getValue(String::class.java)

                tvNama.text =
                    if (nama.isNullOrBlank()) {
                        "Nama belum tersedia"
                    } else {
                        nama
                    }

                tvTelepon.text =
                    if (telepon.isNullOrBlank()) {
                        "Nomor telepon belum tersedia"
                    } else {
                        telepon
                    }
            }
            .addOnFailureListener {
                tvNama.text = "Nama belum dapat dimuat"
                tvTelepon.text = "Nomor telepon belum dapat dimuat"

                pesan(
                    "Profil belum dapat dimuat. " +
                            "Periksa koneksi internet."
                )
            }

        val wadahAkun =
            btnKembali.parent as? LinearLayout

        if (wadahAkun == null) {
            pesan("Tampilan akun tidak ditemukan.")
            finish()
            return
        }

        btnDaftarPenumpang = buatTombol(
            "Daftar Penumpang",
            0xFFC59B5F.toInt()
        )

        wadahPenumpang = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE

            setBackgroundResource(
                R.drawable.bg_card_putih
            )

            setPadding(
                dp(16),
                dp(16),
                dp(16),
                dp(16)
            )

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(
                    dp(16),
                    dp(10),
                    dp(16),
                    0
                )
            }
        }

        val btnInfoLayanan = buatTombol(
            "Informasi Layanan",
            0xFFFBF6EE.toInt()
        )

        val btnTema = buatTombol("Tampilan terang / gelap", 0xFFFFFFFF.toInt())

        val btnKeluar = buatTombol(
            "Keluar Akun",
            0xFFF8E5E5.toInt()
        )

        // Menu berbentuk daftar supaya lebih mudah dibaca pada layar kecil.
        val menuAkun = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_card_putih)
            setPadding(dp(8), dp(4), dp(8), dp(4))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(dp(16), dp(16), dp(16), 0) }
        }
        fun gayaMenu(button: MaterialButton, iconId: Int) {
            button.backgroundTintList = ColorStateList.valueOf(0xFFFFFFFF.toInt())
            button.setTextColor(0xFF151D28.toInt())
            button.textSize = 15f
            button.icon = androidx.appcompat.content.res.AppCompatResources.getDrawable(this, iconId)
            button.iconTint = null
            button.iconGravity = MaterialButton.ICON_GRAVITY_START
            button.iconPadding = dp(16)
            button.gravity = android.view.Gravity.START or android.view.Gravity.CENTER_VERTICAL
            button.cornerRadius = dp(18)
            button.elevation = 0f
            button.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(58)
            )
        }
        gayaMenu(btnDaftarPenumpang, R.drawable.ic_nexrail_passenger)
        gayaMenu(btnInfoLayanan, R.drawable.ic_nexrail_info)
        gayaMenu(btnKeluar, R.drawable.ic_nexrail_logout)
        gayaMenu(btnTema, R.drawable.ic_nexrail_theme)
        wadahPenumpang.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { setMargins(0, dp(4), 0, dp(8)) }
        menuAkun.addView(btnDaftarPenumpang)
        menuAkun.addView(wadahPenumpang)
        menuAkun.addView(btnInfoLayanan)
        menuAkun.addView(btnTema)
        menuAkun.addView(btnKeluar)
        wadahAkun.addView(menuAkun, wadahAkun.indexOfChild(btnKembali))

        // Akun memakai warna eksplisit agar pilihan tema terlihat di halaman ini,
        // termasuk pada perangkat yang tidak langsung menerapkan Force Dark.
        fun terapkanTemaAkun(gelap: Boolean) {
            val latar = if (gelap) 0xFF0E1723.toInt() else 0xFFF5F6F8.toInt()
            val kartu = if (gelap) 0xFF1B2939.toInt() else 0xFFFFFFFF.toInt()
            val bidang = if (gelap) 0xFF263649.toInt() else 0xFFF8FAFC.toInt()
            val utama = if (gelap) 0xFFF5F7FA.toInt() else 0xFF151D28.toInt()
            val redup = if (gelap) 0xFFB7C4D3.toInt() else warnaAkun(0xFF64748B.toInt(), 0xFFB7C4D3.toInt())
            val aksen = if (gelap) 0xFFE5C284.toInt() else 0xFF9A7236.toInt()
            fun sudut(warna: Int, radius: Int = 16) = android.graphics.drawable.GradientDrawable().apply {
                setColor(warna); cornerRadius = dp(radius).toFloat()
            }
            val halaman = findViewById<View>(R.id.main)
            if (android.os.Build.VERSION.SDK_INT >= 29) halaman.isForceDarkAllowed = false
            halaman.setBackgroundColor(latar)
            findViewById<com.google.android.material.card.MaterialCardView>(R.id.akun_card_profil).apply {
                setCardBackgroundColor(kartu)
                strokeColor = if (gelap) 0xFF394B5E.toInt() else 0xFFEEF0F4.toInt()
            }
            listOf(R.id.akun_field_nama, R.id.akun_field_email, R.id.akun_field_telepon).forEach {
                findViewById<View>(it).background = sudut(bidang, 14)
            }
            val profil = findViewById<android.view.ViewGroup>(R.id.akun_card_profil)
            fun warnaTeks(view: View) {
                if (view is TextView) {
                    val penting = view.id in listOf(R.id.akun_tv_nama, R.id.akun_tv_email, R.id.akun_tv_telepon) ||
                        view.text.toString() == "Informasi Pengguna"
                    view.setTextColor(if (penting) utama else redup)
                }
                if (view is android.view.ViewGroup) for (i in 0 until view.childCount) warnaTeks(view.getChildAt(i))
            }
            warnaTeks(profil)
            findViewById<View>(R.id.akun_info_layanan).background = sudut(if (gelap) 0xFF293340.toInt() else 0xFFFBF6EE.toInt())
            findViewById<TextView>(R.id.akun_info_judul).setTextColor(utama)
            findViewById<TextView>(R.id.akun_info_deskripsi).setTextColor(redup)
            menuAkun.background = sudut(kartu, 18)
            wadahPenumpang.background = sudut(bidang, 18)
            listOf(btnDaftarPenumpang, btnInfoLayanan, btnTema, btnKeluar).forEach {
                it.backgroundTintList = ColorStateList.valueOf(kartu)
                it.setTextColor(utama)
            }
            (btnKembali as? MaterialButton)?.apply {
                backgroundTintList = ColorStateList.valueOf(if (gelap) bidang else 0xFFFBF6EE.toInt())
                setTextColor(aksen)
                strokeColor = ColorStateList.valueOf(if (gelap) 0xFF526171.toInt() else 0xFFEBD9B8.toInt())
            }
            if (daftarTerbuka) tampilkanDaftar()
            androidx.core.view.WindowInsetsControllerCompat(window, window.decorView).apply {
                isAppearanceLightStatusBars = !gelap
                isAppearanceLightNavigationBars = !gelap
            }
        }
        terapkanTemaAkun(NexRailTampilan.gelap(this))
        btnTema.setOnClickListener { NexRailTampilan.pilih(this) { gelap -> terapkanTemaAkun(gelap) } }

        btnDaftarPenumpang.setOnClickListener {
            if (daftarTerbuka) {
                daftarTerbuka = false

                wadahPenumpang.visibility = View.GONE

                btnDaftarPenumpang.text =
                    "Daftar Penumpang"
            } else {
                daftarTerbuka = true

                wadahPenumpang.visibility = View.VISIBLE

                btnDaftarPenumpang.text =
                    "Tutup Daftar Penumpang"

                muatPenumpang()
            }
        }

        btnInfoLayanan.setOnClickListener {
            val info = Intent(this, InfoPerjalananActivity::class.java)
            info.putExtra("jenis_info", "layanan")
            startActivity(info)
        }

        btnKeluar.setOnClickListener {
            com.google.android.material.dialog.MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_NexRail_Dialog)
                .setTitle("Keluar dari akun?")
                .setMessage(
                    "Kamu akan kembali ke halaman masuk."
                )
                .setNegativeButton("Batal", null)
                .setPositiveButton("Keluar") { _, _ ->

                    // Mengakhiri sesi login Firebase.
                    FirebaseAuth.getInstance().signOut()

                    val intent = Intent(
                        this,
                        LoginActivity::class.java
                    )

                    // Menghapus halaman lama dari riwayat navigasi.
                    intent.addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                                Intent.FLAG_ACTIVITY_CLEAR_TASK
                    )

                    startActivity(intent)
                    finish()
                }
                .show()
        }

        btnKembali.setOnClickListener {
            finish()
        }
    }

    private fun muatPenumpang() {
        val uidSaatMemuat = FirebaseAuth.getInstance().currentUser?.uid
        if (uidSaatMemuat == null) {
            pesan("Sesi akun tidak tersedia. Silakan masuk kembali.")
            return
        }
        wadahPenumpang.removeAllViews()

        val tvMemuat = TextView(this).apply {
            text = "Memuat data penumpang..."
            textSize = 14f
            setTextColor(warnaAkun(0xFF64748B.toInt(), 0xFFB7C4D3.toInt()))
        }

        wadahPenumpang.addView(tvMemuat)

        PenumpangFirebase.ambilSemua { daftar, error ->

            if (isFinishing || isDestroyed) {
                return@ambilSemua
            }

            if (FirebaseAuth.getInstance().currentUser?.uid != uidSaatMemuat) {
                wadahPenumpang.removeAllViews()
                daftarTerbaru = emptyList()
                pesan("Sesi akun berubah. Silakan masuk kembali.")
                return@ambilSemua
            }
            wadahPenumpang.removeAllViews()

            if (daftar == null) {
                val tvError = TextView(this).apply {
                    text =
                        error ?: "Data belum dapat dimuat."

                    textSize = 14f
                    setTextColor(warnaAkun(0xFF64748B.toInt(), 0xFFB7C4D3.toInt()))
                }

                val btnCobaLagi = buatTombol(
                    "Coba Lagi",
                    0xFFFBF6EE.toInt()
                )

                btnCobaLagi.setOnClickListener {
                    muatPenumpang()
                }

                wadahPenumpang.addView(tvError)
                wadahPenumpang.addView(btnCobaLagi)

                return@ambilSemua
            }

            daftarTerbaru = daftar
            tampilkanDaftar()
        }
    }

    private fun tampilkanDaftar() {
        wadahPenumpang.removeAllViews()

        val judul = TextView(this).apply {
            text = "DAFTAR PENUMPANG"
            textSize = 14f

            setTextColor(
                0xFF9A7236.toInt()
            )

            setTypeface(
                null,
                Typeface.BOLD
            )
        }

        val keterangan = TextView(this).apply {
            text =
                "Tambahkan penumpang agar datanya " +
                        "dapat digunakan saat pemesanan."

            textSize = 13f

            setTextColor(
                warnaAkun(0xFF64748B.toInt(), 0xFFB7C4D3.toInt())
            )

            setPadding(
                0,
                dp(8),
                0,
                dp(8)
            )
        }

        val btnTambah = buatTombol(
            "+ Tambah Penumpang",
            0xFFC59B5F.toInt()
        )

        btnTambah.setOnClickListener {
            tampilkanForm(null)
        }

        wadahPenumpang.addView(judul)
        wadahPenumpang.addView(keterangan)
        wadahPenumpang.addView(btnTambah)

        if (daftarTerbaru.isEmpty()) {
            val tvKosong = TextView(this).apply {
                text =
                    "Belum ada data penumpang di Firebase."

                textSize = 13f

                setTextColor(
                    warnaAkun(0xFF64748B.toInt(), 0xFFB7C4D3.toInt())
                )

                setPadding(
                    0,
                    dp(14),
                    0,
                    dp(4)
                )
            }

            wadahPenumpang.addView(tvKosong)
            return
        }

        daftarTerbaru.forEachIndexed { index, penumpang ->

            val tvPenumpang = TextView(this).apply {
                text =
                    "${index + 1}. ${penumpang.nama}\n" +
                            "NIK: ${samarkanNik(penumpang.nik)}"

                textSize = 14f

                setTextColor(
                    warnaAkun(0xFF151D28.toInt(), 0xFFF5F7FA.toInt())
                )

                setPadding(
                    0,
                    dp(16),
                    0,
                    dp(4)
                )
            }

            val btnUbah = buatTombol(
                "Ubah Data",
                0xFFEBD6B1.toInt()
            )

            val btnHapus = buatTombol(
                "Hapus Penumpang",
                0xFFFBF6EE.toInt()
            )

            btnUbah.setOnClickListener {
                tampilkanForm(penumpang)
            }

            btnHapus.setOnClickListener {
                com.google.android.material.dialog.MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_NexRail_Dialog)
                    .setTitle("Hapus penumpang?")
                    .setMessage(
                        "Hapus ${penumpang.nama} " +
                                "dari daftar penumpang?"
                    )
                    .setNegativeButton(
                        "Batal",
                        null
                    )
                    .setPositiveButton(
                        "Hapus"
                    ) { _, _ ->

                        btnHapus.isEnabled = false

                        PenumpangFirebase.hapus(
                            penumpang.id
                        ) { berhasil, error ->

                            if (isFinishing || isDestroyed) {
                                return@hapus
                            }

                            btnHapus.isEnabled = true

                            if (berhasil) {
                                pesan("Data penumpang dihapus.")
                                muatPenumpang()
                            } else {
                                pesan(
                                    error ?: "Data belum dapat dihapus."
                                )
                            }
                        }
                    }
                    .show()
            }

            wadahPenumpang.addView(tvPenumpang)
            wadahPenumpang.addView(btnUbah)
            wadahPenumpang.addView(btnHapus)
        }
    }

    private fun tampilkanForm(
        penumpang: DataPenumpangFirebase?
    ) {
        val uidSaatFormDibuka = FirebaseAuth.getInstance().currentUser?.uid
        if (uidSaatFormDibuka == null) {
            pesan("Sesi akun tidak tersedia. Silakan masuk kembali.")
            return
        }
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL

            setPadding(
                dp(24),
                dp(8),
                dp(24),
                0
            )
        }

        val kolomNama = EditText(this).apply {
            hint = "Nama lengkap"

            inputType =
                InputType.TYPE_CLASS_TEXT or
                        InputType.TYPE_TEXT_FLAG_CAP_WORDS

            setSingleLine(true)

            if (penumpang != null) {
                setText(penumpang.nama)
            }
        }

        val kolomNik = EditText(this).apply {
            hint = "NIK 16 digit"
            inputType = InputType.TYPE_CLASS_NUMBER

            filters = arrayOf(
                InputFilter.LengthFilter(16)
            )

            setSingleLine(true)

            if (penumpang != null) {
                setText(penumpang.nik)
            }
        }

        form.addView(kolomNama)
        form.addView(kolomNik)

        val dialog = com.google.android.material.dialog.MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_NexRail_Dialog)
            .setTitle(
                if (penumpang == null) {
                    "Tambah Penumpang"
                } else {
                    "Ubah Data Penumpang"
                }
            )
            .setView(form)
            .setNegativeButton(
                "Batal",
                null
            )
            .setPositiveButton(
                "Simpan",
                null
            )
            .create()

        dialog.setOnShowListener {
            val btnSimpan = dialog.getButton(
                AlertDialog.BUTTON_POSITIVE
            )

            btnSimpan.setOnClickListener simpan@{
                val nama =
                    kolomNama.text.toString().trim()

                val nik =
                    kolomNik.text.toString().trim()

                if (nama.isBlank()) {
                    kolomNama.error =
                        "Nama lengkap harus diisi."

                    kolomNama.requestFocus()
                    return@simpan
                }

                if (
                    nik.length != 16 ||
                    nik.any { karakter ->
                        karakter !in '0'..'9'
                    }
                ) {
                    kolomNik.error =
                        "NIK harus terdiri dari 16 angka."

                    kolomNik.requestFocus()
                    return@simpan
                }

                if (FirebaseAuth.getInstance().currentUser?.uid != uidSaatFormDibuka) {
                    pesan("Sesi akun berubah. Silakan masuk kembali.")
                    dialog.dismiss()
                    return@simpan
                }
                btnSimpan.isEnabled = false

                // Periksa NIK yang sudah ada sebelum menyimpan.
                PenumpangFirebase.ambilSemua { daftar, error ->

                    if (isFinishing || isDestroyed) {
                        return@ambilSemua
                    }

                    if (FirebaseAuth.getInstance().currentUser?.uid != uidSaatFormDibuka) {
                        btnSimpan.isEnabled = true
                        dialog.dismiss()
                        pesan("Sesi akun berubah. Silakan masuk kembali.")
                        return@ambilSemua
                    }

                    if (daftar == null) {
                        btnSimpan.isEnabled = true

                        pesan(
                            error ?: "Data belum dapat diperiksa."
                        )

                        return@ambilSemua
                    }

                    val nikSudahAda = daftar.any { data ->
                        data.nik == nik &&
                                data.id != penumpang?.id
                    }

                    if (nikSudahAda) {
                        btnSimpan.isEnabled = true

                        kolomNik.error =
                            "NIK ini sudah ada dalam daftar."

                        kolomNik.requestFocus()
                        return@ambilSemua
                    }

                    val setelahSimpan:
                                (Boolean, String?) -> Unit =
                        { berhasil, pesanError ->

                            if (!isFinishing && !isDestroyed) {
                                btnSimpan.isEnabled = true

                                if (berhasil) {
                                    dialog.dismiss()
                                    pesan("Data penumpang tersimpan.")
                                    muatPenumpang()
                                } else {
                                    pesan(
                                        pesanError
                                            ?: "Data belum dapat disimpan."
                                    )
                                }
                            }
                        }

                    if (penumpang == null) {
                        PenumpangFirebase.tambah(
                            nama,
                            nik,
                            setelahSimpan
                        )
                    } else {
                        PenumpangFirebase.ubah(
                            penumpang.id,
                            nama,
                            nik,
                            setelahSimpan
                        )
                    }
                }
            }
        }

        dialog.show()
    }

    private fun buatTombol(
        judul: String,
        warna: Int
    ): MaterialButton {
        return MaterialButton(this).apply {
            text = judul
            textSize = 13f
            isAllCaps = false

            setTextColor(
                0xFF151D28.toInt()
            )

            backgroundTintList =
                ColorStateList.valueOf(warna)

            cornerRadius = dp(10)

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(48)
            ).apply {
                topMargin = dp(8)
            }
        }
    }

    private fun samarkanNik(nik: String): String {
        if (nik.length < 8) {
            return "********"
        }

        return nik.take(4) +
                "********" +
                nik.takeLast(4)
    }

    private fun pesan(teks: String) {
        Toast.makeText(
            this,
            teks,
            Toast.LENGTH_LONG
        ).show()
    }

    private fun warnaAkun(terang: Int, gelap: Int): Int =
        if (NexRailTampilan.gelap(this)) gelap else terang

    private fun dp(angka: Int): Int {
        return (
                angka * resources.displayMetrics.density
                ).toInt()
    }
}