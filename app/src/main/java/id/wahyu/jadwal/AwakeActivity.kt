package id.wahyu.jadwal

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast

// Tombol layar nyala terus. Lewat Activity agar halaman izin bisa dibuka dari widget
class AwakeActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!Settings.System.canWrite(this)) {
            pesan("Aktifkan izin ini, lalu ketuk lagi tombol di widget")
            runCatching { startActivity(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:$packageName"))) }
            finish()
            return
        }
        val pref = getSharedPreferences("w", 0)
        val kunci = Settings.System.SCREEN_OFF_TIMEOUT
        fun baca() = Settings.System.getInt(contentResolver, kunci, 60000)
        fun tulis(ms: Int) = runCatching { Settings.System.putInt(contentResolver, kunci, ms) }.getOrDefault(false)
        if (pref.getBoolean("awake_on", false)) {
            tulis(pref.getInt("orig_screen_timeout", 60000))
            pref.edit().putBoolean("awake_on", false).remove("orig_screen_timeout").apply()
            pesan("Layar kembali ke setelan semula")
        } else {
            val asli = baca().takeIf { it in 5000..3600000 } ?: 60000
            // Sebagian HP menolak nilai maksimum, jadi coba 30 menit sebagai cadangan
            val berhasil = listOf(Int.MAX_VALUE, 1800000).firstOrNull { tulis(it) && baca() == it }
            if (berhasil != null) {
                pref.edit().putBoolean("awake_on", true).putInt("orig_screen_timeout", asli).apply()
                pesan(if (berhasil == Int.MAX_VALUE) "Layar nyala terus: aktif" else "HP membatasi: layar menyala 30 menit")
            } else {
                tulis(asli)
                pesan("HP ini menolak perubahan waktu layar")
            }
        }
        segarkanWidget(this)
        finish()
    }

    private fun pesan(teks: String) = Toast.makeText(applicationContext, teks, Toast.LENGTH_LONG).show()
}
