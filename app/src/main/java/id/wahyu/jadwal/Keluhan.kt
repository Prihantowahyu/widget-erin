package id.wahyu.jadwal

import android.content.SharedPreferences
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

val DAFTAR_KELUHAN = arrayOf(
    "Nyeri perut ringan", "Nyeri sampai sulit beraktivitas", "Sakit pinggang", "Pusing",
    "Lemas", "Suasana hati naik turun", "Nyeri payudara", "Darah sangat banyak"
)

// "haid_keluhan" = satu baris per tanggal: 2026-12-28|Pusing;Lemas
fun bacaKeluhan(pref: SharedPreferences): Map<LocalDate, List<String>> =
    pref.getString("haid_keluhan", "").orEmpty().lines().mapNotNull { baris ->
        val tgl = runCatching { LocalDate.parse(baris.substringBefore("|")) }.getOrNull()
        val isi = baris.substringAfter("|", "").split(";").filter { it.isNotBlank() }
        if (tgl == null || isi.isEmpty()) null else tgl to isi
    }.toMap()

fun simpanKeluhan(pref: SharedPreferences, tanggal: LocalDate, pilihan: List<String>) {
    val data = bacaKeluhan(pref).toMutableMap()
    if (pilihan.isEmpty()) data.remove(tanggal) else data[tanggal] = pilihan
    val teks = data.entries.sortedBy { it.key }.takeLast(90)
        .joinToString("\n") { "${it.key}|${it.value.joinToString(";")}" }
    pref.edit().putString("haid_keluhan", teks).apply()
}

fun riwayatKeluhan(pref: SharedPreferences): String {
    val format = DateTimeFormatter.ofPattern("d MMM yyyy", Locale("id", "ID"))
    val baris = bacaKeluhan(pref).entries.sortedByDescending { it.key }.take(30)
        .joinToString("\n\n") { "${it.key.format(format)}\n${it.value.joinToString(", ")}" }
    return baris.ifEmpty { "Belum ada catatan keluhan" }
}
