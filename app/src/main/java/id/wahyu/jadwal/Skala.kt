package id.wahyu.jadwal

import android.content.SharedPreferences

// Pilihan ukuran widget (persen). Layout widget_sNNN.xml (biru) dan widget_pNNN.xml (pink) dibuat oleh tools/buat_layout.py
val PILIHAN_SKALA = intArrayOf(70, 80, 90, 100, 110, 120, 130, 140)

fun skalaWidget(pref: SharedPreferences): Int =
    pref.getInt("skala", 100).takeIf { it in PILIHAN_SKALA } ?: 100

fun layoutWidget(pref: SharedPreferences): Int {
    val pink = pref.getBoolean("mode_istri", false)
    return when (skalaWidget(pref)) {
        70 -> if (pink) R.layout.widget_p070 else R.layout.widget_s070
        80 -> if (pink) R.layout.widget_p080 else R.layout.widget_s080
        90 -> if (pink) R.layout.widget_p090 else R.layout.widget_s090
        110 -> if (pink) R.layout.widget_p110 else R.layout.widget_s110
        120 -> if (pink) R.layout.widget_p120 else R.layout.widget_s120
        130 -> if (pink) R.layout.widget_p130 else R.layout.widget_s130
        140 -> if (pink) R.layout.widget_p140 else R.layout.widget_s140
        else -> if (pink) R.layout.widget_p100 else R.layout.widget
    }
}
