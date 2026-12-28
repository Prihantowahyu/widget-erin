package id.wahyu.jadwal

import android.app.Activity
import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

// Ruang tenang: latihan napas, grounding 5-4-3-2-1, ayat & doa penenang, dan jalan mencari bantuan
class RelaksasiActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var lingkaran: View
    private lateinit var aba: TextView
    private lateinit var btnNapas: Button
    private var berjalan = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val istri = getSharedPreferences("w", 0).getBoolean("mode_istri", false)
        val latar = if (istri) 0xFF2A0F1F.toInt() else 0xFF0A1428.toInt()
        val aksen = if (istri) 0xFFF9A8D4.toInt() else 0xFF5EEAD4.toInt()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 56, 40, 56)
        }
        fun tulis(isi: String, ukuran: Float = 15f, warna: Int = 0xFFE5EEFB.toInt()) =
            TextView(this).apply {
                text = isi
                textSize = ukuran
                setTextColor(warna)
                setLineSpacing(4f, 1.2f)
                setPadding(0, 8, 0, 8)
                root.addView(this)
            }
        fun judul(isi: String) = tulis(isi, 18f, aksen).apply { setPadding(0, 44, 0, 8) }
        fun tombol(isi: String, aksi: () -> Unit) = Button(this).apply {
            text = isi
            isAllCaps = false
            setOnClickListener { aksi() }
            root.addView(this)
        }

        tulis("Tenang dulu, ya", 24f, aksen)
        tulis("Lagi galau atau sumpek? Tidak perlu dibereskan semua sekarang. Mulai dari satu napas.")

        judul("Napas pelan")
        tulis("Tarik 4 hitungan, tahan 2, hembuskan 6. Ulangi 6 kali, sekitar 1 menit. Kalau pusing atau tidak nyaman, bernapaslah seperti biasa.")
        val d = (170 * resources.displayMetrics.density).toInt()
        lingkaran = View(this).apply {
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(aksen) }
            scaleX = 0.5f
            scaleY = 0.5f
        }
        root.addView(FrameLayout(this).apply {
            addView(lingkaran, FrameLayout.LayoutParams(d, d, Gravity.CENTER))
        })
        aba = tulis("Siap kapan saja", 20f).apply { gravity = Gravity.CENTER }
        btnNapas = tombol("Mulai napas") { if (berjalan) berhenti("Berhenti. Tidak apa-apa.") else mulai() }

        judul("Kembali ke saat ini (5-4-3-2-1)")
        tulis("Sebutkan pelan-pelan:\n5 benda yang kamu lihat\n4 hal yang bisa kamu sentuh\n3 suara yang kamu dengar\n2 aroma yang kamu cium\n1 rasa di mulutmu")

        judul("Penenang hati")
        tulis("أَلَا بِذِكْرِ اللّٰهِ تَطْمَئِنُّ الْقُلُوبُ", 22f)
        tulis("Ingatlah, hanya dengan mengingat Allah hati menjadi tenteram. (QS. Ar-Ra'd: 28)")
        tulis("فَإِنَّ مَعَ الْعُسْرِ يُسْرًا", 22f)
        tulis("Sesungguhnya bersama kesulitan ada kemudahan. (QS. Al-Insyirah: 5)")
        tulis("اللّٰهُمَّ إِنِّيْ أَعُوْذُ بِكَ مِنَ الْهَمِّ وَالْحَزَنِ", 22f)
        tulis("Allaahumma innii a'uudzu bika minal hammi wal hazan.\nYa Allah, aku berlindung kepada-Mu dari rasa gelisah dan sedih. (HR. Bukhari)")

        judul("Coba salah satu")
        tulis("Minum segelas air. Ambil wudhu. Jalan sebentar di luar. Tulis yang mengganjal di kertas. Istirahat dari HP 10 menit.")

        judul("Jangan dipendam sendiri")
        tulis("Cerita ke orang yang kamu percaya bisa jadi langkah awal. Kalau berat terus sampai mengganggu tidur atau aktivitas, temui psikolog atau puskesmas.")
        tombol("Kirim pesan minta ditemani") {
            val kirim = Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, "Aku lagi sumpek. Bisa temani atau telepon aku sebentar?")
            startActivity(Intent.createChooser(kirim, "Kirim ke"))
        }
        tulis("Kalau muncul pikiran menyakiti diri atau ingin mengakhiri hidup, segera hubungi 119 ext 8 (Healing119, Kemenkes) dan minta seseorang menemanimu.")
        tombol("Telepon 119, lalu pilih ext 8") {
            runCatching { startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:119"))) }
        }
        tombol("Tutup") { finish() }

        setContentView(ScrollView(this).apply {
            setBackgroundColor(latar)
            addView(root)
        })
        if (intent.getBooleanExtra("napas", false) && savedInstanceState == null) mulai()
    }

    private fun mulai() {
        berjalan = true
        btnNapas.text = "Berhenti"
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        putaran(1)
    }

    private fun putaran(ke: Int) {
        if (ke > 6) {
            berhenti("Selesai. Bagaimana rasanya sekarang?")
            return
        }
        aba.text = "Tarik napas ($ke/6)"
        lingkaran.animate().scaleX(1f).scaleY(1f).setDuration(4000)
        handler.postDelayed({ aba.text = "Tahan" }, 4000)
        handler.postDelayed({
            aba.text = "Hembuskan pelan"
            lingkaran.animate().scaleX(0.5f).scaleY(0.5f).setDuration(6000)
        }, 6000)
        handler.postDelayed({ putaran(ke + 1) }, 12000)
    }

    private fun berhenti(pesan: String) {
        berjalan = false
        handler.removeCallbacksAndMessages(null)
        lingkaran.animate().cancel()
        lingkaran.scaleX = 0.5f
        lingkaran.scaleY = 0.5f
        aba.text = pesan
        btnNapas.text = "Mulai napas"
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    override fun onPause() {
        super.onPause()
        if (berjalan) berhenti("Dijeda. Mulai lagi kalau sudah siap.")
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}
