package id.wahyu.jadwal

import android.app.Activity
import android.app.AlertDialog
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Bundle
import android.widget.RemoteViews
import android.widget.Toast

// Dialog konfirmasi ringan supaya hitungan tasbih tidak sengaja ter-reset
class KonfirmasiTasbihActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pref = getSharedPreferences("w", 0)
        val sekarang = pref.getInt("tasbih", 0)
        if (sekarang == 0) {
            Toast.makeText(this, "Hitungan tasbih sudah 0", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        AlertDialog.Builder(this)
            .setTitle("Ulangi hitungan tasbih?")
            .setMessage("Hitungan saat ini: $sekarang. Yakin ingin mengulang dari 0?")
            .setPositiveButton("Ulang") { _, _ ->
                val mode = pref.getInt("tasbih_mode", 0)
                pref.edit().putInt("tasbih", 0).apply()
                val v = RemoteViews(packageName, layoutWidget(pref))
                v.setTextViewText(R.id.tasbih, teksTasbih(0, mode))
                val m = AppWidgetManager.getInstance(this)
                m.partiallyUpdateAppWidget(m.getAppWidgetIds(ComponentName(this, JadwalWidget::class.java)), v)
                Toast.makeText(this, "Tasbih diulang ke 0", Toast.LENGTH_SHORT).show()
                finish()
            }
            .setNegativeButton("Batal") { _, _ -> finish() }
            .setOnCancelListener { finish() }
            .show()
    }
}
