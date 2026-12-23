package com.example.nexrail

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.Button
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class KotakMasukActivity : AppCompatActivity() {

    private lateinit var tvKategori: TextView
    private lateinit var tvKeterangan: TextView
    private lateinit var daftarContainer: LinearLayout

    private var kategoriAktif = "Dalam Proses"
    private var nomorPermintaan = 0
    private val handlerWaktu = Handler(Looper.getMainLooper())
    private var halamanAktif = false
    private val perbaruiSaatHabis = Runnable {
        if (halamanAktif) tampilkanKategori(kategoriAktif)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_kotak_masuk)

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

        tvKategori =
            findViewById(R.id.kotak_tv_kategori)

        tvKeterangan =
            findViewById(R.id.kotak_tv_keterangan)

        val btnProses: Button =
            findViewById(R.id.kotak_btn_proses)

        val btnLunas: Button =
            findViewById(R.id.kotak_btn_lunas)

        val btnRiwayat: Button =
            findViewById(R.id.kotak_btn_riwayat)

        val btnKembali: Button =
            findViewById(R.id.kotak_btn_kembali)

        daftarContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val wadahKeterangan =
            tvKeterangan.parent as LinearLayout

        wadahKeterangan.addView(daftarContainer)

        // Tombol lonceng sekarang ada di header kanan atas (XML)
        // Klik sekali buka, klik lagi tutup (kembali ke Dalam Proses)
        findViewById<TextView>(R.id.kotak_btn_notif).setOnClickListener {
            if (kategoriAktif == "Pemberitahuan") {
                tampilkanKategori("Dalam Proses")
            } else {
                tampilkanKategori("Pemberitahuan")
            }
        }

        kategoriAktif =
            savedInstanceState?.getString("kategori_aktif")
                ?: "Dalam Proses"

        btnProses.setOnClickListener {
            tampilkanKategori("Dalam Proses")
        }

        btnLunas.setOnClickListener {
            tampilkanKategori("Lunas")
        }

        btnRiwayat.setOnClickListener {
            tampilkanKategori("Riwayat")
        }

        btnKembali.setOnClickListener {
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        halamanAktif = true

        if (::daftarContainer.isInitialized) {
            tampilkanKategori(kategoriAktif)
        }
    }

    override fun onPause() {
        halamanAktif = false
        handlerWaktu.removeCallbacks(perbaruiSaatHabis)
        super.onPause()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString(
            "kategori_aktif",
            kategoriAktif
        )

        super.onSaveInstanceState(outState)
    }

    private fun perbaruiBadge() {
        val jumlah = PemberitahuanLokal.belumDibaca(this)
        findViewById<TextView>(R.id.kotak_notif_badge).apply {
            visibility = if (jumlah > 0) android.view.View.VISIBLE else android.view.View.GONE
            text = if (jumlah > 99) "99+" else jumlah.toString()
            contentDescription = "$jumlah pemberitahuan baru"
        }
    }

    private fun tampilkanKategori(kategori: String) {
        if (kategori == "Pemberitahuan") PemberitahuanLokal.tandaiDibaca(this)
        perbaruiBadge()
        kategoriAktif = kategori
        listOf(
            R.id.kotak_btn_proses to "Dalam Proses",
            R.id.kotak_btn_lunas to "Lunas",
            R.id.kotak_btn_riwayat to "Riwayat"
        ).forEach { (id, label) ->
            findViewById<MaterialButton>(id).apply {
                val aktif = label == kategori
                backgroundTintList = ColorStateList.valueOf(if (aktif) 0xFF151D28.toInt() else 0xFFFFFFFF.toInt())
                val warna = if (aktif) 0xFFD4AF6A.toInt() else 0xFF64748B.toInt()
                setTextColor(warna)
                iconTint = ColorStateList.valueOf(warna)
                strokeWidth = 0
            }
        }
        tvKategori.text = kategori
        // Lonceng terang saat dipilih, redup saat tidak
        findViewById<TextView>(R.id.kotak_btn_notif).alpha =
            if (kategori == "Pemberitahuan") 1f else 0.6f
        daftarContainer.removeAllViews()
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null) {
            tvKeterangan.text = "Sesi akun tidak ditemukan. Silakan masuk kembali."
            return
        }
        val permintaan = ++nomorPermintaan
        if (kategori == "Pemberitahuan") {
            tampilkanPemberitahuan(uid, permintaan)
            return
        }
        tvKeterangan.text = "Memuat pesanan..."
        PesananFirebase.ambilSemua selesai@{ data, error ->
            if (isFinishing || isDestroyed || permintaan != nomorPermintaan) return@selesai
            if (FirebaseAuth.getInstance().currentUser?.uid != uid) {
                tvKeterangan.text = "Sesi akun berubah. Silakan masuk kembali."
                return@selesai
            }
            if (data == null) {
                tvKeterangan.text = error ?: "Pesanan belum dapat dimuat."
                val btnCobaLagi = buatTombol("Coba lagi", 0xFFC59B5F.toInt())
                btnCobaLagi.setOnClickListener { tampilkanKategori(kategoriAktif) }
                daftarContainer.addView(btnCobaLagi)
                return@selesai
            }
            // Coba lagi melepas kursi jika aplikasi sempat tertutup setelah pembatalan.
            for (item in data) {
                val versi = (item["versi_kursi_bersama"] as? Number)?.toInt() ?: 0
                val idBatal = item["id_pesanan"] as? String
                if (versi == 1 && item["status"] == "dibatalkan" && !idBatal.isNullOrBlank()) {
                    KursiBersamaFirebase.pulihkanKursiBatal(idBatal)
                }
            }
            // Perbarui daftar saat pesanan berikutnya melewati batas bayar.
            handlerWaktu.removeCallbacks(perbaruiSaatHabis)
            if (halamanAktif) {
                val sekarang = System.currentTimeMillis()
                val batasBerikutnya = data.asSequence()
                    .filter { it["status"] == "dalam_proses" }
                    .mapNotNull { (it["batas_bayar_epoch"] as? Number)?.toLong() }
                    .filter { it > sekarang }
                    .minOrNull()
                // Tiket lunas otomatis pindah ke Riwayat saat waktu tiba terlewat.
                val tibaBerikutnya = data.asSequence()
                    .filter { it["status"] == "lunas" }
                    .mapNotNull {
                        PesananFirebase.waktuTibaEpoch(
                            it["tanggal"] as? String,
                            it["waktu_berangkat"] as? String,
                            (it["durasi_menit"] as? Number)?.toInt() ?: 0
                        )
                    }
                    .filter { it > sekarang }
                    .minOrNull()
                val berangkatTidakNaik = data.asSequence().filter { it["status"] == "lunas" }.mapNotNull { item ->
                    val jumlah = (item["jumlah_penumpang"] as? Number)?.toInt() ?: 0
                    val gate = item["gate"] as? Map<*, *>
                    val berangkat = PesananFirebase.waktuTibaEpoch(item["tanggal"] as? String, item["waktu_berangkat"] as? String, 1)?.minus(60_000L)
                    if (jumlah in 1..6 && (1..jumlah).all { ((gate?.get("p$it") as? Number)?.toInt() ?: 0) == 0 }) berangkat else null
                }.filter { it > sekarang }.minOrNull()
                val perbaruiBerikutnya = listOfNotNull(batasBerikutnya, tibaBerikutnya, berangkatTidakNaik).minOrNull()
                if (perbaruiBerikutnya != null) {
                    handlerWaktu.postDelayed(perbaruiSaatHabis, perbaruiBerikutnya - sekarang + 100L)
                }
            }
            TiketSementara.muatDariFirebase(uid, data)
            val daftar = when (kategori) {
                "Dalam Proses" -> TiketSementara.ambilProses(uid)
                "Lunas" -> TiketSementara.ambilSemua(uid)
                else -> TiketSementara.ambilRiwayat(uid)
            }
            if (daftar.isEmpty()) {
                tvKeterangan.text = when (kategori) {
                    "Dalam Proses" -> "Belum ada pesanan dalam proses."
                    "Lunas" -> "Belum ada tiket lunas."
                    else -> "Belum ada pesanan dalam riwayat."
                }
                return@selesai
            }
            tvKeterangan.text = when (kategori) {
                "Dalam Proses" -> "${daftar.size} pesanan menunggu pembayaran simulasi."
                "Lunas" -> "${daftar.size} pesanan lunas simulasi."
                else -> "${daftar.size} pesanan dalam riwayat."
            }
            for (pesanan in daftar.reversed()) tampilkanPesanan(uid, pesanan, kategori)
        }
    }

    private fun tampilkanPemberitahuan(uid: String, permintaan: Int) {
        tvKeterangan.text = "Memuat pemberitahuan..."
        val pesan = PemberitahuanLokal.ambil(this)
        for (item in pesan) {
            val waktu = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID")).format(Date(item.waktu))
            tambahInfo(item.judul, "$waktu\n${item.isi}")
        }
        PesananFirebase.ambilSemua selesai@{ data, error ->
            if (isFinishing || isDestroyed || permintaan != nomorPermintaan || FirebaseAuth.getInstance().currentUser?.uid != uid) return@selesai
            if (data == null) {
                tvKeterangan.text = error ?: "Pemberitahuan belum dapat dimuat."
                return@selesai
            }
            var jumlahInfoPerjalanan = 0
            val sekarang = System.currentTimeMillis()
            for (p in data.filter { it["status"] == "lunas" || it["status"] == "selesai" }) {
                val tanggal = p["tanggal"] as? String ?: continue
                val waktu = p["waktu_berangkat"] as? String ?: continue
                val durasi = (p["durasi_menit"] as? Number)?.toInt() ?: continue
                val nomor = p["nomor_kereta"] as? String ?: continue
                val asal = p["asal"] as? String ?: continue
                val tujuan = p["tujuan"] as? String ?: continue
                val mulai = PesananFirebase.waktuTibaEpoch(tanggal, waktu, 1)?.minus(60_000L) ?: continue
                val tiba = PesananFirebase.waktuTibaEpoch(tanggal, waktu, durasi) ?: continue
                if (durasi <= 0 || sekarang < mulai || sekarang > tiba + 7L * 24 * 60 * 60_000L) continue
                val waktuInfo = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID")).apply {
                    timeZone = java.util.TimeZone.getTimeZone("Asia/Jakarta")
                }
                tambahInfo("$nomor • Berangkat", "${waktuInfo.format(Date(mulai))} WIB · $asal → $tujuan\nInformasi berdasarkan jadwal simulasi.")
                jumlahInfoPerjalanan++
                val stasiun = JadwalDasar.stasiun
                val iAsal = stasiun.indexOf(asal); val iTujuan = stasiun.indexOf(tujuan)
                if (iAsal >= 0 && iTujuan >= 0 && iAsal != iTujuan) {
                    val langkah = if (iAsal < iTujuan) 1 else -1
                    val segmen = listOf(29, 180, 105)
                    var posisi = iAsal; var lewat = 0
                    while (posisi != iTujuan) {
                        val berikut = posisi + langkah
                        lewat += segmen[minOf(posisi, berikut)]
                        val waktuTransit = mulai + lewat * 60_000L
                        if (berikut != iTujuan && sekarang >= waktuTransit) {
                            tambahInfo("$nomor • Stasiun perantara", "${waktuInfo.format(Date(waktuTransit))} WIB · ${stasiun[berikut]}\nPerkiraan berdasarkan jadwal simulasi.")
                            jumlahInfoPerjalanan++
                        }
                        if (berikut != iTujuan) lewat += 5
                        posisi = berikut
                    }
                }
                if (sekarang >= tiba) {
                    tambahInfo("$nomor • Tiba", "${waktuInfo.format(Date(tiba))} WIB · $tujuan\nInformasi berdasarkan jadwal simulasi.")
                    jumlahInfoPerjalanan++
                }
            }
            tvKeterangan.text = if (pesan.isEmpty() && jumlahInfoPerjalanan == 0) "Belum ada pemberitahuan pesanan." else "Pemberitahuan pesanan dan informasi jadwal simulasi."
            val diperiksa = mutableSetOf<String>()
            for (p in data.filter { it["status"] == "lunas" }) {
                val tanggal = p["tanggal"] as? String ?: continue
                val nomor = p["nomor_kereta"] as? String ?: continue
                val asal = p["asal"] as? String ?: continue
                val lama = p["waktu_berangkat"] as? String ?: continue
                if (!diperiksa.add("$tanggal|$nomor|$asal|$lama")) continue
                JadwalHarian.ambil(tanggal) { jadwal, _ ->
                    if (isFinishing || isDestroyed || permintaan != nomorPermintaan || FirebaseAuth.getInstance().currentUser?.uid != uid) return@ambil
                    val kereta = jadwal?.firstOrNull { it.nomor == nomor } ?: return@ambil
                    val idx = JadwalDasar.stasiun.indexOf(asal)
                    if (idx < 0) return@ambil
                    val menit = (if (kereta.maju) JadwalDasar.berangkatMaju else JadwalDasar.berangkatBalik)[idx] + kereta.offset
                    val baru = String.format(Locale.US, "%02d:%02d", menit / 60, menit % 60)
                    if (!kereta.aktif) tambahInfo("Jadwal $nomor dinonaktifkan", "$tanggal · Tiket tetap tersimpan. Periksa informasi perjalanan dengan admin.")
                    else if (lama != baru) tambahInfo("Jadwal $nomor berubah", "$tanggal · Jadwal baru dari $asal: $baru WIB. Tiket semula tetap tersimpan.")
                }
            }
        }
    }

    private fun tambahInfo(judul: String, isi: String) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = android.graphics.drawable.GradientDrawable().apply { setColor(0xFFFBF6EE.toInt()); cornerRadius = dp(16).toFloat() }
            setPadding(dp(16), dp(14), dp(16), dp(14))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) }
        }
        card.addView(TextView(this).apply { text = judul; textSize = 15f; setTextColor(0xFF151D28.toInt()); setTypeface(null, Typeface.BOLD) })
        card.addView(TextView(this).apply { text = isi; textSize = 13f; setTextColor(0xFF475569.toInt()); setPadding(0, dp(6), 0, 0) })
        daftarContainer.addView(card)
    }

    private fun tampilkanPesanan(
        uid: String,
        pesanan: Bundle,
        kategori: String
    ) {
        val asal =
            pesanan.getString("asal") ?: "-"

        val tujuan =
            pesanan.getString("tujuan") ?: "-"

        val tanggal =
            pesanan.getString("tanggal") ?: "-"

        val nomorKereta =
            pesanan.getString("nomor_kereta") ?: "-"

        val kelas =
            pesanan.getString("kelas") ?: "-"

        val idPesanan =
            pesanan.getString("id_pesanan") ?: ""

        val status = when (kategori) {
            "Dalam Proses" ->
                "Menunggu pembayaran simulasi"

            "Lunas" ->
                "Lunas simulasi"

            else ->
                pesanan.getString("status_riwayat")
                    ?: "Tidak diketahui"
        }

        val perjalananSelesai =
            kategori == "Riwayat" &&
                    status.startsWith("Perjalanan selesai")

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                setColor(0xFFFFFFFF.toInt())
                cornerRadius = dp(18).toFloat()
                setStroke(dp(1), 0xFFE2E8F0.toInt())
            }
            setPadding(dp(16), dp(16), dp(16), dp(16))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(14) }
        }
        val statusSingkat = when {
            perjalananSelesai && status.contains("tidak melakukan gate in") -> "Tidak melakukan gate in"
            perjalananSelesai -> "Perjalanan selesai"
            kategori == "Dalam Proses" -> "Menunggu pembayaran"
            kategori == "Lunas" -> "Lunas"
            else -> status
        }
        val labelStatus = TextView(this).apply {
            text = statusSingkat
            textSize = 12f
            setTextColor(0xFF86632D.toInt())
            setTypeface(null, Typeface.BOLD)
            background = GradientDrawable().apply {
                setColor(0xFFFBF6EE.toInt()); cornerRadius = dp(12).toFloat()
            }
            setPadding(dp(10), dp(6), dp(10), dp(6))
            layoutParams = LinearLayout.LayoutParams(-2, -2)
        }
        card.addView(labelStatus)
        card.addView(TextView(this).apply {
            text = "$asal → $tujuan"
            textSize = 17f
            setTextColor(0xFF151D28.toInt())
            setTypeface(null, Typeface.BOLD)
            setPadding(0, dp(12), 0, 0)
        })
        val waktu = pesanan.getString("waktu_berangkat").orEmpty()
        card.addView(TextView(this).apply {
            text = "$tanggal" + if (waktu.isNotBlank()) "  ·  $waktu WIB" else ""
            textSize = 13f
            setTextColor(0xFF475569.toInt())
            setPadding(0, dp(8), 0, 0)
        })
        card.addView(TextView(this).apply {
            text = "$nomorKereta  ·  $kelas"
            textSize = 13f
            setTextColor(0xFF64748B.toInt())
            setPadding(0, dp(5), 0, 0)
        })
        if (perjalananSelesai && status.contains("tidak melakukan gate in")) {
            card.addView(TextView(this).apply {
                text = status.substringAfter("—").trim()
                textSize = 12f
                setTextColor(0xFF64748B.toInt())
                setPadding(0, dp(6), 0, 0)
            })
        }
        if (kategori == "Riwayat" && !perjalananSelesai) {
            card.addView(TextView(this).apply {
                text = status
                textSize = 12f
                setTextColor(0xFF64748B.toInt())
                setPadding(0, dp(6), 0, 0)
            })
        }

        if (
            kategori == "Dalam Proses" ||
            kategori == "Lunas" ||
            perjalananSelesai
        ) {
            val judulTombol =
                if (kategori == "Dalam Proses") {
                    "Lanjut Pembayaran"
                } else {
                    "Lihat E-Ticket"
                }

            val btnBuka = buatTombol(
                judulTombol,
                0xFFC59B5F.toInt()
            )
            btnBuka.apply {
                icon = androidx.appcompat.content.res.AppCompatResources.getDrawable(this@KotakMasukActivity, R.drawable.ic_nexrail_train)
                iconTint = ColorStateList.valueOf(0xFF151D28.toInt())
                iconGravity = MaterialButton.ICON_GRAVITY_TEXT_START
                iconPadding = dp(8)
                layoutParams = LinearLayout.LayoutParams(-2, -2).apply { topMargin = dp(12) }
            }

            btnBuka.setOnClickListener {
                val halamanTujuan =
                    if (kategori == "Dalam Proses") {
                        PembayaranActivity::class.java
                    } else {
                        TiketActivity::class.java
                    }

                val intentHalaman = Intent(
                    this,
                    halamanTujuan
                )

                intentHalaman.putExtras(pesanan)
                intentHalaman.putExtra("dari_riwayat", perjalananSelesai)
                startActivity(intentHalaman)
            }

            card.addView(btnBuka)
        }

        if (kategori == "Dalam Proses" || kategori == "Lunas") {
            card.addView(TextView(this).apply {
                text = "Pembatalan melalui petugas CS di stasiun."
                textSize = 12f
                setTextColor(0xFF64748B.toInt())
                setPadding(0, dp(10), 0, 0)
            })
        }

        daftarContainer.addView(card)
    }

    private fun buatTombol(
        judul: String,
        warnaLatar: Int
    ): MaterialButton {
        return MaterialButton(this).apply {
            text = judul
            textSize = 13f
            isAllCaps = false

            setTextColor(
                0xFF151D28.toInt()
            )

            backgroundTintList =
                ColorStateList.valueOf(warnaLatar)

            cornerRadius = dp(10)

            layoutParams =
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(48)
                ).apply {
                    topMargin = dp(8)
                }
        }
    }

    private fun dp(angka: Int): Int {
        return (
                angka * resources.displayMetrics.density
                ).toInt()
    }
}
