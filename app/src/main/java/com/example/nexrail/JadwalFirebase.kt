package com.example.nexrail

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/** Pengecualian jadwal simulasi per tanggal dan nomor kereta. */
object JadwalFirebase {
    private val ref get() = FirebaseDatabase.getInstance()
        .getReference("operasional").child("jadwal").child("pengecualian")

    private fun kunciTanggal(tanggal: String): String? {
        if (!tanggal.matches(Regex("[0-9]{2}/[0-9]{2}/[0-9]{4}"))) return null
        val format = SimpleDateFormat("dd/MM/yyyy", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("Asia/Jakarta")
            isLenient = false
        }
        val tanggalValid = try { format.parse(tanggal) } catch (_: Exception) { null } ?: return null
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("Asia/Jakarta")
        }.format(tanggalValid)
    }

    fun ambilTanggal(tanggal: String, selesai: (Map<String, Int>?, String?) -> Unit) {
        val kunci = kunciTanggal(tanggal)
        if (kunci == null) {
            selesai(null, "Tanggal jadwal tidak valid.")
            return
        }
        ref.child(kunci).get().addOnSuccessListener { data ->
            val hasil = mutableMapOf<String, Int>()
            for (kereta in data.children) {
                val nomor = kereta.key ?: continue
                val menit = kereta.getValue(Long::class.java)
                if (!nomor.matches(Regex("NR-[12][0-9]{2}")) || menit == null || menit !in -20L..20L) {
                    selesai(null, "Data perubahan jadwal tidak valid. Hubungi admin.")
                    return@addOnSuccessListener
                }
                hasil[nomor] = menit.toInt()
            }
            selesai(hasil, null)
        }.addOnFailureListener {
            selesai(null, "Jadwal belum dapat dimuat. Periksa koneksi dan Rules Firebase.")
        }
    }

    fun simpanPengecualian(tanggal: String, nomor: String, menit: Int, selesai: (Boolean, String?) -> Unit) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        val kunci = kunciTanggal(tanggal)
        if (uid == null || kunci == null || !nomor.matches(Regex("NR-[12][0-9]{2}")) || menit !in -20..20) {
            selesai(false, "Sesi atau data jadwal tidak valid.")
            return
        }
        val tujuan = ref.child(kunci).child(nomor)
        val tugas = if (menit == 0) tujuan.removeValue() else tujuan.setValue(menit)
        tugas.addOnSuccessListener {
            selesai(true, null)
        }.addOnFailureListener {
            selesai(false, "Perubahan jadwal gagal disimpan. Periksa koneksi dan akses admin.")
        }
    }
}