package id.wahyu.jadwal

import android.content.SharedPreferences
import android.text.TextUtils
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.time.temporal.ChronoUnit
import kotlin.math.abs

// Konversi "HH.mm" atau "HH:mm" menjadi menit sejak 00.00
fun menitJam(t: String): Int {
    val c = Regex("""^(\d{1,2})[.:](\d{2})$""").find(t.trim()) ?: return -1
    val (j, m) = c.destructured
    val jam = j.toInt()
    val mnt = m.toInt()
    return if (jam in 0..23 && mnt in 0..59) jam * 60 + mnt else -1
}

// Buang baris bertanggal yang sudah lewat. Dikenali: dd/mm, dd/mm/yyyy, yyyy-mm-dd di awal baris.
// Tanpa tahun, dipakai tahun yang paling dekat dengan hari ini.
fun catatanAktif(note: String, hariIni: LocalDate): String = note.lines().filter { baris ->
    val tanggal = tanggalBaris(baris, hariIni)
    tanggal == null || !tanggal.isBefore(hariIni)
}.joinToString("\n").trim()

fun tanggalBarisPublik(baris: String, hariIni: LocalDate): LocalDate? = tanggalBaris(baris, hariIni)

private fun tanggalBaris(baris: String, hariIni: LocalDate): LocalDate? {
    fun buat(y: Int, m: String, d: String) = runCatching { LocalDate.of(y, m.toInt(), d.toInt()) }.getOrNull()
    Regex("""^\s*(\d{4})-(\d{1,2})-(\d{1,2})(?!\d)""").find(baris)?.destructured?.let { (y, m, d) ->
        return buat(y.toInt(), m, d)
    }
    val (d, m, y) = Regex("""^\s*(\d{1,2})/(\d{1,2})(?:/(\d{4}))?(?![\d/])""").find(baris)?.destructured
        ?: return null
    if (y.isNotEmpty()) return buat(y.toInt(), m, d)
    return (-1..1).mapNotNull { buat(hariIni.year + it, m, d) }
        .minByOrNull { abs(it.toEpochDay() - hariIni.toEpochDay()) }
}

data class HasilTugas(val teks: String, val jumlah: Int, val dilewati: Int)

// Isi tugas.txt: "2026-12-31|Nama tugas". Baris kosong dan baris # dilewati.
// Memvalidasi tanggal kalender agar tanggal seperti 2026-02-30 tidak masuk tanpa peringatan.
fun bacaTugasInfo(teks: String): HasilTugas {
    var dilewati = 0
    val hasil = mutableListOf<String>()
    val pola = Regex("""^(\d{4})-(\d{2})-(\d{2})\s*\|\s*(.*)$""")
    for (raw in teks.removePrefix("\uFEFF").lines()) {
        val baris = raw.trim()
        if (baris.isEmpty() || baris.startsWith("#")) continue
        val c = pola.find(baris)
        if (c == null) {
            hasil.add(baris)
        } else {
            val (y, m, d, nama) = c.destructured
            val valid = runCatching { LocalDate.of(y.toInt(), m.toInt(), d.toInt()) }.isSuccess
            if (valid) hasil.add("$d/$m/$y ${nama.trim()}")
            else dilewati++
        }
    }
    return HasilTugas(hasil.joinToString("\n"), hasil.size, dilewati)
}

fun bacaTugas(teks: String): String = bacaTugasInfo(teks).teks

data class HasilJadwal(val jadwal: Map<Int, List<Kuliah>>, val dilewati: Int)

// Isi jadwal.txt: "Hari|07.50-09.30|Nama". Baris format salah atau jam selesai <= jam mulai dilewati.
fun bacaJadwalInfo(teks: String): HasilJadwal {
    val hari = listOf("minggu", "senin", "selasa", "rabu", "kamis", "jumat", "sabtu")
    val pola = Regex("""^([\p{L}'’]+)\s*\|\s*(\d{1,2})[.:](\d{2})\s*-\s*(\d{1,2})[.:](\d{2})\s*\|\s*(.+)$""")
    var dilewati = 0
    val items = mutableListOf<Pair<Int, Kuliah>>()
    for (raw in teks.removePrefix("\uFEFF").lines()) {
        val baris = raw.trim()
        if (baris.isEmpty() || baris.startsWith("#")) continue
        val c = pola.find(baris)
        if (c == null) { dilewati++; continue }
        val (nh, j1, m1, j2, m2, nama) = c.destructured
        val h = hari.indexOf(nh.lowercase().replace("'", "").replace("’", "").replace("ahad", "minggu"))
        val t1 = j1.toInt() * 60 + m1.toInt()
        val t2 = j2.toInt() * 60 + m2.toInt()
        val sah = j1.toInt() < 24 && j2.toInt() < 24 && m1.toInt() < 60 && m2.toInt() < 60 && t2 > t1
        if (h < 0 || !sah) { dilewati++; continue }
        items.add((h + 1) to Kuliah("${j1.padStart(2, '0')}.$m1", "${j2.padStart(2, '0')}.$m2", nama.trim()))
    }
    val map = items.groupBy({ it.first }, { it.second }).mapValues { e -> e.value.sortedBy { menitJam(it.mulai) } }
    return HasilJadwal(map, dilewati)
}

fun bacaJadwal(teks: String): Map<Int, List<Kuliah>> = bacaJadwalInfo(teks).jadwal

data class JadwalHarian(val mulaiTgl: LocalDate, val selesaiTgl: LocalDate, val mulai: String, val selesai: String, val nama: String)

private fun parseTanggalJadwal(s: String): LocalDate? {
    val t = s.trim()
    Regex("""^(\d{4})-(\d{1,2})-(\d{1,2})$""").find(t)?.destructured?.let { (y, m, d) ->
        return runCatching { LocalDate.of(y.toInt(), m.toInt(), d.toInt()) }.getOrNull()
    }
    Regex("""^(\d{1,2})/(\d{1,2})/(\d{4})$""").find(t)?.destructured?.let { (d, m, y) ->
        return runCatching { LocalDate.of(y.toInt(), m.toInt(), d.toInt()) }.getOrNull()
    }
    return null
}

// Format baris jadwal harian (1 hari / beberapa hari):
//   2026-12-28|09.00-11.00|Rapat Panitia
//   2026-12-28..2026-12-30|08.00-12.00|Pelatihan
fun bacaJadwalHarian(teks: String): List<JadwalHarian> {
    val pola = Regex("""^([^|]+)\s*\|\s*(\d{1,2})[.:](\d{2})\s*-\s*(\d{1,2})[.:](\d{2})\s*\|\s*(.+)$""")
    return teks.removePrefix("\uFEFF").lines().mapNotNull { raw ->
        val baris = raw.trim()
        if (baris.isEmpty() || baris.startsWith("#")) return@mapNotNull null
        val c = pola.find(baris) ?: return@mapNotNull null
        val (tglRaw, j1, m1, j2, m2, nama) = c.destructured
        val bagianTgl = tglRaw.split("..")
        val t1 = parseTanggalJadwal(bagianTgl[0]) ?: return@mapNotNull null
        val t2 = if (bagianTgl.size >= 2) parseTanggalJadwal(bagianTgl[1]) ?: return@mapNotNull null else t1
        val tm1 = j1.toInt() * 60 + m1.toInt()
        val tm2 = j2.toInt() * 60 + m2.toInt()
        val sah = !t2.isBefore(t1) && j1.toInt() < 24 && j2.toInt() < 24 && m1.toInt() < 60 && m2.toInt() < 60 && tm2 > tm1
        if (!sah) null
        else JadwalHarian(t1, t2, "${j1.padStart(2, '0')}.$m1", "${j2.padStart(2, '0')}.$m2", nama.trim())
    }
}

// Gabungkan jadwal terusan (mingguan) + jadwal harian aktif pada tanggal tertentu, urut jam mulai
fun gabungJadwalTanggal(rutin: Map<Int, List<Kuliah>>, harian: List<JadwalHarian>, tgl: LocalDate, dow: Int): List<Kuliah> {
    val dariRutin = rutin[dow].orEmpty()
    val dariHarian = harian.filter { !tgl.isBefore(it.mulaiTgl) && !tgl.isAfter(it.selesaiTgl) }
        .map { Kuliah(it.mulai, it.selesai, it.nama, harian = true) }
    return (dariRutin + dariHarian).sortedBy { menitJam(it.mulai) }
}

// Buang jadwal harian yang sudah lewat tanggal selesainya agar tetap rapi
fun jadwalHarianAktifTeks(teks: String, hariIni: LocalDate): String =
    bacaJadwalHarian(teks).filter { !it.selesaiTgl.isBefore(hariIni) }.joinToString("\n") {
        val tgl = if (it.mulaiTgl == it.selesaiTgl) it.mulaiTgl.toString() else "${it.mulaiTgl}..${it.selesaiTgl}"
        "$tgl|${it.mulai}-${it.selesai}|${it.nama}"
    }

// Menit berikutnya saat tampilan harus berubah: waktu sholat, mulai/selesai kuliah, atau ganti hari
fun menitBerikut(menit: Int, sholat: Int, kuliah: List<Kuliah>): Int {
    val batas = kuliah.flatMap { listOf(menitJam(it.mulai), menitJam(it.selesai)) }
        .filter { it >= 0 } + sholat + 1440
    return batas.filter { it > menit }.minOrNull() ?: (menit + 15)
}

// Nama puasa sunnah pada tanggal Masehi tertentu (dengan koreksi Hijriah). Null jika bukan atau hari larangan.
fun labelPuasaSunnah(tanggal: LocalDate, koreksi: Long): String? {
    val h = HijrahDate.from(tanggal.plusDays(koreksi))
    val tgl = h.get(ChronoField.DAY_OF_MONTH)
    val bln = h.get(ChronoField.MONTH_OF_YEAR)
    // Ramadhan, Idul Fitri (1 Syawal), Idul Adha & Tasyrik (10-13 Dzulhijjah)
    if (bln == 9 || (bln == 10 && tgl == 1) || (bln == 12 && tgl in 10..13)) return null

    val hariNama = when (tanggal.dayOfWeek.value) {
        1 -> "Senin"
        4 -> "Kamis"
        else -> null
    }
    val khusus = when {
        bln == 12 && tgl == 9 -> "Arafah"
        bln == 1 && tgl == 9 -> "Tasu'a"
        bln == 1 && tgl == 10 -> "Asyura"
        tgl in 13..15 -> "Ayyamul Bidh $tgl*"
        else -> null
    }
    return when {
        hariNama != null && khusus != null -> "$hariNama + $khusus"
        khusus != null -> "Puasa $khusus"
        hariNama != null -> "Puasa $hariNama"
        else -> null
    }
}

private val BACKUP_STRING_KEYS = arrayOf("note", "jadwal", "jadwal_harian", "kutipan", "pengajian", "kutipan_filter", "sapa_nama", "live_channels", "NIM", "KEY", "PRODI", "TELP", "kota_nama", "kota_id", "pesan_istri", "telp_suami", "haid_riwayat", "haid_selesai", "olahraga_riwayat", "haid_keluhan", "nama_suami", "nama_istri", "nama_anak", "video_channel", "github_repo")
private val BACKUP_INT_KEYS = arrayOf("bg", "hijri", "tasbih_mode", "kutipan_interval", "live_interval", "skala", "qadha", "olahraga_menit", "video_interval")
private val BACKUP_BOOL_KEYS = arrayOf("ingat_sholat", "ingat_jadwal", "ingat_deadline", "mode_malam", "key_tampil", "kutipan_tampil", "live_aktif", "mode_ringkas", "mode_istri", "olahraga_aktif", "ingat_olahraga", "ingat_haid", "auto_cek_update")

fun buatBackupJson(pref: SharedPreferences): String {
    val o = JSONObject()
    o.put("versi", 1)
    BACKUP_STRING_KEYS.forEach { k -> if (pref.contains(k)) o.put(k, pref.getString(k, "")) }
    BACKUP_INT_KEYS.forEach { k -> if (pref.contains(k)) o.put(k, pref.getInt(k, 0)) }
    BACKUP_BOOL_KEYS.forEach { k -> if (pref.contains(k)) o.put(k, pref.getBoolean(k, false)) }
    if (pref.contains("kota_lat")) o.put("kota_lat", pref.getString("kota_lat", ""))
    if (pref.contains("kota_lon")) o.put("kota_lon", pref.getString("kota_lon", ""))
    if (pref.contains("kota_tz")) o.put("kota_tz", pref.getString("kota_tz", ""))
    return o.toString(2)
}

fun pulihkanBackupJson(pref: SharedPreferences, jsonTeks: String): Int {
    val o = JSONObject(jsonTeks)
    val e = pref.edit()
    var count = 0
    BACKUP_STRING_KEYS.forEach { k -> if (o.has(k)) { e.putString(k, o.optString(k)); count++ } }
    BACKUP_INT_KEYS.forEach { k -> if (o.has(k)) { e.putInt(k, o.optInt(k)); count++ } }
    BACKUP_BOOL_KEYS.forEach { k -> if (o.has(k)) { e.putBoolean(k, o.optBoolean(k)); count++ } }
    arrayOf("kota_lat", "kota_lon", "kota_tz").forEach { k ->
        if (o.has(k)) { e.putString(k, o.optString(k)); count++ }
    }
    e.apply()
    return count
}

// Format tiap baris catatan dengan label otomatis [HARI INI], [BESOK], atau [H-x]
fun formatCatatanHtml(aktif: String, hariIni: LocalDate): String {
    if (aktif.isBlank()) return "Tidak ada catatan"
    return aktif.lines().filter { it.isNotBlank() }.joinToString("<br>") { raw ->
        val baris = raw.trim()
        val encoded = TextUtils.htmlEncode(baris)
        val tgl = tanggalBaris(baris, hariIni)
        if (tgl == null) "• $encoded"
        else {
            val sisa = ChronoUnit.DAYS.between(hariIni, tgl)
            when {
                sisa == 0L -> "<font color='#FCA5A5'><b>[HARI INI]</b></font> $encoded"
                sisa == 1L -> "<font color='#FCD34D'><b>[BESOK]</b></font> $encoded"
                sisa in 2L..7L -> "<font color='#7DD3FC'><b>[H-$sisa]</b></font> $encoded"
                else -> "• $encoded"
            }
        }
    }
}

// Deteksi Hari Besar Islam berdasarkan tanggal Hijriah (+ koreksi)
fun hariBesarIslam(hariIni: LocalDate, koreksi: Long): String? {
    val h = HijrahDate.from(hariIni.plusDays(koreksi))
    val tgl = h.get(ChronoField.DAY_OF_MONTH)
    val bln = h.get(ChronoField.MONTH_OF_YEAR)
    return when {
        bln == 1 && tgl == 1 -> "Selamat Tahun Baru Hijriah ${h.get(ChronoField.YEAR)} H"
        bln == 1 && tgl == 10 -> "Hari Asyura (10 Muharram)"
        bln == 3 && tgl == 12 -> "Maulid Nabi Muhammad SAW"
        bln == 7 && tgl == 27 -> "Peringatan Isra Mi'raj"
        bln == 8 && tgl == 15 -> "Malam / Hari Nisfu Syaban"
        bln == 9 && tgl == 1 -> "Marhaban Ya Ramadhan"
        bln == 9 && tgl == 17 -> "Nuzulul Qur'an (17 Ramadhan)"
        bln == 10 && tgl == 1 -> "Selamat Hari Raya Idul Fitri"
        bln == 12 && tgl == 9 -> "Hari Arafah (9 Dzulhijjah)"
        bln == 12 && tgl == 10 -> "Selamat Hari Raya Idul Adha"
        bln == 12 && tgl in 11..13 -> "Hari Tasyrik ($tgl Dzulhijjah)"
        else -> null
    }
}

// Banner pengingat otomatis: Hari Besar Islam, hari Jumat, atau Dzikir Pagi/Petang
fun teksBannerHarian(hariIni: LocalDate, menit: Int, koreksi: Long = 0L): String? {
    hariBesarIslam(hariIni, koreksi)?.let { return "✦ $it" }
    val jam = menit / 60
    if (hariIni.dayOfWeek == DayOfWeek.FRIDAY && jam in 5..17) {
        return "Jumat Mubarak: Al-Kahfi • Shalawat • Doa ba'da Ashar"
    }
    return when (jam) {
        in 4..9 -> "Dzikir Pagi • Qabliyah Subuh & Dhuha"
        in 15..17 -> "Dzikir Petang • Perbanyak istighfar"
        else -> null
    }
}

const val PENGAJIAN_DEFAULT = """• Senin (Ba'da Subuh) — Qultum Subuh (Ust. H. Fahrur Razi)
• Senin (Ba'da Maghrib) — Majlis Ta'lim (Al Habib Muhsin bin Al Hamid)
• Selasa (Ba'da Subuh) — Qultum Subuh (Ust. H. Asyari Rochman)
• Selasa Wage (Selapanan) — Kitab Al-Hikam (KH. Imron Jamil, Jombang)
• Rabu (Ba'da Subuh) — Qultum Subuh (Ust. H. Fauzi Rahbini)
• Rabu (Ba'da Maghrib) — Shofwatut Tafasir (KH. Mahfudz Sattar)
• Kamis (Ba'da Subuh) — Qultum Subuh (Ust. Luqman Nawawi)
• Jumat (Ba'da Subuh) — Qultum Subuh (Pemateri bergilir)
• Jumat (Ba'da Maghrib) — Tanbihul Mughtarin (Ust. H. Ali Rahbini)
• Sabtu (Ba'da Maghrib) — Qurrotul 'Ain (Ust. H. Zainullah)
• Ahad (Berkala) — Tanqihul Qoul / Majelis Keputrian & Khotmil Qur'an"""

// Rapikan file pengajian.txt (mendukung "Hari|Jam|Kajian" maupun teks bebas per baris)
fun bacaPengajian(teks: String): String = teks.removePrefix("\uFEFF").lines()
    .map { it.trim() }
    .filter { it.isNotEmpty() && !it.startsWith("#") }
    .joinToString("\n") { baris ->
        val p = baris.split("|").map { it.trim() }
        if (p.size >= 3) "• ${p[0]} (${p[1]}) — ${p.drop(2).joinToString(" | ")}"
        else if (p.size == 2) "• ${p[0]} — ${p[1]}"
        else "• $baris"
    }

private val DAFTAR_PASARAN = arrayOf("Legi", "Pahing", "Pon", "Wage", "Kliwon")

// Referensi kalender Jawa: 1 Januari 2024 adalah Senin Pahing (indeks 1)
fun pasaranJawa(tanggal: LocalDate): String {
    val ref = LocalDate.of(2024, 1, 1)
    val idx = ((tanggal.toEpochDay() - ref.toEpochDay()) + 1L).mod(5L).toInt()
    return DAFTAR_PASARAN[idx]
}

fun namaHariIndonesia(tanggal: LocalDate): String = when (tanggal.dayOfWeek) {
    DayOfWeek.MONDAY -> "Senin"
    DayOfWeek.TUESDAY -> "Selasa"
    DayOfWeek.WEDNESDAY -> "Rabu"
    DayOfWeek.THURSDAY -> "Kamis"
    DayOfWeek.FRIDAY -> "Jumat"
    DayOfWeek.SATURDAY -> "Sabtu"
    DayOfWeek.SUNDAY -> "Ahad"
}

// Saring baris jadwal pengajian sesuai hari ini (dan pasaran Jawa bila baris menyebut Legi/Pahing/Pon/Wage/Kliwon)
fun saringPengajianHariIni(teks: String, hariIni: LocalDate): String {
    val kataHari = when (hariIni.dayOfWeek) {
        DayOfWeek.MONDAY -> listOf("senin")
        DayOfWeek.TUESDAY -> listOf("selasa")
        DayOfWeek.WEDNESDAY -> listOf("rabu")
        DayOfWeek.THURSDAY -> listOf("kamis")
        DayOfWeek.FRIDAY -> listOf("jumat", "jum'at", "jum’at")
        DayOfWeek.SATURDAY -> listOf("sabtu")
        DayOfWeek.SUNDAY -> listOf("ahad", "minggu")
    }
    val pasaranIni = pasaranJawa(hariIni).lowercase()
    val semuaPasaran = DAFTAR_PASARAN.map { it.lowercase() }
    return teks.lines().map { it.trim() }.filter { baris ->
        if (baris.isEmpty()) return@filter false
        val bersih = baris.trimStart('•', '-', '*', ' ').lowercase()
        if (kataHari.none { k -> bersih.startsWith(k) }) return@filter false
        val pasaranBaris = semuaPasaran.firstOrNull { p ->
            Regex("""^\p{L}+['’]?\p{L}*\s+$p\b""").containsMatchIn(bersih)
        }
        pasaranBaris == null || pasaranBaris == pasaranIni
    }.joinToString("\n")
}

// Hitung sisa hari menuju 1 Ramadhan berikutnya berdasarkan koreksi Hijriah
fun hariMenujuRamadhan(today: LocalDate, koreksi: Long): Long? {
    val hNow = HijrahDate.from(today.plusDays(koreksi))
    if (hNow.get(ChronoField.MONTH_OF_YEAR) == 9) return 0L
    return (1L..370L).firstOrNull { off ->
        val h = HijrahDate.from(today.plusDays(off + koreksi))
        h.get(ChronoField.MONTH_OF_YEAR) == 9 && h.get(ChronoField.DAY_OF_MONTH) == 1
    }
}
