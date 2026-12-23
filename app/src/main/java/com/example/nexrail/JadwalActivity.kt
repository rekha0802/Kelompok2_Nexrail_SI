package com.example.nexrail

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TableLayout
import android.widget.TableRow
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

class JadwalActivity : AppCompatActivity() {

    private val zonaWib = TimeZone.getTimeZone("Asia/Jakarta")

    private val daftarStasiun = listOf(
        "Jakarta",
        "Padalarang",
        "Surabaya",
        "Denpasar"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_jadwal)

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

        val tvRute: TextView = findViewById(R.id.jadwal_tv_rute)
        val tvTanggal: TextView = findViewById(R.id.jadwal_tv_tanggal)
        val container: LinearLayout = findViewById(R.id.jadwal_container)
        val tvKosong: TextView = findViewById(R.id.jadwal_tv_kosong)
        val btnKembali: Button = findViewById(R.id.jadwal_btn_kembali)

        val asal = intent.getStringExtra("asal") ?: ""
        val tujuan = intent.getStringExtra("tujuan") ?: ""
        val tanggal = intent.getStringExtra("tanggal") ?: ""
        val jumlahPenumpang = intent.getIntExtra("jumlah_penumpang", 1)

        val posisiAsal = daftarStasiun.indexOf(asal)
        val posisiTujuan = daftarStasiun.indexOf(tujuan)

        if (
            posisiAsal == -1 ||
            posisiTujuan == -1 ||
            posisiAsal == posisiTujuan ||
            tanggal.isBlank() ||
            jumlahPenumpang !in 1..6
        ) {
            Toast.makeText(
                this,
                "Data perjalanan belum lengkap.",
                Toast.LENGTH_SHORT
            ).show()
            finish()
            return
        }

        val formatTanggal = SimpleDateFormat("dd/MM/yyyy", Locale("id", "ID")).apply {
            timeZone = zonaWib
            isLenient = false
        }

        val tanggalPerjalanan = try {
            formatTanggal.parse(tanggal)
        } catch (e: Exception) {
            null
        }

        if (tanggalPerjalanan == null) {
            Toast.makeText(
                this,
                "Tanggal perjalanan tidak valid.",
                Toast.LENGTH_SHORT
            ).show()
            finish()
            return
        }

        tvRute.text = "$asal → $tujuan"
        tvTanggal.text = "Tanggal keberangkatan: $tanggal"

        val arahMaju = posisiAsal < posisiTujuan

        // Waktu dalam menit sejak 00.00 WIB.
        val waktuTibaDasar = if (arahMaju) JadwalDasar.tibaMaju else JadwalDasar.tibaBalik
        val waktuBerangkatDasar = if (arahMaju) JadwalDasar.berangkatMaju else JadwalDasar.berangkatBalik

        // Harga dimuat dari Firebase sebelum jadwal ditampilkan.
        // Jika rute belum memiliki tarif tersimpan, TarifFirebase
        // mengembalikan harga dasar simulasi.
        tvKosong.visibility = View.VISIBLE
        tvKosong.text = "Memuat harga tiket..."

        JadwalHarian.ambil(tanggal) jadwal@{ daftarKereta, errorJadwal ->
            if (isFinishing || isDestroyed) return@jadwal
            if (daftarKereta == null) {
                tvKosong.text = errorJadwal ?: "Jadwal belum dapat dimuat."
                return@jadwal
            }
            TarifFirebase.ambil(asal, tujuan) tarif@{ dataTarif, error ->
                if (isFinishing || isDestroyed) return@tarif
                if (dataTarif == null) {
                    tvKosong.visibility = View.VISIBLE
                    tvKosong.text = error ?: "Harga tiket belum dapat dimuat."
                    return@tarif
                }
                TarifFirebase.ambilJadwal(tanggal, asal, tujuan) khusus@{ tarifJadwal, kesalahan ->
                if (isFinishing || isDestroyed) return@khusus
                if (tarifJadwal == null) { tvKosong.text = kesalahan ?: "Tarif jadwal belum tersedia."; return@khusus }
                tvKosong.visibility = View.GONE
                var jumlahJadwalTampil = 0

                for (kereta in daftarKereta) {
                    if (!kereta.aktif || kereta.maju != arahMaju) continue
                    val nomorKereta = kereta.nomor
                    val tarifDipakai = tarifJadwal[nomorKereta] ?: dataTarif
                    val hargaFirst = tarifDipakai.first
                    val hargaBisnis = tarifDipakai.bisnis
                    val hargaEkonomi = tarifDipakai.ekonomi
                    val hargaTerendah = minOf(hargaEkonomi, hargaBisnis, hargaFirst)
                    val tambahanMenit = kereta.offset

                    val waktuBerangkatWib = waktuBerangkatDasar[posisiAsal] + tambahanMenit
                    val waktuTibaWib = waktuTibaDasar[posisiTujuan] + tambahanMenit

                    val waktuKeberangkatan = Calendar.getInstance(zonaWib).apply {
                        time = tanggalPerjalanan
                        set(Calendar.HOUR_OF_DAY, waktuBerangkatWib / 60)
                        set(Calendar.MINUTE, waktuBerangkatWib % 60)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }

                    if (waktuKeberangkatan.timeInMillis <= System.currentTimeMillis() + 10 * 60_000L) {
                        continue
                    }

                    val durasi = waktuTibaWib - waktuBerangkatWib
                    if (durasi <= 0) {
                        continue
                    }

                    val waktuBerangkatTampilan = formatWaktuStasiun(waktuBerangkatWib, asal)
                    val waktuTibaTampilan = formatWaktuStasiun(waktuTibaWib, tujuan)

                    val kartu = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        background = GradientDrawable().apply {
                            setColor(0xFFFFFFFF.toInt())
                            cornerRadius = dp(18).toFloat()
                            setStroke(dp(1), 0xFFE2E8F0.toInt())
                        }

                        val ruang = dp(16)
                        setPadding(ruang, ruang, ruang, ruang)

                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        ).apply {
                            topMargin = dp(14)
                        }

                        elevation = dp(2).toFloat()
                    }

                    // Baris atas: Jam Berangkat - Kode Kereta - Jam Tiba + Harga Mulai
                    val barisWaktuHarga = LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                    }

                    val blokWaktuKiri = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.25f)
                    }

                    val tvJamBerangkat = buatTeks(waktuBerangkatTampilan, 16.5f, 0xFF151D28.toInt(), true)
                    val badgeAsal = buatBadgeStasiun("P", asal, 0xFF151D28.toInt(), 0xFFD4AF6A.toInt())
                    blokWaktuKiri.addView(tvJamBerangkat)
                    blokWaktuKiri.addView(badgeAsal)

                    val blokTengah = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = Gravity.CENTER
                        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.9f)
                    }

                    val tvKodeKereta = buatTeks(nomorKereta, 12f, 0xFF9A7236.toInt(), true).apply {
                        gravity = Gravity.CENTER
                        background = GradientDrawable().apply {
                            setColor(0xFFFBF6EE.toInt())
                            cornerRadius = dp(8).toFloat()
                            setStroke(dp(1), 0xFFE5D5B5.toInt())
                        }
                        setPadding(dp(8), dp(4), dp(8), dp(4))
                    }

                    val tvDurasiSingkat = buatTeks(formatDurasi(durasi), 11f, 0xFF64748B.toInt(), false).apply {
                        gravity = Gravity.CENTER
                        setPadding(0, dp(4), 0, 0)
                    }

                    blokTengah.addView(tvKodeKereta)
                    blokTengah.addView(tvDurasiSingkat)

                    val blokWaktuKanan = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = Gravity.END
                        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.45f)
                    }

                    val tvHargaMulai = buatTeks(formatRupiah(hargaTerendah), 15.5f, 0xFF9A7236.toInt(), true).apply {
                        gravity = Gravity.END
                    }

                    val tvJamTiba = buatTeks("Tiba $waktuTibaTampilan", 12f, 0xFF151D28.toInt(), true).apply {
                        gravity = Gravity.END
                        setPadding(0, dp(2), 0, 0)
                    }

                    val badgeTujuan = buatBadgeStasiun("T", tujuan, 0xFFFBF6EE.toInt(), 0xFF9A7236.toInt())

                    blokWaktuKanan.addView(tvHargaMulai)
                    blokWaktuKanan.addView(tvJamTiba)
                    blokWaktuKanan.addView(badgeTujuan)

                    barisWaktuHarga.addView(blokWaktuKiri)
                    barisWaktuHarga.addView(blokTengah)
                    barisWaktuHarga.addView(blokWaktuKanan)

                    // Tombol toggle stasiun pemberhentian
                    val btnStasiun = buatTombol(
                        "Stasiun pemberhentian ▾",
                        0xFFF8FAFC.toInt(),
                        0xFF475569.toInt()
                    )

                    val tabel = buatTabelStasiun(
                        posisiAsal,
                        posisiTujuan,
                        waktuTibaDasar,
                        waktuBerangkatDasar,
                        tambahanMenit
                    ).apply {
                        visibility = View.GONE
                    }

                    btnStasiun.setOnClickListener {
                        if (tabel.visibility == View.GONE) {
                            tabel.visibility = View.VISIBLE
                            btnStasiun.text = "Tutup stasiun pemberhentian ▴"
                        } else {
                            tabel.visibility = View.GONE
                            btnStasiun.text = "Stasiun pemberhentian ▾"
                        }
                    }

                    val garisPemisah = View(this).apply {
                        setBackgroundColor(0xFFF1F5F9.toInt())
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            dp(1)
                        ).apply {
                            topMargin = dp(10)
                            bottomMargin = dp(8)
                        }
                    }

                    // Daftar baris kelas langsung rapi di dalam kartu (model modern Slate & Gold)
                    val daftarKelas = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                    }

                    fun tambahBarisKelas(namaKelas: String, harga: Int) {
                        val barisKelas = LinearLayout(this).apply {
                            orientation = LinearLayout.HORIZONTAL
                            gravity = Gravity.CENTER_VERTICAL
                            background = GradientDrawable().apply {
                                setColor(0xFFFAFAFA.toInt())
                                cornerRadius = dp(12).toFloat()
                            }
                            setPadding(dp(12), dp(10), dp(10), dp(10))
                            layoutParams = LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                LinearLayout.LayoutParams.WRAP_CONTENT
                            ).apply {
                                topMargin = dp(8)
                            }
                        }

                        val infoKelas = LinearLayout(this).apply {
                            orientation = LinearLayout.VERTICAL
                            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                        }

                        val tvNamaKelas = buatTeks(namaKelas, 13.5f, 0xFF151D28.toInt(), true)
                        val tvHargaKelas = buatTeks("${formatRupiah(harga)} · Tersedia", 12.5f, 0xFF9A7236.toInt(), true).apply {
                            setPadding(0, dp(2), 0, 0)
                        }

                        infoKelas.addView(tvNamaKelas)
                        infoKelas.addView(tvHargaKelas)

                        val btnPilih = com.google.android.material.button.MaterialButton(this).apply {
                            text = "Pilih"
                            cornerRadius = dp(22)
                            icon = androidx.appcompat.content.res.AppCompatResources.getDrawable(this@JadwalActivity, R.drawable.ic_nexrail_arrow)
                            iconTint = ColorStateList.valueOf(0xFF151D28.toInt())
                            iconGravity = com.google.android.material.button.MaterialButton.ICON_GRAVITY_TEXT_END
                            iconPadding = dp(4)
                            textSize = 12.5f
                            isAllCaps = false
                            setTextColor(0xFF111827.toInt())
                            backgroundTintList = ColorStateList.valueOf(0xFFC59B5F.toInt())
                            minHeight = dp(38)
                            minimumHeight = dp(38)
                            minWidth = dp(76)
                            minimumWidth = dp(76)
                            setPadding(dp(12), dp(4), dp(12), dp(4))
                            setTypeface(null, android.graphics.Typeface.BOLD)

                            setOnClickListener {
                                if (waktuKeberangkatan.timeInMillis <= System.currentTimeMillis() + 10 * 60_000L) {
                                    Toast.makeText(
                                        this@JadwalActivity,
                                        "Pemesanan ditutup 10 menit sebelum keberangkatan. Pilih jadwal lain.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                    isEnabled = false
                                    return@setOnClickListener
                                }
                                val intentPenumpang = Intent(this@JadwalActivity, PenumpangActivity::class.java).apply {
                                    putExtra("asal", asal)
                                    putExtra("tujuan", tujuan)
                                    putExtra("tanggal", tanggal)
                                    putExtra("jumlah_penumpang", jumlahPenumpang)
                                    putExtra("nomor_kereta", nomorKereta)
                                    putExtra("kelas", namaKelas)
                                    putExtra("harga_per_orang", harga)
                                    putExtra("waktu_berangkat", formatMenit(waktuBerangkatWib))
                                    putExtra("waktu_tiba", formatMenit(waktuTibaWib))
                                    putExtra("durasi_menit", durasi)
                                }
                                startActivity(intentPenumpang)
                            }
                        }

                        barisKelas.addView(infoKelas)
                        barisKelas.addView(btnPilih)
                        daftarKelas.addView(barisKelas)
                    }

                    tambahBarisKelas("First Class", hargaFirst)
                    tambahBarisKelas("Bisnis", hargaBisnis)
                    tambahBarisKelas("Ekonomi Premium", hargaEkonomi)

                    kartu.addView(barisWaktuHarga)
                    val tvPeron = buatTeks("Peron simulasi: " + kereta.peron, 12f, 0xFF64748B.toInt(), false)
                    tvPeron.setPadding(0, dp(6), 0, 0)
                    kartu.addView(tvPeron)
                    kartu.addView(btnStasiun)
                    kartu.addView(tabel)
                    kartu.addView(garisPemisah)
                    kartu.addView(daftarKelas)

                    container.addView(kartu)
                    jumlahJadwalTampil++
                }

                if (jumlahJadwalTampil == 0) {
                    tvKosong.visibility = View.VISIBLE
                    tvKosong.text = "Tidak ada jadwal tersisa untuk rute dan tanggal ini."
                }

                }

            }
        }

        btnKembali.setOnClickListener {
            finish()
        }
    }

    private fun buatBadgeStasiun(
        kode: String,
        namaStasiun: String,
        warnaBg: Int,
        warnaTeks: Int
    ): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(4)
            }

            val badge = TextView(this@JadwalActivity).apply {
                text = kode
                textSize = 10f
                setTextColor(warnaTeks)
                setTypeface(null, android.graphics.Typeface.BOLD)
                background = GradientDrawable().apply {
                    setColor(warnaBg)
                    cornerRadius = dp(5).toFloat()
                }
                setPadding(dp(6), dp(2), dp(6), dp(2))
            }

            val label = TextView(this@JadwalActivity).apply {
                text = namaStasiun
                textSize = 12.5f
                setTextColor(0xFF475569.toInt())
                setPadding(dp(6), 0, 0, 0)
            }

            addView(badge)
            addView(label)
        }
    }

    private fun buatTabelStasiun(
        posisiAsal: Int,
        posisiTujuan: Int,
        waktuTiba: List<Int>,
        waktuBerangkat: List<Int>,
        tambahanMenit: Int
    ): TableLayout {
        val tabel = TableLayout(this).apply {
            background = GradientDrawable().apply {
                setColor(0xFFFBF6EE.toInt())
                cornerRadius = dp(12).toFloat()
            }
            setPadding(dp(10), dp(10), dp(10), dp(10))
            isStretchAllColumns = true
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(6)
            }
        }

        fun tambahBaris(
            nama: String,
            tiba: String,
            berangkat: String,
            berhenti: String,
            judul: Boolean
        ) {
            val baris = TableRow(this)
            val isi = listOf(nama, tiba, berangkat, berhenti)

            for (teks in isi) {
                val kolom = buatTeks(
                    teks,
                    if (judul) 11f else 12f,
                    if (judul) 0xFF9A7236.toInt() else 0xFF151D28.toInt(),
                    judul
                )
                kolom.setPadding(dp(4), dp(6), dp(4), dp(6))
                baris.addView(kolom)
            }

            tabel.addView(baris)
        }

        tambahBaris("Stasiun", "Tiba", "Berangkat", "Stop", true)

        val langkah = if (posisiAsal < posisiTujuan) 1 else -1
        var posisi = posisiAsal

        while (true) {
            val nama = daftarStasiun[posisi]
            val teksTiba = if (posisi == posisiAsal) {
                "–"
            } else {
                formatMenitStasiun(waktuTiba[posisi] + tambahanMenit, nama)
            }
            val teksBerangkat = if (posisi == posisiTujuan) {
                "–"
            } else {
                formatMenitStasiun(waktuBerangkat[posisi] + tambahanMenit, nama)
            }
            val teksBerhenti = if (posisi == posisiAsal || posisi == posisiTujuan) {
                "–"
            } else {
                "5 mnt"
            }

            tambahBaris(nama, teksTiba, teksBerangkat, teksBerhenti, false)

            if (posisi == posisiTujuan) break
            posisi += langkah
        }

        val keterangan = TextView(this).apply {
            text = "Jakarta, Padalarang, Surabaya: WIB · Denpasar: WITA"
            textSize = 10.5f
            setTextColor(0xFF64748B.toInt())
            setPadding(dp(4), dp(8), dp(4), 0)
        }

        tabel.addView(keterangan)
        return tabel
    }

    private fun buatTeks(
        isi: String,
        ukuran: Float,
        warna: Int,
        tebal: Boolean
    ): TextView {
        return TextView(this).apply {
            text = isi
            textSize = ukuran
            setTextColor(warna)
            if (tebal) {
                setTypeface(null, android.graphics.Typeface.BOLD)
            }
        }
    }

    private fun buatTombol(
        isi: String,
        warnaLatar: Int,
        warnaTeks: Int
    ): Button {
        return Button(this).apply {
            text = isi
            textSize = 12f
            isAllCaps = false
            gravity = Gravity.CENTER
            setTextColor(warnaTeks)
            backgroundTintList = ColorStateList.valueOf(warnaLatar)
            minHeight = dp(38)
            minimumHeight = dp(38)
            setPadding(dp(10), dp(4), dp(10), dp(4))

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(10)
            }
        }
    }

    private fun formatWaktuStasiun(menitWib: Int, namaStasiun: String): String {
        val zona = if (namaStasiun == "Denpasar") "WITA" else "WIB"
        return "${formatMenitStasiun(menitWib, namaStasiun)} $zona"
    }

    private fun formatMenitStasiun(menitWib: Int, namaStasiun: String): String {
        val menitLokal = if (namaStasiun == "Denpasar") menitWib + 60 else menitWib
        return formatMenit(menitLokal)
    }

    private fun formatMenit(totalMenit: Int): String {
        val jam = (totalMenit / 60) % 24
        val menit = totalMenit % 60
        return String.format(Locale("id", "ID"), "%02d:%02d", jam, menit)
    }

    private fun formatDurasi(totalMenit: Int): String {
        val jam = totalMenit / 60
        val menit = totalMenit % 60
        return when {
            jam == 0 -> "$menit menit"
            menit == 0 -> "$jam jam"
            else -> "$jam jam $menit menit"
        }
    }

    private fun formatRupiah(harga: Int): String {
        val format = NumberFormat.getNumberInstance(Locale("id", "ID"))
        return "Rp${format.format(harga)}"
    }

    private fun dp(angka: Int): Int {
        return (angka * resources.displayMetrics.density).toInt()
    }
}
