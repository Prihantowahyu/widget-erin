package id.wahyu.jadwal

import android.app.Activity
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.File
import java.lang.ref.WeakReference
import java.time.LocalDate
import java.util.Calendar
import kotlin.concurrent.thread

class MainActivity : Activity() {
    private lateinit var isi: EditText
    private lateinit var had: EditText
    private lateinit var etNamaSapa: EditText
    private lateinit var kolom: List<EditText>
    private lateinit var tvStat: TextView
    private var level = 1
    private var koreksi = 0
    private var modeTasbih = 0
    private lateinit var kotaDipilih: KotaSholat
    private lateinit var cbSholat: CheckBox
    private lateinit var cbJadwal: CheckBox
    private lateinit var cbDeadline: CheckBox
    private lateinit var cbMalam: CheckBox
    private lateinit var cbTampilKutipan: CheckBox
    private lateinit var cbRingkas: CheckBox
    private lateinit var cbLiveAktif: CheckBox
    private lateinit var cbIstri: CheckBox
    private lateinit var etPesanIstri: EditText
    private lateinit var etTelpSuami: EditText
    private lateinit var cbOlahraga: CheckBox
    private lateinit var cbIngatOlahraga: CheckBox
    private lateinit var kolomNama: List<Pair<String, EditText>>
    private var olahragaMenit = 6 * 60
    private var liveInterval = 15

    private fun buatKartu(judul: String, vararg views: View): LinearLayout {
        val kartu = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 20, 24, 20)
            background = GradientDrawable().apply {
                setColor(0xFF102240.toInt())
                setStroke(2, 0x557DD3FC.toInt())
                cornerRadius = 24f
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 20 }
        }
        kartu.addView(TextView(this).apply {
            text = judul
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(0xFF7DD3FC.toInt())
            setPadding(4, 0, 4, 12)
        })
        views.forEach { kartu.addView(it) }
        return kartu
    }

    private fun gayaEdit(et: EditText) = et.apply {
        setTextColor(0xFFFFFFFF.toInt())
        setHintTextColor(0xFF94A3B8.toInt())
    }

    private fun gayaCb(cb: CheckBox) = cb.apply {
        setTextColor(0xFFDCEBFF.toInt())
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pref = getSharedPreferences("w", 0)
        level = pref.getInt("bg", 1).coerceIn(0, 2)
        koreksi = pref.getInt("hijri", 0)
        modeTasbih = pref.getInt("tasbih_mode", 0).coerceIn(0, NAMA_MODE_TASBIH.lastIndex)
        kotaDipilih = kotaAktif(pref)

        etNamaSapa = gayaEdit(EditText(this).apply {
            hint = "Nama sapaan (opsional, mis: Pak Wahyu)"
            setText(pref.getString("sapa_nama", ""))
        })

        kolom = arrayOf("NIM", "KEY", "PRODI", "TELP").map { label ->
            gayaEdit(EditText(this).apply {
                hint = label
                setText(pref.getString(label, if (label == "TELP") TELP else ""))
                when (label) {
                    "KEY" -> inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                    "TELP" -> inputType = InputType.TYPE_CLASS_PHONE
                    "NIM" -> inputType = InputType.TYPE_CLASS_TEXT
                }
            })
        }

        isi = gayaEdit(EditText(this).apply {
            hint = "Deadline & catatan (contoh: 26/12 Presentasi...)"
            setText(pref.getString("note", AWAL))
            minLines = 4
        })
        had = gayaEdit(EditText(this).apply {
            hint = "Kutipan (KATEGORI|SUMBER|ISI|PESAN)"
            setText(sumberKutipan(pref))
            maxLines = 5
        })

        val namaBg = arrayOf("Bening", "Sedang", "Pekat")
        val pilihBg = Button(this).apply { text = "Transparansi: ${namaBg[level]}" }
        pilihBg.setOnClickListener {
            level = (level + 1) % 3
            pilihBg.text = "Transparansi: ${namaBg[level]}"
            pref.edit().putInt("bg", level).apply()
            segarkanWidget(this)
            val jamSekarang = Calendar.getInstance().let { it.get(Calendar.HOUR_OF_DAY) * 60 + it.get(Calendar.MINUTE) }
            val sedangMalam = jamSekarang >= 21 * 60 || jamSekarang < 4 * 60 + 30
            if (cbMalam.isChecked && sedangMalam && level != 2) {
                Toast.makeText(this, "Transparansi disimpan (${namaBg[level]}). Mode Malam aktif (21:00–04:30), widget tetap Pekat.", Toast.LENGTH_LONG).show()
            } else {
                Toast.makeText(this, "Transparansi: ${namaBg[level]}", Toast.LENGTH_SHORT).show()
            }
        }

        var idxSkala = PILIHAN_SKALA.indexOf(skalaWidget(pref))
        val btnSkala = Button(this).apply { text = "Ukuran Widget: ${PILIHAN_SKALA[idxSkala]}%" }
        btnSkala.setOnClickListener {
            idxSkala = (idxSkala + 1) % PILIHAN_SKALA.size
            btnSkala.text = "Ukuran Widget: ${PILIHAN_SKALA[idxSkala]}%"
            pref.edit().putInt("skala", PILIHAN_SKALA[idxSkala]).apply()
            segarkanWidget(this)
        }

        etPesanIstri = gayaEdit(EditText(this).apply {
            hint = "Pesan untuk istri (opsional)"
            setText(pref.getString("pesan_istri", ""))
        })
        etTelpSuami = gayaEdit(EditText(this).apply {
            hint = "Nomor telepon suami"
            inputType = InputType.TYPE_CLASS_PHONE
            setText(pref.getString("telp_suami", ""))
        })
        cbIstri = gayaCb(CheckBox(this).apply {
            text = "Mode Istri (haid, pesan, telepon suami)"
            isChecked = pref.getBoolean("mode_istri", false)
        })
        val btnSimpanIstri = Button(this).apply { text = "Simpan Mode Istri" }
        btnSimpanIstri.setOnClickListener {
            pref.edit()
                .putBoolean("mode_istri", cbIstri.isChecked)
                .putString("pesan_istri", etPesanIstri.text.toString().trim())
                .putString("telp_suami", etTelpSuami.text.toString().trim())
                .apply()
            segarkanWidget(this)
            PengingatReceiver.jadwalkan(this)
            Toast.makeText(this, "Mode Istri disimpan", Toast.LENGTH_SHORT).show()
        }

        cbOlahraga = gayaCb(CheckBox(this).apply {
            text = "Tampilkan Gerak Ringan di widget"
            isChecked = pref.getBoolean("olahraga_aktif", false)
        })
        cbIngatOlahraga = gayaCb(CheckBox(this).apply {
            text = "Pengingat gerak ringan"
            isChecked = pref.getBoolean("ingat_olahraga", false)
            setOnCheckedChangeListener { _, checked -> if (checked) mintaIzinNotif() }
        })
        val opsiJam = intArrayOf(6 * 60, 9 * 60, 16 * 60 + 30, 20 * 60)
        var idxJam = opsiJam.indexOf(pref.getInt("olahraga_menit", 6 * 60)).coerceAtLeast(0)
        olahragaMenit = opsiJam[idxJam]
        fun teksJam() = "Jam pengingat: %02d.%02d".format(opsiJam[idxJam] / 60, opsiJam[idxJam] % 60)
        val btnJam = Button(this).apply { text = teksJam() }
        btnJam.setOnClickListener {
            idxJam = (idxJam + 1) % opsiJam.size
            olahragaMenit = opsiJam[idxJam]
            btnJam.text = teksJam()
        }
        val btnSimpanOlahraga = Button(this).apply { text = "Simpan Gerak Ringan" }
        btnSimpanOlahraga.setOnClickListener {
            pref.edit()
                .putBoolean("olahraga_aktif", cbOlahraga.isChecked)
                .putBoolean("ingat_olahraga", cbIngatOlahraga.isChecked)
                .putInt("olahraga_menit", opsiJam[idxJam])
                .apply()
            segarkanWidget(this)
            PengingatReceiver.jadwalkan(this)
            Toast.makeText(this, "Gerak Ringan disimpan", Toast.LENGTH_SHORT).show()
        }

        val btnSiapkanIstri = Button(this).apply { text = "★ Siapkan untuk HP Istri (sekali ketuk)" }
        btnSiapkanIstri.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Siapkan untuk HP Istri?")
                .setMessage("Menyalakan tema pink, catatan haid, pengingat haid, gerak ringan, dan mematikan cek live.")
                .setPositiveButton("Siapkan") { _, _ ->
                    pref.edit()
                        .putBoolean("mode_istri", true)
                        .putBoolean("ingat_haid", true)
                        .putBoolean("olahraga_aktif", true)
                        .putBoolean("live_aktif", false)
                        .putString("yt_live", "")
                        .putString("pesan_istri", etPesanIstri.text.toString().trim())
                        .putString("telp_suami", etTelpSuami.text.toString().trim())
                        .apply()
                    mintaIzinNotif()
                    segarkanWidget(this)
                    PengingatReceiver.jadwalkan(this)
                    Toast.makeText(this, "HP Istri siap", Toast.LENGTH_SHORT).show()
                    recreate()
                }
                .setNegativeButton("Batal", null)
                .show()
        }

        fun teksKoreksi() = "Koreksi Hijriah: ${if (koreksi > 0) "+$koreksi" else "$koreksi"} hari"
        val btnHijri = Button(this).apply { text = teksKoreksi() }
        btnHijri.setOnClickListener {
            koreksi = if (koreksi >= 1) -1 else koreksi + 1
            btnHijri.text = teksKoreksi()
        }

        val btnKota = Button(this).apply { text = "Kota Sholat: ${kotaDipilih.nama}" }
        btnKota.setOnClickListener {
            val namaKota = DAFTAR_KOTA.map { it.nama }.toTypedArray()
            val idxAwal = DAFTAR_KOTA.indexOfFirst { it.nama.equals(kotaDipilih.nama, true) }.coerceAtLeast(0)
            AlertDialog.Builder(this)
                .setTitle("Pilih Kota Jadwal Sholat")
                .setSingleChoiceItems(namaKota, idxAwal) { dialog, which ->
                    val baru = DAFTAR_KOTA[which]
                    val berubah = !baru.nama.equals(kotaDipilih.nama, true)
                    kotaDipilih = baru
                    btnKota.text = "Kota Sholat: ${kotaDipilih.nama}"
                    if (berubah) {
                        pref.edit()
                            .putString("kota_nama", baru.nama)
                            .putString("kota_lat", baru.lat.toString())
                            .putString("kota_lon", baru.lon.toString())
                            .putString("kota_tz", baru.tz.toString())
                            .remove("kota_id")
                            .remove("kota_id_untuk")
                            .remove("online")
                            .apply()
                        Toast.makeText(this, "Kota diubah. Tekan Unduh untuk jadwal Kemenag.", Toast.LENGTH_SHORT).show()
                    }
                    dialog.dismiss()
                }
                .setNeutralButton("Cari Online") { _, _ -> dialogCariKota(btnKota) }
                .setNegativeButton("Batal", null)
                .show()
        }

        val opsiInterval = intArrayOf(0, 5, 15, 30, 60, 180)
        val labelInterval = arrayOf("Manual", "5 menit", "15 menit", "30 menit", "1 jam", "3 jam")
        var idxInterval = opsiInterval.indexOf(pref.getInt("kutipan_interval", 15)).takeIf { it >= 0 } ?: 2
        val btnInterval = Button(this).apply { text = "Ganti Kutipan: ${labelInterval[idxInterval]}" }
        btnInterval.setOnClickListener {
            idxInterval = (idxInterval + 1) % opsiInterval.size
            btnInterval.text = "Ganti Kutipan: ${labelInterval[idxInterval]}"
            pref.edit().putInt("kutipan_interval", opsiInterval[idxInterval]).apply()
            segarkanWidget(this)
            Toast.makeText(this, "Kutipan berganti: ${labelInterval[idxInterval]}", Toast.LENGTH_SHORT).show()
        }

        val btnModeTasbih = Button(this).apply { text = "Mode Tasbih: ${NAMA_MODE_TASBIH[modeTasbih]}" }
        btnModeTasbih.setOnClickListener {
            modeTasbih = (modeTasbih + 1) % NAMA_MODE_TASBIH.size
            btnModeTasbih.text = "Mode Tasbih: ${NAMA_MODE_TASBIH[modeTasbih]}"
        }

        cbSholat = gayaCb(CheckBox(this).apply {
            text = "Pengingat 10 menit sebelum sholat"
            isChecked = pref.getBoolean("ingat_sholat", false)
            setOnCheckedChangeListener { _, checked -> if (checked) mintaIzinNotif() }
        })
        cbJadwal = gayaCb(CheckBox(this).apply {
            text = "Pengingat 15 menit sebelum jadwal"
            isChecked = pref.getBoolean("ingat_jadwal", false)
            setOnCheckedChangeListener { _, checked -> if (checked) mintaIzinNotif() }
        })
        cbDeadline = gayaCb(CheckBox(this).apply {
            text = "Pengingat H-1 deadline (07:00)"
            isChecked = pref.getBoolean("ingat_deadline", false)
            setOnCheckedChangeListener { _, checked -> if (checked) mintaIzinNotif() }
        })
        cbMalam = gayaCb(CheckBox(this).apply {
            text = "Mode malam otomatis (21:00–04:30 pekat)"
            isChecked = pref.getBoolean("mode_malam", false)
            setOnCheckedChangeListener { _, checked ->
                pref.edit().putBoolean("mode_malam", checked).apply()
                segarkanWidget(this@MainActivity)
            }
        })
        cbTampilKutipan = gayaCb(CheckBox(this).apply {
            text = "Tampilkan kartu Motivasi & Pengingat"
            isChecked = pref.getBoolean("kutipan_tampil", true)
            setOnCheckedChangeListener { _, checked ->
                pref.edit().putBoolean("kutipan_tampil", checked).apply()
                segarkanWidget(this@MainActivity)
            }
        })
        cbRingkas = gayaCb(CheckBox(this).apply {
            text = "Mode Ringkas (font widget lebih kecil & lega)"
            isChecked = pref.getBoolean("mode_ringkas", false)
            setOnCheckedChangeListener { _, checked ->
                pref.edit().putBoolean("mode_ringkas", checked).apply()
                segarkanWidget(this@MainActivity)
            }
        })

        cbLiveAktif = gayaCb(CheckBox(this).apply {
            text = "Deteksi & notifikasi live YouTube/TikTok"
            isChecked = pref.getBoolean("live_aktif", true)
            setOnCheckedChangeListener { _, checked ->
                val e = pref.edit().putBoolean("live_aktif", checked)
                if (!checked) e.remove("yt_live").remove("yt_live_notified")
                e.apply()
                if (checked) {
                    mintaIzinNotif()
                    runCatching { LiveJob.pasang(this@MainActivity, paksaUlang = true) }
                } else {
                    runCatching { LiveJob.batal(this@MainActivity) }
                }
                segarkanWidget(this@MainActivity)
            }
        })

        val opsiLive = intArrayOf(15, 30, 60, 180, 360)
        val labelLive = arrayOf("15 menit", "30 menit", "1 jam", "3 jam", "6 jam")
        liveInterval = pref.getInt("live_interval", 15).let { v -> if (opsiLive.contains(v)) v else 15 }
        var idxLive = opsiLive.indexOf(liveInterval)
        val btnIntervalLive = Button(this).apply { text = "Interval Cek Live: ${labelLive[idxLive]}" }
        btnIntervalLive.setOnClickListener {
            idxLive = (idxLive + 1) % opsiLive.size
            liveInterval = opsiLive[idxLive]
            btnIntervalLive.text = "Interval Cek Live: ${labelLive[idxLive]}"
            pref.edit().putInt("live_interval", liveInterval).apply()
            if (cbLiveAktif.isChecked) runCatching { LiveJob.pasang(this, paksaUlang = true) }
            Toast.makeText(this, "Interval cek live: ${labelLive[idxLive]}", Toast.LENGTH_SHORT).show()
        }

        val barisFoto = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(Button(this@MainActivity).apply {
                text = "Pilih foto"
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                setOnClickListener {
                    startActivityForResult(Intent(Intent.ACTION_GET_CONTENT).setType("image/*"), REQ_FOTO)
                }
            })
            addView(Button(this@MainActivity).apply {
                text = "Hapus foto"
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                setOnClickListener {
                    File(filesDir, "foto.png").delete()
                    segarkanWidget(this@MainActivity)
                    Toast.makeText(this@MainActivity, "Foto dihapus", Toast.LENGTH_SHORT).show()
                }
            })
        }

        val barisBackup = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(Button(this@MainActivity).apply {
                text = "Backup (.json)"
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                setOnClickListener {
                    val i = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        type = "application/json"
                        putExtra(Intent.EXTRA_TITLE, "jadwalwidget-backup.json")
                    }
                    startActivityForResult(i, REQ_BACKUP)
                }
            })
            addView(Button(this@MainActivity).apply {
                text = "Restore (.json)"
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                setOnClickListener {
                    startActivityForResult(Intent(Intent.ACTION_GET_CONTENT).setType("*/*"), REQ_RESTORE)
                }
            })
        }

        val barisUpdate = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(Button(this@MainActivity).apply {
                text = "Cek Update GitHub"
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                setOnClickListener { cekUpdateSekarang() }
            })
            addView(Button(this@MainActivity).apply {
                text = "Set Repo"
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                setOnClickListener { dialogSetRepo() }
            })
        }

        val profilViews = kolom.map { field ->
            if (field.hint == "KEY") {
                LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    addView(field.apply {
                        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    })
                    var tampilKey = false
                    addView(Button(this@MainActivity).apply {
                        text = "Lihat"
                        setOnClickListener {
                            tampilKey = !tampilKey
                            val pos = field.selectionEnd.coerceAtLeast(0)
                            field.inputType = if (tampilKey)
                                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                            else
                                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                            field.setSelection(pos.coerceAtMost(field.text.length))
                            text = if (tampilKey) "Tutup" else "Lihat"
                        }
                    })
                }
            } else field
        }

        tvStat = TextView(this).apply {
            setPadding(8, 8, 8, 4)
            textSize = 13f
            setTextColor(0xFF5EEAD4.toInt())
            gravity = Gravity.CENTER
        }
        perbaruiStatistik()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 44, 28, 44)
            setBackgroundColor(0xFF0A1428.toInt())

            addView(TextView(this@MainActivity).apply {
                text = "Thalabul Ilmi"
                textSize = 22f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(0xFFFCD34D.toInt())
                gravity = Gravity.CENTER
            })
            addView(TextView(this@MainActivity).apply {
                text = "Perubahan disimpan & halaman otomatis tertutup saat menekan Simpan"
                textSize = 12f
                setTextColor(0xFF94A3B8.toInt())
                gravity = Gravity.CENTER
                setPadding(0, 4, 0, 22)
            })

            addView(Button(this@MainActivity).apply {
                text = "Lagi galau? Buka Relaksasi"
                setOnClickListener { startActivity(Intent(this@MainActivity, RelaksasiActivity::class.java)) }
            })

            addView(buatKartu("PROFIL AKADEMIK", *(listOf(etNamaSapa) + profilViews + barisFoto).toTypedArray()))
            addView(buatKartu(
                "DEADLINE & CATATAN",
                isi,
                Button(this@MainActivity).apply {
                    text = "+ Tambah tugas cepat"
                    setOnClickListener { dialogTambahTugas() }
                },
                Button(this@MainActivity).apply {
                    text = "Impor tugas (.txt)"
                    setOnClickListener { startActivityForResult(Intent(Intent.ACTION_GET_CONTENT).setType("*/*"), REQ_TUGAS) }
                }
            ))
            fun labelVideo() = "Cek video tiap: ${intervalVideo(pref)} menit"
            val tvVideo = TextView(this@MainActivity).apply {
                text = daftarVideo(pref)
                textSize = 13f
                setTextColor(0xFFDCEBFF.toInt())
            }
            val btnIntervalVideo = Button(this@MainActivity).apply {
                text = labelVideo()
                setOnClickListener {
                    val i = (PILIHAN_INTERVAL_VIDEO.indexOf(intervalVideo(pref)) + 1) % PILIHAN_INTERVAL_VIDEO.size
                    pref.edit().putInt("video_interval", PILIHAN_INTERVAL_VIDEO[i]).apply()
                    text = labelVideo()
                    VideoJob.pasang(this@MainActivity, paksaUlang = true)
                }
            }
            val btnUbahVideo = Button(this@MainActivity).apply {
                text = "Tambah / hapus channel"
                setOnClickListener {
                    val kolom = EditText(this@MainActivity).apply {
                        hint = "Satu tautan channel per baris"
                        setText(channelVideo(pref).joinToString("\n") { "https://www.youtube.com/@$it" })
                    }
                    android.app.AlertDialog.Builder(this@MainActivity)
                        .setTitle("Channel video")
                        .setView(kolom)
                        .setPositiveButton("Simpan") { _, _ ->
                            pref.edit().putString("video_channel", rapikanChannel(kolom.text.toString()).joinToString("\n")).apply()
                            tvVideo.text = daftarVideo(pref)
                            VideoJob.sekarang(this@MainActivity)
                            segarkanWidget(this@MainActivity)
                        }
                        .setNegativeButton("Batal", null)
                        .show()
                }
            }
            val btnCekVideo = Button(this@MainActivity).apply {
                text = "Cek sekarang"
                setOnClickListener {
                    VideoJob.sekarang(this@MainActivity)
                    postDelayed({ tvVideo.text = daftarVideo(pref) }, 15000)
                }
            }
            kolomNama = listOf("nama_suami" to "Nama panggilan suami", "nama_istri" to "Nama panggilan istri", "nama_anak" to "Panggilan anak, pisahkan dengan koma").map { (kunci, petunjuk) ->
                kunci to gayaEdit(EditText(this@MainActivity).apply { hint = petunjuk; setText(pref.getString(kunci, "")) })
            }
            val btnNama = Button(this@MainActivity).apply {
                text = "Simpan nama keluarga"
                setOnClickListener {
                    val e = pref.edit()
                    kolomNama.forEach { (kunci, kolom) -> e.putString(kunci, kolom.text.toString().trim()) }
                    e.apply()
                    segarkanWidget(this@MainActivity)
                    Toast.makeText(this@MainActivity, "Tersimpan", Toast.LENGTH_SHORT).show()
                }
            }
            addView(buatKartu("NAMA KELUARGA", *(kolomNama.map { it.second } + btnNama).toTypedArray()))
            addView(buatKartu("VIDEO TERBARU", tvVideo, btnUbahVideo, btnIntervalVideo, btnCekVideo))
            addView(buatKartu("GERAK RINGAN", cbOlahraga, cbIngatOlahraga, btnJam, btnSimpanOlahraga))
            addView(buatKartu("MODE ISTRI", etPesanIstri, etTelpSuami, btnSiapkanIstri, cbIstri, btnSimpanIstri))
            addView(buatKartu(
                "TAMPILAN & MOTIVASI",
                pilihBg,
                btnSkala,
                cbMalam,
                cbRingkas,
                cbTampilKutipan,
                btnInterval,
                Button(this@MainActivity).apply {
                    text = "Filter Kategori Kutipan"
                    setOnClickListener { dialogFilterKutipan() }
                },
                btnModeTasbih,
                had
            ))
            addView(buatKartu(
                "SHOLAT & JADWAL",
                btnKota,
                btnHijri,
                Button(this@MainActivity).apply {
                    text = "Unduh jadwal sholat Kemenag"
                    setOnClickListener { unduhSekarang(this) }
                },
                Button(this@MainActivity).apply {
                    text = "Impor jadwal terusan/mingguan (.txt)"
                    setOnClickListener { startActivityForResult(Intent(Intent.ACTION_GET_CONTENT).setType("*/*"), REQ_JADWAL) }
                },
                Button(this@MainActivity).apply {
                    text = "Edit jadwal terusan/mingguan manual"
                    setOnClickListener { dialogEditJadwal() }
                },
                Button(this@MainActivity).apply {
                    text = "+ Tambah jadwal harian (1 / beberapa hari)"
                    setOnClickListener { dialogTambahJadwalHarian() }
                },
                Button(this@MainActivity).apply {
                    text = "Edit / hapus jadwal harian"
                    setOnClickListener { dialogEditJadwalHarian() }
                }
            ))
            addView(buatKartu(
                "PENGINGAT & LIVE KAJIAN",
                cbSholat, cbJadwal, cbDeadline, cbLiveAktif, btnIntervalLive,
                Button(this@MainActivity).apply {
                    text = "Kelola Daftar Sosmed Live"
                    setOnClickListener { dialogKelolaLive() }
                },
                Button(this@MainActivity).apply {
                    text = "Tes Cek Live Sekarang"
                    setOnClickListener { tesCekLiveSekarang(this) }
                }
            ))
            addView(buatKartu(
                "BACKUP, PERFORMA & UPDATE",
                barisBackup,
                Button(this@MainActivity).apply {
                    text = "Pintasan Performa HP"
                    setOnClickListener { dialogPerforma() }
                },
                Button(this@MainActivity).apply {
                    text = "Bersihkan Cache Aplikasi"
                    setOnClickListener { bersihkanCacheApp() }
                },
                barisUpdate
            ))

            addView(Button(this@MainActivity).apply {
                text = "Simpan & Tutup (Pasang Widget)"
                setTextColor(0xFF0A1428.toInt())
                typeface = Typeface.DEFAULT_BOLD
                background = GradientDrawable().apply {
                    setColor(0xFFFCD34D.toInt())
                    cornerRadius = 18f
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = 8; bottomMargin = 14 }
                setOnClickListener { simpanSemua(pasangWidget = true) }
            })
            addView(tvStat)
            addView(TextView(this@MainActivity).apply {
                text = "Versi terpasang: ${versiTerpasang(this@MainActivity)}"
                textSize = 12f
                setTextColor(0xFF94A3B8.toInt())
                gravity = Gravity.CENTER
                setPadding(0, 6, 0, 2)
            })
            addView(TextView(this@MainActivity).apply {
                text = "Dibuat oleh Prihantowhy  •  prihantowhy.blogspot.com"
                textSize = 12f
                setTextColor(0xFF7DD3FC.toInt())
                gravity = Gravity.CENTER
                setPadding(0, 4, 0, 12)
                setOnClickListener {
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://prihantowhy.blogspot.com")))
                }
            })
        }

        setContentView(ScrollView(this).apply {
            setBackgroundColor(0xFF0A1428.toInt())
            addView(root)
        })

        if (intent.getBooleanExtra("cek_update", false)) {
            cekUpdateSekarang()
        }
    }

    private fun dialogFilterKutipan() {
        val pref = getSharedPreferences("w", 0)
        val kategori = arrayOf("QURAN", "HADITS", "ADAB", "ILMU", "SUNNAH", "DZIKIR", "PEREMPUAN")
        val aktifLama = pref.getString("kutipan_filter", "").orEmpty()
            .split(",").map { it.trim().uppercase() }.filter { it.isNotEmpty() }.toSet()
        val dipilih = BooleanArray(kategori.size) { i -> aktifLama.isEmpty() || kategori[i] in aktifLama }
        AlertDialog.Builder(this)
            .setTitle("Filter Kategori Kutipan")
            .setMultiChoiceItems(kategori, dipilih) { _, idx, isChecked -> dipilih[idx] = isChecked }
            .setPositiveButton("Simpan") { _, _ ->
                val terpilih = kategori.filterIndexed { i, _ -> dipilih[i] }
                val hasil = if (terpilih.size == kategori.size || terpilih.isEmpty()) "" else terpilih.joinToString(",")
                pref.edit().putString("kutipan_filter", hasil).apply()
                segarkanWidget(this)
                Toast.makeText(this, if (hasil.isEmpty()) "Semua kategori aktif" else "Filter: $hasil", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun dialogEditJadwal() {
        val pref = getSharedPreferences("w", 0)
        val teksAwal = pref.getString("jadwal", null) ?: JADWAL.entries.sortedBy { it.key }.flatMap { (h, list) ->
            val nama = arrayOf("Minggu", "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu")[h - 1]
            list.map { "$nama|${it.mulai}-${it.selesai}|${it.nama}" }
        }.joinToString("\n")
        val input = EditText(this).apply {
            hint = "Format: Hari|07.50-09.30|Nama"
            setText(teksAwal)
            minLines = 8
        }
        AlertDialog.Builder(this)
            .setTitle("Edit Jadwal Kuliah / Mengajar")
            .setView(input)
            .setPositiveButton("Simpan") { _, _ ->
                val raw = input.text.toString()
                val hasil = bacaJadwalInfo(raw)
                val jumlah = hasil.jadwal.values.sumOf { it.size }
                if (jumlah == 0) {
                    Toast.makeText(this, "Format tidak terbaca, jadwal lama tetap dipakai", Toast.LENGTH_LONG).show()
                } else {
                    pref.edit().putString("jadwal", raw).apply()
                    segarkanWidget(this)
                    PengingatReceiver.jadwalkan(this)
                    Toast.makeText(this, "$jumlah jadwal disimpan", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun dialogTambahJadwalHarian() {
        val cal = Calendar.getInstance()
        DatePickerDialog(this, { _, y1, m1, d1 ->
            val tglMulai = LocalDate.of(y1, m1 + 1, d1)
            val panel = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(36, 16, 36, 8)
            }
            val etDurasi = EditText(this).apply {
                hint = "Durasi hari (1 = sehari, 3 = 3 hari)"
                inputType = InputType.TYPE_CLASS_NUMBER
                setText("1")
            }
            val etJam = EditText(this).apply {
                hint = "Jam (contoh: 09.00-11.00)"
                setText("08.00-10.00")
            }
            val etNama = EditText(this).apply {
                hint = "Nama kegiatan / jadwal"
            }
            panel.addView(etDurasi)
            panel.addView(etJam)
            panel.addView(etNama)
            AlertDialog.Builder(this)
                .setTitle("Jadwal harian mulai $tglMulai")
                .setView(panel)
                .setPositiveButton("Tambah") { _, _ ->
                    val durasi = etDurasi.text.toString().trim().toIntOrNull()?.coerceIn(1, 60) ?: 1
                    val jam = etJam.text.toString().trim()
                    val nama = etNama.text.toString().trim()
                    val tglSelesai = tglMulai.plusDays((durasi - 1).toLong())
                    val tglStr = if (tglMulai == tglSelesai) "$tglMulai" else "$tglMulai..$tglSelesai"
                    val barisBaru = "$tglStr|$jam|$nama"
                    if (nama.isEmpty() || bacaJadwalHarian(barisBaru).isEmpty()) {
                        Toast.makeText(this, "Periksa jam (HH.mm-HH.mm) dan nama kegiatan", Toast.LENGTH_LONG).show()
                        return@setPositiveButton
                    }
                    val pref = getSharedPreferences("w", 0)
                    val lama = jadwalHarianAktifTeks(pref.getString("jadwal_harian", "").orEmpty(), LocalDate.now())
                    val gabungan = if (lama.isEmpty()) barisBaru else "$lama\n$barisBaru"
                    pref.edit().putString("jadwal_harian", gabungan).apply()
                    segarkanWidget(this)
                    PengingatReceiver.jadwalkan(this)
                    Toast.makeText(this, "Jadwal harian ditambahkan ($durasi hari)", Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton("Batal", null)
                .show()
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
    }

    private fun dialogEditJadwalHarian() {
        val pref = getSharedPreferences("w", 0)
        val aktif = jadwalHarianAktifTeks(pref.getString("jadwal_harian", "").orEmpty(), LocalDate.now())
        val input = EditText(this).apply {
            hint = "Format:\n2026-12-28|09.00-11.00|Rapat\n2026-12-28..2026-12-30|08.00-12.00|Pelatihan"
            setText(aktif)
            minLines = 6
        }
        AlertDialog.Builder(this)
            .setTitle("Jadwal Harian (1 / Beberapa Hari)")
            .setView(input)
            .setPositiveButton("Simpan") { _, _ ->
                val bersih = jadwalHarianAktifTeks(input.text.toString(), LocalDate.now())
                pref.edit().putString("jadwal_harian", bersih).apply()
                segarkanWidget(this)
                PengingatReceiver.jadwalkan(this)
                val n = if (bersih.isBlank()) 0 else bersih.lines().size
                Toast.makeText(this, "$n jadwal harian aktif disimpan", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun tesCekLiveSekarang(b: Button) {
        b.isEnabled = false
        Toast.makeText(this, "Mengecek status live semua channel...", Toast.LENGTH_SHORT).show()
        val appCtx = applicationContext
        val refAct = WeakReference(this)
        val refBtn = WeakReference(b)
        thread {
            val hasil = runCatching { tesSemuaLiveYoutube(appCtx) }.getOrNull()
            val act = refAct.get() ?: return@thread
            if (act.isFinishing || act.isDestroyed) return@thread
            act.runOnUiThread {
                if (act.isFinishing || act.isDestroyed) return@runOnUiThread
                refBtn.get()?.isEnabled = true
                if (hasil == null) {
                    Toast.makeText(act, "Gagal mengecek live", Toast.LENGTH_LONG).show()
                } else {
                    val ringkasan = hasil.joinToString("\n\n") { "• ${it.nama}\n  Status: ${it.status}" }
                    AlertDialog.Builder(act)
                        .setTitle("Hasil Cek Live (${hasil.count { it.isLive }}/${hasil.size} LIVE)")
                        .setMessage(ringkasan)
                        .setPositiveButton("Tutup", null)
                        .show()
                }
            }
        }
    }

    private fun dialogKelolaLive() {
        val pref = getSharedPreferences("w", 0)
        val teksAwal = formatChannelLive(daftarChannelAktif(this))
        val input = EditText(this).apply {
            hint = "Format per baris: Nama|https://www.youtube.com/@handle/live"
            setText(teksAwal)
            minLines = 7
        }
        AlertDialog.Builder(this)
            .setTitle("Daftar Sosmed Cek Live (YT/TikTok)")
            .setView(input)
            .setPositiveButton("Simpan") { _, _ ->
                val list = bacaChannelLive(input.text.toString())
                if (list.isEmpty()) {
                    Toast.makeText(this, "Daftar kosong, memakai daftar default", Toast.LENGTH_SHORT).show()
                    pref.edit().remove("live_channels").remove("yt_live").remove("yt_live_notified").apply()
                } else {
                    pref.edit()
                        .putString("live_channels", formatChannelLive(list))
                        .remove("yt_live")
                        .remove("yt_live_notified")
                        .apply()
                    Toast.makeText(this, "${list.size} channel live disimpan", Toast.LENGTH_SHORT).show()
                }
                segarkanWidget(this)
            }
            .setNeutralButton("Reset Default") { _, _ ->
                pref.edit().remove("live_channels").remove("yt_live").remove("yt_live_notified").apply()
                segarkanWidget(this)
                Toast.makeText(this, "Daftar channel dikembalikan ke default", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun dialogEditPengajian() {
        val pref = getSharedPreferences("w", 0)
        val input = EditText(this).apply {
            hint = "Contoh: Ahad|06.00|Tafsir Al-Quran - Ust. Ahmad"
            setText(pref.getString("pengajian", ""))
            minLines = 5
        }
        AlertDialog.Builder(this)
            .setTitle("Jadwal Pengajian Masjid Besar Gondanglegi")
            .setView(input)
            .setPositiveButton("Simpan") { _, _ ->
                val hasil = bacaPengajian(input.text.toString())
                pref.edit().putString("pengajian", hasil).apply()
                segarkanWidget(this)
                Toast.makeText(this, "Jadwal pengajian disimpan", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun mintaIzinNotif() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 10)
        }
    }

    private fun dialogCariKota(btnKota: Button) {
        val input = EditText(this).apply { hint = "Ketik nama kota/kab (mis: Jember)" }
        AlertDialog.Builder(this)
            .setTitle("Cari Kota Se-Indonesia")
            .setView(input)
            .setPositiveButton("Cari") { _, _ ->
                val q = input.text.toString().trim()
                if (q.length < 3) {
                    Toast.makeText(this, "Minimal 3 huruf", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                Toast.makeText(this, "Mencari $q...", Toast.LENGTH_SHORT).show()
                val refAct = WeakReference(this)
                val refBtn = WeakReference(btnKota)
                thread {
                    val hasil = try { cariKotaOnline(q) } catch (_: Exception) { null }
                    val act = refAct.get() ?: return@thread
                    if (act.isFinishing || act.isDestroyed) return@thread
                    act.runOnUiThread {
                        if (act.isFinishing || act.isDestroyed) return@runOnUiThread
                        if (hasil == null) {
                            Toast.makeText(act, "Gagal terhubung ke server", Toast.LENGTH_SHORT).show()
                        } else if (hasil.isEmpty()) {
                            Toast.makeText(act, "Kota '$q' tidak ditemukan", Toast.LENGTH_SHORT).show()
                        } else {
                            val labels = hasil.map { it.second }.toTypedArray()
                            AlertDialog.Builder(act)
                                .setTitle("Pilih hasil pencarian")
                                .setItems(labels) { _, i ->
                                    val (idKota, namaKota) = hasil[i]
                                    act.kotaDipilih = KotaSholat(namaKota, act.kotaDipilih.lat, act.kotaDipilih.lon, act.kotaDipilih.tz)
                                    act.getSharedPreferences("w", 0).edit()
                                        .putString("kota_nama", namaKota)
                                        .putString("kota_id", idKota)
                                        .putString("kota_id_untuk", namaKota)
                                        .remove("online")
                                        .apply()
                                    refBtn.get()?.text = "Kota Sholat: $namaKota"
                                    Toast.makeText(act, "Kota dipilih: $namaKota. Tekan Unduh untuk jadwal Kemenag.", Toast.LENGTH_LONG).show()
                                }
                                .setNegativeButton("Batal", null)
                                .show()
                        }
                    }
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun dialogTambahTugas() {
        val cal = Calendar.getInstance()
        DatePickerDialog(this, { _, y, m, d ->
            val inputNama = EditText(this).apply { hint = "Nama tugas / deadline" }
            AlertDialog.Builder(this)
                .setTitle("Tugas tanggal %02d/%02d/%d".format(d, m + 1, y))
                .setView(inputNama)
                .setPositiveButton("Tambah") { _, _ ->
                    val nama = inputNama.text.toString().trim()
                    if (nama.isNotEmpty()) {
                        val barisBaru = "%02d/%02d/%d %s".format(d, m + 1, y, nama)
                        val lama = isi.text.toString().trim()
                        isi.setText(if (lama.isEmpty()) barisBaru else "$lama\n$barisBaru")
                    }
                }
                .setNegativeButton("Batal", null)
                .show()
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
    }

    private fun simpanSemua(pasangWidget: Boolean) {
        val pref = getSharedPreferences("w", 0)
        pref.edit()
            .putString("sapa_nama", etNamaSapa.text.toString().trim())
            .putString("note", isi.text.toString())
            .putString("kutipan", had.text.toString())
            .putInt("bg", level)
            .putInt("hijri", koreksi)
            .putInt("tasbih_mode", modeTasbih)
            .putString("kota_nama", kotaDipilih.nama)
            .putString("kota_lat", kotaDipilih.lat.toString())
            .putString("kota_lon", kotaDipilih.lon.toString())
            .putString("kota_tz", kotaDipilih.tz.toString())
            .putBoolean("ingat_sholat", cbSholat.isChecked)
            .putBoolean("ingat_jadwal", cbJadwal.isChecked)
            .putBoolean("ingat_deadline", cbDeadline.isChecked)
            .putBoolean("mode_malam", cbMalam.isChecked)
            .putBoolean("kutipan_tampil", cbTampilKutipan.isChecked)
            .putBoolean("mode_ringkas", cbRingkas.isChecked)
            .putBoolean("live_aktif", cbLiveAktif.isChecked)
            .putInt("live_interval", liveInterval)
            .putBoolean("mode_istri", cbIstri.isChecked)
            .putString("pesan_istri", etPesanIstri.text.toString().trim())
            .putString("telp_suami", etTelpSuami.text.toString().trim())
            .putBoolean("olahraga_aktif", cbOlahraga.isChecked)
            .putBoolean("ingat_olahraga", cbIngatOlahraga.isChecked)
            .putInt("olahraga_menit", olahragaMenit)
            .also { e ->
                kolom.forEach { e.putString(it.hint.toString(), it.text.toString().trim()) }
                kolomNama.forEach { (kunci, field) -> e.putString(kunci, field.text.toString().trim()) }
            }
            .apply()

        val m = AppWidgetManager.getInstance(this)
        val c = ComponentName(this, JadwalWidget::class.java)
        val ids = m.getAppWidgetIds(c)
        if (pasangWidget && ids.isEmpty()) m.requestPinAppWidget(c, null, null)
        else segarkanWidget(this)
        PengingatReceiver.jadwalkan(this)
        Toast.makeText(this, "Semua perubahan tersimpan", Toast.LENGTH_SHORT).show()
        finish()
    }

    private fun dialogSetRepo() {
        val pref = getSharedPreferences("w", 0)
        val input = EditText(this).apply {
            hint = "owner/nama-repo (mis: Prihantowahyu/Widget-Redmi13c)"
            setText(pref.getString("github_repo", ""))
        }
        AlertDialog.Builder(this)
            .setTitle("Repo GitHub untuk Auto-Update")
            .setView(input)
            .setPositiveButton("Simpan") { _, _ ->
                val repo = input.text.toString().trim()
                pref.edit().putString("github_repo", repo).remove("notif_update_tag").apply()
                Toast.makeText(this, if (repo.isEmpty()) "Auto-update dinonaktifkan" else "Repo disimpan: $repo", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun cekUpdateSekarang() {
        val pref = getSharedPreferences("w", 0)
        val repo = pref.getString("github_repo", "").orEmpty().trim()
        if (repo.isEmpty()) {
            Toast.makeText(this, "Isi dulu nama repo GitHub", Toast.LENGTH_SHORT).show()
            dialogSetRepo()
            return
        }
        Toast.makeText(this, "Mengecek update dari GitHub...", Toast.LENGTH_SHORT).show()
        val refAct = WeakReference(this)
        val terpasang = versiTerpasang(this)
        thread {
            val hasil = try { cekUpdateGithub(repo) to null } catch (e: Exception) { null to e }
            val act = refAct.get() ?: return@thread
            if (act.isFinishing || act.isDestroyed) return@thread
            act.runOnUiThread {
                if (act.isFinishing || act.isDestroyed) return@runOnUiThread
                val (info, err) = hasil
                if (err != null) {
                    Toast.makeText(act, "Gagal cek update: ${err.message}", Toast.LENGTH_LONG).show()
                } else if (info == null) {
                    Toast.makeText(act, "Belum ada rilis APK di GitHub", Toast.LENGTH_LONG).show()
                } else if (!adaVersiBaru(info.tag, terpasang)) {
                    Toast.makeText(act, "Sudah versi terbaru ($terpasang)", Toast.LENGTH_SHORT).show()
                } else {
                    val catatan = info.catatan.take(240).ifEmpty { "Pembaruan tersedia dari GitHub Releases." }
                    AlertDialog.Builder(act)
                        .setTitle("Update Tersedia: ${info.nama}")
                        .setMessage("Terpasang: $terpasang\nTerbaru: ${info.tag}\n\n$catatan")
                        .setPositiveButton("Unduh & Pasang") { _, _ -> act.mulaiUnduhUpdate(info) }
                        .setNegativeButton("Nanti", null)
                        .show()
                }
            }
        }
    }

    private fun mulaiUnduhUpdate(info: InfoUpdate) {
        if (!packageManager.canRequestPackageInstalls()) {
            Toast.makeText(this, "Izinkan pasang aplikasi dari sumber ini dulu", Toast.LENGTH_LONG).show()
            val i = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName"))
            startActivity(i)
            return
        }
        Toast.makeText(this, "Mengunduh ${info.tag}...", Toast.LENGTH_SHORT).show()
        val appCtx = applicationContext
        val refAct = WeakReference(this)
        thread {
            val err = try {
                unduhApkUpdate(appCtx, info.apkUrl)
                null
            } catch (e: Exception) {
                e
            }
            val act = refAct.get() ?: return@thread
            if (act.isFinishing || act.isDestroyed) return@thread
            act.runOnUiThread {
                if (act.isFinishing || act.isDestroyed) return@runOnUiThread
                if (err != null) {
                    Toast.makeText(act, "Gagal mengunduh: ${err.message}", Toast.LENGTH_LONG).show()
                } else {
                    act.getSharedPreferences("w", 0).edit()
                        .putString("pending_versi_tag", info.tag)
                        .apply()
                    pasangApkUpdate(act)
                }
            }
        }
    }

    private fun bersihkanCacheApp() {
        var totalByte = 0L
        fun hapusRekursif(f: File) {
            if (f.isDirectory) {
                f.listFiles()?.forEach { hapusRekursif(it) }
            }
            val len = f.length()
            if (f != cacheDir && runCatching { f.delete() }.getOrDefault(false)) {
                totalByte += len
            }
        }
        runCatching { hapusRekursif(cacheDir) }
        val kb = totalByte / 1024L
        val pesan = if (kb == 0L) "Cache sudah bersih" else if (kb >= 1024L) "Cache dibersihkan (${kb / 1024L} MB)" else "Cache dibersihkan ($kb KB)"
        Toast.makeText(this, pesan, Toast.LENGTH_SHORT).show()
    }

    private fun dialogPerforma() {
        val opsi = arrayOf(
            "Penyimpanan (bersihkan cache/file besar)",
            "Daftar Aplikasi (cek aplikasi berat)",
            "Penghemat Baterai",
            "Opsi Pengembang (Skala Animasi 0.5x)"
        )
        val aksi = arrayOf(
            Settings.ACTION_INTERNAL_STORAGE_SETTINGS,
            Settings.ACTION_APPLICATION_SETTINGS,
            Settings.ACTION_BATTERY_SAVER_SETTINGS,
            Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS
        )
        AlertDialog.Builder(this)
            .setTitle("Pintasan Performa Asli Android")
            .setItems(opsi) { _, i ->
                try {
                    startActivity(Intent(aksi[i]))
                } catch (_: Exception) {
                    val pesan = if (i == 3) "Aktifkan Opsi Pengembang dulu di Tentang Ponsel" else "Menu tidak tersedia di perangkat ini"
                    Toast.makeText(this, pesan, Toast.LENGTH_LONG).show()
                }
            }
            .setNegativeButton("Tutup", null)
            .show()
    }

    private fun perbaruiStatistik() {
        val pref = getSharedPreferences("w", 0)
        val today = LocalDate.now()
        val total7 = ringkasanSunnah7Hari(pref, today)
        val pct = (total7 * 100) / 42
        tvStat.text = "Riwayat Sunnah 7 hari terakhir: $total7 / 42 amalan ($pct%)"
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        val uri = data?.data ?: return
        if (resultCode != RESULT_OK) return
        when (requestCode) {
            REQ_JADWAL, REQ_TUGAS, REQ_PENGAJIAN -> impor(requestCode, uri)
            REQ_BACKUP -> backupKe(uri)
            REQ_RESTORE -> restoreDari(uri)
            REQ_FOTO -> simpanFoto(uri)
        }
    }

    private fun simpanFoto(uri: Uri) {
        try {
            val asli = ImageDecoder.decodeBitmap(ImageDecoder.createSource(contentResolver, uri)) { d, _, _ ->
                d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
            val sisi = minOf(asli.width, asli.height)
            val hasil = Bitmap.createBitmap(220, 220, Bitmap.Config.ARGB_8888)
            val c = Canvas(hasil)
            val cat = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            c.drawCircle(110f, 110f, 106f, cat)
            cat.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
            val x = (asli.width - sisi) / 2
            val y = (asli.height - sisi) / 2
            c.drawBitmap(asli, Rect(x, y, x + sisi, y + sisi), Rect(0, 0, 220, 220), cat)
            cat.xfermode = null
            cat.style = Paint.Style.STROKE
            cat.strokeWidth = 6f
            cat.color = 0xFF5EEAD4.toInt()
            c.drawCircle(110f, 110f, 106f, cat)
            openFileOutput("foto.png", MODE_PRIVATE).use { hasil.compress(Bitmap.CompressFormat.PNG, 100, it) }
            segarkanWidget(this)
            Toast.makeText(this, "Foto tersimpan", Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            Toast.makeText(this, "Foto gagal dibaca", Toast.LENGTH_SHORT).show()
        }
    }

    private fun unduhSekarang(b: Button) {
        b.isEnabled = false
        val appCtx = applicationContext
        val refBtn = WeakReference(b)
        val refAct = WeakReference(this)
        Toast.makeText(this, "Mengunduh jadwal ${kotaDipilih.nama}...", Toast.LENGTH_SHORT).show()
        thread {
            val pesan = try {
                "${unduhJadwal(appCtx)} hari diunduh (${kotaAktif(appCtx.getSharedPreferences("w", 0)).nama})"
            } catch (e: Exception) {
                "Gagal: ${e.javaClass.simpleName} ${e.message.orEmpty().take(80)}"
            }
            segarkanWidget(appCtx)
            val act = refAct.get()
            if (act != null && !act.isFinishing && !act.isDestroyed) {
                act.runOnUiThread {
                    if (!act.isFinishing && !act.isDestroyed) {
                        refBtn.get()?.isEnabled = true
                        Toast.makeText(act, pesan, Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    private fun impor(kode: Int, uri: Uri) {
        val teks = try {
            contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: return
        } catch (_: Exception) {
            Toast.makeText(this, "File gagal dibaca", Toast.LENGTH_SHORT).show()
            return
        }
        val pref = getSharedPreferences("w", 0)
        val pesan: String
        when (kode) {
            REQ_JADWAL -> {
                val hasil = bacaJadwalInfo(teks)
                val jumlah = hasil.jadwal.values.sumOf { it.size }
                if (jumlah == 0) {
                    Toast.makeText(this, "Tidak ada jadwal yang terbaca, jadwal lama tetap dipakai", Toast.LENGTH_LONG).show()
                    return
                }
                pref.edit().putString("jadwal", teks).apply()
                pesan = "$jumlah jadwal diimpor" + if (hasil.dilewati > 0) " (${hasil.dilewati} baris salah dilewati)" else ""
            }
            REQ_PENGAJIAN -> {
                val hasil = bacaPengajian(teks)
                if (hasil.isBlank()) {
                    Toast.makeText(this, "File pengajian kosong", Toast.LENGTH_LONG).show()
                    return
                }
                pref.edit().putString("pengajian", hasil).apply()
                pesan = "${hasil.lines().size} jadwal pengajian diimpor"
            }
            else -> {
                val hasil = bacaTugasInfo(teks)
                if (hasil.jumlah == 0 || bacaJadwal(teks).isNotEmpty()) {
                    Toast.makeText(this, "Bukan file tugas, catatan lama tetap dipakai", Toast.LENGTH_LONG).show()
                    return
                }
                pref.edit().putString("note", hasil.teks).apply()
                isi.setText(hasil.teks)
                pesan = "${hasil.jumlah} tugas diimpor" + if (hasil.dilewati > 0) " (${hasil.dilewati} tanggal invalid dilewati)" else ""
            }
        }
        segarkanWidget(this)
        PengingatReceiver.jadwalkan(this)
        Toast.makeText(this, pesan, Toast.LENGTH_LONG).show()
    }

    private fun backupKe(uri: Uri) {
        try {
            val json = buatBackupJson(getSharedPreferences("w", 0))
            contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(json) }
            Toast.makeText(this, "Backup tersimpan", Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            Toast.makeText(this, "Gagal menyimpan backup", Toast.LENGTH_SHORT).show()
        }
    }

    private fun restoreDari(uri: Uri) {
        try {
            val teks = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: return
            val n = pulihkanBackupJson(getSharedPreferences("w", 0), teks)
            segarkanWidget(this)
            PengingatReceiver.jadwalkan(this)
            Toast.makeText(this, "$n pengaturan dipulihkan. Muat ulang layar...", Toast.LENGTH_LONG).show()
            recreate()
        } catch (_: Exception) {
            Toast.makeText(this, "File backup tidak valid", Toast.LENGTH_SHORT).show()
        }
    }

    companion object {
        private const val REQ_FOTO = 1
        private const val REQ_JADWAL = 2
        private const val REQ_TUGAS = 3
        private const val REQ_BACKUP = 4
        private const val REQ_RESTORE = 5
        private const val REQ_PENGAJIAN = 6
    }
}
