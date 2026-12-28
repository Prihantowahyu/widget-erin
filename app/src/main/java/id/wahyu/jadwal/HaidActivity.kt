package id.wahyu.jadwal

import android.app.Activity
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.os.Bundle
import android.widget.Toast
import java.time.LocalDate

// Menu catatan haid yang dibuka dari widget
class HaidActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tampilkanMenu()
    }

    private fun tampilkanMenu() {
        val pref = getSharedPreferences("w", 0)
        val haid = riwayatHaid(pref).isNotEmpty() && pref.getString("haid_selesai", "").isNullOrEmpty()
        val menu = arrayOf(
            if (haid) "Sudah suci hari ini" else "Mulai haid hari ini",
            if (haid) "Perbaiki: suci kemarin" else "Mulai haid di tanggal lain",
            "Qadha puasa +1",
            "Sudah qadha 1 hari",
            "Hapus catatan terakhir",
            "Panduan SADARI",
            "Catat keluhan hari ini",
            "Riwayat keluhan"
        )
        AlertDialog.Builder(this)
            .setTitle(teksHaid(pref, LocalDate.now()))
            .setItems(menu) { _, pilih ->
                val hariIni = LocalDate.now()
                when (pilih) {
                    0 -> if (haid) catatSuci(hariIni) else if (bolehMulai(hariIni)) { mulaiHaid(pref, hariIni); tutup("Tercatat") }
                    1 -> if (haid) {
                        val kemarin = hariIni.minusDays(1)
                        if (kemarin.isBefore(riwayatHaid(pref).last())) tutup("Tanggal suci sebelum tanggal mulai")
                        else catatSuci(kemarin)
                    } else pilihTanggal(hariIni)
                    2 -> { pref.edit().putInt("qadha", pref.getInt("qadha", 0) + 1).apply(); tutup("Qadha ditambah") }
                    3 -> {
                        pref.edit().putInt("qadha", (pref.getInt("qadha", 0) - 1).coerceAtLeast(0)).apply()
                        tutup("Alhamdulillah")
                    }
                    4 -> { batalkanCatatanHaid(pref); tutup("Catatan terakhir dihapus") }
                    5 -> panduanSadari()
                    6 -> catatKeluhan()
                    else -> lihatKeluhan()
                }
            }
            .setOnCancelListener { finish() }
            .show()
    }

    private fun catatKeluhan() {
        val pref = getSharedPreferences("w", 0)
        val hariIni = LocalDate.now()
        val lama = bacaKeluhan(pref)[hariIni].orEmpty()
        val dipilih = BooleanArray(DAFTAR_KELUHAN.size) { DAFTAR_KELUHAN[it] in lama }
        AlertDialog.Builder(this)
            .setTitle("Keluhan hari ini")
            .setMultiChoiceItems(DAFTAR_KELUHAN, dipilih) { _, i, cek -> dipilih[i] = cek }
            .setPositiveButton("Simpan") { _, _ ->
                val pilihan = DAFTAR_KELUHAN.filterIndexed { i, _ -> dipilih[i] }
                simpanKeluhan(pref, hariIni, pilihan)
                // Keluhan berat: sarankan periksa
                if (DAFTAR_KELUHAN[1] in pilihan || DAFTAR_KELUHAN[7] in pilihan) {
                    AlertDialog.Builder(this)
                        .setTitle("Sebaiknya periksa")
                        .setMessage("Nyeri sampai sulit beraktivitas atau darah sangat banyak perlu diperiksakan ke bidan atau dokter. Bila sampai pingsan, sangat lemas, atau harus ganti pembalut tiap jam, segera ke IGD.")
                        .setPositiveButton("Mengerti") { _, _ -> finish() }
                        .setOnCancelListener { finish() }
                        .show()
                } else tutup("Keluhan tersimpan")
            }
            .setNegativeButton("Batal") { _, _ -> finish() }
            .setOnCancelListener { finish() }
            .show()
    }

    private fun lihatKeluhan() {
        AlertDialog.Builder(this)
            .setTitle("Riwayat keluhan")
            .setMessage(riwayatKeluhan(getSharedPreferences("w", 0)))
            .setPositiveButton("Tutup") { _, _ -> finish() }
            .setOnCancelListener { finish() }
            .show()
    }

    private fun panduanSadari() {
        AlertDialog.Builder(this)
            .setTitle("SADARI (periksa payudara sendiri)")
            .setMessage("Lakukan hari ke-7 sampai ke-10 dari hari pertama haid.\n\n" +
                "1. Di depan cermin, lihat bentuk, kulit, dan puting. Ulangi dengan tangan diangkat\n" +
                "2. Raba dengan tiga jari, gerakan melingkar, seluruh payudara sampai ketiak\n" +
                "3. Ulangi sambil berbaring\n\n" +
                "Segera periksa ke dokter atau puskesmas bila ada benjolan, kulit berkerut, puting tertarik, atau keluar cairan. " +
                "SADARI tidak menggantikan pemeriksaan tenaga kesehatan.")
            .setPositiveButton("Tutup") { _, _ -> finish() }
            .setOnCancelListener { finish() }
            .show()
    }

    private fun catatSuci(tanggal: LocalDate) {
        val tambah = selesaiHaid(getSharedPreferences("w", 0), tanggal)
        tutup(if (tambah > 0) "Tercatat. Qadha bertambah $tambah hari" else "Tercatat")
    }

    private fun bolehMulai(hariIni: LocalDate): Boolean {
        val awal = tanggalMulaiPalingAwal(getSharedPreferences("w", 0))
        if (awal == null || !hariIni.isBefore(awal)) return true
        tutup("Sudah ditandai suci hari ini. Kalau salah, pilih Hapus catatan terakhir")
        return false
    }

    private fun pilihTanggal(hariIni: LocalDate) {
        val pref = getSharedPreferences("w", 0)
        if (!bolehMulai(hariIni)) return
        val d = DatePickerDialog(this, { _, y, m, t ->
            mulaiHaid(pref, LocalDate.of(y, m + 1, t))
            tutup("Tercatat")
        }, hariIni.year, hariIni.monthValue - 1, hariIni.dayOfMonth)
        d.datePicker.maxDate = System.currentTimeMillis()
        // Tidak boleh sebelum catatan terakhir
        tanggalMulaiPalingAwal(pref)?.let {
            d.datePicker.minDate = it.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        }
        d.setOnCancelListener { finish() }
        d.show()
    }

    private fun tutup(pesan: String) {
        Toast.makeText(this, pesan, Toast.LENGTH_SHORT).show()
        segarkanWidget(this)
        PengingatReceiver.jadwalkan(this)
        finish()
    }
}
