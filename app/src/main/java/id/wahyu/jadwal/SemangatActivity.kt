package id.wahyu.jadwal

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle

class SemangatActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pref = getSharedPreferences("w", 0)
        val syukur = syukurHariIni(pref).mapIndexed { i, s -> "${i + 1}. $s" }.joinToString("\n")
        AlertDialog.Builder(this)
            .setTitle("3 hal yang patut disyukuri")
            .setMessage("$syukur\n\nSaran hari ini:\n${saranHariIni(pref)}")
            .setPositiveButton("Alhamdulillah") { _, _ -> finish() }
            .setOnCancelListener { finish() }
            .show()
    }
}
