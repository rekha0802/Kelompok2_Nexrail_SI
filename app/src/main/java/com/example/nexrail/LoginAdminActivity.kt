package com.example.nexrail

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.database.FirebaseDatabase

class LoginAdminActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Status/navigation areas are light on these screens; keep system icons visible.
        androidx.core.view.WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = !NexRailTampilan.gelap(this@LoginAdminActivity)
            isAppearanceLightNavigationBars = !NexRailTampilan.gelap(this@LoginAdminActivity)
        }
        setContentView(R.layout.activity_login_admin)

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

        auth = FirebaseAuth.getInstance()

        val etEmail: EditText =
            findViewById(R.id.admin_login_et_email)

        val etPassword: EditText =
            findViewById(R.id.admin_login_et_password)

        val btnMasuk: Button =
            findViewById(R.id.admin_login_btn_masuk)

        val btnKembali: Button =
            findViewById(R.id.admin_login_btn_kembali)

        fun aturSedangMemeriksa(sedangMemeriksa: Boolean) {
            btnMasuk.isEnabled = !sedangMemeriksa
            btnKembali.isEnabled = !sedangMemeriksa

            btnMasuk.text =
                if (sedangMemeriksa) {
                    "Memeriksa akun..."
                } else {
                    "Masuk sebagai Admin"
                }
        }

        btnMasuk.setOnClickListener {
            val email =
                etEmail.text.toString().trim()

            val password =
                etPassword.text.toString()

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(
                    this,
                    "Masukkan email dan kata sandi admin.",
                    Toast.LENGTH_SHORT
                ).show()

                return@setOnClickListener
            }

            aturSedangMemeriksa(true)

            auth.signInWithEmailAndPassword(
                email,
                password
            ).addOnCompleteListener(this) masuk@{ hasil ->

                if (!hasil.isSuccessful) {
                    aturSedangMemeriksa(false)

                    val pesan = when (hasil.exception) {
                        is FirebaseNetworkException ->
                            "Koneksi internet bermasalah. Coba lagi."

                        is FirebaseTooManyRequestsException ->
                            "Terlalu banyak percobaan. Coba lagi nanti."

                        is FirebaseAuthInvalidCredentialsException ->
                            "Email atau kata sandi tidak sesuai."

                        else ->
                            "Belum berhasil masuk. " +
                                    "Periksa akun dan koneksi internet."
                    }

                    Toast.makeText(
                        this,
                        pesan,
                        Toast.LENGTH_LONG
                    ).show()

                    return@masuk
                }

                val pengguna = auth.currentUser

                if (pengguna == null) {
                    aturSedangMemeriksa(false)

                    Toast.makeText(
                        this,
                        "Data akun tidak ditemukan. Coba lagi.",
                        Toast.LENGTH_LONG
                    ).show()

                    return@masuk
                }

                val uid = pengguna.uid

                /*
                 * Memperbarui data akun untuk memeriksa
                 * apakah email sudah diverifikasi.
                 */
                pengguna.reload()
                    .addOnCompleteListener(this) reload@{ hasilReload ->

                        if (!hasilReload.isSuccessful) {
                            if (auth.currentUser?.uid == uid) {
                                auth.signOut()
                            }

                            aturSedangMemeriksa(false)

                            Toast.makeText(
                                this,
                                "Status akun belum dapat diperiksa. " +
                                        "Periksa koneksi internet.",
                                Toast.LENGTH_LONG
                            ).show()

                            return@reload
                        }

                        if (auth.currentUser?.uid != uid) {
                            aturSedangMemeriksa(false)

                            Toast.makeText(
                                this,
                                "Sesi akun berubah. Silakan masuk lagi.",
                                Toast.LENGTH_LONG
                            ).show()

                            return@reload
                        }

                        if (!pengguna.isEmailVerified) {
                            auth.signOut()
                            aturSedangMemeriksa(false)

                            Toast.makeText(
                                this,
                                "Email admin belum diverifikasi. " +
                                        "Buka tautan verifikasi di email.",
                                Toast.LENGTH_LONG
                            ).show()

                            return@reload
                        }

                        /*
                         * Akun hanya boleh masuk jika nilai
                         * admins/UID di Firebase adalah true.
                         */
                        FirebaseDatabase.getInstance()
                            .getReference("admins")
                            .child(uid)
                            .get()
                            .addOnSuccessListener { data ->

                                if (isFinishing || isDestroyed) {
                                    return@addOnSuccessListener
                                }

                                aturSedangMemeriksa(false)

                                if (auth.currentUser?.uid != uid) {
                                    Toast.makeText(
                                        this,
                                        "Sesi akun berubah. " +
                                                "Silakan masuk lagi.",
                                        Toast.LENGTH_LONG
                                    ).show()

                                    return@addOnSuccessListener
                                }

                                val adminAktif =
                                    data.getValue(
                                        Boolean::class.java
                                    ) == true

                                if (!adminAktif) {
                                    auth.signOut()

                                    Toast.makeText(
                                        this,
                                        "Akun ini tidak memiliki " +
                                                "akses admin.",
                                        Toast.LENGTH_LONG
                                    ).show()

                                    return@addOnSuccessListener
                                }

                                val intent = Intent(
                                    this,
                                    AdminActivity::class.java
                                )

                                intent.addFlags(
                                    Intent.FLAG_ACTIVITY_NEW_TASK or
                                            Intent.FLAG_ACTIVITY_CLEAR_TASK
                                )

                                startActivity(intent)
                                finish()
                            }
                            .addOnFailureListener {
                                if (!isFinishing && !isDestroyed) {
                                    if (auth.currentUser?.uid == uid) {
                                        auth.signOut()
                                    }

                                    aturSedangMemeriksa(false)

                                    Toast.makeText(
                                        this,
                                        "Hak admin belum dapat diperiksa. " +
                                                "Periksa koneksi internet.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                    }
            }
        }

        btnKembali.setOnClickListener {
            finish()
        }
    }
}