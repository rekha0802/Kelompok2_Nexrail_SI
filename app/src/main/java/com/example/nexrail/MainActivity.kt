package com.example.nexrail

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

class MainActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_TAMPILKAN_HALAMAN_AWAL = "tampilkan_halaman_awal"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        // Mengatur penyesuaian EdgeToEdge secara presisi agar aman dari status bar dan navbar
        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById(R.id.main)
        ) { view, insets ->
            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )

            // Padding dinamis yang lapang dan proporsional
            view.setPadding(
                systemBars.left,
                systemBars.top + (12 * resources.displayMetrics.density).toInt(),
                systemBars.right,
                systemBars.bottom + (12 * resources.displayMetrics.density).toInt()
            )

            insets
        }

        val btnMulai: Button = findViewById(R.id.btn_mulai)
        findViewById<android.view.View>(R.id.main_btn_tema).setOnClickListener {
            NexRailTampilan.pilih(this)
        }

        // Navigasi ke Halaman Login / Masuk
        btnMulai.setOnClickListener {
            val intent = Intent(this, LoginActivity::class.java)
            startActivity(intent)
        }

        // Jika sesi masih ada dan email sudah terverifikasi, langsung masuk
        // (admin ke Admin, pengguna biasa ke Beranda) tanpa login ulang.
        val pengguna = FirebaseAuth.getInstance().currentUser
        if (savedInstanceState == null &&
            !intent.getBooleanExtra(EXTRA_TAMPILKAN_HALAMAN_AWAL, false) &&
            pengguna != null && pengguna.isEmailVerified) {
            val uid = pengguna.uid
            val teksAwal = btnMulai.text
            btnMulai.isEnabled = false
            btnMulai.text = "Memeriksa sesi..."

            fun pulihkanTombol() {
                if (!isFinishing && !isDestroyed) {
                    btnMulai.isEnabled = true
                    btnMulai.text = teksAwal
                }
            }

            FirebaseDatabase.getInstance().getReference("admins").child(uid).get()
                .addOnSuccessListener { data ->
                    if (isFinishing || isDestroyed) return@addOnSuccessListener
                    if (FirebaseAuth.getInstance().currentUser?.uid != uid) {
                        pulihkanTombol()
                        return@addOnSuccessListener
                    }
                    val admin = data.getValue(Boolean::class.java) == true
                    val tujuan = if (admin) AdminActivity::class.java else BerandaActivity::class.java
                    startActivity(
                        Intent(this, tujuan).addFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        )
                    )
                    finish()
                }
                .addOnFailureListener { pulihkanTombol() }
        }
    }
}
