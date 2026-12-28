package id.wahyu.jadwal

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Settings
import java.io.File

// Menjadwalkan ulang alarm widget, pengingat, dan unduhan otomatis setelah HP selesai restart atau aplikasi di-update
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val aksi = intent.action
        if (aksi == Intent.ACTION_MY_PACKAGE_REPLACED) {
            val pref = context.getSharedPreferences("w", 0)
            val pending = pref.getString("pending_versi_tag", null)
            if (!pending.isNullOrBlank()) {
                pref.edit()
                    .putString("versi_tag", pending)
                    .remove("pending_versi_tag")
                    .apply()
            }
            // Bersihkan file APK sisa update agar memori HP tetap lega
            runCatching { File(context.cacheDir, "update.apk").delete() }
        }
        if (aksi == Intent.ACTION_BOOT_COMPLETED) {
            val pref = context.getSharedPreferences("w", 0)
            if (pref.getBoolean("awake_on", false)) {
                if (Settings.System.canWrite(context)) {
                    val orig = pref.getInt("orig_screen_timeout", 60000)
                    runCatching { Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, orig) }
                }
                pref.edit().putBoolean("awake_on", false).remove("orig_screen_timeout").apply()
            }
        }
        if (aksi == Intent.ACTION_BOOT_COMPLETED || aksi == Intent.ACTION_MY_PACKAGE_REPLACED) {
            segarkanWidget(context)
            PengingatReceiver.jadwalkan(context)
            runCatching { UnduhJob.pasang(context) }
            runCatching { LiveJob.pasang(context) }
            runCatching { VideoJob.pasang(context) }
        }
    }
}
