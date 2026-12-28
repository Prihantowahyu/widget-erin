package id.wahyu.jadwal

// Model jadwal. Format jam HH.mm. Kosong secara default agar aman dibagikan ke umum;
// pengguna mengisi atau mengimpor jadwal sendiri dari menu pengaturan aplikasi.
data class Kuliah(val mulai: String, val selesai: String, val nama: String, val harian: Boolean = false)

val JADWAL: Map<Int, List<Kuliah>> = emptyMap()
