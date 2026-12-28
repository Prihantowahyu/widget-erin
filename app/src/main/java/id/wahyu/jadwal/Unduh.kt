package id.wahyu.jadwal

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.LocalDate
import java.time.YearMonth
import kotlin.concurrent.thread

// Sumber: api.myquran.com (layanan komunitas, mengambil data Bimas Islam Kemenag)
private const val API = "https://api.myquran.com/v2/sholat"

private fun ambil(alamat: String): JSONObject {
    val c = URL(alamat).openConnection() as HttpURLConnection
    c.connectTimeout = 10000
    c.readTimeout = 10000
    try {
        val kode = c.responseCode
        if (kode !in 200..299) throw IOException("HTTP $kode")
        return JSONObject(c.inputStream.bufferedReader().use { it.readText() })
    } finally {
        c.disconnect()
    }
}

// Unduh jadwal kota aktif untuk 31 hari ke depan menggunakan endpoint bulanan (cukup 1-2 request).
// Gagal = lempar error, simpanan lama tidak diubah.
fun unduhJadwal(context: Context): Int {
    val pref = context.getSharedPreferences("w", 0)
    val kotaDipilih = kotaAktif(pref).nama
    var id = pref.getString("kota_id", null)?.takeIf {
        pref.getString("kota_id_untuk", null).equals(kotaDipilih, true)
    }
    if (id.isNullOrBlank()) {
        val daftar = ambil("$API/kota/semua").getJSONArray("data")
        id = (0 until daftar.length()).map { daftar.getJSONObject(it) }
            .firstOrNull { it.getString("lokasi").trim().equals(kotaDipilih, true) }
            ?.getString("id")
            ?: throw IOException("Kota tidak ditemukan: $kotaDipilih")
        pref.edit().putString("kota_id", id).putString("kota_id_untuk", kotaDipilih).apply()
    }

    val nama = arrayOf("subuh", "dhuha", "dzuhur", "ashar", "maghrib", "isya", "imsak")
    val hariIni = LocalDate.now()
    val akhir = hariIni.plusDays(30)
    val bulanUnik = listOf(YearMonth.from(hariIni), YearMonth.from(akhir)).distinct()

    val baris = mutableListOf<String>()
    for (ym in bulanUnik) {
        val jadwalBulan = ambil("$API/jadwal/$id/${ym.year}/${ym.monthValue}")
            .getJSONObject("data").getJSONArray("jadwal")
        for (i in 0 until jadwalBulan.length()) {
            val j = jadwalBulan.getJSONObject(i)
            val tglStr = j.optString("date").trim()
            val tgl = runCatching { LocalDate.parse(tglStr) }.getOrNull() ?: continue
            if (!tgl.isBefore(hariIni) && !tgl.isAfter(akhir)) {
                baris.add("$tgl|" + nama.joinToString("|") { j.optString(it) })
            }
        }
    }
    if (baris.isEmpty()) throw IOException("Data jadwal kosong")
    pref.edit().putString("online", baris.joinToString("\n")).apply()
    return baris.size
}

// Cari kabupaten/kota di seluruh Indonesia lewat api.myquran.com
fun cariKotaOnline(kataKunci: String): List<Pair<String, String>> {
    val q = URLEncoder.encode(kataKunci.trim(), "UTF-8")
    val res = ambil("$API/kota/cari/$q")
    if (!res.optBoolean("status", false)) return emptyList()
    val arr = res.optJSONArray("data") ?: return emptyList()
    return (0 until arr.length()).mapNotNull { i ->
        val o = arr.optJSONObject(i) ?: return@mapNotNull null
        val id = o.optString("id").trim()
        val lokasi = o.optString("lokasi").trim()
        if (id.isNotEmpty() && lokasi.isNotEmpty()) id to lokasi else null
    }
}

// Ambil 1 posting terbaru dari feed JSON Blogger prihantowhy.blogspot.com
fun cekPostinganBlog(context: Context): Boolean {
    val json = ambil("https://prihantowhy.blogspot.com/feeds/posts/default?alt=json&max-results=1")
    val entry = json.optJSONObject("feed")?.optJSONArray("entry")?.optJSONObject(0) ?: return false
    val judul = entry.optJSONObject("title")?.optString("\$t")?.trim().orEmpty()
    val links = entry.optJSONArray("link")
    var url = "https://prihantowhy.blogspot.com"
    if (links != null) {
        for (i in 0 until links.length()) {
            val l = links.optJSONObject(i) ?: continue
            if (l.optString("rel") == "alternate") {
                url = l.optString("href", url)
                break
            }
        }
    }
    if (judul.isEmpty()) return false
    val pref = context.getSharedPreferences("w", 0)
    val berubah = pref.getString("blog_title", "") != judul || pref.getString("blog_url", "") != url
    if (berubah) {
        pref.edit().putString("blog_title", judul).putString("blog_url", url).apply()
        segarkanWidget(context)
    }
    return berubah
}

fun segarkanWidget(context: Context) {
    val m = AppWidgetManager.getInstance(context)
    val ids = m.getAppWidgetIds(ComponentName(context, JadwalWidget::class.java))
    if (ids.isNotEmpty()) JadwalWidget().onUpdate(context, m, ids)
    val miniIds = m.getAppWidgetIds(ComponentName(context, MiniWidget::class.java))
    if (miniIds.isNotEmpty()) MiniWidget().onUpdate(context, m, miniIds)
}

// Berjalan tiap 12 jam saat ada internet. Mengunduh hanya bila simpanan tinggal kurang dari 7 hari.
class UnduhJob : JobService() {
    override fun onStartJob(params: JobParameters): Boolean {
        thread {
            val batas = LocalDate.now().plusDays(7).toString()
            val simpanan = getSharedPreferences("w", 0).getString("online", "").orEmpty()
            if (simpanan.lines().none { it.startsWith("$batas|") }) {
                try {
                    unduhJadwal(this)
                    segarkanWidget(this)
                } catch (_: Exception) {
                    // Tetap pakai hitungan sendiri, dicoba lagi pada putaran berikutnya
                }
            }
            // Sekalian cek update GitHub (numpang JobScheduler 12 jam yang sama, nol boros baterai)
            val pref = getSharedPreferences("w", 0)
            val repo = pref.getString("github_repo", "").orEmpty().trim()
            if (repo.isNotEmpty() && pref.getBoolean("auto_cek_update", true)) {
                try {
                    val info = cekUpdateGithub(repo)
                    val terpasang = versiTerpasang(this)
                    val notifTerakhir = pref.getString("notif_update_tag", "").orEmpty()
                    if (info != null && adaVersiBaru(info.tag, terpasang) && info.tag != notifTerakhir) {
                        notifUpdateTersedia(this, info)
                        pref.edit().putString("notif_update_tag", info.tag).apply()
                    }
                } catch (_: Exception) {
                    // Abaikan jika offline atau belum ada rilis
                }
            }
            // Cek posting terbaru blog prihantowhy.blogspot.com (numpang JobScheduler 12 jam, super ringan)
            runCatching { cekPostinganBlog(this) }
            jobFinished(params, false)
        }
        return true
    }

    override fun onStopJob(params: JobParameters) = false

    companion object {
        private const val JOB_ID = 1

        fun pasang(context: Context) {
            val s = context.getSystemService(JobScheduler::class.java)
            if (s.getPendingJob(JOB_ID) != null) return
            s.schedule(
                JobInfo.Builder(JOB_ID, ComponentName(context, UnduhJob::class.java))
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setPeriodic(12 * 60 * 60 * 1000L)
                    .build()
            )
        }

        fun batal(context: Context) {
            context.getSystemService(JobScheduler::class.java).cancel(JOB_ID)
        }
    }
}
