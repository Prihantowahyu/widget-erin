package id.wahyu.jadwal

import android.content.SharedPreferences
import java.time.LocalDate

data class Gerakan(val nama: String, val menit: Int, val langkah: String)

private val GERAK_RINGAN = listOf(
    Gerakan("Jalan santai", 10, "1. Pakai alas kaki yang nyaman\n2. Jalan pelan 2 menit\n3. Jalan agak cepat 6 menit, masih bisa mengobrol\n4. Pelankan 2 menit"),
    Gerakan("Peregangan leher & bahu", 5, "1. Miringkan kepala ke kanan dan kiri, tahan 10 detik\n2. Putar bahu ke depan dan belakang 10 kali\n3. Satukan jari, dorong tangan ke atas 10 detik\n4. Ulangi 3 kali"),
    Gerakan("Jalan di tempat", 5, "1. Jalan di tempat pelan 1 menit\n2. Angkat lutut sedikit lebih tinggi 3 menit\n3. Ayunkan tangan\n4. Pelankan 1 menit"),
    Gerakan("Duduk-berdiri di kursi", 5, "1. Pakai kursi kokoh, sandarkan ke tembok\n2. Berdiri lalu duduk pelan 8 kali\n3. Istirahat 1 menit\n4. Ulangi 2 kali"),
    Gerakan("Dorong tembok", 5, "1. Berdiri selangkah dari tembok\n2. Tangan di tembok selebar bahu\n3. Tekuk siku, dorong kembali, 8 kali\n4. Istirahat, ulangi 2 kali")
)

private val GERAK_LEMBUT = listOf(
    Gerakan("Napas dan peregangan", 5, "1. Duduk nyaman\n2. Tarik napas 4 hitungan, buang 6 hitungan, 5 kali\n3. Putar bahu pelan 10 kali\n4. Condongkan badan ke kanan dan kiri pelan"),
    Gerakan("Jalan pelan", 5, "1. Jalan pelan di rumah atau halaman\n2. Napas santai\n3. Berhenti kalau tidak nyaman")
)

fun gerakanHariIni(pref: SharedPreferences, hariIni: LocalDate): Gerakan {
    val daftar = if (sedangHaid(pref)) GERAK_LEMBUT else GERAK_RINGAN
    return daftar[(hariIni.toEpochDay() % daftar.size).toInt()]
}

fun riwayatOlahraga(pref: SharedPreferences): Set<String> =
    pref.getString("olahraga_riwayat", "").orEmpty().split(",").filter { it.isNotBlank() }.toSet()

fun sudahOlahraga(pref: SharedPreferences, tanggal: LocalDate) = tanggal.toString() in riwayatOlahraga(pref)

fun tandaiOlahraga(pref: SharedPreferences, hariIni: LocalDate, selesai: Boolean) {
    val lama = riwayatOlahraga(pref)
    val baru = if (selesai) lama + hariIni.toString() else lama - hariIni.toString()
    pref.edit().putString("olahraga_riwayat", baru.sorted().takeLast(30).joinToString(",")).apply()
}

// Jumlah hari berolahraga dalam 7 hari terakhir
fun hitungOlahraga7Hari(pref: SharedPreferences, hariIni: LocalDate): Int =
    (0L..6L).count { sudahOlahraga(pref, hariIni.minusDays(it)) }

fun teksOlahraga(pref: SharedPreferences, hariIni: LocalDate): String {
    val g = gerakanHariIni(pref, hariIni)
    val status = if (sudahOlahraga(pref, hariIni)) "✓ Selesai hari ini" else "${g.nama} • ${g.menit} menit"
    return "🚶 GERAK RINGAN\n$status  (${hitungOlahraga7Hari(pref, hariIni)}/7 hari)"
}
