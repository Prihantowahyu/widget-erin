package id.wahyu.jadwal

import android.app.ActivityManager
import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.os.BatteryManager
import android.os.Build
import android.os.StatFs
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.Settings
import android.text.Html
import android.text.TextUtils
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import android.widget.Toast
import java.io.File
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.util.Calendar

const val AWAL = ""

const val TELP = ""

class JadwalWidget : AppWidgetProvider() {
    companion object {
        private var cacheFoto: Bitmap? = null
        private var cacheFotoWaktu: Long = -1L

        private fun ambilFoto(context: Context): Bitmap? {
            val f = File(context.filesDir, "foto.png")
            if (!f.exists()) {
                cacheFoto = null
                cacheFotoWaktu = -1L
                return null
            }
            val mod = f.lastModified()
            if (cacheFoto != null && cacheFotoWaktu == mod) return cacheFoto
            cacheFoto = BitmapFactory.decodeFile(f.path)
            cacheFotoWaktu = mod
            return cacheFoto
        }

        private fun pendingUpdate(context: Context, ids: IntArray): PendingIntent {
            val tap = Intent(context, JadwalWidget::class.java)
                .setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            return PendingIntent.getBroadcast(
                context, 0, tap, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }

    override fun onDisabled(context: Context) {
        context.getSystemService(AlarmManager::class.java).cancel(pendingUpdate(context, intArrayOf()))
        PengingatReceiver.batalkan(context)
        UnduhJob.batal(context)
        LiveJob.batal(context)
        val pref = context.getSharedPreferences("w", 0)
        if (pref.getBoolean("awake_on", false) && Settings.System.canWrite(context)) {
            val orig = pref.getInt("orig_screen_timeout", 60000)
            runCatching { Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, orig) }
            pref.edit().putBoolean("awake_on", false).remove("orig_screen_timeout").apply()
        }
        super.onDisabled(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        val data = context.getSharedPreferences("w", 0)
        when (intent.action) {
            "profil" -> {
                data.edit().putBoolean("tampil", !data.getBoolean("tampil", true)).apply()
                segarkanWidget(context)
            }
            "toggle_key" -> {
                data.edit().putBoolean("key_tampil", !data.getBoolean("key_tampil", false)).apply()
                segarkanWidget(context)
            }
            "toggle_telp" -> {
                data.edit().putBoolean("telp_tampil", !data.getBoolean("telp_tampil", false)).apply()
                segarkanWidget(context)
            }
            "tab0", "tab1", "tab2" -> {
                data.edit().putInt("tab", intent.action!!.last().digitToInt()).apply()
                segarkanWidget(context)
            }
            "refresh_manual" -> {
                runCatching { VideoJob.sekarang(context) }
                segarkanWidget(context)
                val appCtx = context.applicationContext
                val pending = goAsync()
                kotlin.concurrent.thread {
                    try {
                        if (appCtx.getSharedPreferences("w", 0).getBoolean("live_aktif", true)) {
                            runCatching { cekSemuaLiveYoutube(appCtx) }
                        }
                        runCatching { cekPostinganBlog(appCtx) }
                        segarkanWidget(appCtx)
                    } finally {
                        pending.finish()
                    }
                }
            }
            "tasbih", "ulang" -> {
                val mode = data.getInt("tasbih_mode", 0)
                val n = if (intent.action == "ulang") 0 else data.getInt("tasbih", 0) + 1
                data.edit().putInt("tasbih", n).apply()
                // Hanya perbarui teks tasbih supaya ketukan terasa cepat
                val v = RemoteViews(context.packageName, layoutWidget(data))
                v.setTextViewText(R.id.tasbih, teksTasbih(n, mode))
                val m = AppWidgetManager.getInstance(context)
                m.partiallyUpdateAppWidget(m.getAppWidgetIds(ComponentName(context, JadwalWidget::class.java)), v)
                val vib = context.getSystemService(Vibrator::class.java)
                val selesai = selesaiTasbih(n, mode)
                if (selesai != null) {
                    Toast.makeText(context, selesai, Toast.LENGTH_SHORT).show()
                    @Suppress("DEPRECATION")
                    vib?.vibrate(
                        VibrationEffect.createOneShot(300, VibrationEffect.DEFAULT_AMPLITUDE),
                        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build()
                    )
                } else if (intent.action == "tasbih") {
                    vib?.vibrate(VibrationEffect.createOneShot(20, 80))
                }
            }
            "air" -> {
                val hariIni = LocalDate.now().toString()
                val n = if (data.getString("air_tgl", "") == hariIni) data.getInt("air_n", 0) else 0
                data.edit().putString("air_tgl", hariIni).putInt("air_n", n + 1).apply()
                segarkanWidget(context)
            }
            else -> super.onReceive(context, intent)
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        if (ids.isEmpty()) return
        val pref = context.getSharedPreferences("w", 0)

        // Ambil satu snapshot waktu agar tidak terjadi beda tanggal tepat saat 23:59:59 -> 00:00:00
        val now = Calendar.getInstance()
        val today = LocalDate.of(now.get(Calendar.YEAR), now.get(Calendar.MONTH) + 1, now.get(Calendar.DAY_OF_MONTH))
        val day = now.get(Calendar.DAY_OF_WEEK)
        val menit = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)

        val hari = arrayOf("Minggu", "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu")
        val bulan = arrayOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")
        val hb = arrayOf("Muharram", "Safar", "Rabiul Awal", "Rabiul Akhir", "Jumadil Awal", "Jumadil Akhir", "Rajab", "Syaban", "Ramadhan", "Syawal", "Dzulqadah", "Dzulhijjah")
        val v = RemoteViews(context.packageName, layoutWidget(pref))
        // Tema pink untuk Mode Istri: latar dan warna yang diatur dari kode
        val temaPink = pref.getBoolean("mode_istri", false)
        val latarKotak = if (temaPink) R.drawable.blue_p else R.drawable.blue
        fun warnaTema(html: String) = if (!temaPink) html
            else html.replace("#7DD3FC", "#F9A8D4").replace("#5EEAD4", "#F0ABFC")

        val foto = ambilFoto(context)
        if (foto != null) {
            v.setImageViewBitmap(R.id.foto, foto)
            v.setViewVisibility(R.id.foto, View.VISIBLE)
        } else {
            v.setViewVisibility(R.id.foto, View.GONE)
        }

        val koreksi = pref.getInt("hijri", 0).toLong()
        val h = HijrahDate.from(today.plusDays(koreksi))
        v.setTextViewText(
            R.id.judul,
            "${hari[day - 1]} ${pasaranJawa(today)}, ${today.dayOfMonth} ${bulan[today.monthValue - 1]} ${today.year}\n${h.get(ChronoField.DAY_OF_MONTH)} ${hb[h.get(ChronoField.MONTH_OF_YEAR) - 1]} ${h.get(ChronoField.YEAR)} H"
        )
        val sapa = when (menit / 60) { in 4..10 -> "pagi"; in 11..14 -> "siang"; in 15..17 -> "sore"; else -> "malam" }
        val namaSapa = pref.getString("sapa_nama", "").orEmpty().trim()
        v.setTextViewText(R.id.salam, if (namaSapa.isNotEmpty()) "Selamat $sapa, $namaSapa" else "Selamat $sapa")

        val kota = kotaAktif(pref)
        val nama = arrayOf("Subuh", "Dhuha", "Dzuhur", "Ashar", "Maghrib", "Isya")
        val simpanan = pref.getString("online", "").orEmpty()
        val (waktu, resmi) = pilihWaktu(simpanan, today.toString(), sholat(now, kota.lat, kota.lon, kota.tz))
        val s = waktu.copyOf(6)
        runCatching { UnduhJob.pasang(context) }
        runCatching { LiveJob.pasang(context) }

        val liveRaw = pref.getString("yt_live", "").orEmpty().trim()
        val liveList = liveRaw.lines().mapNotNull { b ->
            val p = b.split("|", limit = 2)
            if (p.size >= 2 && p[0].isNotBlank() && p[1].isNotBlank()) p[0] to p[1] else null
        }
        if (liveList.isNotEmpty()) {
            val teksLive = "🔴 LIVE: " + liveList.joinToString("  •  ") { it.first }
            v.setTextViewText(R.id.box_live, teksLive)
            v.setViewVisibility(R.id.box_live, View.VISIBLE)
            val liveIntent = if (liveList.size == 1) {
                Intent(Intent.ACTION_VIEW, android.net.Uri.parse(liveList.first().second))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            } else {
                Intent(context, PilihLiveActivity::class.java)
            }
            v.setOnClickPendingIntent(
                R.id.box_live,
                PendingIntent.getActivity(
                    context, 75, liveIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
        } else {
            v.setViewVisibility(R.id.box_live, View.GONE)
        }

        var n = s.indexOfFirst { it > menit }
        val target: Int
        if (n < 0) {
            n = 0
            val calBesok = (now.clone() as Calendar).apply { add(Calendar.DATE, 1) }
            val hitungBesok = sholat(calBesok, kota.lat, kota.lon, kota.tz)
            target = pilihWaktu(simpanan, today.plusDays(1).toString(), hitungBesok).first[0] + 1440
        } else target = s[n]
        val sisa = ((target - menit) * 60000L - now.get(Calendar.SECOND) * 1000L).coerceAtLeast(0L)
        v.setChronometerCountDown(R.id.hitung, true)
        v.setChronometer(R.id.hitung, SystemClock.elapsedRealtime() + sisa, "Menuju ${nama[n]}  %s", true)
        intArrayOf(R.id.p0, R.id.p1, R.id.p2, R.id.p3, R.id.p4, R.id.p5).forEachIndexed { i, id ->
            v.setTextViewText(id, "${nama[i]}\n%02d.%02d".format(s[i] / 60, s[i] % 60))
            v.setTextColor(id, if (i == n) 0xFFFCD34D.toInt() else if (temaPink) 0xFFF5D0E6.toInt() else 0xFFAFC6E8.toInt())
        }

        // Imsak 10 menit sebelum Subuh. Sekitar pergantian bulan Hijriah, ingatkan cek ikhbar rukyat
        val imsak = waktu[6]
        val awalBulan = h.get(ChronoField.DAY_OF_MONTH).let { it >= 29 || it == 1 }
        val labelKota = kota.nama.removePrefix("KOTA ").removePrefix("KAB. ").lowercase()
            .replaceFirstChar { it.uppercase() }
        v.setTextViewText(
            R.id.imsak,
            "Imsak %02d.%02d".format(imsak / 60, imsak % 60) +
                "  •  $labelKota" +
                (if (resmi) " (Kemenag)" else " (hitungan)") +
                if (awalBulan) "\nAwal bulan Hijriah: cek ikhbar LF PBNU" else ""
        )

        val berkas = pref.getString("jadwal", null)
        val jadwalRutin = berkas?.let { bacaJadwal(it) } ?: JADWAL
        val jadwalHarian = bacaJadwalHarian(pref.getString("jadwal_harian", "").orEmpty())
        val list = gabungJadwalTanggal(jadwalRutin, jadwalHarian, today, day)
        // Semua jadwal hari ini selesai: tampilkan jadwal besok
        val besok = list.isNotEmpty() && list.all { menit >= menitJam(it.selesai) }
        val hariBesok = day % 7 + 1
        val tampilList = if (besok) gabungJadwalTanggal(jadwalRutin, jadwalHarian, today.plusDays(1), hariBesok) else list
        val judulJadwal = if (besok) "JADWAL BESOK (${hari[hariBesok - 1].uppercase()})" else "JADWAL HARI INI"
        val isi = if (tampilList.isEmpty()) "Tidak ada jadwal" else tampilList.joinToString("<br>") {
            val mMulai = menitJam(it.mulai)
            val mSelesai = menitJam(it.selesai)
            val penandaHarian = if (it.harian) "<font color='#FCD34D'>[H]</font> " else ""
            val teks = "${it.mulai}&nbsp;&nbsp;$penandaHarian${TextUtils.htmlEncode(it.nama)}"
            if (!besok && menit >= mSelesai) "<font color='#94A3B8'>✓ $teks</font>"
            else if (!besok && menit >= mMulai) {
                val sisaMnt = mSelesai - menit
                val labelSisa = if (sisaMnt >= 60) "${sisaMnt / 60}j ${sisaMnt % 60}m" else "${sisaMnt} mnt"
                "<font color='#5EEAD4'><b>▶ $teks</b></font> <font color='#FCD34D'>(sisa $labelSisa)</font>"
            } else "• $teks"
        }
        v.setViewVisibility(R.id.box_jadwal, if (tampilList.isEmpty() && pref.getBoolean("mode_istri", false)) View.GONE else View.VISIBLE)
        v.setTextViewText(
            R.id.jadwal,
            Html.fromHtml(
                warnaTema(
                    if (tampilList.isEmpty()) "<small><font color='#7DD3FC'><b>$judulJadwal:</b></font> tidak ada</small>"
                    else "<font color='#7DD3FC'><b>$judulJadwal</b></font><br>$isi"
                ),
                Html.FROM_HTML_MODE_LEGACY
            )
        )

        val aktif = catatanAktif(pref.getString("note", AWAL).orEmpty(), today)
        val noteHtml = formatCatatanHtml(aktif, today)
        v.setTextViewText(
            R.id.catatan,
            Html.fromHtml(
                if (aktif.isBlank()) "<small><font color='#FCA5A5'><b>DEADLINE &amp; CATATAN:</b></font> tidak ada</small>"
                else "<font color='#FCA5A5'><b>DEADLINE &amp; CATATAN</b></font><br>$noteHtml",
                Html.FROM_HTML_MODE_LEGACY
            )
        )
        val bukaTugas = PendingIntent.getActivity(
            context, 50, Intent(context, SelesaiTugasActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        v.setOnClickPendingIntent(R.id.box_catatan, bukaTugas)
        val bukaSet = PendingIntent.getActivity(
            context, 51, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        v.setOnClickPendingIntent(R.id.btn_set, bukaSet)

        val bannerText = teksBannerHarian(today, menit, koreksi)
        if (bannerText != null) {
            v.setTextViewText(R.id.banner, bannerText)
            v.setViewVisibility(R.id.banner, View.VISIBLE)
        } else {
            v.setViewVisibility(R.id.banner, View.GONE)
        }

        val latar = if (temaPink) intArrayOf(R.drawable.bg0_p, R.drawable.bg1_p, R.drawable.bg2_p)
            else intArrayOf(R.drawable.bg0, R.drawable.bg1, R.drawable.bg2)
        val malamOtomatis = pref.getBoolean("mode_malam", false) && (menit >= 21 * 60 || menit < 4 * 60 + 30)
        val bgIdx = if (malamOtomatis) 2 else pref.getInt("bg", 1).coerceIn(0, 2)
        v.setInt(R.id.root, "setBackgroundResource", latar[bgIdx])

        val puasaHariIni = labelPuasaSunnah(today, koreksi)
        val puasaText = if (puasaHariIni != null) {
            "Hari ini: $puasaHariIni"
        } else {
            val puasa = (1L..60L).map { today.plusDays(it) }.firstOrNull { labelPuasaSunnah(it, koreksi) != null }
            if (puasa == null) "" else {
                val lbl = labelPuasaSunnah(puasa, koreksi)
                "Puasa terdekat: $lbl (${hari[puasa.dayOfWeek.value % 7]}, ${puasa.dayOfMonth} ${bulan[puasa.monthValue - 1]})"
            }
        }
        v.setTextViewText(R.id.puasa, puasaText)
        v.setTextColor(R.id.puasa, if (puasaHariIni != null) 0xFFFCD34D.toInt() else 0xFF86EFAC.toInt())

        val mem = ActivityManager.MemoryInfo()
        context.getSystemService(ActivityManager::class.java).getMemoryInfo(mem)
        val disk = StatFs(context.filesDir.path)
        val bat = context.getSystemService(BatteryManager::class.java)
            .getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)
        val ramPct = if (mem.totalMem > 0) (100 - mem.availMem * 100 / mem.totalMem).toInt().coerceIn(0, 100) else 0
        val diskPct = if (disk.totalBytes > 0) (100 - disk.availableBytes * 100 / disk.totalBytes).toInt().coerceIn(0, 100) else 0
        val nilai = intArrayOf(bat, ramPct, diskPct)
        val lab = arrayOf("BAT", "RAM", "MEM")
        val tid = intArrayOf(R.id.t0, R.id.t1, R.id.t2)
        val bid = intArrayOf(R.id.b0, R.id.b1, R.id.b2)
        val mid = intArrayOf(R.id.m0, R.id.m1, R.id.m2)
        val aksiPengaturan = arrayOf(
            Settings.ACTION_BATTERY_SAVER_SETTINGS,
            Settings.ACTION_APPLICATION_SETTINGS,
            Settings.ACTION_INTERNAL_STORAGE_SETTINGS
        )
        val warnaStatus = intArrayOf(
            when { bat <= 20 -> 0xFFFCA5A5.toInt(); bat <= 35 -> 0xFFFCD34D.toInt(); else -> 0xFFDCEBFF.toInt() },
            when { ramPct >= 85 -> 0xFFFCA5A5.toInt(); ramPct >= 75 -> 0xFFFCD34D.toInt(); else -> 0xFFDCEBFF.toInt() },
            when { diskPct >= 90 -> 0xFFFCA5A5.toInt(); diskPct >= 80 -> 0xFFFCD34D.toInt(); else -> 0xFFDCEBFF.toInt() }
        )
        for (i in 0..2) {
            v.setTextViewText(tid[i], "${lab[i]} ${nilai[i]}%")
            v.setTextColor(tid[i], warnaStatus[i])
            v.setProgressBar(bid[i], 100, nilai[i], false)
            val setIntent = Intent(aksiPengaturan[i]).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            v.setOnClickPendingIntent(
                mid[i],
                PendingIntent.getActivity(
                    context, 60 + i, setIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
        }

        val pi = pendingUpdate(context, ids)
        v.setOnClickPendingIntent(R.id.clock, pi)
        val jedaJadwal = ((menitBerikut(menit, target, list) - menit) * 60000L - now.get(Calendar.SECOND) * 1000L)
            .coerceAtLeast(15000L)
        val intervalMnt = pref.getInt("kutipan_interval", 15)
        val jeda = if (intervalMnt > 0) {
            val stepMs = intervalMnt * 60000L
            val sisaKutipan = stepMs - (System.currentTimeMillis() % stepMs)
            minOf(jedaJadwal, sisaKutipan.coerceAtLeast(15000L))
        } else jedaJadwal
        val alarm = context.getSystemService(AlarmManager::class.java)
        val kapan = System.currentTimeMillis() + jeda + 1000
        if (Build.VERSION.SDK_INT < 31 || alarm.canScheduleExactAlarms())
            alarm.setExactAndAllowWhileIdle(AlarmManager.RTC, kapan, pi)
        else alarm.setAndAllowWhileIdle(AlarmManager.RTC, kapan, pi)

        val tampil = pref.getBoolean("tampil", true)
        val keyTampil = pref.getBoolean("key_tampil", false)
        val telpTampil = pref.getBoolean("telp_tampil", false)
        val awakeOn = pref.getBoolean("awake_on", false)
        v.setImageViewResource(R.id.btn_awake, if (awakeOn) R.drawable.ic_screen_on else R.drawable.ic_screen_off)
        v.setInt(R.id.btn_awake, "setBackgroundResource", if (awakeOn) R.drawable.gold else latarKotak)
        v.setTextViewText(R.id.profil, "PROFIL AKADEMIK  [ ${if (tampil) "SEMBUNYIKAN" else "TAMPILKAN"} ]")
        v.setViewVisibility(R.id.kotak, if (tampil) View.VISIBLE else View.GONE)
        v.setViewVisibility(R.id.k3, if (tampil && telpTampil) View.VISIBLE else View.GONE)
        v.setViewVisibility(R.id.btn_telp, if (tampil) View.VISIBLE else View.GONE)
        v.setInt(R.id.btn_telp, "setBackgroundResource", if (telpTampil) R.drawable.gold else latarKotak)
        v.setViewVisibility(R.id.btn_key, if (tampil) View.VISIBLE else View.GONE)
        v.setImageViewResource(R.id.icon_key, if (keyTampil) R.drawable.ic_eye_off else R.drawable.ic_eye)
        v.setTextViewText(R.id.text_key, if (keyTampil) "TUTUP" else "KEY")
        v.setTextColor(R.id.text_key, if (keyTampil) 0xFFFCA5A5.toInt() else 0xFFFCD34D.toInt())
        fun aksi(kode: Int, i: Intent) = PendingIntent.getBroadcast(
            context, kode, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        v.setOnClickPendingIntent(R.id.profil, aksi(1, Intent(context, JadwalWidget::class.java).setAction("profil")))
        v.setOnClickPendingIntent(R.id.btn_awake, PendingIntent.getActivity(context, 43, Intent(context, AwakeActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
        v.setOnClickPendingIntent(R.id.btn_refresh, aksi(42, Intent(context, JadwalWidget::class.java).setAction("refresh_manual")))
        v.setOnClickPendingIntent(R.id.btn_telp, aksi(13, Intent(context, JadwalWidget::class.java).setAction("toggle_telp")))
        v.setOnClickPendingIntent(R.id.btn_key, aksi(12, Intent(context, JadwalWidget::class.java).setAction("toggle_key")))
        val kotak = intArrayOf(R.id.k0, R.id.k1, R.id.k2, R.id.k3)
        arrayOf("NIM", "KEY", "PRODI", "TELP").forEachIndexed { idx, label ->
            val isiProfil = pref.getString(label, if (label == "TELP") TELP else "").orEmpty()
            val tampilan = if (isiProfil.isEmpty()) "-" else if (label == "KEY" && !keyTampil) "••••••" else isiProfil
            v.setTextViewText(kotak[idx], "$label\n$tampilan")
            val salin = Intent(context, SalinActivity::class.java)
                .setData(android.net.Uri.parse("salin:$label"))
                .putExtra("label", label)
            v.setOnClickPendingIntent(
                kotak[idx],
                PendingIntent.getActivity(
                    context, 2 + idx, salin, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
        }

        val modeTasbih = pref.getInt("tasbih_mode", 0)
        v.setTextViewText(R.id.tasbih, teksTasbih(pref.getInt("tasbih", 0), modeTasbih))
        v.setOnClickPendingIntent(R.id.tasbih, aksi(40, Intent(context, JadwalWidget::class.java).setAction("tasbih")))
        v.setOnClickPendingIntent(
            R.id.ulang,
            PendingIntent.getActivity(
                context, 41, Intent(context, KonfirmasiTasbihActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        )

        SunnahWidget().isi(context, v, today, pref)

        val tampilKutipan = pref.getBoolean("kutipan_tampil", true)
        v.setViewVisibility(R.id.box_hadits, if (tampilKutipan) View.VISIBLE else View.GONE)

        val ringkas = pref.getBoolean("mode_ringkas", false)
        val unitSp = TypedValue.COMPLEX_UNIT_SP
        val faktor = skalaWidget(pref) / 100f
        v.setTextViewTextSize(R.id.clock, unitSp, (if (ringkas) 50f else 62f) * faktor)
        v.setTextViewTextSize(R.id.judul, unitSp, (if (ringkas) 13.5f else 16f) * faktor)
        v.setTextViewTextSize(R.id.salam, unitSp, (if (ringkas) 14.5f else 17f) * faktor)
        v.setTextViewTextSize(R.id.hitung, unitSp, (if (ringkas) 20f else 24f) * faktor)
        v.setTextViewTextSize(R.id.jadwal, unitSp, (if (ringkas) 13.5f else 16f) * faktor)
        v.setTextViewTextSize(R.id.catatan, unitSp, (if (ringkas) 13.5f else 16f) * faktor)
        v.setTextViewTextSize(R.id.puasa, unitSp, (if (ringkas) 13.5f else 16f) * faktor)
        v.setTextViewTextSize(R.id.tasbih, unitSp, (if (ringkas) 14.5f else 17f) * faktor)
        v.setTextViewTextSize(R.id.hadits, unitSp, (if (ringkas) 11.5f else 13f) * faktor)

        val blogJudul = pref.getString("blog_title", "").orEmpty().trim()
        val blogUrl = pref.getString("blog_url", "https://prihantowhy.blogspot.com").orEmpty().ifBlank { "https://prihantowhy.blogspot.com" }
        val creditText = if (blogJudul.isNotEmpty()) "© Prihantowhy  •  Blog: ${blogJudul.take(36)}" else "© Prihantowhy  •  prihantowhy.blogspot.com"
        v.setTextViewText(R.id.credit, creditText)
        val bukaBlog = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(if (blogJudul.isNotEmpty()) blogUrl else "https://prihantowhy.blogspot.com"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        v.setOnClickPendingIntent(
            R.id.credit,
            PendingIntent.getActivity(
                context, 78, bukaBlog, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        )

        val aktifTab = pref.getInt("tab", 0).coerceIn(0, 2)
        val halaman = intArrayOf(R.id.page0, R.id.page1, R.id.page2)
        intArrayOf(R.id.tab0, R.id.tab1, R.id.tab2).forEachIndexed { i, id ->
            val aktifIni = i == aktifTab
            v.setViewVisibility(halaman[i], if (aktifIni) View.VISIBLE else View.GONE)
            v.setTextColor(id, if (aktifIni) 0xFFFCD34D.toInt() else 0xFF94A3B8.toInt())
            v.setInt(id, "setBackgroundResource", if (!aktifIni) 0 else if (temaPink) R.drawable.tab_on_p else R.drawable.tab_on)
            val tabIntent = Intent(context, JadwalWidget::class.java)
                .setAction("tab$i")
                .setData(android.net.Uri.parse("tab:$i"))
            v.setOnClickPendingIntent(id, aksi(30 + i, tabIntent))
        }
        // Mode Istri: sembunyikan bagian kampus, tampilkan pesan, catatan haid, dan tombol telepon
        val istri = pref.getBoolean("mode_istri", false)
        val video = videoTerbaru(pref)
        v.setViewVisibility(R.id.video, if (video == null) View.GONE else View.VISIBLE)
        if (video != null) {
            v.setTextViewText(R.id.video, "${if (video.baru()) "🔴 BARU" else "▶"} ${video.channel}\n${video.judul}")
            v.setOnClickPendingIntent(
                R.id.video,
                PendingIntent.getActivity(
                    context, 85, Intent(Intent.ACTION_VIEW, android.net.Uri.parse(video.url)),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
        }
        v.setViewVisibility(R.id.box_istri, if (istri) View.VISIBLE else View.GONE)
        v.setViewVisibility(R.id.baris_profil, if (istri) View.GONE else View.VISIBLE)
        v.setViewVisibility(R.id.baris_sistem, if (istri) View.GONE else View.VISIBLE)
        if (istri) {
            v.setViewVisibility(R.id.kotak, View.GONE)
            v.setViewVisibility(R.id.k3, View.GONE)
            v.setViewVisibility(R.id.box_live, View.GONE)
            v.setOnClickPendingIntent(
                R.id.relaks,
                PendingIntent.getActivity(
                    context, 84, Intent(context, RelaksasiActivity::class.java).putExtra("napas", true),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            v.setTextViewText(R.id.semangat, "🌸 ${saranHariIni(pref, today)}\nKetuk: 3 hal untuk disyukuri")
            v.setOnClickPendingIntent(
                R.id.semangat,
                PendingIntent.getActivity(context, 86, Intent(context, SemangatActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            )
            val pesan = pref.getString("pesan_istri", "").orEmpty().trim()
            v.setTextViewText(R.id.pesan_istri, "💌 $pesan")
            v.setViewVisibility(R.id.pesan_istri, if (pesan.isEmpty()) View.GONE else View.VISIBLE)
            v.setTextViewText(R.id.haid, teksHaid(pref, today))
            v.setOnClickPendingIntent(
                R.id.doa_keluarga,
                PendingIntent.getActivity(
                    context, 83, Intent(context, DoaKeluargaActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            val gelas = if (pref.getString("air_tgl", "") == today.toString()) pref.getInt("air_n", 0) else 0
            v.setTextViewText(R.id.air, "💧 Minum air: $gelas gelas  (ketuk +1)")
            v.setOnClickPendingIntent(R.id.air, aksi(44, Intent(context, JadwalWidget::class.java).setAction("air")))
            v.setOnClickPendingIntent(
                R.id.haid,
                PendingIntent.getActivity(
                    context, 80, Intent(context, HaidActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            val nomor = pref.getString("telp_suami", "").orEmpty().trim()
            val wa = nomor.filter { it.isDigit() }.replaceFirst(Regex("^0"), "62")
            v.setViewVisibility(R.id.btn_suami, if (wa.isEmpty()) View.GONE else View.VISIBLE)
            if (wa.isNotEmpty()) {
                // Buka chat WhatsApp; awalan 0 diganti kode negara 62
                v.setOnClickPendingIntent(
                    R.id.btn_suami,
                    PendingIntent.getActivity(
                        context, 81,
                        Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://wa.me/$wa"))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                )
            }
            v.setTextViewText(
                R.id.catatan,
                Html.fromHtml(warnaTema("<font color='#FCA5A5'><b>CATATAN</b></font><br>${if (aktif.isBlank()) "Tidak ada catatan" else noteHtml}"), Html.FROM_HTML_MODE_LEGACY)
            )
            v.setViewVisibility(R.id.box_catatan, if (aktif.isBlank()) View.GONE else View.VISIBLE)
            if (sedangHaid(pref) && bannerText != null && hariBesarIslam(today, koreksi) == null) {
                v.setTextViewText(R.id.banner, "Perbanyak dzikir, shalawat, dan doa")
            }
            if (sedangHaid(pref)) v.setTextViewText(R.id.puasa, "Sedang haid: puasa dijeda, perbanyak dzikir dan doa")
        }
        val olahraga = pref.getBoolean("olahraga_aktif", false)
        v.setViewVisibility(R.id.olahraga, if (olahraga) View.VISIBLE else View.GONE)
        if (olahraga) {
            v.setTextViewText(R.id.olahraga, teksOlahraga(pref, today))
            v.setOnClickPendingIntent(
                R.id.olahraga,
                PendingIntent.getActivity(
                    context, 82, Intent(context, OlahragaActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
        }
        ids.forEach { manager.updateAppWidget(it, v) }
        runCatching { PengingatReceiver.jadwalkan(context) }
    }
}
