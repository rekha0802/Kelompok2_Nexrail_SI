package com.example.nexrail

import android.content.Intent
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

class LoginActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_login)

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

        // Meminta email dari Firebase menggunakan
        // bahasa Indonesia jika tersedia.
        auth.setLanguageCode("id")

        val etEmail: EditText =
            findViewById(R.id.login_et_email)

        val etPassword: EditText =
            findViewById(R.id.login_et_password)

        val btnMasuk: Button =
            findViewById(R.id.login_btn_masuk)

        val btnDaftar: Button =
            findViewById(R.id.login_btn_daftar)

        findViewById<Button>(R.id.login_btn_halaman_awal).setOnClickListener {
            val intent = Intent(this, MainActivity::class.java).apply {
                putExtra(MainActivity.EXTRA_TAMPILKAN_HALAMAN_AWAL, true)
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            startActivity(intent)
            finish()
        }

        findViewById<android.widget.TextView>(R.id.login_btn_lupa_password).setOnClickListener {
            val kolom = EditText(this).apply {
                hint = "Email akun NexRail"
                inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
                setSingleLine(true)
                setText(etEmail.text.toString().trim())
                setPadding(32, 16, 32, 16)
            }
            val dialog = com.google.android.material.dialog.MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_NexRail_Dialog)
                .setTitle("Atur ulang kata sandi")
                .setMessage("Masukkan email akun. Jika tersedia, tautan reset akan dikirim ke email tersebut.")
                .setView(kolom).setNegativeButton("Batal", null).setPositiveButton("Kirim tautan", null).create()
            dialog.setOnShowListener {
                dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                    val email = kolom.text.toString().trim()
                    if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                        kolom.error = "Masukkan email yang valid"; return@setOnClickListener
                    }
                    val tombol = dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE)
                    tombol.isEnabled = false
                    auth.sendPasswordResetEmail(email).addOnCompleteListener { hasil ->
                        if (isFinishing || isDestroyed) return@addOnCompleteListener
                        tombol.isEnabled = true
                        if (hasil.isSuccessful) {
                            dialog.dismiss()
                            com.google.android.material.dialog.MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_NexRail_Dialog)
                                .setTitle("Periksa email")
                                .setMessage("Jika akun tersedia, buka tautan pengaturan ulang yang dikirim ke $email. Periksa folder spam juga.")
                                .setPositiveButton("Mengerti", null).show()
                        } else Toast.makeText(this, "Tautan belum dapat dikirim. Periksa koneksi dan coba lagi.", Toast.LENGTH_LONG).show()
                    }
                }
            }
            dialog.show()
        }

        btnMasuk.setOnClickListener {
            val email =
                etEmail.text.toString().trim()

            val password =
                etPassword.text.toString()

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(
                    this,
                    "Masukkan email dan kata sandi.",
                    Toast.LENGTH_SHORT
                ).show()

                return@setOnClickListener
            }

            btnMasuk.isEnabled = false
            btnDaftar.isEnabled = false

            auth.signInWithEmailAndPassword(
                email,
                password
            ).addOnCompleteListener(this) { task ->

                if (!task.isSuccessful) {
                    btnMasuk.isEnabled = true
                    btnDaftar.isEnabled = true

                    Toast.makeText(
                        this,
                        "Gagal masuk. Periksa email, " +
                                "kata sandi, dan koneksi internet.",
                        Toast.LENGTH_LONG
                    ).show()

                    return@addOnCompleteListener
                }

                val pengguna = auth.currentUser

                if (pengguna == null) {
                    btnMasuk.isEnabled = true
                    btnDaftar.isEnabled = true

                    auth.signOut()

                    Toast.makeText(
                        this,
                        "Data akun tidak ditemukan. " +
                                "Silakan coba lagi.",
                        Toast.LENGTH_LONG
                    ).show()

                    return@addOnCompleteListener
                }

                /*
                 * Memperbarui data akun dari Firebase
                 * sebelum memeriksa status email.
                 */
                pengguna.reload()
                    .addOnCompleteListener(this) { reload ->

                        if (!reload.isSuccessful) {
                            btnMasuk.isEnabled = true
                            btnDaftar.isEnabled = true
                            auth.signOut()

                            Toast.makeText(
                                this,
                                "Status verifikasi belum dapat " +
                                        "diperiksa. Periksa koneksi " +
                                        "internet lalu coba lagi.",
                                Toast.LENGTH_LONG
                            ).show()

                            return@addOnCompleteListener
                        }

                        if (pengguna.isEmailVerified) {
                            val uid = pengguna.uid
                            FirebaseDatabase.getInstance().getReference("admins")
                                .child(uid).get()
                                .addOnSuccessListener { data ->
                                    if (isFinishing || isDestroyed) return@addOnSuccessListener
                                    if (auth.currentUser?.uid != uid) {
                                        btnMasuk.isEnabled = true
                                        btnDaftar.isEnabled = true
                                        Toast.makeText(this, "Sesi berubah. Silakan masuk lagi.", Toast.LENGTH_LONG).show()
                                        return@addOnSuccessListener
                                    }
                                    val admin = data.getValue(Boolean::class.java) == true
                                    if (!admin) {
                                        FirebaseDatabase.getInstance().getReference("indeks_pengguna")
                                            .child(uid).setValue(true)
                                    }
                                    val tujuan = if (admin) AdminActivity::class.java else BerandaActivity::class.java
                                    val intent = Intent(this, tujuan).addFlags(
                                        Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                                    )
                                    startActivity(intent)
                                    finish()
                                }
                                .addOnFailureListener {
                                    if (!isFinishing && !isDestroyed) {
                                        if (auth.currentUser?.uid == uid) auth.signOut()
                                        btnMasuk.isEnabled = true
                                        btnDaftar.isEnabled = true
                                        Toast.makeText(this, "Hak akses belum dapat diperiksa. Periksa koneksi dan coba lagi.", Toast.LENGTH_LONG).show()
                                    }
                                }
                        } else {
                            btnMasuk.isEnabled = true
                            btnDaftar.isEnabled = true
                            tampilkanDialogVerifikasi(
                                email,
                                btnMasuk,
                                btnDaftar
                            )
                        }
                    }
            }
        }

        btnDaftar.setOnClickListener {
            val intent = Intent(
                this,
                DaftarActivity::class.java
            )

            startActivity(intent)
        }
    }

    private fun tampilkanDialogVerifikasi(
        email: String,
        btnMasuk: Button,
        btnDaftar: Button
    ) {
        com.google.android.material.dialog.MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_NexRail_Dialog)
            .setTitle("Email Belum Diverifikasi")
            .setMessage(
                "Email $email belum diverifikasi.\n\n" +
                        "Buka email verifikasi dari Firebase dan " +
                        "tekan tautannya. Setelah itu kembali " +
                        "ke NexRail dan masuk lagi.\n\n" +
                        "Jika email belum diterima, kamu bisa " +
                        "meminta tautan baru."
            )
            .setNegativeButton("Nanti") { _, _ ->
                auth.signOut()
            }
            .setPositiveButton("Kirim Ulang") { _, _ ->

                val pengguna = auth.currentUser

                if (pengguna == null) {
                    auth.signOut()

                    Toast.makeText(
                        this,
                        "Sesi akun tidak ditemukan. " +
                                "Silakan masuk kembali.",
                        Toast.LENGTH_LONG
                    ).show()

                    return@setPositiveButton
                }

                btnMasuk.isEnabled = false
                btnDaftar.isEnabled = false

                pengguna.sendEmailVerification()
                    .addOnCompleteListener(this) { hasil ->

                        btnMasuk.isEnabled = true
                        btnDaftar.isEnabled = true

                        auth.signOut()

                        if (hasil.isSuccessful) {
                            com.google.android.material.dialog.MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_NexRail_Dialog)
                                .setTitle("Email Terkirim")
                                .setMessage(
                                    "Tautan verifikasi telah " +
                                            "dikirim ke $email.\n\n" +
                                            "Buka email tersebut dan " +
                                            "tekan tautannya, lalu " +
                                            "kembali untuk masuk.\n\n" +
                                            "Periksa folder spam jika " +
                                            "email belum terlihat."
                                )
                                .setPositiveButton(
                                    "Mengerti",
                                    null
                                )
                                .show()
                        } else {
                            Toast.makeText(
                                this,
                                "Tautan belum berhasil dikirim. " +
                                        "Periksa koneksi dan coba lagi " +
                                        "nanti.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
            }
            .setOnCancelListener {
                // Jika dialog ditutup dengan tombol kembali,
                // akun yang belum terverifikasi dikeluarkan.
                auth.signOut()
            }
            .show()

    }
}
