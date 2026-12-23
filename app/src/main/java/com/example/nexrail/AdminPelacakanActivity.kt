package com.example.nexrail

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class AdminPelacakanActivity : AppCompatActivity() {

    private val tanggalDipilih = Calendar.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_admin_pelacakan)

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

        val btnTanggal: Button =
            findViewById(R.id.admin_lacak_btn_tanggal)

        val spinnerKereta: Spinner =
            findViewById(R.id.admin_lacak_spinner_kereta)

        val spinnerStasiun: Spinner =
            findViewById(R.id.admin_lacak_spinner_stasiun)

        val spinnerStatus: Spinner =
            findViewById(R.id.admin_lacak_spinner_status)

        val btnSimpan: Button =
            findViewById(R.id.admin_lacak_btn_simpan)

        val btnKembali: Button =
            findViewById(R.id.admin_lacak_btn_kembali)

        // Form disembunyikan selama hak admin diperiksa.
        halaman.visibility = View.INVISIBLE

        btnSimpan.isEnabled = false


        val daftarStasiun = listOf(
            "Jakarta",
            "Padalarang",
            "Surabaya",
            "Denpasar"
        )

        val daftarStatus = listOf(
            "Terjadwal",
            "Berangkat",
            "Tiba"
        )

        fun pasangPilihan(
            spinner: Spinner,
            daftar: List<String>
        ) {
            val adapter = NexRailSpinnerAdapter(this, daftar)

            adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
            )

            spinner.adapter = adapter
        }

        pasangPilihan(spinnerStasiun, daftarStasiun)
        pasangPilihan(spinnerStatus, daftarStatus)

        val infoPerjalanan = android.widget.TextView(this).apply {
            text = "Pilih tanggal dan kereta untuk melihat jadwal."
            textSize = 13f; setTextColor(0xFF64748B.toInt())
            setPadding(0, (6 * resources.displayMetrics.density).toInt(), 0, 0)
        }
        (spinnerKereta.parent as? android.widget.LinearLayout)?.let { kotak ->
            (kotak.parent as? android.widget.LinearLayout)?.addView(infoPerjalanan,
                (kotak.parent as android.widget.LinearLayout).indexOfChild(kotak) + 1)
        }
        fun waktuKereta(kereta: JadwalHarian.Kereta): Pair<Long, Long>? {
            val format = SimpleDateFormat("dd/MM/yyyy", Locale.US).apply {
                timeZone = java.util.TimeZone.getTimeZone("Asia/Jakarta"); isLenient = false
            }
            val tengahMalam = try { format.parse(format.format(tanggalDipilih.time))?.time } catch (_: Exception) { null } ?: return null
            val mulai = if (kereta.maju) JadwalDasar.berangkatMaju.first() else JadwalDasar.berangkatBalik.last()
            val tiba = if (kereta.maju) JadwalDasar.tibaMaju.last() else JadwalDasar.tibaBalik.first()
            return Pair(tengahMalam + (mulai + kereta.offset) * 60_000L, tengahMalam + (tiba + kereta.offset) * 60_000L)
        }
        fun faseKereta(kereta: JadwalHarian.Kereta): String {
            val waktu = waktuKereta(kereta) ?: return "Jadwal belum tersedia"
            val kini = System.currentTimeMillis()
            return when { kini < waktu.first -> "Belum berangkat"; kini < waktu.second -> "Sedang dalam perjalanan"; else -> "Perjalanan selesai" }
        }
        fun jamKereta(kereta: JadwalHarian.Kereta): String {
            val menit = (if (kereta.maju) JadwalDasar.berangkatMaju.first() else JadwalDasar.berangkatBalik.last()) + kereta.offset
            return String.format(Locale.US, "%02d:%02d WIB", menit / 60, menit % 60)
        }

        var permintaanKereta = 0
        var jadwalTerpilih = emptyList<JadwalHarian.Kereta>()
        fun muatKereta() {
            val nomorSebelumnya = jadwalTerpilih.getOrNull(spinnerKereta.selectedItemPosition)?.nomor
            jadwalTerpilih = emptyList()
            val permintaan = ++permintaanKereta
            val tanggal = SimpleDateFormat("dd/MM/yyyy", Locale.US).format(tanggalDipilih.time)
            val pilihanLama = nomorSebelumnya
            btnSimpan.isEnabled = false
            JadwalHarian.ambil(tanggal) { daftar, error ->
                if (isFinishing || isDestroyed || permintaan != permintaanKereta) return@ambil
                if (daftar == null) { pesan(error ?: "Daftar kereta belum dapat dimuat."); return@ambil }
                jadwalTerpilih = daftar.filter { it.aktif }
                val labels = jadwalTerpilih.map { "${it.nomor}  ·  ${jamKereta(it)}  ·  ${faseKereta(it)}" }
                pasangPilihan(spinnerKereta, labels)
                val indeks = jadwalTerpilih.indexOfFirst { it.nomor == pilihanLama }
                if (indeks >= 0) spinnerKereta.setSelection(indeks)
                infoPerjalanan.text = if (labels.isEmpty()) "Tidak ada kereta aktif pada tanggal ini." else "Jam ditampilkan dari stasiun awal. Pilih kereta untuk memperbarui status."
                btnSimpan.isEnabled = labels.isNotEmpty()
            }
        }

        if (savedInstanceState != null) {
            val waktuTersimpan = savedInstanceState.getLong(
                "tanggal_dipilih",
                0L
            )

            if (waktuTersimpan > 0L) {
                tanggalDipilih.timeInMillis = waktuTersimpan
            }
        }

        val formatTanggal = SimpleDateFormat(
            "dd MMMM yyyy",
            Locale("id", "ID")
        )

        fun tampilkanTanggal() {
            btnTanggal.text =
                formatTanggal.format(tanggalDipilih.time)
        }

        tampilkanTanggal()

        btnTanggal.setOnClickListener {
            DatePickerDialog(
                this,
                { _, tahun, bulan, hari ->

                    tanggalDipilih.set(
                        Calendar.YEAR,
                        tahun
                    )

                    tanggalDipilih.set(
                        Calendar.MONTH,
                        bulan
                    )

                    tanggalDipilih.set(
                        Calendar.DAY_OF_MONTH,
                        hari
                    )

                    tampilkanTanggal()
                    muatKereta()
                },
                tanggalDipilih.get(Calendar.YEAR),
                tanggalDipilih.get(Calendar.MONTH),
                tanggalDipilih.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        btnSimpan.setOnClickListener {
            val kereta = jadwalTerpilih.getOrNull(spinnerKereta.selectedItemPosition)
                ?: run { pesan("Pilih kereta terlebih dahulu."); return@setOnClickListener }
            val nomor = kereta.nomor
            val stasiun = spinnerStasiun.selectedItem.toString()
            val status = spinnerStatus.selectedItem.toString()
            val waktu = waktuKereta(kereta) ?: run { pesan("Jadwal kereta belum tersedia."); return@setOnClickListener }
            val kini = System.currentTimeMillis()
            if (kini >= waktu.second && status != "Tiba") {
                pesan("Perjalanan sudah selesai. Hanya status Tiba tanpa kendala yang dapat disimpan.")
                return@setOnClickListener
            }
            if (kini < waktu.first && status in listOf("Berangkat", "Tiba")) {
                pesan("Kereta belum berangkat. Pilih Terjadwal.")
                return@setOnClickListener
            }
            if (kini >= waktu.first && kini < waktu.second && status == "Tiba") {
                pesan("Perjalanan masih berlangsung. Pilih Berangkat.")
                return@setOnClickListener
            }
            val tanggal = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(tanggalDipilih.time)
            val data = mapOf("status" to status, "stasiun" to stasiun,
                "mulai_epoch" to waktu.first, "tiba_epoch" to waktu.second)
            btnSimpan.isEnabled = false
            FirebaseDatabase.getInstance().getReference("operasional")
                .child("pelacakan").child(tanggal).child(nomor).setValue(data)
                .addOnSuccessListener {
                    if (!isFinishing && !isDestroyed) {
                        muatKereta()
                        pesan("Status simulasi berhasil disimpan.")
                    }
                }.addOnFailureListener {
                    if (!isFinishing && !isDestroyed) {
                        btnSimpan.isEnabled = true
                        pesan("Gagal menyimpan. Periksa koneksi dan aturan Firebase.")
                    }
                }
        }

        btnKembali.setOnClickListener {
            finish()
        }

        val auth = FirebaseAuth.getInstance()
        val pengguna = auth.currentUser

        if (pengguna == null) {
            pesan("Silakan masuk sebagai admin terlebih dahulu.")
            finish()
            return
        }

        val uid = pengguna.uid

        // Memastikan sesi dan verifikasi email masih berlaku.
        pengguna.reload()
            .addOnSuccessListener akun@{

                if (isFinishing || isDestroyed) {
                    return@akun
                }

                if (
                    auth.currentUser?.uid != uid ||
                    !pengguna.isEmailVerified
                ) {
                    pesan("Sesi admin tidak tersedia.")
                    finish()
                    return@akun
                }

                // Memeriksa tanda admin di Realtime Database.
                FirebaseDatabase.getInstance()
                    .getReference("admins")
                    .child(uid)
                    .get()
                    .addOnSuccessListener admin@{ data ->

                        if (isFinishing || isDestroyed) {
                            return@admin
                        }

                        if (auth.currentUser?.uid != uid) {
                            pesan("Sesi akun berubah.")
                            finish()
                            return@admin
                        }

                        val adminAktif =
                            data.getValue(
                                Boolean::class.java
                            ) == true

                        if (!adminAktif) {
                            pesan(
                                "Akun ini tidak memiliki akses admin."
                            )

                            finish()
                            return@admin
                        }

                        halaman.visibility = View.VISIBLE
                        muatKereta()
                    }
                    .addOnFailureListener {
                        if (!isFinishing && !isDestroyed) {
                            pesan(
                                "Hak admin belum dapat diperiksa. " +
                                        "Periksa koneksi internet."
                            )

                            finish()
                        }
                    }
            }
            .addOnFailureListener {
                if (!isFinishing && !isDestroyed) {
                    pesan(
                        "Status akun belum dapat diperiksa. " +
                                "Periksa koneksi internet."
                    )

                    finish()
                }
            }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putLong(
            "tanggal_dipilih",
            tanggalDipilih.timeInMillis
        )

        super.onSaveInstanceState(outState)
    }

    private fun pesan(teks: String) {
        Toast.makeText(
            this,
            teks,
            Toast.LENGTH_LONG
        ).show()
    }
}
