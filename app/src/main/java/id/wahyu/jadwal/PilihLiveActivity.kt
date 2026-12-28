package id.wahyu.jadwal

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle

// Dialog pemilih channel bila lebih dari 1 channel YouTube sedang LIVE bersamaan
class PilihLiveActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val raw = getSharedPreferences("w", 0).getString("yt_live", "").orEmpty().trim()
        val list = raw.lines().mapNotNull { b ->
            val p = b.split("|", limit = 2)
            if (p.size >= 2 && p[0].isNotBlank() && p[1].isNotBlank()) p[0] to p[1] else null
        }
        if (list.isEmpty()) {
            finish()
            return
        }
        if (list.size == 1) {
            runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(list[0].second))) }
            finish()
            return
        }
        val labels = list.map { "🔴 ${it.first}" }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Pilih Siaran LIVE")
            .setItems(labels) { _, i ->
                runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(list[i].second))) }
                finish()
            }
            .setNegativeButton("Tutup") { _, _ -> finish() }
            .setOnCancelListener { finish() }
            .show()
    }
}
