package id.wahyu.jadwal

import android.content.SharedPreferences
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoField
import java.time.temporal.ChronoUnit
import java.util.Locale

// Catatan haid. "haid_riwayat" = tanggal mulai (dipisah koma), "haid_selesai" = tanggal suci siklus terakhir (kosong = masih haid)
fun riwayatHaid(pref: SharedPreferences): List<LocalDate> =
    pref.getString("haid_riwayat", "").orEmpty().split(",")
        .mapNotNull { runCatching { LocalDate.parse(it.trim()) }.getOrNull() }
        .sorted()

fun sedangHaid(pref: SharedPreferences): Boolean =
    pref.getBoolean("mode_istri", false) && riwayatHaid(pref).isNotEmpty() &&
        pref.getString("haid_selesai", "").isNullOrEmpty()

// Rata-rata dari maksimal 6 jarak siklus terakhir; 28 hari bila data belum cukup
fun panjangSiklus(riwayat: List<LocalDate>): Long {
    val jarak = riwayat.zipWithNext { a, b -> ChronoUnit.DAYS.between(a, b) }
        .filter { it in 15L..60L }.takeLast(6)
    return if (jarak.isEmpty()) 28L else jarak.sum() / jarak.size
}

fun teksHaid(pref: SharedPreferences, hariIni: LocalDate): String {
    val riwayat = riwayatHaid(pref)
    val qadha = pref.getInt("qadha", 0)
    val baris = when {
        riwayat.isEmpty() -> "Catatan haid: ketuk untuk mulai mencatat"
        pref.getString("haid_selesai", "").isNullOrEmpty() -> {
            val ke = ChronoUnit.DAYS.between(riwayat.last(), hariIni) + 1
            if (ke > 15) "Sudah hari ke-$ke. Periksakan ke bidan/dokter dan tanyakan hukumnya"
            else "Haid hari ke-$ke"
        }
        else -> {
            val berikut = riwayat.last().plusDays(panjangSiklus(riwayat))
            val sisa = ChronoUnit.DAYS.between(hariIni, berikut)
            val tgl = berikut.format(DateTimeFormatter.ofPattern("d MMM", Locale("id", "ID")))
            when {
                sisa > 0 -> "Perkiraan haid: $tgl ($sisa hari lagi)"
                sisa == 0L -> "Perkiraan haid: hari ini"
                else -> "Lewat ${-sisa} hari dari perkiraan ($tgl)"
            }
        }
    }
    val lengkap = if (qadha > 0) "$baris\nQadha puasa: $qadha hari" else baris
    return if (waktunyaSadari(pref, hariIni)) "$lengkap\n🎀 Waktunya SADARI, ketuk untuk panduan" else lengkap
}

// SADARI dianjurkan pada hari ke-7 sampai ke-10, dihitung dari hari pertama haid
fun waktunyaSadari(pref: SharedPreferences, hariIni: LocalDate): Boolean {
    val mulai = riwayatHaid(pref).lastOrNull() ?: return false
    return ChronoUnit.DAYS.between(mulai, hariIni) + 1 in 7L..10L
}

// Tanggal mulai baru harus sesudah tanggal suci terakhir, supaya qadha tidak terhitung dua kali
fun tanggalMulaiPalingAwal(pref: SharedPreferences): LocalDate? =
    runCatching { LocalDate.parse(pref.getString("haid_selesai", "").orEmpty()).plusDays(1) }.getOrNull()

fun mulaiHaid(pref: SharedPreferences, hariIni: LocalDate) {
    val baru = (riwayatHaid(pref) + hariIni).distinct().takeLast(12)
    pref.edit().putString("haid_riwayat", baru.joinToString(",")).putString("haid_selesai", "").apply()
}

// Hari Ramadhan yang terlewat (dari mulai haid sampai sehari sebelum suci) ditambahkan ke qadha
fun selesaiHaid(pref: SharedPreferences, hariIni: LocalDate): Int {
    var hari = riwayatHaid(pref).lastOrNull() ?: return 0
    val koreksi = pref.getInt("hijri", 0).toLong()
    var tambah = 0
    var batas = 0
    while (hari.isBefore(hariIni) && batas++ < 15) {
        if (HijrahDate.from(hari.plusDays(koreksi)).get(ChronoField.MONTH_OF_YEAR) == 9) tambah++
        hari = hari.plusDays(1)
    }
    pref.edit().putString("haid_selesai", hariIni.toString())
        .putInt("qadha", pref.getInt("qadha", 0) + tambah).apply()
    return tambah
}

fun batalkanCatatanHaid(pref: SharedPreferences) {
    val sisa = riwayatHaid(pref).dropLast(1)
    pref.edit().putString("haid_riwayat", sisa.joinToString(","))
        .putString("haid_selesai", sisa.lastOrNull()?.toString().orEmpty()).apply()
}
