package id.wahyu.jadwal

import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

// Bunga tiga lapis kelopak: tiap syukur yang diaminkan membuat satu kelompok kelopak mekar
private class BungaView(c: Context) : View(c) {
    var mekar = BooleanArray(3)
    private val cat = Paint(Paint.ANTI_ALIAS_FLAG)
    private val warna = intArrayOf(0xFFFF8FAB.toInt(), 0xFFFFC2A1.toInt(), 0xFFFFE08A.toInt())
    override fun onDraw(k: Canvas) {
        val x = width / 2f
        val y = height / 2f
        val r = minOf(x, y)
        for (i in 0..8) {
            val g = i % 3
            cat.color = warna[g]
            cat.alpha = if (mekar[g]) 235 else 55
            val panjang = if (mekar[g]) r * 0.95f else r * 0.6f
            k.save()
            k.rotate(i * 40f, x, y)
            k.drawOval(RectF(x - r * 0.22f, y - panjang, x + r * 0.22f, y), cat)
            k.restore()
        }
        cat.color = 0xFFFFF4D6.toInt()
        k.drawCircle(x, y, r * 0.2f, cat)
    }
}

class SemangatActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pref = getSharedPreferences("w", 0)
        val hariIni = LocalDate.now()
        val d = resources.displayMetrics.density
        fun dp(n: Int) = (n * d).toInt()
        fun bulat(warna: Int, sudut: Int) = GradientDrawable().apply { setColor(warna); cornerRadius = sudut * d }
        val serif = Typeface.create(Typeface.SERIF, Typeface.NORMAL)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(48), dp(24), dp(40))
        }
        fun tulis(induk: LinearLayout, isi: String, ukuran: Float, warna: Int, tengah: Boolean = false) =
            TextView(this).apply {
                text = isi
                textSize = ukuran
                setTextColor(warna)
                typeface = serif
                setLineSpacing(0f, 1.25f)
                if (tengah) gravity = Gravity.CENTER
                induk.addView(this)
            }
        fun jarak(v: View, atas: Int) { (v.layoutParams as LinearLayout.LayoutParams).topMargin = dp(atas) }

        val nama = pref.getString("nama_istri", "").orEmpty().ifBlank { "Bunda" }
        tulis(root, "Selamat hari ini, $nama", 28f, 0xFFFFFFFF.toInt(), true)
        tulis(root, hariIni.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale("id", "ID"))), 14f, 0xFFF7D9E8.toInt(), true)

        val bunga = BungaView(this)
        root.addView(bunga, LinearLayout.LayoutParams(dp(170), dp(170)).apply { gravity = Gravity.CENTER_HORIZONTAL; topMargin = dp(20) })
        val pesan = tulis(root, "", 15f, 0xFFFFE9C2.toInt(), true)

        // Saran hari ini sebagai pesan utama
        val kartuSaran = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(20), dp(22), dp(20))
            background = bulat(0xFFFFF5EC.toInt(), 28)
        }
        root.addView(kartuSaran)
        jarak(kartuSaran, 16)
        tulis(kartuSaran, "Coba lakukan ini hari ini", 13f, 0xFF9D4668.toInt())
        tulis(kartuSaran, saranHariIni(pref, hariIni), 22f, 0xFF3B1232.toInt())

        jarak(tulis(root, "Tiga hal yang patut disyukuri", 19f, 0xFFFFFFFF.toInt()), 28)
        tulis(root, "Baca pelan, lalu ketuk satu per satu.", 13f, 0xFFF7D9E8.toInt())

        // Yang sudah diketuk hari ini disimpan sebagai "tanggal:bit"
        val simpan = pref.getString("syukur_baca", "").orEmpty().split(":")
        var bit = if (simpan.getOrNull(0) == hariIni.toString()) simpan.getOrNull(1)?.toIntOrNull() ?: 0 else 0
        fun segar() {
            bunga.mekar = BooleanArray(3) { bit and (1 shl it) != 0 }
            bunga.invalidate()
            pesan.text = if (bit == 7) "Bungamu mekar penuh. Alhamdulillah." else "Bunga hari ini menunggu mekar"
        }
        val tanda = listOf("👧", "💞", "🌿")
        syukurHariIni(pref, hariIni).forEachIndexed { i, isi ->
            fun teks() = "${if (bit and (1 shl i) != 0) "🌸" else tanda[i]}   $isi"
            val kartu = tulis(root, teks(), 17f, 0xFFFFFFFF.toInt()).apply {
                setPadding(dp(18), dp(18), dp(18), dp(18))
                background = bulat(0x33FFFFFF, 22)
            }
            jarak(kartu, 12)
            kartu.setOnClickListener {
                bit = bit or (1 shl i)
                pref.edit().putString("syukur_baca", "$hariIni:$bit").apply()
                kartu.text = teks()
                segar()
                bunga.animate().scaleX(1.15f).scaleY(1.15f).setDuration(180).withEndAction {
                    bunga.animate().scaleX(1f).scaleY(1f).setDuration(220)
                }
            }
        }
        segar()

        val tutup = Button(this).apply {
            text = "Selesai"
            isAllCaps = false
            textSize = 16f
            setTextColor(0xFF3B1232.toInt())
            background = bulat(0xFFFFC2A1.toInt(), 28)
            setOnClickListener { finish() }
        }
        root.addView(tutup, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(52)).apply { topMargin = dp(28) })

        setContentView(ScrollView(this).apply {
            isFillViewport = true
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0xFF2B1045.toInt(), 0xFF7A2E62.toInt(), 0xFFB8546A.toInt())
            )
            addView(root)
        })
    }
}
