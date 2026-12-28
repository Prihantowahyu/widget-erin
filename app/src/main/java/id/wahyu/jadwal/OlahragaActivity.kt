package id.wahyu.jadwal

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.widget.Toast
import java.time.LocalDate

// Panduan gerakan hari ini, dibuka dari widget
class OlahragaActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pref = getSharedPreferences("w", 0)
        val hariIni = LocalDate.now()
        val g = gerakanHariIni(pref, hariIni)
        val sudah = sudahOlahraga(pref, hariIni)
        AlertDialog.Builder(this)
            .setTitle("${g.nama} (${g.menit} menit)")
            .setMessage("${g.langkah}\n\nHentikan kalau nyeri, pusing, atau sesak.")
            .setPositiveButton(if (sudah) "Batalkan tanda selesai" else "Selesai ✓") { _, _ ->
                tandaiOlahraga(pref, hariIni, !sudah)
                Toast.makeText(this, if (sudah) "Tanda dibatalkan" else "Alhamdulillah, tercatat", Toast.LENGTH_SHORT).show()
                segarkanWidget(this)
                PengingatReceiver.jadwalkan(this)
                finish()
            }
            .setNegativeButton("Tutup") { _, _ -> finish() }
            .setOnCancelListener { finish() }
            .show()
    }
}
