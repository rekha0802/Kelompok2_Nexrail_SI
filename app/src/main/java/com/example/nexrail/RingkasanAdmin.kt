package com.example.nexrail

import android.content.res.ColorStateList
import android.graphics.Typeface
import android.widget.LinearLayout
import android.widget.TextView
import com.google.android.material.card.MaterialCardView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import java.text.NumberFormat
import java.util.Locale

/** Ringkasan dihitung dari pesanan Firebase, bukan data pembayaran sungguhan. */
object RingkasanAdmin {
    fun terapkanTema(root: android.view.ViewGroup, gelap: Boolean) {
        val surface = if (gelap) 0xFF1B2939.toInt() else 0xFFFFFFFF.toInt()
        val field = if (gelap) 0xFF263649.toInt() else 0xFFF5F7F9.toInt()
        val primary = if (gelap) 0xFFF5F7FA.toInt() else 0xFF172334.toInt()
        val muted = if (gelap) 0xFFB7C4D3.toInt() else 0xFF718094.toInt()
        val accent = if (gelap) 0xFFE5C284.toInt() else 0xFF9A7236.toInt()
        val card = root.findViewWithTag<MaterialCardView>("ringkasan_kartu") ?: return
        card.setCardBackgroundColor(surface)
        card.strokeColor = if (gelap) 0xFF394B5E.toInt() else 0xFFE8EDF1.toInt()
        fun ubah(view: android.view.View) {
            when (view.tag) {
                "ringkasan_utama" -> (view as? TextView)?.setTextColor(primary)
                "ringkasan_redup" -> (view as? TextView)?.setTextColor(muted)
                "ringkasan_aksen" -> (view as? TextView)?.setTextColor(accent)
                "ringkasan_metrik" -> view.background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(field); cornerRadius = 17 * view.resources.displayMetrics.density
                }
                "ringkasan_ikon" -> (view as? android.widget.ImageView)?.apply {
                    imageTintList = ColorStateList.valueOf(accent)
                    background = android.graphics.drawable.GradientDrawable().apply {
                        setColor(field); cornerRadius = 15 * resources.displayMetrics.density
                    }
                }
                "ringkasan_refresh" -> (view as? com.google.android.material.button.MaterialButton)?.apply {
                    backgroundTintList = ColorStateList.valueOf(field)
                    setTextColor(accent); iconTint = ColorStateList.valueOf(accent)
                }
            }
            if (view is android.view.ViewGroup) for (i in 0 until view.childCount) ubah(view.getChildAt(i))
        }
        ubah(card)
    }

    fun pasang(activity: AdminActivity, root: LinearLayout, uid: String) {
        val d = activity.resources.displayMetrics.density
        fun dp(value: Int) = (value * d).toInt()
        fun teks(value: String, size: Float, color: Int, bold: Boolean = false) = TextView(activity).apply {
            text = value; textSize = size; setTextColor(color)
            tag = when (color) {
                0xFF172334.toInt() -> "ringkasan_utama"
                0xFF9A7236.toInt() -> "ringkasan_aksen"
                else -> "ringkasan_redup"
            }
            if (bold) setTypeface(null, Typeface.BOLD)
            setLineSpacing(dp(3).toFloat(), 1f)
        }
        val isi = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(18), dp(20), dp(18))
        }
        val kartu = MaterialCardView(activity).apply {
            tag = "ringkasan_kartu"
            radius = dp(24).toFloat(); cardElevation = dp(1).toFloat()
            setCardBackgroundColor(0xFFFFFFFF.toInt())
            strokeColor = 0xFFE8EDF1.toInt(); strokeWidth = dp(1)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply {
                setMargins(dp(18), dp(18), dp(18), 0)
            }
            addView(isi)
        }
        val atas = LinearLayout(activity).apply { orientation = LinearLayout.HORIZONTAL; gravity = android.view.Gravity.CENTER_VERTICAL }
        val judul = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
            addView(teks("RINGKASAN", 10f, 0xFF9A7236.toInt(), true))
            addView(teks("Penjualan tiket", 19f, 0xFF172334.toInt(), true).apply { setPadding(0, dp(4), 0, 0) })
        }
        atas.addView(judul)
        atas.addView(android.widget.ImageView(activity).apply {
            tag = "ringkasan_ikon"
            setImageResource(R.drawable.ic_nexrail_wallet)
            imageTintList = ColorStateList.valueOf(0xFF9A7236.toInt())
            setPadding(dp(10), dp(10), dp(10), dp(10))
            background = android.graphics.drawable.GradientDrawable().apply { setColor(0xFFF7F1E7.toInt()); cornerRadius = dp(15).toFloat() }
            layoutParams = LinearLayout.LayoutParams(dp(44), dp(44))
            contentDescription = "Ringkasan penjualan"
        })
        isi.addView(atas)
        val metrik = LinearLayout(activity).apply {
            tag = "ringkasan_metrik"
            orientation = LinearLayout.HORIZONTAL
            background = android.graphics.drawable.GradientDrawable().apply { setColor(0xFFF5F7F9.toInt()); cornerRadius = dp(17).toFloat() }
            setPadding(dp(15), dp(14), dp(15), dp(14))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(14) }
        }
        val angkaTiket = teks("—", 19f, 0xFF172334.toInt(), true)
        val angkaRupiah = teks("—", 19f, 0xFF9A7236.toInt(), true).apply {
            maxLines = 1
            androidx.core.widget.TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(
                this, 10, 19, 1, android.util.TypedValue.COMPLEX_UNIT_SP
            )
        }
        fun kolom(label: String, angka: TextView) = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
            addView(teks(label, 11f, 0xFF718094.toInt()))
            addView(angka.apply { setPadding(0, dp(5), 0, 0) })
        }
        metrik.addView(kolom("Tiket hari ini", angkaTiket))
        metrik.addView(kolom("Pendapatan hari ini", angkaRupiah))
        isi.addView(metrik)
        val catatan = teks("", 11f, 0xFF718094.toInt())
        isi.addView(catatan.apply { setPadding(0, dp(9), 0, 0) })
        val refresh = com.google.android.material.button.MaterialButton(activity).apply {
            tag = "ringkasan_refresh"
            text = "Perbarui"; isAllCaps = false; textSize = 12f
            setTextColor(0xFF795725.toInt()); backgroundTintList = ColorStateList.valueOf(0xFFFBF6EE.toInt())
            cornerRadius = dp(14); insetTop = 0; insetBottom = 0
            icon = androidx.appcompat.content.res.AppCompatResources.getDrawable(activity, android.R.drawable.ic_popup_sync)
            iconTint = ColorStateList.valueOf(0xFF795725.toInt()); iconSize = dp(16)
            layoutParams = LinearLayout.LayoutParams(-2, dp(42)).apply { topMargin = dp(10) }
        }
        isi.addView(refresh)
        root.addView(kartu, 1)
        terapkanTema(root, NexRailTampilan.gelap(activity))

        fun muat() {
            if (FirebaseAuth.getInstance().currentUser?.uid != uid) return
            refresh.isEnabled = false
            angkaTiket.text = "…"
            angkaRupiah.text = "…"
            catatan.text = ""
            val db = FirebaseDatabase.getInstance()
            db.getReference("indeks_pengguna").get().addOnSuccessListener { indeks ->
                if (activity.isFinishing || activity.isDestroyed || FirebaseAuth.getInstance().currentUser?.uid != uid) return@addOnSuccessListener
                val pengguna = indeks.children.mapNotNull { it.key }
                if (pengguna.isEmpty()) {
                    angkaTiket.text = "—"
                    angkaRupiah.text = "—"
                    catatan.text = "Akun lama perlu masuk ulang agar pesanan dapat dihitung."
                    refresh.isEnabled = true
                } else {
                    var tersisa = pengguna.size
                    var gagal = 0
                    var tidakValid = 0
                    var tanpaWaktu = 0
                    var perkiraan = 0
                    val hariIni = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Asia/Jakarta")).apply {
                        set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0)
                        set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
                    }
                    val mulaiHari = hariIni.timeInMillis
                    hariIni.add(java.util.Calendar.DAY_OF_MONTH, 1)
                    val akhirHari = hariIni.timeInMillis
                    var tiket = 0L
                    var nilai = 0L
                    for (pemesan in pengguna) {
                        db.getReference("users").child(pemesan).child("pesanan").get()
                            .addOnCompleteListener { task ->
                                if (activity.isFinishing || activity.isDestroyed || FirebaseAuth.getInstance().currentUser?.uid != uid) return@addOnCompleteListener
                                if (!task.isSuccessful) gagal++ else task.result?.children?.forEach { order ->
                                    if (order.child("status").getValue(String::class.java) in listOf("lunas", "selesai")) {
                                        val jumlah = (order.child("jumlah_penumpang").value as? Number)?.toLong()
                                        val harga = (order.child("harga_per_orang").value as? Number)?.toLong()
                                        val dibayar = (order.child("dibayar_epoch").value as? Number)?.toLong()
                                        if (jumlah == null || jumlah !in 1L..6L || harga == null || harga !in 0L..100_000_000L) {
                                            tidakValid++
                                        } else {
                                            if (dibayar != null) {
                                                if (dibayar >= mulaiHari && dibayar < akhirHari) {
                                                    tiket += jumlah
                                                    nilai += harga * jumlah
                                                }
                                            } else {
                                                // Pesanan lama tidak menyimpan waktu bayar. Perkiraan ini
                                                // mengasumsikan batas bayar lama maksimal 20 menit.
                                                val batas = (order.child("batas_bayar_epoch").value as? Number)?.toLong()
                                                val awalPerkiraan = batas?.minus(20L * 60_000L)
                                                val sekarang = System.currentTimeMillis()
                                                when {
                                                    batas == null || awalPerkiraan == null -> tanpaWaktu++
                                                    batas <= mulaiHari -> Unit
                                                    awalPerkiraan >= mulaiHari && batas < akhirHari && awalPerkiraan <= sekarang -> {
                                                        tiket += jumlah
                                                        nilai += harga * jumlah
                                                        perkiraan++
                                                    }
                                                    awalPerkiraan < akhirHari && batas >= mulaiHari -> tanpaWaktu++
                                                }
                                            }
                                        }
                                    }
                                }
                                tersisa--
                                if (tersisa == 0) {
                                    val rupiah = NumberFormat.getNumberInstance(Locale("id", "ID")).format(nilai)
                                    angkaTiket.text = "$tiket"
                                    angkaRupiah.text = "Rp$rupiah"
                                    catatan.text = "Tiket dan pendapatan dari pembayaran simulasi hari ini (WIB), tanpa pesanan batal. Hanya akun terindeks." +
                                        (if (perkiraan > 0) "\n$perkiraan pesanan lama diperkirakan dari batas bayar (asumsi maksimal 20 menit); waktu bayar persis tidak tersimpan." else "") +
                                        (if (tanpaWaktu > 0) "\n$tanpaWaktu pesanan lama tidak bisa dipastikan tanggal bayarnya dan belum dihitung." else "") +
                                        (if (gagal > 0 || tidakValid > 0) "\nData belum lengkap: $gagal akun gagal dimuat, $tidakValid pesanan tidak valid." else "")
                                    refresh.isEnabled = true
                                }
                            }
                    }
                }
            }.addOnFailureListener {
                if (!activity.isFinishing && !activity.isDestroyed) {
                    angkaTiket.text = "—"
                    angkaRupiah.text = "—"
                    catatan.text = "Periksa koneksi dan aturan akses Firebase."
                    refresh.isEnabled = true
                }
            }
        }
        refresh.setOnClickListener { muat() }
        muat()
    }
}
