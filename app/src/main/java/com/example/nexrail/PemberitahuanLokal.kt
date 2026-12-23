package com.example.nexrail

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import org.json.JSONArray
import org.json.JSONObject

/** Pemberitahuan hasil tindakan pada perangkat ini, dipisahkan per akun. */
object PemberitahuanLokal {
    data class Pesan(val judul: String, val isi: String, val waktu: Long)
    private fun key() = FirebaseAuth.getInstance().currentUser?.uid?.let { "pesan_$it" }
    fun ambil(context: Context): List<Pesan> {
        val key = key() ?: return emptyList()
        val raw = context.getSharedPreferences("nexrail_notifikasi", Context.MODE_PRIVATE).getString(key, "[]")
        return try {
            val data = JSONArray(raw)
            (0 until data.length()).mapNotNull { i -> data.optJSONObject(i)?.let {
                Pesan(it.optString("judul"), it.optString("isi"), it.optLong("waktu"))
            } }.reversed()
        } catch (_: Exception) { emptyList() }
    }
    fun belumDibaca(context: Context): Int {
        val key = key() ?: return 0
        val dibaca = context.getSharedPreferences("nexrail_notifikasi", Context.MODE_PRIVATE).getLong("dibaca_$key", 0L)
        return ambil(context).count { it.waktu > dibaca }
    }
    fun tandaiDibaca(context: Context) {
        val key = key() ?: return
        val terakhir = ambil(context).maxOfOrNull { it.waktu } ?: System.currentTimeMillis()
        context.getSharedPreferences("nexrail_notifikasi", Context.MODE_PRIVATE).edit().putLong("dibaca_$key", terakhir).apply()
    }
    fun simpan(context: Context, judul: String, isi: String) {
        val key = key() ?: return
        val prefs = context.getSharedPreferences("nexrail_notifikasi", Context.MODE_PRIVATE)
        val data = try { JSONArray(prefs.getString(key, "[]")) } catch (_: Exception) { JSONArray() }
        data.put(JSONObject().put("judul", judul).put("isi", isi).put("waktu", System.currentTimeMillis()))
        val hasil = JSONArray()
        for (i in maxOf(0, data.length() - 50) until data.length()) hasil.put(data.get(i))
        prefs.edit().putString(key, hasil.toString()).apply()
    }
}
