package id.wahyu.jadwal

import android.app.Activity
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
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
        val hariIni = LocalDate.now()
        val haid = sedangHaid(pref)
        val qadha = pref.getInt("qadha", 0)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 56, 40, 56)
        }
        fun tulis(isi: String, ukuran: Float, warna: Int = 0xFFFFFFFF.toInt()) =
            root.addView(TextView(this).apply {
                text = isi
                textSize = ukuran
                setTextColor(warna)
                setPadding(0, 12, 0, 12)
            })
        fun judul(isi: String) = tulis(isi, 16f, 0xFFF9A8D4.toInt())
        fun tombol(isi: String, aksi: () -> Unit) = root.addView(Button(this).apply {
            text = isi
            isAllCaps = false
            setOnClickListener { aksi() }
        })

        tulis("Catatan haid", 24f, 0xFFF9A8D4.toInt())
        tulis(teksHaid(pref, hariIni), 18f)

        if (haid) {
            tombol("Saya sudah suci hari ini") { catatSuci(hariIni) }
            tombol("Saya sudah suci sejak kemarin") {
                val kemarin = hariIni.minusDays(1)
                if (kemarin.isBefore(riwayatHaid(pref).last())) tutup("Tanggal suci sebelum tanggal mulai")
                else catatSuci(kemarin)
            }
        } else {
            tombol("Haid mulai hari ini") {
                if (bolehMulai(hariIni)) { mulaiHaid(pref, hariIni); tutup("Tercatat") }
            }
            tombol("Haid mulai di tanggal lain") { pilihTanggal(hariIni) }
        }

        judul("Utang puasa (qadha): $qadha hari")
        tombol("Sudah bayar 1 hari") {
            pref.edit().putInt("qadha", (qadha - 1).coerceAtLeast(0)).apply()
            tutup("Alhamdulillah")
        }
        tombol("Tambah 1 hari utang") {
            pref.edit().putInt("qadha", qadha + 1).apply()
            tutup("Utang puasa ditambah")
        }

        judul("Kesehatan")
        tombol("Catat keluhan hari ini") { catatKeluhan() }
        tombol("Lihat riwayat keluhan") { lihatKeluhan() }
        tombol("Panduan SADARI") { panduanSadari() }

        judul("Salah catat?")
        tombol("Hapus catatan haid terakhir") {
            yakin("Hapus catatan haid terakhir? Utang puasa tidak ikut berubah.") { batalkanCatatanHaid(pref) }
        }
        tombol("Nolkan utang puasa") {
            yakin("Jadikan utang puasa 0 hari?") { pref.edit().remove("qadha").apply() }
        }
        tombol("Reset semua catatan haid") {
            yakin("Hapus semua riwayat haid, keluhan, dan utang puasa? Tidak bisa dikembalikan.") {
                pref.edit().remove("haid_riwayat").remove("haid_selesai").remove("haid_keluhan").remove("qadha").apply()
            }
        }
        tombol("Tutup") { finish() }

        setContentView(ScrollView(this).apply {
            setBackgroundColor(0xFF2A0F1F.toInt())
            addView(root)
        })
    }

    private fun yakin(pesan: String, aksi: () -> Unit) {
        AlertDialog.Builder(this)
            .setMessage(pesan)
            .setPositiveButton("Ya") { _, _ -> aksi(); tutup("Sudah dihapus") }
            .setNegativeButton("Batal", null)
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
                        .setPositiveButton("Mengerti") { _, _ -> }
                        .show()
                } else tutup("Keluhan tersimpan")
            }
            .setNegativeButton("Batal") { _, _ -> }
            .show()
    }

    private fun lihatKeluhan() {
        AlertDialog.Builder(this)
            .setTitle("Riwayat keluhan")
            .setMessage(riwayatKeluhan(getSharedPreferences("w", 0)))
            .setPositiveButton("Tutup") { _, _ -> }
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
            .setPositiveButton("Tutup") { _, _ -> }
            .show()
    }

    private fun catatSuci(tanggal: LocalDate) {
        val tambah = selesaiHaid(getSharedPreferences("w", 0), tanggal)
        tutup(if (tambah > 0) "Tercatat. Qadha bertambah $tambah hari" else "Tercatat")
    }

    private fun bolehMulai(hariIni: LocalDate): Boolean {
        val awal = tanggalMulaiPalingAwal(getSharedPreferences("w", 0))
        if (awal == null || !hariIni.isBefore(awal)) return true
        tutup("Sudah ditandai suci hari ini. Kalau salah, pakai Hapus catatan haid terakhir")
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
        d.show()
    }

    private fun tutup(pesan: String) {
        Toast.makeText(this, pesan, Toast.LENGTH_SHORT).show()
        segarkanWidget(this)
        PengingatReceiver.jadwalkan(this)
        tampilkanMenu()
    }
}
