package com.example.nexrail

import android.widget.Toast
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

/** Pengaturan kursi untuk pemesanan baru. Tiket yang sudah ada tetap berlaku. */
object AdminMasterKursi {
    fun buka(activity: AdminActivity) {
        val gelap = NexRailTampilan.gelap(activity)
        val utama = if (gelap) 0xFFF5F7FA.toInt() else 0xFF172334.toInt()
        val redup = if (gelap) 0xFFB7C4D3.toInt() else 0xFF718094.toInt()
        val surface = if (gelap) 0xFF1B2939.toInt() else 0xFFFFFFFF.toInt()
        val bidang = if (gelap) 0xFF263649.toInt() else 0xFFF5F7F9.toInt()
        val aksen = if (gelap) 0xFFE5C284.toInt() else 0xFF9A7236.toInt()
        val density = activity.resources.displayMetrics.density
        fun dp(value: Int) = (value * density).toInt()
        fun latar(warna: Int, radius: Int) = android.graphics.drawable.GradientDrawable().apply {
            setColor(warna); cornerRadius = dp(radius).toFloat()
        }
        fun teks(value: String, size: Float, color: Int, bold: Boolean = false) = android.widget.TextView(activity).apply {
            text = value; textSize = size; setTextColor(color)
            if (bold) setTypeface(null, android.graphics.Typeface.BOLD)
            setLineSpacing(dp(3).toFloat(), 1f)
        }
        val dialog = com.google.android.material.bottomsheet.BottomSheetDialog(activity)
        val scroll = android.widget.ScrollView(activity).apply {
            isFillViewport = false
            if (android.os.Build.VERSION.SDK_INT >= 29) isForceDarkAllowed = false
            background = latar(surface, 28)
        }
        val isi = android.widget.LinearLayout(activity).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(dp(22), dp(14), dp(22), dp(24))
        }
        scroll.addView(isi)
        isi.addView(android.view.View(activity).apply {
            background = latar(if (gelap) 0xFF617084.toInt() else 0xFFD8DEE5.toInt(), 3)
            layoutParams = android.widget.LinearLayout.LayoutParams(dp(40), dp(4)).apply {
                gravity = android.view.Gravity.CENTER_HORIZONTAL; bottomMargin = dp(16)
            }
        })
        val kepala = android.widget.LinearLayout(activity).apply {
            orientation = android.widget.LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
        }
        kepala.addView(teks("DATA OPERASIONAL", 10f, aksen, true).apply {
            letterSpacing = 0.12f; layoutParams = android.widget.LinearLayout.LayoutParams(0, -2, 1f)
        })
        kepala.addView(teks("×", 26f, redup).apply {
            gravity = android.view.Gravity.CENTER; contentDescription = "Tutup data kereta dan fasilitas"
            layoutParams = android.widget.LinearLayout.LayoutParams(dp(48), dp(48))
            isClickable = true; isFocusable = true; setOnClickListener { dialog.dismiss() }
        })
        isi.addView(kepala)
        isi.addView(teks("Kereta & fasilitas", 23f, utama, true))
        isi.addView(teks("Lihat rute dan kelas, lalu atur stasiun atau gerbong per jadwal.", 13f, redup).apply { setPadding(0, dp(5), 0, dp(15)) })

        val rute = android.widget.LinearLayout(activity).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            background = latar(bidang, 16)
            setPadding(dp(15), dp(12), dp(15), dp(12))
        }
        rute.addView(teks("RUTE NEXRAIL", 10f, aksen, true).apply { letterSpacing = 0.08f })
        rute.addView(teks(JadwalDasar.stasiun.joinToString("  →  "), 13f, utama, true).apply { setPadding(0, dp(6), 0, 0) })
        isi.addView(rute)
        isi.addView(teks("Gerbong & kelas", 16f, utama, true).apply { setPadding(0, dp(17), 0, dp(8)) })
        fun kelas(nomor: String, judul: String, detail: String) {
            val row = android.widget.LinearLayout(activity).apply {
                orientation = android.widget.LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.CENTER_VERTICAL
                setPadding(0, dp(5), 0, dp(5))
            }
            row.addView(teks(nomor, 12f, aksen, true).apply {
                gravity = android.view.Gravity.CENTER
                background = latar(bidang, 12)
                layoutParams = android.widget.LinearLayout.LayoutParams(dp(44), dp(44))
            })
            row.addView(android.widget.LinearLayout(activity).apply {
                orientation = android.widget.LinearLayout.VERTICAL
                setPadding(dp(12), 0, 0, 0)
                layoutParams = android.widget.LinearLayout.LayoutParams(0, -2, 1f)
                addView(teks(judul, 14f, utama, true))
                addView(teks(detail, 12f, redup).apply { setPadding(0, dp(2), 0, 0) })
            })
            isi.addView(row)
        }
        kelas("01", "First Class", "Gerbong 1  ·  Kursi A, D, E")
        kelas("02", "Bisnis", "Gerbong 2  ·  Kursi A, B, D, E")
        kelas("03–08", "Ekonomi Premium", "Gerbong 3–8  ·  Kursi A–E")
        isi.addView(teks("Perubahan berlaku untuk pemesanan baru. Tiket yang sudah ada tetap tersimpan.", 12f, redup).apply { setPadding(0, dp(12), 0, dp(12)) })
        val tombol = android.widget.LinearLayout(activity).apply {
            orientation = android.widget.LinearLayout.HORIZONTAL
        }
        fun buatTombol(judul: String, ikon: Int, utamaTombol: Boolean, aksi: () -> Unit) =
            com.google.android.material.button.MaterialButton(activity).apply {
                text = judul; textSize = 12f; isAllCaps = false; minWidth = 0
                cornerRadius = dp(14); insetTop = 0; insetBottom = 0
                setTextColor(if (utamaTombol) 0xFF172334.toInt() else if (gelap) utama else 0xFF795725.toInt())
                backgroundTintList = android.content.res.ColorStateList.valueOf(if (utamaTombol) 0xFFD4AF6A.toInt() else bidang)
                icon = androidx.appcompat.content.res.AppCompatResources.getDrawable(activity, ikon)
                iconTint = android.content.res.ColorStateList.valueOf(if (utamaTombol) 0xFF172334.toInt() else aksen)
                iconSize = dp(16); iconPadding = dp(6)
                iconGravity = com.google.android.material.button.MaterialButton.ICON_GRAVITY_TEXT_START
                layoutParams = android.widget.LinearLayout.LayoutParams(0, dp(48), 1f).apply { if (!utamaTombol) marginEnd = dp(8) }
                setOnClickListener { dialog.dismiss(); aksi() }
            }
        tombol.addView(buatTombol("Stasiun", R.drawable.ic_nexrail_track, false) { stasiun(activity) })
        isi.addView(tombol)
        isi.addView(com.google.android.material.button.MaterialButton(activity).apply {
            text = "Atur gerbong per jadwal"; isAllCaps = false; textSize = 13f
            cornerRadius = dp(16); insetTop = 0; insetBottom = 0
            setTextColor(if (gelap) utama else 0xFF795725.toInt())
            backgroundTintList = android.content.res.ColorStateList.valueOf(bidang)
            icon = androidx.appcompat.content.res.AppCompatResources.getDrawable(activity, R.drawable.ic_nexrail_clock)
            iconTint = android.content.res.ColorStateList.valueOf(aksen)
            iconSize = dp(18); iconPadding = dp(10)
            iconGravity = com.google.android.material.button.MaterialButton.ICON_GRAVITY_TEXT_START
            layoutParams = android.widget.LinearLayout.LayoutParams(-1, dp(48)).apply { topMargin = dp(10) }
            setOnClickListener { dialog.dismiss(); pilihTanggalGerbong(activity) }
        })
        isi.addView(teks("Atur gerbong berdasarkan tanggal dan nomor kereta.", 12f, redup).apply { setPadding(dp(2), dp(6), 0, 0) })
        dialog.setContentView(scroll)
        dialog.setOnShowListener {
            dialog.findViewById<android.view.View>(com.google.android.material.R.id.design_bottom_sheet)
                ?.setBackgroundColor(android.graphics.Color.TRANSPARENT)
        }
        dialog.show()
    }

    private fun pilihTanggalGerbong(activity: AdminActivity) {
        val sekarang = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Asia/Jakarta"))
        android.app.DatePickerDialog(activity, { _, tahun, bulan, hari ->
            val tanggal = String.format(java.util.Locale.US, "%02d/%02d/%04d", hari, bulan + 1, tahun)
            JadwalHarian.ambil(tanggal) { daftar, error ->
                if (activity.isFinishing || activity.isDestroyed) return@ambil
                if (daftar == null) { Toast.makeText(activity, error ?: "Jadwal belum dapat dimuat.", Toast.LENGTH_LONG).show(); return@ambil }
                val kereta = daftar.filter { it.aktif }
                if (kereta.isEmpty()) { Toast.makeText(activity, "Tidak ada kereta aktif pada tanggal ini.", Toast.LENGTH_LONG).show(); return@ambil }
                val pilihan = kereta.map { "${it.nomor}  ·  " + if (it.maju) "Jakarta → Denpasar" else "Denpasar → Jakarta" }.toTypedArray()
                MaterialAlertDialogBuilder(activity, R.style.ThemeOverlay_NexRail_Dialog)
                    .setTitle("Pilih kereta · $tanggal")
                    .setItems(pilihan) { _, index -> pilihGerbongJadwal(activity, tanggal, kereta[index].nomor) }
                    .setNegativeButton("Batal", null).show()
            }
        }, sekarang.get(java.util.Calendar.YEAR), sekarang.get(java.util.Calendar.MONTH), sekarang.get(java.util.Calendar.DAY_OF_MONTH)).show()
    }

    private fun pilihGerbongJadwal(activity: AdminActivity, tanggal: String, nomor: String) {
        val tanggalKunci = JadwalHarian.kunci(tanggal) ?: return
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val ref = FirebaseDatabase.getInstance().getReference("operasional/master/gerbong_nonaktif").child(tanggalKunci).child(nomor)
        ref.get().addOnSuccessListener { snapshot ->
            if (activity.isFinishing || activity.isDestroyed || FirebaseAuth.getInstance().currentUser?.uid != uid) return@addOnSuccessListener
            val labels = (1..8).map { n ->
                val kelas = when (n) { 1 -> "First Class"; 2 -> "Bisnis"; else -> "Ekonomi Premium" }
                val status = if (snapshot.child("G$n").getValue(Boolean::class.java) == true) "Ditutup" else "Tersedia"
                "Gerbong $n · $kelas\n$status"
            }.toTypedArray()
            MaterialAlertDialogBuilder(activity, R.style.ThemeOverlay_NexRail_Dialog)
                .setTitle("$nomor · $tanggal")
                .setItems(labels) { _, index ->
                    val gerbong = index + 1
                    val nonaktif = snapshot.child("G$gerbong").getValue(Boolean::class.java) == true
                    fun konfirmasi(alasan: String?) {
                        MaterialAlertDialogBuilder(activity, R.style.ThemeOverlay_NexRail_Dialog)
                            .setTitle(if (nonaktif) "Buka penjualan gerbong $gerbong?" else "Tutup penjualan gerbong $gerbong?")
                            .setMessage("$nomor · $tanggal\n\n" + if (nonaktif)
                                "Kursi gerbong ini kembali tersedia untuk pemesanan baru, kecuali kursi yang sudah dipesan atau dinonaktifkan secara khusus."
                                else "Alasan: $alasan\n\nPenutupan hanya untuk pemesanan baru. Tiket yang sudah ada dan kursi yang sedang ditahan tetap berlaku. Jika penumpang lama perlu dipindahkan, petugas harus menanganinya secara terpisah.")
                            .setNegativeButton("Batal", null)
                            .setPositiveButton(if (nonaktif) "Buka penjualan" else "Tutup penjualan") { _, _ ->
                                val dasar = FirebaseDatabase.getInstance().getReference("operasional/master")
                                val perubahan = mapOf<String, Any?>(
                                    "gerbong_nonaktif/$tanggalKunci/$nomor/G$gerbong" to if (nonaktif) null else true,
                                    "gerbong_alasan/$tanggalKunci/$nomor/G$gerbong" to if (nonaktif) null else alasan
                                )
                                dasar.updateChildren(perubahan)
                                    .addOnSuccessListener {
                                        if (!activity.isFinishing && !activity.isDestroyed) {
                                            Toast.makeText(activity, "Status gerbong berhasil diperbarui.", Toast.LENGTH_SHORT).show()
                                            pilihGerbongJadwal(activity, tanggal, nomor)
                                        }
                                    }.addOnFailureListener {
                                        if (!activity.isFinishing && !activity.isDestroyed) Toast.makeText(activity, "Status belum tersimpan. Periksa koneksi dan akses admin.", Toast.LENGTH_LONG).show()
                                    }
                            }.show()
                    }
                    if (nonaktif) konfirmasi(null) else {
                        val alasan = arrayOf("Penyesuaian operasional", "Dialokasikan untuk rombongan")
                        MaterialAlertDialogBuilder(activity, R.style.ThemeOverlay_NexRail_Dialog)
                            .setTitle("Alasan penutupan")
                            .setItems(alasan) { _, pilihan -> konfirmasi(alasan[pilihan]) }
                            .setNegativeButton("Batal", null).show()
                    }
                }.setNegativeButton("Selesai", null).show()
        }.addOnFailureListener {
            if (!activity.isFinishing && !activity.isDestroyed) Toast.makeText(activity, "Status gerbong belum dapat dimuat.", Toast.LENGTH_LONG).show()
        }
    }

    private fun stasiun(activity: AdminActivity) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val ref = FirebaseDatabase.getInstance().getReference("operasional/master")
        val zone = java.util.TimeZone.getTimeZone("Asia/Jakarta")
        val format = java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale("id", "ID")).apply { timeZone = zone }
        ref.get().addOnSuccessListener { data ->
            if (activity.isFinishing || activity.isDestroyed || FirebaseAuth.getInstance().currentUser?.uid != uid) return@addOnSuccessListener
            val stations = JadwalDasar.stasiun
            val labels = stations.map { name ->
                val lama = data.child("stasiun_nonaktif").child(name).getValue(Boolean::class.java) == true
                val periode = data.child("stasiun_periode").child(name)
                val mulai = (periode.child("mulai").value as? Number)?.toLong()
                val akhir = (periode.child("akhir").value as? Number)?.toLong()
                val status = when {
                    lama -> "Nonaktif manual"
                    mulai != null && akhir != null && akhir > System.currentTimeMillis() -> "Nonaktif ${format.format(java.util.Date(mulai))}–${format.format(java.util.Date(akhir - 1))}"
                    else -> "Aktif"
                }
                "$name · $status"
            }.toTypedArray()
            MaterialAlertDialogBuilder(activity, R.style.ThemeOverlay_NexRail_Dialog)
                .setTitle("Stasiun dan periode")
                .setItems(labels) { _, index ->
                    val name = stations[index]
                    MaterialAlertDialogBuilder(activity, R.style.ThemeOverlay_NexRail_Dialog)
                        .setTitle(name)
                        .setItems(arrayOf("Atur tanggal nonaktif", "Aktifkan kembali")) { _, pilihan ->
                            if (pilihan == 1) {
                                MaterialAlertDialogBuilder(activity, R.style.ThemeOverlay_NexRail_Dialog)
                                    .setTitle("Aktifkan $name?")
                                    .setMessage("Periode penonaktifan stasiun akan dihapus. Pengaturan jadwal kereta tetap berlaku.")
                                    .setNegativeButton("Batal", null)
                                    .setPositiveButton("Aktifkan") { _, _ ->
                                        ref.updateChildren(mapOf("stasiun_nonaktif/$name" to null, "stasiun_periode/$name" to null))
                                            .addOnSuccessListener { if (!activity.isFinishing && !activity.isDestroyed) stasiun(activity) }
                                            .addOnFailureListener { Toast.makeText(activity, "Status stasiun belum tersimpan.", Toast.LENGTH_LONG).show() }
                                    }.show()
                            } else {
                                val awal = java.util.Calendar.getInstance(zone)
                                android.app.DatePickerDialog(activity, { _, y, m, d ->
                                    val mulai = java.util.Calendar.getInstance(zone).apply {
                                        set(y, m, d, 0, 0, 0); set(java.util.Calendar.MILLISECOND, 0)
                                    }
                                    android.app.DatePickerDialog(activity, { _, y2, m2, d2 ->
                                        val akhir = java.util.Calendar.getInstance(zone).apply {
                                            set(y2, m2, d2, 0, 0, 0); set(java.util.Calendar.MILLISECOND, 0)
                                            add(java.util.Calendar.DAY_OF_MONTH, 1)
                                        }
                                        if (akhir.timeInMillis <= mulai.timeInMillis) {
                                            Toast.makeText(activity, "Tanggal selesai tidak boleh sebelum tanggal mulai.", Toast.LENGTH_LONG).show()
                                        } else {
                                            MaterialAlertDialogBuilder(activity, R.style.ThemeOverlay_NexRail_Dialog)
                                                .setTitle("Nonaktifkan $name?")
                                                .setMessage("${format.format(mulai.time)} – ${format.format(java.util.Date(akhir.timeInMillis - 1))}\n\nPemesanan baru dari atau ke stasiun ini ditutup pada tanggal tersebut. Tiket yang sudah ada tidak berubah. Setelah periode selesai stasiun kembali aktif.")
                                                .setNegativeButton("Batal", null)
                                                .setPositiveButton("Simpan") { _, _ ->
                                                    ref.updateChildren(mapOf("stasiun_nonaktif/$name" to null,
                                                        "stasiun_periode/$name" to mapOf("mulai" to mulai.timeInMillis, "akhir" to akhir.timeInMillis)))
                                                        .addOnSuccessListener { if (!activity.isFinishing && !activity.isDestroyed) stasiun(activity) }
                                                        .addOnFailureListener { Toast.makeText(activity, "Periode belum tersimpan. Periksa koneksi dan akses admin.", Toast.LENGTH_LONG).show() }
                                                }.show()
                                        }
                                    }, y, m, d).apply { setTitle("Tanggal terakhir nonaktif") }.show()
                                }, awal.get(java.util.Calendar.YEAR), awal.get(java.util.Calendar.MONTH), awal.get(java.util.Calendar.DAY_OF_MONTH)).apply { setTitle("Tanggal mulai nonaktif") }.show()
                            }
                        }.setNegativeButton("Kembali") { _, _ -> stasiun(activity) }.show()
                }.setNegativeButton("Selesai", null).show()
        }.addOnFailureListener { Toast.makeText(activity, "Data stasiun belum dapat dimuat.", Toast.LENGTH_LONG).show() }
    }
}
