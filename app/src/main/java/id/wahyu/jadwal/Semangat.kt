package id.wahyu.jadwal

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import java.time.LocalDate
import java.time.LocalTime

// {istri} {suami} dan {anak} diganti dengan nama yang diisi di aplikasi (tidak disimpan di kode)
private val SYUKUR_ANAK = """
Tawa {anak} yang membuat rumah terasa hidup
Pelukan kecil dari {anak}
Celotehan {anak} yang kadang tak terduga
{anak} yang mencari Bunda karena di situlah ia merasa aman
Satu hal baru yang sedang dipelajari {anak}
Wajah tenang {anak} saat tidur
Kesempatan mendoakan {anak} hari ini
Tangan kecil {anak} yang menggandeng Bunda
Senyum {anak} yang muncul tanpa diminta
Cerita {anak} yang ingin didengar Bunda
Sehatnya {anak} hari ini, sekecil apa pun tandanya
Kenangan lucu bersama {anak}
""".trim().lines()

private val SYUKUR_PASANGAN = """
{suami} yang berjuang untuk keluarga ini
Ada {suami} untuk diajak berbagi cerita
Kebaikan kecil dari {suami} yang pernah membuat tersenyum
Doa yang bisa saling dikirim dengan {suami}
Perjalanan yang sudah dilewati bersama {suami}
Kesempatan belajar saling memahami dengan {suami}
Rumah tangga yang masih diberi waktu untuk bertumbuh
Candaan yang hanya dimengerti Bunda dan {suami}
Satu sifat baik {suami} yang patut diingat
Hari ini masih bisa saling menyapa
""".trim().lines()

private val SYUKUR_DIRI = """
Napas yang masih diberikan pagi ini
Tubuh yang sudah bekerja keras menemani {istri}
Air bersih untuk minum dan berwudhu
Makanan yang ada di meja hari ini
Atap tempat keluarga berteduh
Kesempatan sujud dan bercerita kepada Allah
Hati yang masih bisa merasa dan peduli
Kesabaran {istri}, walau tidak selalu sempurna
Udara pagi yang segar
Waktu sejenak untuk diri sendiri
Ilmu baru yang bisa dipelajari
Hari kemarin yang sudah berhasil dilewati
Orang-orang baik di sekitar kita
Kesempatan memulai lagi hari ini
""".trim().lines()

private val SARAN_PAGI = """
Minum segelas air dulu sebelum mengurus yang lain.
Buka jendela, hirup udara pagi lima kali.
Putar satu murottal atau lagu yang menenangkan.
Pilih satu tugas terpenting saja. Sisanya bonus.
Peluk {anak} agak lama pagi ini.
Kirim satu kalimat manis ke {suami}.
Berdiri di bawah sinar matahari pagi beberapa menit.
Pakai baju yang paling membuat {istri} nyaman.
Sarapan dulu, jangan hanya menyuapi yang lain.
Rapikan satu sudut kecil saja.
Ucapkan ke cermin: aku sedang berusaha, dan itu cukup.
Regangkan bahu dan leher sebentar.
Tunda membuka media sosial 30 menit.
Siram tanaman atau lihat langit sebentar.
Ajak {anak} bercanda satu menit.
Buat minuman hangat kesukaan dan nikmati pelan.
Minta bantuan untuk satu hal. Tidak harus semua sendiri.
Baca Al-Qur'an walau beberapa ayat.
Jalan santai di sekitar rumah.
Sisihkan 10 menit untuk hobi.
Puji satu usaha {anak} hari ini.
Sapa seorang teman atau saudara.
Kalau lelah, rebahan sebentar tanpa rasa bersalah.
Awali hari dengan shalawat.
Rencanakan satu camilan enak untuk sore.
Tulis yang mengganjal, lalu tutup kertasnya.
Lihat foto keluarga yang membuat tersenyum.
Katakan terima kasih ke {suami} untuk satu hal.
Cuci muka dengan air sejuk dan tarik napas.
Jangan bandingkan rumahmu dengan yang di layar.
Sedekah kecil, walau hanya senyum.
""".trim().lines()

private fun isiNama(teks: String, pref: SharedPreferences, hari: Long): String {
    fun nama(kunci: String, awal: String) = pref.getString(kunci, "").orEmpty().trim().ifEmpty { awal }
    val anak = nama("nama_anak", "si kecil").split(",").map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { listOf("si kecil") }
    return teks.replace("{anak}", anak[(hari % anak.size).toInt()])
        .replace("{suami}", nama("nama_suami", "Ayah"))
        .replace("{istri}", nama("nama_istri", "Bunda"))
}

// Berganti tiap hari; panjang daftar berbeda sehingga kombinasinya terus bervariasi
fun syukurHariIni(pref: SharedPreferences, tgl: LocalDate = LocalDate.now()): List<String> {
    val n = tgl.toEpochDay()
    return listOf(SYUKUR_ANAK, SYUKUR_PASANGAN, SYUKUR_DIRI).map { isiNama(it[(n % it.size).toInt()], pref, n) }
}

fun saranHariIni(pref: SharedPreferences, tgl: LocalDate = LocalDate.now()): String {
    val n = tgl.toEpochDay()
    return isiNama(SARAN_PAGI[(n % SARAN_PAGI.size).toInt()], pref, n + 1)
}

// Satu notifikasi per pagi (05.00-10.00), menumpang pengecekan berkala video
fun notifPagi(context: Context) {
    val pref = context.getSharedPreferences("w", 0)
    val hari = LocalDate.now().toString()
    if (!pref.getBoolean("mode_istri", false) || LocalTime.now().hour !in 5..9 || pref.getString("saran_notif", "") == hari) return
    val izin = Build.VERSION.SDK_INT < 33 ||
        context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    if (!izin) return
    val nm = context.getSystemService(NotificationManager::class.java)
    nm.createNotificationChannel(NotificationChannel("saran_pagi", "Saran Pagi", NotificationManager.IMPORTANCE_DEFAULT))
    val buka = PendingIntent.getActivity(context, 86, Intent(context, SemangatActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
    nm.notify(886, Notification.Builder(context, "saran_pagi")
        .setSmallIcon(android.R.drawable.star_on)
        .setContentTitle("Selamat pagi 🌸")
        .setContentText(saranHariIni(pref))
        .setStyle(Notification.BigTextStyle().bigText(saranHariIni(pref)))
        .setContentIntent(buka).setAutoCancel(true).build())
    pref.edit().putString("saran_notif", hari).apply()
}
