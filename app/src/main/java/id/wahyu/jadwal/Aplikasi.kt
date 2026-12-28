package id.wahyu.jadwal

import android.app.Application

// Pasang baru langsung Mode Istri. Pemasangan lama (sudah punya data) tidak diubah.
class Aplikasi : Application() {
    override fun onCreate() {
        super.onCreate()
        runCatching { VideoJob.pasang(this) }
        val pref = getSharedPreferences("w", 0)
        if (pref.contains("mode_istri")) return
        val baru = pref.all.isEmpty()
        val e = pref.edit().putBoolean("mode_istri", baru)
        if (baru) {
            e.putBoolean("ingat_haid", true)
                .putBoolean("olahraga_aktif", true)
                .putBoolean("live_aktif", false)
        }
        e.apply()
    }
}
