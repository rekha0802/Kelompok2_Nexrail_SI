package com.example.nexrail

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

class AdminActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Status/navigation areas are light on these screens; keep system icons visible.
        androidx.core.view.WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = !NexRailTampilan.gelap(this@AdminActivity)
            isAppearanceLightNavigationBars = !NexRailTampilan.gelap(this@AdminActivity)
        }
        setContentView(R.layout.activity_admin)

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

        val tvEmail: TextView =
            findViewById(R.id.admin_tv_email)

        val btnJadwal: Button =
            findViewById(R.id.admin_btn_jadwal)


        val btnPesanan: Button =
            findViewById(R.id.admin_btn_pesanan)

        val btnHarga: Button =
            findViewById(R.id.admin_btn_harga)

        val btnKeluar: Button =
            findViewById(R.id.admin_btn_keluar)

        val auth = FirebaseAuth.getInstance()
        val pengguna = auth.currentUser

        /*
         * Sembunyikan halaman sampai akun dan hak admin
         * selesai diperiksa.
         */
        halaman.visibility = View.INVISIBLE

        if (pengguna == null) {
            Toast.makeText(
                this,
                "Silakan masuk terlebih dahulu.",
                Toast.LENGTH_LONG
            ).show()

            finish()
            return
        }

        val uid = pengguna.uid

        // Perbarui status akun sebelum memeriksa verifikasi.
        pengguna.reload()
            .addOnSuccessListener {

                if (isFinishing || isDestroyed) {
                    return@addOnSuccessListener
                }

                if (
                    auth.currentUser?.uid != uid ||
                    !pengguna.isEmailVerified
                ) {
                    Toast.makeText(
                        this,
                        "Akun belum terverifikasi atau sesi berubah.",
                        Toast.LENGTH_LONG
                    ).show()

                    finish()
                    return@addOnSuccessListener
                }

                /*
                 * Periksa admins/UID.
                 * Akun hanya dianggap admin jika nilainya
                 * Boolean true.
                 */
                FirebaseDatabase.getInstance()
                    .getReference("admins")
                    .child(uid)
                    .get()
                    .addOnSuccessListener { data ->

                        if (isFinishing || isDestroyed) {
                            return@addOnSuccessListener
                        }

                        if (auth.currentUser?.uid != uid) {
                            Toast.makeText(
                                this,
                                "Sesi akun berubah. Silakan masuk lagi.",
                                Toast.LENGTH_LONG
                            ).show()

                            finish()
                            return@addOnSuccessListener
                        }

                        val adminAktif =
                            data.getValue(Boolean::class.java) == true

                        if (!adminAktif) {
                            Toast.makeText(
                                this,
                                "Akun ini tidak memiliki akses admin.",
                                Toast.LENGTH_LONG
                            ).show()

                            finish()
                            return@addOnSuccessListener
                        }

                        tvEmail.text =
                            pengguna.email ?: "Admin Operasional"

                        (findViewById<android.widget.ScrollView>(R.id.main).getChildAt(0) as? android.widget.LinearLayout)?.let {
                            RingkasanAdmin.pasang(this@AdminActivity, it, uid)
                        }
                        halaman.visibility = View.VISIBLE
                    }
                    .addOnFailureListener {
                        if (!isFinishing && !isDestroyed) {
                            Toast.makeText(
                                this,
                                "Hak admin belum dapat diperiksa. " +
                                        "Periksa koneksi internet.",
                                Toast.LENGTH_LONG
                            ).show()

                            finish()
                        }
                    }
            }
            .addOnFailureListener {
                if (!isFinishing && !isDestroyed) {
                    Toast.makeText(
                        this,
                        "Status akun belum dapat diperiksa. " +
                                "Periksa koneksi internet.",
                        Toast.LENGTH_LONG
                    ).show()

                    finish()
                }
            }

        /*
         * Menu berikut masih disiapkan. Kita sambungkan
         * satu per satu pada langkah berikutnya.
         */
        btnJadwal.setOnClickListener {
            startActivity(Intent(this, AdminJadwalActivity::class.java))
        }


        btnPesanan.setOnClickListener {
            startActivity(Intent(this, AdminPesananActivity::class.java))
        }

        btnHarga.setOnClickListener {
            startActivity(Intent(this, AdminHargaActivity::class.java))
        }

        // Semua menu operasional berada dalam satu kelompok agar mudah ditemukan.
        val kelompok = btnHarga.parent?.parent as? android.widget.LinearLayout
        fun menuTambahan(judul: String, deskripsi: String, ikon: Int, aksi: () -> Unit) {
            val d = resources.displayMetrics.density
            fun dp(n: Int) = (n * d).toInt()
            val baris = android.widget.LinearLayout(this).apply {
                orientation = android.widget.LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.CENTER_VERTICAL
                setPadding(0, dp(8), 0, dp(8))
                isClickable = true; isFocusable = true
                setOnClickListener { aksi() }
            }
            val teks = android.widget.LinearLayout(this).apply {
                orientation = android.widget.LinearLayout.VERTICAL
                layoutParams = android.widget.LinearLayout.LayoutParams(0, -2, 1f)
            }
            teks.addView(TextView(this).apply { text = judul; textSize = 14.5f; setTextColor(0xFF151D28.toInt()); setTypeface(null, android.graphics.Typeface.BOLD) })
            teks.addView(TextView(this).apply { text = deskripsi; textSize = 12f; setTextColor(0xFF64748B.toInt()); setPadding(0, dp(2), 0, 0) })
            val tombol = com.google.android.material.button.MaterialButton(this).apply {
                layoutParams = android.widget.LinearLayout.LayoutParams(dp(48), dp(48))
                minWidth = 0; setPadding(0, 0, 0, 0); text = ""; contentDescription = "Buka $judul"
                icon = androidx.appcompat.content.res.AppCompatResources.getDrawable(this@AdminActivity, ikon)
                iconSize = dp(18); iconPadding = 0
                iconGravity = com.google.android.material.button.MaterialButton.ICON_GRAVITY_TEXT_START
                iconTint = android.content.res.ColorStateList.valueOf(0xFF9A7236.toInt())
                backgroundTintList = android.content.res.ColorStateList.valueOf(0xFFFBF6EE.toInt())
                cornerRadius = dp(16); elevation = 0f; insetTop = 0; insetBottom = 0; setOnClickListener { aksi() }
            }
            baris.addView(tombol)
            teks.setPadding(dp(14), 0, 0, 0)
            baris.addView(teks)
            baris.addView(TextView(this).apply {
                text = "›"; textSize = 23f; setTextColor(0xFF9AA7B4.toInt())
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            })
            kelompok?.addView(baris, (kelompok.childCount - 1).coerceAtLeast(0))
        }
        listOf(btnJadwal, btnPesanan, btnHarga).forEach { tombol ->
            (tombol.parent as? View)?.setOnClickListener { tombol.performClick() }
        }
        menuTambahan("Data kereta & fasilitas", "Stasiun, kelas, gerbong, dan kursi", R.drawable.ic_nexrail_train) {
            AdminMasterKursi.buka(this)
        }
        menuTambahan("Data penumpang", "Daftar penumpang tersimpan", R.drawable.ic_nexrail_passenger) {
            startActivity(Intent(this, AdminPenumpangActivity::class.java))
        }
        menuTambahan("Tampilan", "Pilih mode terang atau gelap", R.drawable.ic_nexrail_theme) {
            NexRailTampilan.pilih(this) { gelap -> terapkanTemaAdmin(gelap) }
        }

        terapkanTemaAdmin(NexRailTampilan.gelap(this))

        btnKeluar.setOnClickListener {
            com.google.android.material.dialog.MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_NexRail_Dialog)
                .setTitle("Keluar dari akun admin?")
                .setMessage(
                    "Kamu akan kembali ke halaman masuk."
                )
                .setNegativeButton(
                    "Batal",
                    null
                )
                .setPositiveButton(
                    "Keluar"
                ) { _, _ ->

                    auth.signOut()

                    val intent = Intent(
                        this,
                        LoginActivity::class.java
                    )

                    intent.addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                                Intent.FLAG_ACTIVITY_CLEAR_TASK
                    )

                    startActivity(intent)
                    finish()
                }
                .show()
        }
    }

    private fun terapkanTemaAdmin(gelap: Boolean) {
        val latar = if (gelap) 0xFF0E1723.toInt() else 0xFFF3F5F7.toInt()
        val kartu = if (gelap) 0xFF1B2939.toInt() else 0xFFFFFFFF.toInt()
        val bidang = if (gelap) 0xFF263649.toInt() else 0xFFF7F1E7.toInt()
        val utama = if (gelap) 0xFFF5F7FA.toInt() else 0xFF172334.toInt()
        val redup = if (gelap) 0xFFB7C4D3.toInt() else 0xFF718094.toInt()
        val aksen = if (gelap) 0xFFE5C284.toInt() else 0xFF99743E.toInt()
        val halaman = findViewById<android.widget.ScrollView>(R.id.main)
        if (android.os.Build.VERSION.SDK_INT >= 29) halaman.isForceDarkAllowed = false
        halaman.setBackgroundColor(latar)
        val menu = findViewById<com.google.android.material.card.MaterialCardView>(R.id.admin_menu_card)
        menu.setCardBackgroundColor(kartu)
        menu.strokeColor = if (gelap) 0xFF394B5E.toInt() else 0xFFE8EDF1.toInt()
        val skala = resources.displayMetrics.scaledDensity
        fun warnaMenu(view: View) {
            when (view) {
                is com.google.android.material.button.MaterialButton -> {
                    view.backgroundTintList = android.content.res.ColorStateList.valueOf(bidang)
                    view.iconTint = android.content.res.ColorStateList.valueOf(aksen)
                }
                is TextView -> {
                    val isi = view.text.toString()
                    val kecil = view.textSize / skala <= 12.5f
                    view.setTextColor(if (isi == "MENU OPERASIONAL") aksen else if (kecil || isi == "›") redup else utama)
                }
                is android.widget.ImageView -> view.imageTintList = android.content.res.ColorStateList.valueOf(redup)
            }
            if (view is android.view.ViewGroup) for (i in 0 until view.childCount) warnaMenu(view.getChildAt(i))
        }
        warnaMenu(menu)
        (findViewById<Button>(R.id.admin_btn_keluar) as? com.google.android.material.button.MaterialButton)?.apply {
            backgroundTintList = android.content.res.ColorStateList.valueOf(if (gelap) bidang else 0xFFE9EDF1.toInt())
            setTextColor(if (gelap) utama else 0xFF25374A.toInt())
            iconTint = android.content.res.ColorStateList.valueOf(redup)
        }
        (halaman.getChildAt(0) as? android.view.ViewGroup)?.let { RingkasanAdmin.terapkanTema(it, gelap) }
        androidx.core.view.WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = !gelap
            isAppearanceLightNavigationBars = !gelap
        }
    }

    private fun tampilkanPesan(pesan: String) {
        Toast.makeText(
            this,
            pesan,
            Toast.LENGTH_SHORT
        ).show()
    }
}




