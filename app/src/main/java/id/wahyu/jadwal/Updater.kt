package id.wahyu.jadwal

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class InfoUpdate(val tag: String, val nama: String, val apkUrl: String, val catatan: String)

// Cek rilis terbaru di GitHub (repo format: "owner/nama-repo")
fun cekUpdateGithub(repoRaw: String): InfoUpdate? {
    val repo = repoRaw.trim().trim('/')
        .removePrefix("https://github.com/")
        .removePrefix("http://github.com/")
        .removeSuffix(".git")
    if (!Regex("""^[\w.-]+/[\w.-]+$""").matches(repo)) {
        throw IOException("Format repo tidak valid. Gunakan owner/repo")
    }
    val c = URL("https://api.github.com/repos/$repo/releases/latest").openConnection() as HttpURLConnection
    c.connectTimeout = 10000
    c.readTimeout = 10000
    c.setRequestProperty("Accept", "application/vnd.github+json")
    c.setRequestProperty("User-Agent", "JadwalWidget-Updater")
    try {
        val kode = c.responseCode
        if (kode == 404) return null
        if (kode !in 200..299) throw IOException("HTTP $kode")
        val json = JSONObject(c.inputStream.bufferedReader().use { it.readText() })
        val tag = json.optString("tag_name").trim()
        val nama = json.optString("name", tag).trim()
        val catatan = json.optString("body", "").trim()
        val assets = json.optJSONArray("assets") ?: return null
        val apkUrl = (0 until assets.length())
            .map { assets.getJSONObject(it) }
            .firstOrNull { it.optString("name").endsWith(".apk", ignoreCase = true) }
            ?.optString("browser_download_url")
            .orEmpty()
        if (tag.isEmpty() || apkUrl.isEmpty()) return null
        return InfoUpdate(tag, nama, apkUrl, catatan)
    } finally {
        c.disconnect()
    }
}

// Bandingkan tag rilis seperti "v21.5" vs "v21.12" atau "21.0"
fun adaVersiBaru(tagBaru: String, tagSekarang: String): Boolean {
    if (tagSekarang.isBlank()) return true
    if (tagBaru.equals(tagSekarang, ignoreCase = true)) return false
    fun pecah(s: String) = s.trimStart('v', 'V').split('.', '-', '_').mapNotNull { it.toIntOrNull() }
    val a = pecah(tagBaru)
    val b = pecah(tagSekarang)
    val maks = maxOf(a.size, b.size)
    if (maks == 0) return tagBaru != tagSekarang
    for (i in 0 until maks) {
        val va = a.getOrElse(i) { 0 }
        val vb = b.getOrElse(i) { 0 }
        if (va != vb) return va > vb
    }
    return false
}

// Unduh APK ke cacheDir/update.apk (mengikuti redirect GitHub ke CDN)
fun unduhApkUpdate(context: Context, urlAwal: String): File {
    var url = urlAwal
    var c: HttpURLConnection? = null
    for (i in 0 until 5) {
        c = URL(url).openConnection() as HttpURLConnection
        c.instanceFollowRedirects = true
        c.connectTimeout = 15000
        c.readTimeout = 30000
        c.setRequestProperty("User-Agent", "JadwalWidget-Updater")
        val kode = c.responseCode
        if (kode in 300..399) {
            val loc = c.getHeaderField("Location") ?: throw IOException("Redirect kosong")
            c.disconnect()
            url = loc
            continue
        }
        if (kode !in 200..299) {
            c.disconnect()
            throw IOException("Gagal unduh HTTP $kode")
        }
        val target = File(context.cacheDir, "update.apk")
        val sementara = File(context.cacheDir, "update.apk.tmp")
        try {
            c.inputStream.use { inp ->
                sementara.outputStream().use { out -> inp.copyTo(out) }
            }
            if (target.exists()) target.delete()
            if (!sementara.renameTo(target)) throw IOException("Gagal menyimpan update.apk")
            return target
        } finally {
            c.disconnect()
            if (sementara.exists()) sementara.delete()
        }
    }
    throw IOException("Terlalu banyak redirect")
}

fun pasangApkUpdate(context: Context) {
    val i = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(ApkProvider.UPDATE_URI, "application/vnd.android.package-archive")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(i)
}

fun versiTerpasang(context: Context): String {
    val pref = context.getSharedPreferences("w", 0)
    return pref.getString("versi_tag", null)
        ?: runCatching { "v" + context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrDefault("v21.0")
}

fun notifUpdateTersedia(context: Context, info: InfoUpdate) {
    val izin = Build.VERSION.SDK_INT < 33 ||
        context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    if (!izin) return
    val nm = context.getSystemService(NotificationManager::class.java)
    val ch = "update_app"
    if (nm.getNotificationChannel(ch) == null) {
        nm.createNotificationChannel(NotificationChannel(ch, "Pembaruan Aplikasi", NotificationManager.IMPORTANCE_DEFAULT))
    }
    val buka = PendingIntent.getActivity(
        context, 888, Intent(context, MainActivity::class.java).putExtra("cek_update", true),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    val notif = Notification.Builder(context, ch)
        .setSmallIcon(android.R.drawable.stat_sys_download_done)
        .setContentTitle("Update tersedia: ${info.nama}")
        .setContentText("Ketuk untuk mengunduh & memasang versi ${info.tag}")
        .setContentIntent(buka)
        .setAutoCancel(true)
        .build()
    nm.notify(888, notif)
}
