package id.wahyu.jadwal

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.os.Bundle
import android.os.PersistableBundle
import android.widget.Toast

// Menyalin lewat Activity tembus pandang, lalu langsung tertutup
class SalinActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val label = intent.getStringExtra("label").orEmpty()
        val isi = getSharedPreferences("w", 0)
            .getString(label, if (label == "TELP") TELP else "").orEmpty()
        if (isi.isEmpty()) {
            Toast.makeText(this, "Isi dulu $label di aplikasi", Toast.LENGTH_SHORT).show()
        } else {
            getSystemService(ClipboardManager::class.java)
                .setPrimaryClip(ClipData.newPlainText(label, isi).apply {
                    // Android 13+: sembunyikan isi KEY dari pratinjau clipboard
                    if (label == "KEY") description.extras = PersistableBundle().apply {
                        putBoolean("android.content.extra.IS_SENSITIVE", true)
                    }
                })
            val pesan = if (label == "KEY") "KEY disalin" else "$label disalin: $isi"
            Toast.makeText(this, pesan, Toast.LENGTH_SHORT).show()
        }
        finish()
    }
}
