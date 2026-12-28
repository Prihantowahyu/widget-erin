package id.wahyu.jadwal

// Urutan: subuh, dhuha, dzuhur, ashar, maghrib, isya, imsak (menit sejak 00.00)
// Baris simpanan: "yyyy-mm-dd|03:49|05:37|11:33|15:00|17:51|19:07|03:39"
// Angka unduhan hanya dipakai bila selisihnya paling banyak 10 menit dari hitungan sendiri.
fun pilihWaktu(simpanan: String, tanggal: String, hitung: IntArray): Pair<IntArray, Boolean> {
    val dasar = hitung + (hitung[0] - 10)
    val baris = simpanan.lines().firstOrNull { it.startsWith("$tanggal|") } ?: return dasar to false
    val unduh = baris.split("|").drop(1)
    var dipakai = 0
    val hasil = IntArray(7) { i ->
        val c = Regex("""^(\d{1,2}):(\d{2})$""").find(unduh.getOrNull(i)?.trim().orEmpty())
        val menit = c?.destructured?.let { (j, m) -> j.toInt() * 60 + m.toInt() }
        if (menit != null && kotlin.math.abs(menit - dasar[i]) <= 10) menit.also { if (i != 1 && i != 6) dipakai++ }
        else dasar[i]
    }
    return hasil to (dipakai == 5)
}
