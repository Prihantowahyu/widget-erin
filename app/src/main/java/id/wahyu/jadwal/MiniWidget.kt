package id.wahyu.jadwal

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.widget.RemoteViews
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.util.Calendar

// Widget ringkas 4x2: Jam, countdown sholat berikutnya, dan 1 jadwal terdekat
class MiniWidget : AppWidgetProvider() {
    companion object {
        private fun pendingUpdate(context: Context, ids: IntArray): PendingIntent {
            val tap = Intent(context, MiniWidget::class.java)
                .setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            return PendingIntent.getBroadcast(
                context, 101, tap, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }

    override fun onDisabled(context: Context) {
        context.getSystemService(AlarmManager::class.java).cancel(pendingUpdate(context, intArrayOf()))
        super.onDisabled(context)
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        if (ids.isEmpty()) return
        val pref = context.getSharedPreferences("w", 0)
        val now = Calendar.getInstance()
        val today = LocalDate.of(now.get(Calendar.YEAR), now.get(Calendar.MONTH) + 1, now.get(Calendar.DAY_OF_MONTH))
        val day = now.get(Calendar.DAY_OF_WEEK)
        val menit = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val hari = arrayOf("Minggu", "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu")
        val bulan = arrayOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")

        val v = RemoteViews(context.packageName, R.layout.widget_mini)
        val latar = intArrayOf(R.drawable.bg0, R.drawable.bg1, R.drawable.bg2)
        val malamOtomatis = pref.getBoolean("mode_malam", false) && (menit >= 21 * 60 || menit < 4 * 60 + 30)
        val bgIdx = if (malamOtomatis) 2 else pref.getInt("bg", 1).coerceIn(0, 2)
        v.setInt(R.id.mini_root, "setBackgroundResource", latar[bgIdx])
        val hb = arrayOf("Muharram", "Safar", "Rabiul Awal", "Rabiul Akhir", "Jumadil Awal", "Jumadil Akhir", "Rajab", "Syaban", "Ramadhan", "Syawal", "Dzulqadah", "Dzulhijjah")
        val h = HijrahDate.from(today.plusDays(pref.getInt("hijri", 0).toLong()))
        val tglH = "${h.get(ChronoField.DAY_OF_MONTH)} ${hb[h.get(ChronoField.MONTH_OF_YEAR) - 1]} ${h.get(ChronoField.YEAR)} H"
        v.setTextViewText(R.id.mini_tgl, "${hari[day - 1]}, ${today.dayOfMonth} ${bulan[today.monthValue - 1]} • $tglH")

        val kota = kotaAktif(pref)
        val nama = arrayOf("Subuh", "Dhuha", "Dzuhur", "Ashar", "Maghrib", "Isya")
        val simpanan = pref.getString("online", "").orEmpty()
        val s = pilihWaktu(simpanan, today.toString(), sholat(now, kota.lat, kota.lon, kota.tz)).first.copyOf(6)
        var n = s.indexOfFirst { it > menit }
        val target: Int
        if (n < 0) {
            n = 0
            val calBesok = (now.clone() as Calendar).apply { add(Calendar.DATE, 1) }
            target = pilihWaktu(simpanan, today.plusDays(1).toString(), sholat(calBesok, kota.lat, kota.lon, kota.tz)).first[0] + 1440
        } else target = s[n]
        val sisa = ((target - menit) * 60000L - now.get(Calendar.SECOND) * 1000L).coerceAtLeast(0L)
        v.setChronometerCountDown(R.id.mini_hitung, true)
        v.setChronometer(R.id.mini_hitung, SystemClock.elapsedRealtime() + sisa, "${nama[n]}  %s", true)

        val jadwalRutin = pref.getString("jadwal", null)?.let { bacaJadwal(it) } ?: JADWAL
        val jadwalHarian = bacaJadwalHarian(pref.getString("jadwal_harian", "").orEmpty())
        val list = gabungJadwalTanggal(jadwalRutin, jadwalHarian, today, day)
        val aktif = list.firstOrNull { menit < menitJam(it.selesai) }
        val teksJadwal = if (aktif != null) {
            val tag = if (menit >= menitJam(aktif.mulai)) "▶ " else "• "
            val kh = if (aktif.harian) "[H] " else ""
            "$tag${aktif.mulai}  $kh${aktif.nama}"
        } else {
            val hariBesok = day % 7 + 1
            val besokPertama = gabungJadwalTanggal(jadwalRutin, jadwalHarian, today.plusDays(1), hariBesok).firstOrNull()
            if (besokPertama != null) "Besok ${besokPertama.mulai}  ${if (besokPertama.harian) "[H] " else ""}${besokPertama.nama}"
            else "Tidak ada jadwal hari ini"
        }
        v.setTextViewText(R.id.mini_jadwal, teksJadwal)

        val bukaSet = PendingIntent.getActivity(
            context, 102, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        v.setOnClickPendingIntent(R.id.mini_set, bukaSet)

        val pi = pendingUpdate(context, ids)
        v.setOnClickPendingIntent(R.id.mini_clock, pi)
        val jeda = ((menitBerikut(menit, target, list) - menit) * 60000L - now.get(Calendar.SECOND) * 1000L)
            .coerceAtLeast(15000L)
        val am = context.getSystemService(AlarmManager::class.java)
        val kapan = System.currentTimeMillis() + jeda + 1000
        if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms())
            am.setExactAndAllowWhileIdle(AlarmManager.RTC, kapan, pi)
        else am.setAndAllowWhileIdle(AlarmManager.RTC, kapan, pi)

        ids.forEach { manager.updateAppWidget(it, v) }
    }
}
