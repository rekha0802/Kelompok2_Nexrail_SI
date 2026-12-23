package com.example.nexrail

import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import android.text.Editable
import android.text.TextWatcher

class AdminPenumpangActivity : AppCompatActivity() {
    private data class Penumpang(val nama: String, val nikTersamar: String, val akun: String)
    private val daftar = mutableListOf<Penumpang>()
    private val db = FirebaseDatabase.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private lateinit var daftarView: LinearLayout
    private lateinit var statusView: TextView
    private lateinit var cariView: EditText
    private var generasi = 0
    private fun dp(n: Int) = (n * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val scroll = ScrollView(this).apply {
            setBackgroundColor(0xFFF4F5F7.toInt())
            isFillViewport = true
            visibility = View.INVISIBLE
        }
        setContentView(scroll)
        ViewCompat.setOnApplyWindowInsetsListener(scroll) { view, insets ->
            val system = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(system.left, system.top, system.right, system.bottom)
            insets
        }
        val halaman = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, 0, 0, dp(28)) }
        scroll.addView(halaman)
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_admin_header_premium)
            setPadding(dp(24), dp(24), dp(24), dp(32))
        }
        fun teks(t: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
            text = t; textSize = size; setTextColor(color)
            if (bold) setTypeface(null, Typeface.BOLD)
        }
        header.addView(teks("NEXRAIL   /   ADMIN", 12f, 0xFFD4AF6A.toInt(), true))
        header.addView(teks("Data penumpang", 25f, 0xFFFFFFFF.toInt(), true).apply {
            setPadding(0, dp(12), 0, dp(4))
        })
        header.addView(teks("Daftar penumpang tersimpan dari akun pengguna.", 13f, 0xFFBBC7D5.toInt()))
        halaman.addView(header)
        val isi = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), 0)
        }
        halaman.addView(isi)
        cariView = EditText(this).apply {
            hint = "Cari nama penumpang"
            setTextColor(0xFF151D28.toInt())
            setHintTextColor(0xFF64748B.toInt())
            setSingleLine(true)
            textSize = 15f
            setPadding(dp(16), 0, dp(16), 0)
            background = GradientDrawable().apply { setColor(0xFFFFFFFF.toInt()); cornerRadius = dp(18).toFloat() }
            layoutParams = LinearLayout.LayoutParams(-1, dp(56))
        }
        isi.addView(cariView)
        statusView = teks("Menyiapkan data...", 13f, 0xFF64748B.toInt()).apply {
            setPadding(dp(2), dp(18), dp(2), dp(12))
        }
        isi.addView(statusView)
        daftarView = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        isi.addView(daftarView)
        val kembali = MaterialButton(this).apply {
            text = "Kembali"
            isAllCaps = false
            cornerRadius = dp(24)
            backgroundTintList = ColorStateList.valueOf(0xFF151D28.toInt())
            setTextColor(0xFFFFFFFF.toInt())
            setOnClickListener { finish() }
            layoutParams = LinearLayout.LayoutParams(-1, dp(52)).apply { topMargin = dp(16) }
        }
        isi.addView(kembali)
        cariView.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { tampilkan() }
            override fun afterTextChanged(s: Editable?) {}
        })
        val user = auth.currentUser
        if (user == null) { finish(); return }
        val uid = user.uid
        user.reload().addOnSuccessListener {
            if (isFinishing || isDestroyed) return@addOnSuccessListener
            if (auth.currentUser?.uid != uid || !user.isEmailVerified) { finish(); return@addOnSuccessListener }
            db.getReference("admins").child(uid).get().addOnSuccessListener { admin ->
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                if (auth.currentUser?.uid != uid || admin.getValue(Boolean::class.java) != true) {
                    finish()
                } else {
                    scroll.visibility = View.VISIBLE
                    muat(uid)
                }
            }.addOnFailureListener { statusView.text = "Hak admin belum dapat diperiksa."; scroll.visibility = View.VISIBLE }
        }.addOnFailureListener { statusView.text = "Sesi admin belum dapat diperiksa."; scroll.visibility = View.VISIBLE }
    }

    private fun muat(uidAdmin: String) {
        val versi = ++generasi
        daftar.clear()
        statusView.text = "Memuat data penumpang..."
        db.getReference("indeks_pengguna").get().addOnSuccessListener { indeks ->
            if (isFinishing || isDestroyed || versi != generasi || auth.currentUser?.uid != uidAdmin) return@addOnSuccessListener
            val akun = indeks.children.mapNotNull { it.key }
            if (akun.isEmpty()) {
                statusView.text = "Belum ada akun terindeks. Pengguna perlu masuk ulang."
                return@addOnSuccessListener
            }
            var sisa = akun.size
            var gagal = 0
            fun selesai() {
                sisa--
                if (sisa == 0 && !isFinishing && !isDestroyed && versi == generasi && auth.currentUser?.uid == uidAdmin) {
                    daftar.sortBy { it.nama.lowercase() }
                    tampilkan(if (gagal > 0) " · $gagal akun gagal dimuat" else "")
                }
            }
            akun.forEach { uid ->
                db.getReference("users").child(uid).child("penumpang").get().addOnSuccessListener { hasil ->
                    if (versi == generasi && auth.currentUser?.uid == uidAdmin) {
                        hasil.children.forEach { item ->
                            val nama = item.child("nama").getValue(String::class.java).orEmpty()
                            val nik = item.child("nik").getValue(String::class.java).orEmpty()
                            if (nama.isNotBlank()) {
                                val tersamar = if (nik.length >= 8) nik.take(4) + "********" + nik.takeLast(4) else "Tidak tersedia"
                                daftar.add(Penumpang(nama, tersamar, uid))
                            }
                        }
                    }
                    selesai()
                }.addOnFailureListener { gagal++; selesai() }
            }
        }.addOnFailureListener {
            if (!isFinishing && !isDestroyed && versi == generasi) statusView.text =
                "Data belum dapat dimuat. Periksa koneksi dan aturan Firebase."
        }
    }

    private fun tampilkan(catatan: String = "") {
        if (!::daftarView.isInitialized) return
        val hasil = daftar.filter { it.nama.contains(cariView.text.toString().trim(), ignoreCase = true) }
        statusView.text = "${hasil.size} penumpang · akun yang sudah terindeks$catatan"
        daftarView.removeAllViews()
        hasil.forEach { item ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(16), dp(14), dp(16), dp(14))
                background = GradientDrawable().apply {
                    setColor(0xFFFFFFFF.toInt()); cornerRadius = dp(20).toFloat(); setStroke(dp(1), 0xFFE8EDF1.toInt())
                }
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) }
            }
            val icon = TextView(this).apply {
                text = item.nama.take(1).uppercase(); textSize = 18f; gravity = Gravity.CENTER
                setTextColor(0xFF9A7236.toInt()); setTypeface(null, Typeface.BOLD)
                background = GradientDrawable().apply { setColor(0xFFFBF6EE.toInt()); cornerRadius = dp(22).toFloat() }
                layoutParams = LinearLayout.LayoutParams(dp(44), dp(44))
            }
            row.addView(icon)
            row.addView(LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), 0, 0, 0)
                addView(TextView(this@AdminPenumpangActivity).apply {
                    text = item.nama; textSize = 15f; setTextColor(0xFF151D28.toInt()); setTypeface(null, Typeface.BOLD)
                })
                addView(TextView(this@AdminPenumpangActivity).apply {
                    text = "Identitas  ${item.nikTersamar}"; textSize = 12f; setTextColor(0xFF64748B.toInt())
                    setPadding(0, dp(4), 0, 0)
                })
            })
            daftarView.addView(row)
        }
    }
}
