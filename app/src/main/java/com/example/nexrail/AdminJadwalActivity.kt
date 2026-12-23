package com.example.nexrail

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

class AdminJadwalActivity : AppCompatActivity() {
    private val auth = FirebaseAuth.getInstance()
    private var tanggal = JadwalHarian.hariIni()
    private var maju = true
    private var urutan = 0
    private var sedangSimpan = false
    private lateinit var wadah: LinearLayout
    private lateinit var keterangan: TextView
    private lateinit var halaman: View
    private fun dp(n: Int) = (n * resources.displayMetrics.density).toInt()
    private fun pesan(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()
    private fun warna(n: Long) = n.toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_admin_jadwal)
        halaman = findViewById(R.id.main)
        halaman.visibility = View.INVISIBLE
        ViewCompat.setOnApplyWindowInsetsListener(halaman) { v, i ->
            val b = i.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(b.left, b.top, b.right, b.bottom); i
        }
        wadah = findViewById(R.id.admin_jadwal_container)
        keterangan = findViewById(R.id.admin_jadwal_tv_keterangan)
        findViewById<Button>(R.id.admin_jadwal_btn_kembali).setOnClickListener { finish() }
        findViewById<Button>(R.id.admin_jadwal_btn_maju).setOnClickListener { maju = true; muat() }
        findViewById<Button>(R.id.admin_jadwal_btn_balik).setOnClickListener { maju = false; muat() }
        val user = auth.currentUser ?: run { finish(); return }
        val uid = user.uid
        user.reload().addOnSuccessListener {
            if (isFinishing || isDestroyed) return@addOnSuccessListener
            if (auth.currentUser?.uid != uid || !user.isEmailVerified) { finish(); return@addOnSuccessListener }
            FirebaseDatabase.getInstance().getReference("admins").child(uid).get().addOnSuccessListener { data ->
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                if (auth.currentUser?.uid != uid || data.getValue(Boolean::class.java) != true) { finish(); return@addOnSuccessListener }
                halaman.visibility = View.VISIBLE
                muat()
            }.addOnFailureListener { pesan("Hak admin belum dapat diperiksa."); finish() }
        }.addOnFailureListener { pesan("Sesi admin belum dapat diperiksa."); finish() }
    }

    private fun tombol(teks: String): MaterialButton = MaterialButton(this).apply {
        text = teks; isAllCaps = false; cornerRadius = dp(16)
        setTextColor(warna(0xFF151D28)); backgroundTintList = android.content.res.ColorStateList.valueOf(warna(0xFFF1E3CD))
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
    }
    private fun judul(teks: String, ukuran: Float = 15f): TextView = TextView(this).apply {
        text = teks; textSize = ukuran; setTextColor(warna(0xFF151D28)); setTypeface(null, Typeface.BOLD)
    }
    private fun muat() {
        val nomorPermintaan = ++urutan
        listOf(R.id.admin_jadwal_btn_maju to true, R.id.admin_jadwal_btn_balik to false).forEach { (id, arah) ->
            findViewById<MaterialButton>(id).backgroundTintList = android.content.res.ColorStateList.valueOf(if (arah == maju) warna(0xFFC59B5F) else Color.WHITE)
        }
        wadah.removeAllViews()
        keterangan.text = "Memuat jadwal..."
        JadwalHarian.ambil(tanggal) { daftar, error ->
            if (isFinishing || isDestroyed || nomorPermintaan != urutan) return@ambil
            if (daftar == null) { keterangan.text = error ?: "Jadwal belum dapat dimuat."; return@ambil }
            keterangan.text = if (maju) "Jakarta → Denpasar" else "Denpasar → Jakarta"
            val pilihTanggal = tombol("Mulai berlaku: $tanggal").apply {
                icon = androidx.appcompat.content.res.AppCompatResources.getDrawable(this@AdminJadwalActivity, R.drawable.ic_nexrail_clock)
                iconTint = android.content.res.ColorStateList.valueOf(warna(0xFF8E6A35)); iconSize = dp(17)
                insetTop = 0; insetBottom = 0
            }
            wadah.addView(pilihTanggal)
            pilihTanggal.setOnClickListener {
                val f = SimpleDateFormat("dd/MM/yyyy", Locale.US).apply { timeZone = TimeZone.getTimeZone("Asia/Jakarta") }
                val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jakarta")).apply { time = f.parse(tanggal)!! }
                DatePickerDialog(this, { _, y, m, d -> cal.set(y, m, d); tanggal = f.format(cal.time); muat() }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).apply {
                    datePicker.minDate = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jakarta")).apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
                }.show()
            }
            wadah.addView(TextView(this).apply {
                text = "Berlaku 30 hari mulai tanggal ini. Jarak minimal antar keberangkatan searah: 15 menit. Tiket lama tidak berubah; penumpang akan melihat informasi jadwal baru."; textSize = 13f
                setTextColor(warna(0xFF64748B)); setPadding(dp(4), dp(8), dp(4), dp(8))
            })
            val tambah = tombol("＋  Tambah kereta")
            wadah.addView(tambah)
            tambah.setOnClickListener { editor(null, daftar) }
            for (item in daftar.filter { it.maju == maju }) {
                val kartu = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(17), dp(18), dp(15))
                    background = GradientDrawable().apply { setColor(Color.WHITE); cornerRadius = dp(22).toFloat(); setStroke(dp(1), warna(0xFFE8EDF1)) }
                    layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) }
                }
                val kepala = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = android.view.Gravity.CENTER_VERTICAL }
                kepala.addView(judul(item.nomor, 16f).apply { layoutParams = LinearLayout.LayoutParams(0, -2, 1f) })
                kepala.addView(TextView(this).apply {
                    text = if (item.aktif) "Aktif" else "Nonaktif"
                    textSize = 11f; setTypeface(null, Typeface.BOLD)
                    setTextColor(if (item.aktif) warna(0xFF287660) else warna(0xFF6B7888))
                    background = GradientDrawable().apply { setColor(if (item.aktif) warna(0xFFE7F4EE) else warna(0xFFEDF0F3)); cornerRadius = dp(14).toFloat() }
                    setPadding(dp(10), dp(5), dp(10), dp(5))
                })
                kartu.addView(kepala)
                kartu.addView(TextView(this).apply {
                    text = jam(item); textSize = 21f; setTypeface(null, Typeface.BOLD)
                    setTextColor(warna(0xFF172334)); setPadding(0, dp(10), 0, dp(2))
                })
                kartu.addView(TextView(this).apply {
                    text = "Stasiun awal  ·  Peron ${item.peron} (simulasi)"
                    setTextColor(warna(0xFF718094)); textSize = 12f; setPadding(0, 0, 0, dp(8))
                })
                val tindakan = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = android.view.Gravity.CENTER_VERTICAL }
                val edit = tombol("Ubah jam").apply {
                    icon = androidx.appcompat.content.res.AppCompatResources.getDrawable(this@AdminJadwalActivity, R.drawable.ic_nexrail_clock)
                    iconTint = android.content.res.ColorStateList.valueOf(warna(0xFF8E6A35)); iconSize = dp(17)
                    insetTop = 0; insetBottom = 0; textSize = 12f
                }
                tindakan.addView(edit); edit.setOnClickListener { editor(item, daftar) }
                val status = tombol(if (item.aktif) "Nonaktifkan" else "Aktifkan").apply {
                    backgroundTintList = android.content.res.ColorStateList.valueOf(warna(0xFFF2F5F7))
                    insetTop = 0; insetBottom = 0; textSize = 12f
                    layoutParams = LinearLayout.LayoutParams(-2, -2).apply { marginStart = dp(8) }
                }
                tindakan.addView(status)
                status.setOnClickListener {
                    MaterialAlertDialogBuilder(this).setTitle(if (item.aktif) "Nonaktifkan kereta?" else "Aktifkan kereta?")
                        .setMessage("Perubahan berlaku selama 30 hari mulai $tanggal. Tiket yang sudah dibuat tetap ada.")
                        .setNegativeButton("Batal", null).setPositiveButton("Simpan") { _, _ -> simpan(item.copy(aktif = !item.aktif)) }.show()
                }
                kartu.addView(tindakan)
                wadah.addView(kartu)
            }
        }
    }
    private fun jam(k: JadwalHarian.Kereta): String {
        val menit = (if (k.maju) 300 else 330) + k.offset
        return String.format(Locale.US, "%02d:%02d", menit / 60, menit % 60) + if (k.maju) " WIB" else " WIB / " + String.format(Locale.US, "%02d:%02d WITA", (menit / 60 + 1) % 24, menit % 60)
    }
    private fun editor(lama: JadwalHarian.Kereta?, daftar: List<JadwalHarian.Kereta>) {
        val arah = maju
        val input = EditText(this).apply {
            hint = if (arah) "Contoh: NR-109" else "Contoh: NR-209"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
            setSingleLine(); setText(lama?.nomor ?: "")
            isEnabled = lama == null; setTextColor(warna(0xFF151D28)); setHintTextColor(warna(0xFF64748B))
        }
        var offset = lama?.offset ?: 0
        val pilihJam = tombol("")
        fun segarkan() { pilihJam.text = "◷  " + jam(JadwalHarian.Kereta("", arah, offset, 1)) }
        segarkan()
        pilihJam.setOnClickListener {
            val awal = (if (arah) 300 else 330) + offset
            TimePickerDialog(this, { _, h, m -> offset = h * 60 + m - if (arah) 300 else 330; segarkan() }, awal / 60, awal % 60, true).show()
        }
        val form = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(24), dp(8), dp(24), 0); addView(input); addView(pilihJam) }
        val dialog = MaterialAlertDialogBuilder(this).setTitle(if (lama == null) "Tambah kereta" else "Ubah jam ${lama.nomor}")
            .setMessage("Pilih jam keberangkatan dari stasiun awal. Sistem memeriksa jarak minimal 15 menit dengan kereta searah untuk setiap hari selama 30 hari. Jam tiket yang sudah dibeli tidak berubah; penumpang dapat melihat informasi perubahan.")
            .setView(form).setNegativeButton("Batal", null).setPositiveButton("Simpan", null).create()
        dialog.setOnShowListener {
            dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val nomor = input.text.toString().trim().uppercase(Locale.US)
                if (!nomor.matches(if (arah) Regex("NR-1[0-9]{2}") else Regex("NR-2[0-9]{2}"))) { input.error = "Gunakan ${if (arah) "NR-1xx" else "NR-2xx"}."; return@setOnClickListener }
                if (lama == null && daftar.any { it.nomor == nomor }) { input.error = "Nomor sudah digunakan."; return@setOnClickListener }
                if (offset !in 0..720) { pesan("Jam awal harus antara ${if (arah) "05:00–17:00" else "05:30–17:30"} WIB agar perjalanan selesai di hari yang sama."); return@setOnClickListener }
                val peron = (if (arah) 1 else 3) + ((offset / 90) % 2)
                dialog.dismiss(); simpan(JadwalHarian.Kereta(nomor, arah, offset, peron, lama?.aktif ?: true), lama == null)
            }
        }
        dialog.show()
    }
    private fun simpan(k: JadwalHarian.Kereta, baru: Boolean = false) {
        if (sedangSimpan) { pesan("Tunggu penyimpanan sebelumnya selesai."); return }
        val uid = auth.currentUser?.uid ?: run { pesan("Sesi admin tidak tersedia."); return }
        sedangSimpan = true
        keterangan.text = "Memeriksa 30 hari..."
        wadah.isEnabled = false
        val tanggalAwal = tanggal
        val pembaruan = mutableMapOf<String, Any?>()
        fun periksa(i: Int) {
            if (isFinishing || isDestroyed || auth.currentUser?.uid != uid) return
            if (i == 30) {
                FirebaseDatabase.getInstance().getReference("operasional/jadwal/harian").updateChildren(pembaruan)
                    .addOnSuccessListener { if (!isFinishing && !isDestroyed) { sedangSimpan = false; pesan("Jadwal tersimpan untuk 30 hari."); wadah.isEnabled = true; muat() } }
                    .addOnFailureListener { if (!isFinishing && !isDestroyed) { sedangSimpan = false; pesan("Jadwal gagal disimpan. Periksa koneksi dan akses admin."); wadah.isEnabled = true; muat() } }
                return
            }
            val hari = JadwalHarian.tanggalKe(tanggalAwal, i) ?: return
            JadwalHarian.ambil(hari) { daftar, error ->
                if (isFinishing || isDestroyed || auth.currentUser?.uid != uid) return@ambil
                if (daftar == null) { sedangSimpan = false; pesan(error ?: "Jadwal tidak dapat diperiksa."); wadah.isEnabled = true; muat(); return@ambil }
                if (baru && daftar.any { it.nomor == k.nomor }) { sedangSimpan = false; pesan("Nomor ${k.nomor} sudah digunakan pada $hari."); wadah.isEnabled = true; muat(); return@ambil }
                val tabrakan = daftar.firstOrNull { it.nomor != k.nomor && it.aktif && it.maju == k.maju && abs(it.offset - k.offset) < 15 }
                if (k.aktif && tabrakan != null) { sedangSimpan = false; pesan("Jadwal bentrok dengan ${tabrakan.nomor} (${jam(tabrakan)}) pada $hari. Pilih jam lain dengan jarak minimal 15 menit."); wadah.isEnabled = true; muat(); return@ambil }
                val key = JadwalHarian.kunci(hari) ?: return@ambil
                pembaruan["$key/${k.nomor}"] = mapOf("offset" to k.offset, "peron" to k.peron, "aktif" to k.aktif)
                periksa(i + 1)
            }
        }
        periksa(0)
    }
}
