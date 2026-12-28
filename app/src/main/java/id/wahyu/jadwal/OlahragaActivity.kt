package id.wahyu.jadwal

import android.app.Activity
import android.os.Bundle
import android.os.CountDownTimer
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.time.LocalDate

// Panduan gerakan hari ini: satu langkah per layar dengan hitung mundur
class OlahragaActivity : Activity() {
    private var timer: CountDownTimer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val pref = getSharedPreferences("w", 0)
        val g = gerakanHariIni(pref, LocalDate.now())
        val langkah = g.langkah.lines()
        var ke = 0

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(48, 48, 48, 48)
            setBackgroundColor(0xFF2A0F1F.toInt())
        }
        fun tulis(ukuran: Float) = TextView(this).apply {
            textSize = ukuran
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 16, 0, 16)
            root.addView(this)
        }
        fun tombol(isi: String) = Button(this).apply {
            text = isi
            isAllCaps = false
            root.addView(this)
        }
        tulis(22f).text = "${g.nama} (${g.menit} menit)"
        val waktu = tulis(48f).apply { text = "%02d:00".format(g.menit) }
        val isi = tulis(20f)
        val lanjut = tombol("")
        fun tampil() {
            isi.text = langkah[ke]
            lanjut.text = "Langkah berikutnya (${ke + 1}/${langkah.size})"
            lanjut.isEnabled = ke < langkah.lastIndex
        }
        tampil()
        lanjut.setOnClickListener { ke++; tampil() }
        val mulai = tombol("Mulai hitung waktu")
        mulai.setOnClickListener {
            mulai.isEnabled = false
            timer = object : CountDownTimer(g.menit * 60000L, 1000) {
                override fun onTick(sisa: Long) {
                    val d = (sisa + 999) / 1000
                    waktu.text = "%02d:%02d".format(d / 60, d % 60)
                }
                override fun onFinish() { waktu.text = "Waktu habis" }
            }.start()
        }
        tombol("Selesai, catat hari ini").setOnClickListener {
            tandaiOlahraga(pref, LocalDate.now(), true)
            Toast.makeText(this, "Alhamdulillah, tercatat", Toast.LENGTH_SHORT).show()
            segarkanWidget(this)
            PengingatReceiver.jadwalkan(this)
            finish()
        }
        tombol("Tutup").setOnClickListener { finish() }
        tulis(13f).text = "Hentikan kalau nyeri, pusing, atau sesak."
        setContentView(root)
    }

    override fun onDestroy() {
        timer?.cancel()
        super.onDestroy()
    }
}
