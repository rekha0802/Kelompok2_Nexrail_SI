package com.example.nexrail

import com.google.firebase.database.FirebaseDatabase
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/** Jadwal simulasi; konfigurasi harian tidak mengubah tiket yang sudah dibuat. */
object JadwalHarian {
    data class Kereta(val nomor: String, val maju: Boolean, val offset: Int, val peron: Int, val aktif: Boolean = true)
    private val zona = TimeZone.getTimeZone("Asia/Jakarta")
    private fun format(pattern: String) = SimpleDateFormat(pattern, Locale.US).apply { timeZone = zona; isLenient = false }
    fun kunci(tanggal: String): String? {
        return try {
            val t = format("dd/MM/yyyy").parse(tanggal) ?: return null
            if (format("dd/MM/yyyy").format(t) != tanggal) null else format("yyyy-MM-dd").format(t)
        } catch (_: Exception) { null }
    }
    fun hariIni(): String = format("dd/MM/yyyy").format(Calendar.getInstance(zona).time)
    fun tanggalKe(tanggal: String, tambah: Int): String? {
        val t = try { format("dd/MM/yyyy").parse(tanggal) } catch (_: Exception) { null } ?: return null
        val c = Calendar.getInstance(zona).apply { time = t; add(Calendar.DAY_OF_MONTH, tambah) }
        return format("dd/MM/yyyy").format(c.time)
    }
    private fun dasar(): MutableMap<String, Kereta> {
        val hasil = mutableMapOf<String, Kereta>()
        for (maju in listOf(true, false)) for (i in JadwalDasar.urutanKereta) {
            val nomor = "NR-${(if (maju) 101 else 201) + i}"
            hasil[nomor] = Kereta(nomor, maju, JadwalDasar.offset(i), JadwalDasar.peron(i, maju))
        }
        return hasil
    }
    fun ambil(tanggal: String, selesai: (List<Kereta>?, String?) -> Unit) {
        val key = kunci(tanggal) ?: run { selesai(null, "Tanggal tidak valid."); return }
        JadwalFirebase.ambilTanggal(tanggal) { pengecualian, error ->
            if (pengecualian == null) { selesai(null, error); return@ambilTanggal }
            FirebaseDatabase.getInstance().getReference("operasional/jadwal/harian").child(key).get()
                .addOnSuccessListener { snapshot ->
                    val daftar = dasar()
                    for ((nomor, menit) in pengecualian) daftar[nomor]?.let { daftar[nomor] = it.copy(offset = it.offset + menit) }
                    for (item in snapshot.children) {
                        val nomor = item.key.orEmpty()
                        val kode = nomor.removePrefix("NR-").toIntOrNull()
                        val offset = item.child("offset").getValue(Int::class.java)
                        val peron = item.child("peron").getValue(Int::class.java)
                        val aktif = item.child("aktif").getValue(Boolean::class.java)
                        if (!nomor.matches(Regex("NR-[12][0-9]{2}")) || kode == null || offset == null || offset !in 0..720 || peron == null || peron !in 1..4 || aktif == null) {
                            selesai(null, "Data jadwal tidak valid. Hubungi admin."); return@addOnSuccessListener
                        }
                        val maju = kode < 200
                        if ((maju && peron !in 1..2) || (!maju && peron !in 3..4)) { selesai(null, "Peron jadwal tidak valid."); return@addOnSuccessListener }
                        daftar[nomor] = Kereta(nomor, maju, offset, peron, aktif)
                    }
                    selesai(daftar.values.sortedBy { it.offset }, null)
                }.addOnFailureListener { selesai(null, "Jadwal belum dapat dimuat. Periksa koneksi dan aturan Firebase.") }
        }
    }
}
