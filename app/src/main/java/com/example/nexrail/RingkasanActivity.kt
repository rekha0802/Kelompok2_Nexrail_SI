package com.example.nexrail

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.auth.FirebaseAuth
import java.text.NumberFormat
import java.util.Locale

class RingkasanActivity : AppCompatActivity() {

    private var idPesanan: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Status/navigation areas are light on these screens; keep system icons visible.
        androidx.core.view.WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = !NexRailTampilan.gelap(this@RingkasanActivity)
            isAppearanceLightNavigationBars = !NexRailTampilan.gelap(this@RingkasanActivity)
        }
        setContentView(R.layout.activity_ringkasan)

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

        val tvRute: TextView =
            findViewById(R.id.ringkasan_tv_rute)

        val tvDetail: TextView =
            findViewById(R.id.ringkasan_tv_detail)

        val tvPenumpang: TextView =
            findViewById(R.id.ringkasan_tv_penumpang)

        val tvTotal: TextView =
            findViewById(R.id.ringkasan_tv_total)

        val btnBayar: Button =
            findViewById(R.id.ringkasan_btn_bayar)

        val btnKembali: Button =
            findViewById(R.id.ringkasan_btn_kembali)

        idPesanan = savedInstanceState
            ?.getString("id_pesanan")

        val asal = intent.getStringExtra("asal") ?: ""
        val tujuan = intent.getStringExtra("tujuan") ?: ""
        val tanggal = intent.getStringExtra("tanggal") ?: ""

        val nomorKereta =
            intent.getStringExtra("nomor_kereta") ?: ""

        val kelas =
            intent.getStringExtra("kelas") ?: ""

        val waktuBerangkat =
            intent.getStringExtra("waktu_berangkat") ?: ""

        val waktuTiba =
            intent.getStringExtra("waktu_tiba") ?: ""

        val durasiMenit = intent.getIntExtra(
            "durasi_menit",
            0
        )

        val jumlahPenumpang = intent.getIntExtra(
            "jumlah_penumpang",
            0
        )

        val hargaPerOrang = intent.getIntExtra(
            "harga_per_orang",
            0
        )

        val namaPenumpang = intent.getStringArrayListExtra(
            "nama_penumpang"
        )

        val nikPenumpang = intent.getStringArrayListExtra(
            "nik_penumpang"
        )

        val kursiDipilih = intent.getStringArrayListExtra(
            "kursi_dipilih"
        )

        if (
            asal.isBlank() ||
            tujuan.isBlank() ||
            tanggal.isBlank() ||
            nomorKereta.isBlank() ||
            kelas.isBlank() ||
            waktuBerangkat.isBlank() ||
            waktuTiba.isBlank() ||
            durasiMenit <= 0 ||
            jumlahPenumpang !in 1..6 ||
            hargaPerOrang <= 0 ||
            namaPenumpang == null ||
            nikPenumpang == null ||
            kursiDipilih == null ||
            namaPenumpang.size != jumlahPenumpang ||
            nikPenumpang.size != jumlahPenumpang ||
            kursiDipilih.size != jumlahPenumpang
        ) {
            Toast.makeText(
                this,
                "Data pesanan belum lengkap.",
                Toast.LENGTH_SHORT
            ).show()

            finish()
            return
        }

        val waktuAsal = formatWaktuUntukStasiun(
            waktuBerangkat,
            asal
        )

        val waktuTujuan = formatWaktuUntukStasiun(
            waktuTiba,
            tujuan
        )

        tvRute.text = "$asal → $tujuan"

        PerjalananTampilan.pasang(tvDetail, tanggal, formatDurasi(durasiMenit),
            nomorKereta, asal, tujuan, waktuAsal, waktuTujuan)
        tvDetail.text = "$kelas   •   $jumlahPenumpang penumpang"

        JadwalHarian.ambil(tanggal) { jadwal, _ ->
            if (!isFinishing && !isDestroyed) {
                val peron = jadwal?.firstOrNull { it.nomor == nomorKereta }?.peron?.toString() ?: "belum tersedia"
                tvDetail.append("\nPeron $peron · dapat berubah")
            }
        }

        val daftarPenumpang = StringBuilder()

        for (i in 0 until jumlahPenumpang) {
            daftarPenumpang.append(
                "${i + 1}. ${namaPenumpang[i]}\n"
            )

            daftarPenumpang.append(
                "NIK: ${samarkanNik(nikPenumpang[i])}\n"
            )

            daftarPenumpang.append(
                "Kursi: ${kursiDipilih[i]}"
            )

            if (i < jumlahPenumpang - 1) {
                daftarPenumpang.append("\n\n")
            }
        }

        tvPenumpang.text = daftarPenumpang.toString()

        val total =
            hargaPerOrang.toLong() * jumlahPenumpang

        tvTotal.text = formatRupiah(total)

        btnBayar.setOnClickListener {
            val uid = FirebaseAuth.getInstance()
                .currentUser?.uid

            if (uid == null) {
                Toast.makeText(
                    this,
                    "Sesi akun tidak ditemukan. Silakan masuk kembali.",
                    Toast.LENGTH_LONG
                ).show()

                return@setOnClickListener
            }

            val dataPesanan = Bundle()

            intent.extras?.let { dataSebelumnya ->
                dataPesanan.putAll(dataSebelumnya)
            }

            if (!idPesanan.isNullOrBlank()) {
                dataPesanan.putString(
                    "id_pesanan",
                    idPesanan
                )
            }

            val dataProses = TiketSementara.buatProses(
                uid,
                dataPesanan
            )

            idPesanan = dataProses.getString(
                "id_pesanan"
            )

            val id = idPesanan
            if (id.isNullOrBlank()) {
                Toast.makeText(this, "ID pesanan belum tersedia.", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }

            val sisa = TiketSementara.sisaWaktu(uid, id)
            if (sisa <= 0L) {
                Toast.makeText(this, "Pesanan tidak aktif atau waktu pembayaran habis. Buat pesanan baru.", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }

            // Kirim hanya data yang diperlukan, tanpa NIK.
            val dataFirebase = mapOf<String, Any>(
                "asal" to asal,
                "tujuan" to tujuan,
                "tanggal" to tanggal,
                "nomor_kereta" to nomorKereta,
                "kelas" to kelas,
                "waktu_berangkat" to waktuBerangkat,
                "waktu_tiba" to waktuTiba,
                "durasi_menit" to durasiMenit,
                "jumlah_penumpang" to jumlahPenumpang,
                "harga_per_orang" to hargaPerOrang,
                "nama_penumpang" to ArrayList(namaPenumpang),
                "identitas_tersamarkan" to (dataProses.getStringArrayList("identitas_tersamarkan") ?: arrayListOf<String>()),
                "kursi_dipilih" to ArrayList(kursiDipilih),
                "status" to "dalam_proses",
                "batas_bayar_epoch" to (System.currentTimeMillis() + sisa)
            )

            btnBayar.isEnabled = false
            val auth = FirebaseAuth.getInstance()
            val referensiPesanan = com.google.firebase.database.FirebaseDatabase.getInstance()
                .getReference("users").child(uid).child("pesanan").child(id)

            fun bukaPembayaran() {
                dataProses.putInt("versi_kursi_bersama", 1)
                val intentPembayaran = Intent(this, PembayaranActivity::class.java)
                intentPembayaran.putExtras(dataProses)
                startActivity(intentPembayaran)
            }

            // Jika kembali dari pembayaran, buka pesanan lama tanpa membuat ulang.
            referensiPesanan.get().addOnSuccessListener periksa@{ pesanan ->
                if (isFinishing || isDestroyed) return@periksa
                if (auth.currentUser?.uid != uid) {
                    btnBayar.isEnabled = true
                    Toast.makeText(this, "Sesi akun berubah. Silakan masuk kembali.", Toast.LENGTH_LONG).show()
                    return@periksa
                }
                if (pesanan.exists()) {
                    btnBayar.isEnabled = true
                    val kursiTersimpan = pesanan.child("kursi_dipilih").children
                        .mapNotNull { it.getValue(String::class.java) }
                    val batasTersimpan = pesanan.child("batas_bayar_epoch").getValue(Long::class.java) ?: 0L
                    val masihAktif = pesanan.child("status").getValue(String::class.java) == "dalam_proses" &&
                        pesanan.child("versi_kursi_bersama").getValue(Long::class.java) == 1L &&
                        batasTersimpan > System.currentTimeMillis() &&
                        pesanan.child("tanggal").getValue(String::class.java) == tanggal &&
                        pesanan.child("nomor_kereta").getValue(String::class.java) == nomorKereta &&
                        pesanan.child("asal").getValue(String::class.java) == asal &&
                        pesanan.child("tujuan").getValue(String::class.java) == tujuan &&
                        pesanan.child("waktu_berangkat").getValue(String::class.java) == waktuBerangkat &&
                        pesanan.child("waktu_tiba").getValue(String::class.java) == waktuTiba &&
                        pesanan.child("kelas").getValue(String::class.java) == kelas &&
                        pesanan.child("jumlah_penumpang").getValue(Long::class.java) == jumlahPenumpang.toLong() &&
                        pesanan.child("harga_per_orang").getValue(Long::class.java) == hargaPerOrang.toLong() &&
                        pesanan.child("nama_penumpang").children.mapNotNull { it.getValue(String::class.java) } == namaPenumpang &&
                        kursiTersimpan == kursiDipilih
                    val sisaTersinkron = if (masihAktif) {
                        TiketSementara.sinkronkanBatasPembayaran(uid, id, batasTersimpan)
                    } else 0L
                    if (sisaTersinkron > 0L) {
                        dataProses.putLong("batas_bayar", android.os.SystemClock.elapsedRealtime() + sisaTersinkron)
                        bukaPembayaran()
                    } else {
                        Toast.makeText(this, "Pesanan sudah berubah atau tidak aktif. Periksa Kotak Masuk.", Toast.LENGTH_LONG).show()
                    }
                    return@periksa
                }
                JadwalHarian.ambil(tanggal) cekJadwal@{ jadwal, _ ->
                    if (isFinishing || isDestroyed || auth.currentUser?.uid != uid) return@cekJadwal
                    val kereta = jadwal?.firstOrNull { it.nomor == nomorKereta }
                    val iAsal = JadwalDasar.stasiun.indexOf(asal)
                    val iTujuan = JadwalDasar.stasiun.indexOf(tujuan)
                    val arahSesuai = iAsal >= 0 && iTujuan >= 0 && iAsal != iTujuan && kereta != null && (iAsal < iTujuan) == kereta.maju
                    val jamAsal = if (arahSesuai) (if (kereta!!.maju) JadwalDasar.berangkatMaju else JadwalDasar.berangkatBalik)[iAsal] + kereta.offset else -1
                    val jamTujuan = if (arahSesuai) (if (kereta!!.maju) JadwalDasar.tibaMaju else JadwalDasar.tibaBalik)[iTujuan] + kereta.offset else -1
                    val formatJam: (Int) -> String = { String.format(Locale.US, "%02d:%02d", it / 60, it % 60) }
                    if (kereta == null || !kereta.aktif || !arahSesuai || formatJam(jamAsal) != waktuBerangkat || formatJam(jamTujuan) != waktuTiba) {
                        btnBayar.isEnabled = true
                        val pesan = if (jadwal == null) "Jadwal belum dapat diperiksa. Periksa koneksi internet." else "Jadwal berubah atau kereta tidak aktif. Cari jadwal lagi."
                        PemberitahuanLokal.simpan(this, "Pesanan belum berhasil", pesan)
                        Toast.makeText(this, pesan, Toast.LENGTH_LONG).show()
                        return@cekJadwal
                    }
                    KursiBersamaFirebase.buatPesanan(tanggal, nomorKereta, asal, tujuan, kursiDipilih, id, dataFirebase) { berhasil, error ->
                    if (!isFinishing && !isDestroyed) {
                        btnBayar.isEnabled = true
                        if (auth.currentUser?.uid != uid) {
                            Toast.makeText(this, "Sesi akun berubah. Silakan masuk kembali.", Toast.LENGTH_LONG).show()
                        } else if (berhasil) {
                            PemberitahuanLokal.simpan(this, "Pesanan dibuat", "Pesanan $nomorKereta berhasil dibuat. Selesaikan pembayaran simulasi sebelum waktu habis.")
                            bukaPembayaran()
                        } else {
                            PemberitahuanLokal.simpan(this, "Pesanan belum berhasil", error ?: "Pesanan belum dapat disimpan. Silakan coba lagi.")
                            Toast.makeText(this, error ?: "Pesanan belum dapat disimpan.", Toast.LENGTH_LONG).show()
                        }
                    }
                    }
                }
            }.addOnFailureListener {
                if (!isFinishing && !isDestroyed) {
                    btnBayar.isEnabled = true
                    PemberitahuanLokal.simpan(this, "Pesanan belum dapat diperiksa", "Periksa koneksi dan Kotak Masuk sebelum mencoba lagi.")
                    Toast.makeText(this, "Pesanan belum dapat diperiksa. Periksa koneksi internet.", Toast.LENGTH_LONG).show()
                }
            }
        }

        btnKembali.setOnClickListener {
            finish()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)

        outState.putString(
            "id_pesanan",
            idPesanan
        )
    }

    private fun samarkanNik(nik: String): String {
        if (nik.length < 8) {
            return "********"
        }

        return nik.take(4) + "********" + nik.takeLast(4)
    }

    private fun formatWaktuUntukStasiun(
        waktuWib: String,
        stasiun: String
    ): String {
        val bagian = waktuWib.split(":")

        if (bagian.size != 2) {
            return waktuWib
        }

        val jam = bagian[0].toIntOrNull()
            ?: return waktuWib

        val menit = bagian[1].toIntOrNull()
            ?: return waktuWib

        val totalMenitWib = (jam * 60) + menit

        val totalMenitLokal = if (stasiun == "Denpasar") {
            totalMenitWib + 60
        } else {
            totalMenitWib
        }

        val jamLokal = (totalMenitLokal / 60) % 24
        val menitLokal = totalMenitLokal % 60

        val zona = if (stasiun == "Denpasar") {
            "WITA"
        } else {
            "WIB"
        }

        return String.format(
            Locale("id", "ID"),
            "%02d:%02d %s",
            jamLokal,
            menitLokal,
            zona
        )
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

    private fun formatRupiah(jumlah: Long): String {
        val format = NumberFormat.getNumberInstance(
            Locale("id", "ID")
        )

        return "Rp${format.format(jumlah)}"
    }
}
