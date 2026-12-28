package id.wahyu.jadwal

import android.app.PendingIntent
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.widget.RemoteViews
import java.time.LocalDate
import java.time.temporal.ChronoUnit

// Format tiap baris: KATEGORI|SUMBER|ISI|PESAN
val HADITS = """
QURAN|QS. Al-Insyirah : 5-6|Karena sesungguhnya sesudah kesulitan itu ada kemudahan. Sesungguhnya sesudah kesulitan itu ada kemudahan.|Jangan menyerah, setiap ujian pasti disertai jalan keluar dari Allah.
QURAN|QS. Al-Baqarah : 286|Allah tidak membebani seseorang melainkan sesuai dengan kesanggupannya.|Kamu kuat dan mampu melewati amanah serta tantangan hari ini.
QURAN|QS. Ali 'Imran : 139|Janganlah kamu bersikap lemah, dan janganlah pula kamu bersedih hati, padahal kamulah orang-orang yang paling tinggi derajatnya jika kamu beriman.|Bangkitlah dengan percaya diri, iman adalah kekuatan terbesarmu.
QURAN|QS. Ath-Thalaq : 2-3|Barang siapa bertakwa kepada Allah niscaya Dia akan mengadakan baginya jalan keluar, dan memberinya rezeki dari arah yang tiada disangka-sangkanya.|Fokus perbaiki taqwa dan ikhtiar, urusan hasil serahkan pada-Nya.
QURAN|QS. Al-Ankabut : 69|Dan orang-orang yang berjihad untuk (mencari keridhaan) Kami, benar-benar akan Kami tunjukkan kepada mereka jalan-jalan Kami.|Teruslah berjuang dan belajar; Allah membimbing orang yang bersungguh-sungguh.
QURAN|QS. Ar-Ra'd : 28|Ingatlah, hanya dengan mengingat Allah-lah hati menjadi tenteram.|Saat pikiran penat oleh pekerjaan, luangkan sejenak untuk berdzikir.
QURAN|QS. Ibrahim : 7|Sesungguhnya jika kamu bersyukur, pasti Kami akan menambah (nikmat) kepadamu.|Mulai hari dengan syukur atas nikmat sehat, ilmu, dan kesempatan berkarya.
QURAN|QS. Al-Mujadilah : 11|Allah akan meninggikan orang-orang yang beriman di antaramu dan orang-orang yang diberi ilmu pengetahuan beberapa derajat.|Setiap ilmu yang dipelajari dan diajarkan adalah tangga kemuliaan.
HADITS|HR. Muslim No. 2664|Mukmin yang kuat lebih baik dan lebih dicintai Allah daripada mukmin yang lemah, dan pada keduanya ada kebaikan. Bersemangatlah atas hal-hal yang bermanfaat bagimu, mintalah pertolongan kepada Allah, dan janganlah lemah!|Semangat bekerja dan berkarya, minta tolong pada Allah, pantang menyerah!
HADITS|HR. Bukhari No. 6464|Amalan yang paling dicintai oleh Allah adalah yang paling kontinu (istiqamah) meskipun sedikit.|Konsisten sedikit demi sedikit setiap hari jauh lebih baik daripada berhenti.
HADITS|HR. Muslim No. 2699|Barang siapa menempuh jalan untuk mencari ilmu, maka Allah akan mudahkan baginya jalan menuju surga.|Niatkan belajar dan mengajar hari ini sebagai ibadah menuju surga.
HADITS|HR. Muslim No. 1631|Apabila manusia meninggal dunia, terputuslah amalannya kecuali tiga perkara: sedekah jariyah, ilmu yang bermanfaat, atau anak shalih yang mendoakannya.|Ilmu yang Anda ajarkan kepada murid adalah investasi pahala abadi.
HADITS|HR. Thabrani (al-Mu'jam al-Awsath)|Sebaik-baik manusia adalah yang paling bermanfaat bagi manusia lainnya.|Jadikan kode, ilmu, dan karya hari ini membawa manfaat bagi orang banyak.
HADITS|HR. Bukhari & Muslim|Tidaklah seorang muslim tertimpa kelelahan, penyakit, kesedihan, hingga duri yang menusuknya, melainkan Allah menghapuskan sebagian kesalahan-kesalahannya.|Lelahmu dalam kebaikan tidak pernah sia-sia di sisi Allah.
HADITS|HR. Ahmad No. 2803|Ketahuilah bahwa kemenangan bersama kesabaran, kelapangan bersama kesempitan, dan kesulitan bersama kemudahan.|Bersabarlah sedikit lagi, kelapangan sedang menuju ke arahmu.
ADAB|QS. Luqman : 18-19|Janganlah memalingkan wajah dari manusia karena sombong, jangan berjalan dengan angkuh, sederhanakanlah dalam berjalan, dan lunakkanlah suaramu.|Jadilah pribadi yang rendah hati. Hormati orang lain dan jaga tutur kata dalam setiap keadaan.
ADAB|QS. Al-Hujurat : 11|Janganlah suatu kaum mengolok-olok kaum lain, jangan saling mencela, dan jangan memanggil dengan julukan yang buruk.|Jaga ucapan dan sikap. Jangan merendahkan orang lain karena setiap manusia memiliki kehormatan.
ADAB|HR. Bukhari No. 6018|Barang siapa beriman kepada Allah dan hari akhir, hendaklah memuliakan tetangganya, memuliakan tamunya, dan berkata baik atau diam.|Biasakan berbicara dengan santun. Jika ucapan tidak membawa kebaikan, lebih baik diam.
ADAB|HR. Muslim No. 2593|Sesungguhnya Allah Maha Lembut dan mencintai kelembutan. Allah memberikan kepada kelembutan sesuatu yang tidak diberikan kepada kekerasan.|Hadapi masalah dengan tenang. Kelembutan bukan kelemahan, tetapi akhlak yang mulia.
ILMU|QS. Thaha : 114|Dan katakanlah, "Ya Tuhanku, tambahkanlah ilmu kepadaku."|Jangan pernah berhenti belajar. Setiap hari adalah kesempatan untuk menambah pengetahuan.
ILMU|QS. Az-Zumar : 9|Katakanlah, apakah sama orang-orang yang mengetahui dengan orang-orang yang tidak mengetahui? Sesungguhnya hanya orang yang berakal sehat yang dapat menerima pelajaran.|Terus tingkatkan kemampuan. Ilmu membuka jalan menuju kehidupan yang lebih baik.
ILMU|QS. Al-Isra : 36|Janganlah engkau mengikuti sesuatu yang tidak kamu ketahui. Sesungguhnya pendengaran, penglihatan, dan hati, semuanya akan diminta pertanggungjawabannya.|Jangan mudah menyebarkan informasi. Periksa fakta, pahami sumber, dan gunakan ilmu dengan bijak.
ILMU|HR. Bukhari No. 5027|Sebaik-baik kalian adalah orang yang mempelajari Al-Qur'an dan mengajarkannya.|Jadikan ilmu sebagai cahaya. Belajar dengan sungguh-sungguh dan bagikan pengetahuan yang bermanfaat.
SUNNAH|HR. Bukhari No. 877|Apabila salah seorang dari kalian hendak mendatangi shalat Jumat, hendaklah ia mandi.|Jumat: Mandi - Mandi dan berpakaian rapi sebelum Jumatan.
SUNNAH|HR. Abu Dawud No. 1047|Perbanyaklah shalawat kepadaku pada hari Jumat.|Jumat: Shalawat - Sisipkan shalawat di sela aktivitas hari Jumat.
SUNNAH|HR. Al-Hakim & Al-Baihaqi|Siapa membaca Surah Al-Kahfi pada hari Jumat, ia diterangi cahaya di antara dua Jumat.|Jumat: Al-Kahfi - Luangkan waktu membaca Al-Kahfi.
SUNNAH|HR. Bukhari No. 935|Pada hari Jumat ada satu waktu; doa hamba yang bertepatan dengannya akan dikabulkan.|Jumat: Doa - Perbanyak doa, terutama setelah Ashar.
SUNNAH|HR. Muslim No. 725|Dua rakaat fajar lebih baik daripada dunia dan seisinya.|Qabliyah Subuh - Kerjakan sebelum shalat Subuh.
SUNNAH|HR. Muslim No. 728|Siapa shalat sunnah 12 rakaat sehari semalam, dibangunkan untuknya rumah di surga.|Rawatib - Jaga rawatib sedikit demi sedikit.
SUNNAH|HR. Muslim No. 720|Dua rakaat Dhuha mencukupi sedekah seluruh persendian.|Dhuha - Sempatkan Dhuha saat jam istirahat.
SUNNAH|HR. Bukhari No. 998|Jadikanlah witir sebagai akhir shalat malam kalian.|Witir - Tutup malam dengan witir.
SUNNAH|HR. Tirmidzi No. 747|Amal diperlihatkan pada hari Senin dan Kamis, aku suka amalku diperlihatkan saat aku berpuasa.|Puasa Senin Kamis - Latih puasa Senin dan Kamis.
SUNNAH|HR. Tirmidzi No. 761|Jika berpuasa tiga hari dalam sebulan, berpuasalah pada tanggal 13, 14, dan 15.|Ayyamul Bidh - Cek tanggal Hijriah di widget.
SUNNAH|HR. Muslim No. 2702|Sesungguhnya aku beristighfar kepada Allah seratus kali dalam sehari.|Istighfar - Basahi lisan dengan istighfar.
SUNNAH|HR. Muslim No. 597|Bertasbih, bertahmid, dan bertakbir 33 kali setelah shalat menjadi sebab diampuninya dosa.|Dzikir Ba'da Shalat - Jangan buru-buru beranjak setelah salam.
SUNNAH|HR. Bukhari No. 2311|Bacalah Ayat Kursi ketika hendak tidur, engkau akan dijaga sampai pagi.|Ayat Kursi - Baca sebelum memejamkan mata.
SUNNAH|HR. Tirmidzi No. 1956|Senyummu kepada saudaramu adalah sedekah.|Senyum - Sambut murid dan rekan dengan senyum.
DZIKIR|Dzikir Jalalah (1/3)|لَا إِلٰهَ إِلَّا اللّٰهُ الْمَوْجُوْدُ فِيْ كُلِّ زَمَانٍ • الْمَعْبُوْدُ فِيْ كُلِّ مَكَانٍ • الْمَذْكُوْرُ بِكُلِّ لِسَانٍ|Tiada Tuhan selain Allah yang ada di setiap waktu, disembah di setiap tempat, dan disebut di setiap lisan.
DZIKIR|Dzikir Jalalah (2/3)|لَا إِلٰهَ إِلَّا اللّٰهُ الْمَعْرُوْفُ بِالْإِحْسَانِ • كُلَّ يَوْمٍ هُوَ فِيْ شَأْنٍ • الْأَمَانَ الْأَمَانَ مِنْ زَوَالِ الْإِيْمَانِ وَمِنْ فِتْنَةِ الشَّيْطَانِ|Mohon keamanan & keselamatan dari hilangnya iman serta godaan setan.
DZIKIR|Dzikir Jalalah (3/3)|يَا قَدِيْمَ الْإِحْسَانِ • يَا حَنَّانُ يَا مَنَّانُ • يَا رَحِيْمُ يَا رَحْمٰنُ • يَا غَفُوْرُ يَا غَفَّارُ • اِغْفِرْ لَنَا وَارْحَمْنَا وَأَنْتَ خَيْرُ الرَّاحِمِيْنَ|Mohon ampunan dan rahmat dari Allah, sebaik-baik pemberi rahmat.
""".trim()

val SUNNAH = listOf(
    "2 rakaat sebelum Subuh (Muslim 725)", "Dhuha 2 rakaat (Muslim 720)", "Rawatib 12 rakaat (Muslim 728)",
    "Istighfar 100x (Muslim 2702)", "Witir penutup malam (Bukhari 998)", "Ayat Kursi sebelum tidur (Bukhari 2311)"
)

// Checklist pengganti selama haid (Mode Istri)
val SUNNAH_HAID = listOf(
    "Dzikir pagi & petang", "Istighfar 100x", "Shalawat",
    "Doa untuk keluarga", "Sedekah / berbagi", "Dengar kajian"
)

// Bersihkan key checklist sunnah yang lebih dari 30 hari, simpan ringkasannya lebih dulu sebagai riwayat
fun bersihkanChecklistLama(pref: SharedPreferences, hariIni: LocalDate) {
    val lastClean = pref.getString("last_clean", "")
    if (lastClean == hariIni.toString()) return
    val batas = hariIni.minusDays(30)
    val polaCek = Regex("""^(\d{4}-\d{2}-\d{2})-cek(\d)$""")
    val hitungPerTanggal = mutableMapOf<String, Int>()
    val hapus = mutableListOf<String>()
    for ((k, v) in pref.all) {
        val m = polaCek.find(k) ?: continue
        val tglStr = m.groupValues[1]
        val tgl = runCatching { LocalDate.parse(tglStr) }.getOrNull() ?: continue
        if (tgl.isBefore(batas)) {
            if (v == true) hitungPerTanggal[tglStr] = (hitungPerTanggal[tglStr] ?: 0) + 1
            hapus.add(k)
        }
    }
    val e = pref.edit().putString("last_clean", hariIni.toString())
    hitungPerTanggal.forEach { (tglStr, jml) -> e.putInt("riwayat_$tglStr", jml) }
    hapus.forEach { e.remove(it) }
    // Buang riwayat yang lebih tua dari 90 hari agar SharedPreferences tetap ramping
    val batasRiwayat = hariIni.minusDays(90)
    pref.all.keys.filter { it.startsWith("riwayat_") }.forEach { k ->
        val tgl = runCatching { LocalDate.parse(k.removePrefix("riwayat_")) }.getOrNull()
        if (tgl != null && tgl.isBefore(batasRiwayat)) e.remove(k)
    }
    e.apply()
}

fun ringkasanSunnah7Hari(pref: SharedPreferences, hariIni: LocalDate): Int {
    var total = 0
    for (i in 0L..6L) {
        val tgl = hariIni.minusDays(i).toString()
        val dariCek = (0..5).count { pref.getBoolean("$tgl-cek$it", false) }
        total += maxOf(dariCek, pref.getInt("riwayat_$tgl", 0))
    }
    return total
}

class SunnahWidget : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        val d = context.getSharedPreferences("w", 0)
        val a = intent.action.orEmpty()
        if (a == "prev" || a == "next") {
            d.edit().putInt("h", d.getInt("h", 0) + if (a == "next") 1 else -1).apply()
        } else if (a.startsWith("cek")) {
            val today = LocalDate.now().toString()
            val key = "$today-$a"
            d.edit().putBoolean(key, !d.getBoolean(key, false)).apply()
            val jml = (0..5).count { d.getBoolean("$today-cek$it", false) }
            d.edit().putInt("riwayat_$today", jml).apply()
        } else return super.onReceive(context, intent)
        segarkanWidget(context)
    }

    fun isi(
        context: Context,
        v: RemoteViews,
        today: LocalDate = LocalDate.now(),
        d: SharedPreferences = context.getSharedPreferences("w", 0)
    ) {
        bersihkanChecklistLama(d, today)
        fun klik(id: Int, kode: Int, aksi: String) = v.setOnClickPendingIntent(
            id,
            PendingIntent.getBroadcast(
                context, kode, Intent(context, SunnahWidget::class.java).setAction(aksi),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        )

        val semuaList = sumberKutipan(d).lines().filter { it.isNotBlank() }.ifEmpty { HADITS.lines() }
        val filterRaw = d.getString("kutipan_filter", "").orEmpty().trim()
        val filterSet = filterRaw.split(",").map { it.trim().uppercase() }.filter { it.isNotEmpty() }.toSet()
        val list = if (filterSet.isEmpty()) semuaList else semuaList.filter { baris ->
            val kat = baris.substringBefore("|").trim().uppercase()
            kat in filterSet
        }.ifEmpty { semuaList }
        val intervalMnt = d.getInt("kutipan_interval", 15)
        val autoShift = if (intervalMnt > 0) (System.currentTimeMillis() / (intervalMnt * 60000L)).toInt() else 0
        val n = (d.getInt("h", 0) + autoShift).mod(list.size)
        val bagian = list[n].split("|")
        val labelAuto = if (intervalMnt > 0) " • tiap ${if (intervalMnt >= 60) "${intervalMnt / 60}j" else "${intervalMnt}m"}" else ""
        val teks = if (bagian.size >= 4) "${bagian[0]}  |  ${bagian[1]}\n\"${bagian[2]}\"\n${bagian[3]}" else list[n]
        v.setTextViewText(R.id.hadits, "$teks\n(${n + 1}/${list.size}$labelAuto)")
        klik(R.id.prev, 10, "prev")
        klik(R.id.next, 11, "next")

        var selesai = 0
        val haid = sedangHaid(d)
        val daftarSunnah = if (haid) SUNNAH_HAID else SUNNAH
        val warnaCek = if (d.getBoolean("mode_istri", false)) 0xFFF9A8D4.toInt() else 0xFF5EEAD4.toInt()
        intArrayOf(R.id.s0, R.id.s1, R.id.s2, R.id.s3, R.id.s4, R.id.s5).forEachIndexed { i, id ->
            val ok = d.getBoolean("$today-cek$i", false)
            if (ok) selesai++
            v.setTextViewText(id, "${if (ok) "✓" else "◇"}  ${daftarSunnah[i]}")
            v.setTextColor(id, if (ok) warnaCek else 0xFFFFFFFF.toInt())
            klik(id, 20 + i, "cek$i")
        }
        val total7 = ringkasanSunnah7Hari(d, today)
        v.setTextViewText(R.id.judulcek, "${if (haid) "Amalan saat haid" else "Sunnah hari ini"}  •  $selesai/6  (7 hr: $total7/42)")

        val hari = arrayOf("Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu")
        val bulan = arrayOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")
        val koreksi = d.getInt("hijri", 0).toLong()
        val puasaDates = (0L..200L).mapNotNull { off ->
            val t = today.plusDays(off)
            val label = labelPuasaSunnah(t, koreksi) ?: return@mapNotNull null
            Triple(t, label, off)
        }.take(9)
        val puasa = puasaDates.map { (t, label, off) ->
            val nh = hari[t.dayOfWeek.value - 1]
            val prefix = if (off == 0L) "★ " else ""
            "$prefix$label" to "$nh, ${t.dayOfMonth} ${bulan[t.monthValue - 1]}"
        }
        val terdekat = puasaDates.firstOrNull()
        v.setTextViewText(
            R.id.puasa_next,
            when {
                terdekat == null -> "Belum ada jadwal puasa sunnah terdekat"
                terdekat.third == 0L -> "★ HARI INI: ${terdekat.second}"
                terdekat.third == 1L -> "Besok: ${terdekat.second}"
                else -> "${terdekat.second}  •  ${terdekat.third} hari lagi"
            }
        )
        val sisaRam = hariMenujuRamadhan(today, koreksi)
        v.setTextViewText(
            R.id.ramadhan_info,
            when {
                sisaRam == null -> ""
                sisaRam == 0L -> "Bulan Ramadhan Mubarak • Selamat berpuasa"
                else -> "Menuju Ramadhan: $sisaRam hari lagi"
            }
        )
        v.setTextViewText(R.id.pnama, puasa.joinToString("\n") { it.first })
        v.setTextViewText(R.id.ptgl, puasa.joinToString("\n") { it.second })
        v.setOnClickPendingIntent(
            R.id.box_hadits,
            PendingIntent.getActivity(
                context, 72, Intent(context, KutipanActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        )
        v.setOnClickPendingIntent(
            R.id.btn_doa,
            PendingIntent.getActivity(
                context, 71, Intent(context, DoaActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        )
    }
}
