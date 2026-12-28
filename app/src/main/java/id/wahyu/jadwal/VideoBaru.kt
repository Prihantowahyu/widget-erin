package id.wahyu.jadwal

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.SharedPreferences
import android.text.Html
import java.time.Instant
import java.time.OffsetDateTime
import kotlin.concurrent.thread

private const val CHANNEL_AWAL = "DianBara\nyantiguixefamily1722\nMAMA_LELA_SERIES"
val PILIHAN_INTERVAL_VIDEO = intArrayOf(15, 30, 60, 180, 360)

// Terima tautan channel, @nama, atau nama saja. Hasil: satu nama (handle) per channel
fun rapikanChannel(teks: String): List<String> = teks.lines().map {
    it.trim().substringAfter("youtube.com/").removePrefix("@").substringBefore('/').substringBefore('?')
}.filter { it.matches(Regex("[\\w.-]+")) && it != "channel" }.distinct()

fun channelVideo(pref: SharedPreferences) = rapikanChannel(pref.getString("video_channel", null) ?: CHANNEL_AWAL)

fun intervalVideo(pref: SharedPreferences) = pref.getInt("video_interval", 30)

// Daftar untuk ditampilkan di aplikasi: tiap channel dan judul video terakhirnya
fun daftarVideo(pref: SharedPreferences): String = channelVideo(pref).joinToString("\n\n") { h ->
    val judul = pref.getString("video_$h", null)?.split("\t")?.getOrNull(2)
    "• @$h\n${judul ?: "(belum ada data)"}"
}.ifEmpty { "Belum ada channel" }

data class Video(val terbit: String, val id: String, val judul: String, val channel: String) {
    val url get() = "https://www.youtube.com/watch?v=$id"
    fun baru() = runCatching { OffsetDateTime.parse(terbit).isAfter(OffsetDateTime.now().minusHours(48)) }.getOrDefault(false)
}

// Video terbaru di antara semua channel, dari simpanan
fun videoTerbaru(pref: SharedPreferences): Video? = channelVideo(pref).mapNotNull { h ->
    pref.getString("video_$h", null)?.split("\t", limit = 4)?.takeIf { it.size == 4 }
        ?.let { Video(it[0], it[1], it[2], it[3]) }
}.maxByOrNull { runCatching { OffsetDateTime.parse(it.terbit).toInstant() }.getOrDefault(Instant.EPOCH) }

// Ambil video terbaru tiap channel lewat feed RSS YouTube. Gagal = simpanan lama dipertahankan
private fun cekVideo(context: Context) {
    val pref = context.getSharedPreferences("w", 0)
    for (h in channelVideo(pref)) runCatching {
        var idChannel = pref.getString("video_id_$h", null)
        if (idChannel == null) {
            val halaman = ambilHtmlRingkas("https://www.youtube.com/@$h").second
            idChannel = Regex("""(?:"externalId":"|youtube\.com/channel/)(UC[\w-]{22})""")
                .find(halaman)?.groupValues?.get(1) ?: return@runCatching
            pref.edit().putString("video_id_$h", idChannel).apply()
        }
        val feed = ambilHtmlRingkas("https://www.youtube.com/feeds/videos.xml?channel_id=$idChannel").second
        val entri = feed.substringAfter("<entry>", "").substringBefore("</entry>")
        fun isi(tag: String) = entri.substringAfter("<$tag>", "").substringBefore("</$tag>").trim()
        val id = isi("yt:videoId")
        if (id.isEmpty()) return@runCatching
        fun bersih(s: String) = Html.fromHtml(s, Html.FROM_HTML_MODE_LEGACY).toString().replace('\t', ' ')
        pref.edit().putString("video_$h", listOf(isi("published"), id, bersih(isi("title")), bersih(isi("name"))).joinToString("\t")).apply()
    }
}

class VideoJob : JobService() {
    override fun onStartJob(params: JobParameters): Boolean {
        thread {
            runCatching { notifPagi(this) }
            cekVideo(this)
            segarkanWidget(this)
            jobFinished(params, false)
        }
        return true
    }

    override fun onStopJob(params: JobParameters) = false

    companion object {
        private fun info(context: Context, id: Int) = JobInfo.Builder(id, ComponentName(context, VideoJob::class.java))
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)

        // Berkala sesuai pilihan di aplikasi
        fun pasang(context: Context, paksaUlang: Boolean = false) {
            val s = context.getSystemService(JobScheduler::class.java)
            val menit = intervalVideo(context.getSharedPreferences("w", 0)).coerceAtLeast(15)
            if (paksaUlang || s.getPendingJob(3) == null) s.schedule(info(context, 3).setPeriodic(menit * 60 * 1000L).build())
        }

        // Sekali jalan, saat tombol segarkan diketuk
        fun sekarang(context: Context) {
            context.getSystemService(JobScheduler::class.java).schedule(info(context, 4).setOverrideDeadline(10000).build())
        }
    }
}
