package com.example.nexrail

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

class DaftarActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_daftar)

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

        auth = FirebaseAuth.getInstance()

        // Meminta Firebase menggunakan bahasa Indonesia
        // untuk email jika template mendukung.
        auth.setLanguageCode("id")

        val etNama: EditText =
            findViewById(R.id.daftar_et_nama)

        val etTelepon: EditText =
            findViewById(R.id.daftar_et_telepon)

        val etEmail: EditText =
            findViewById(R.id.daftar_et_email)

        val etPassword: EditText =
            findViewById(R.id.daftar_et_password)

        val btnDaftar: Button =
            findViewById(R.id.daftar_btn_daftar)

        val btnMasuk: Button =
            findViewById(R.id.daftar_btn_masuk)

        btnDaftar.setOnClickListener {
            val nama =
                etNama.text.toString().trim()

            val telepon =
                etTelepon.text.toString().trim()

            val email =
                etEmail.text.toString().trim()

            val password =
                etPassword.text.toString()

            if (
                nama.isEmpty() ||
                telepon.isEmpty() ||
                email.isEmpty() ||
                password.isEmpty()
            ) {
                Toast.makeText(
                    this,
                    "Lengkapi semua data terlebih dahulu.",
                    Toast.LENGTH_SHORT
                ).show()

                return@setOnClickListener
            }

            if (password.length < 6) {
                Toast.makeText(
                    this,
                    "Kata sandi minimal 6 karakter.",
                    Toast.LENGTH_SHORT
                ).show()

                return@setOnClickListener
            }

            btnDaftar.isEnabled = false
            btnMasuk.isEnabled = false

            auth.createUserWithEmailAndPassword(
                email,
                password
            ).addOnCompleteListener(this) { task ->

                if (!task.isSuccessful) {
                    btnDaftar.isEnabled = true
                    btnMasuk.isEnabled = true

                    Toast.makeText(
                        this,
                        "Pendaftaran gagal. Periksa email, " +
                                "kata sandi, dan koneksi internet.",
                        Toast.LENGTH_LONG
                    ).show()

                    return@addOnCompleteListener
                }

                val pengguna = auth.currentUser

                if (pengguna == null) {
                    btnDaftar.isEnabled = true
                    btnMasuk.isEnabled = true

                    Toast.makeText(
                        this,
                        "Akun dibuat, tetapi data pengguna " +
                                "tidak ditemukan.",
                        Toast.LENGTH_LONG
                    ).show()

                    return@addOnCompleteListener
                }

                val dataPengguna = mapOf(
                    "nama" to nama,
                    "telepon" to telepon,
                    "email" to email
                )

                FirebaseDatabase.getInstance()
                    .getReference("users")
                    .child(pengguna.uid)
                    .setValue(dataPengguna)
                    .addOnSuccessListener {

                        /*
                         * Profil berhasil disimpan.
                         * Selanjutnya kirim tautan verifikasi.
                         */
                        pengguna.sendEmailVerification()
                            .addOnCompleteListener(this) { kirim ->

                                btnDaftar.isEnabled = true
                                btnMasuk.isEnabled = true

                                // Pengguna kembali masuk lewat
                                // halaman login setelah verifikasi.
                                auth.signOut()

                                if (kirim.isSuccessful) {
                                    com.google.android.material.dialog.MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_NexRail_Dialog)
                                        .setTitle(
                                            "Periksa Email Kamu"
                                        )
                                        .setMessage(
                                            "Akun berhasil dibuat. " +
                                                    "Tautan verifikasi telah " +
                                                    "dikirim ke $email.\n\n" +
                                                    "Buka email tersebut dan " +
                                                    "tekan tautannya, lalu " +
                                                    "kembali ke NexRail untuk " +
                                                    "masuk.\n\n" +
                                                    "Periksa folder spam jika " +
                                                    "email belum terlihat."
                                        )
                                        .setCancelable(false)
                                        .setPositiveButton(
                                            "Ke Halaman Masuk"
                                        ) { _, _ ->
                                            finish()
                                        }
                                        .show()
                                } else {
                                    com.google.android.material.dialog.MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_NexRail_Dialog)
                                        .setTitle(
                                            "Email Belum Terkirim"
                                        )
                                        .setMessage(
                                            "Akun dan profil sudah dibuat, " +
                                                    "tetapi tautan verifikasi " +
                                                    "belum berhasil dikirim.\n\n" +
                                                    "Tidak perlu mendaftar ulang. " +
                                                    "Coba lagi melalui halaman " +
                                                    "masuk setelah fitur kirim " +
                                                    "ulang disiapkan."
                                        )
                                        .setPositiveButton(
                                            "Ke Halaman Masuk"
                                        ) { _, _ ->
                                            finish()
                                        }
                                        .show()
                                }
                            }
                    }
                    .addOnFailureListener {
                        btnDaftar.isEnabled = true
                        btnMasuk.isEnabled = true

                        auth.signOut()

                        com.google.android.material.dialog.MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_NexRail_Dialog)
                            .setTitle(
                                "Profil Belum Tersimpan"
                            )
                            .setMessage(
                                "Akun berhasil dibuat, tetapi profil " +
                                        "belum tersimpan di database.\n\n" +
                                        "Jangan mendaftar ulang dengan email " +
                                        "yang sama. Beri tahu aku jika pesan " +
                                        "ini muncul agar kita periksa."
                            )
                            .setPositiveButton(
                                "Mengerti",
                                null
                            )
                            .show()
                    }
            }
        }

        btnMasuk.setOnClickListener {
            finish()
        }
    }
}