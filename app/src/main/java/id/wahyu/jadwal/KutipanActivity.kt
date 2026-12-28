package id.wahyu.jadwal

import android.app.Activity
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

// Tampilan baca penuh untuk kutipan / motivasi saat kartu MOTIVASI & PENGINGAT diketuk
class KutipanActivity : Activity() {
    private lateinit var list: List<String>
    private var idx = 0
    private lateinit var tvKategori: TextView
    private lateinit var tvIsi: TextView
    private lateinit var tvPesan: TextView
    private lateinit var tvPosisi: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pref = getSharedPreferences("w", 0)
        list = sumberKutipan(pref).lines().filter { it.isNotBlank() }.ifEmpty { HADITS.lines() }
        val intervalMnt = pref.getInt("kutipan_interval", 15)
        val autoShift = if (intervalMnt > 0) (System.currentTimeMillis() / (intervalMnt * 60000L)).toInt() else 0
        idx = (pref.getInt("h", 0) + autoShift).mod(list.size)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 64, 40, 48)
            setBackgroundColor(0xFF0A1428.toInt())
        }

        root.addView(TextView(this).apply {
            text = "Motivasi & Pengingat"
            textSize = 22f
            setTextColor(0xFFFCD34D.toInt())
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 24)
        })

        val kartu = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 28, 32, 28)
            background = GradientDrawable().apply {
                setColor(0xFF102240.toInt())
                setStroke(2, 0x80FCD34D.toInt())
                cornerRadius = 24f
            }
        }

        tvKategori = TextView(this).apply {
            textSize = 14f
            setTextColor(0xFF5EEAD4.toInt())
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, 0, 14)
        }
        tvIsi = TextView(this).apply {
            textSize = 19f
            setTextColor(0xFFFFFFFF.toInt())
            setLineSpacing(6f, 1.3f)
        }
        tvPesan = TextView(this).apply {
            textSize = 15f
            setTextColor(0xFFFCD34D.toInt())
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
            setPadding(0, 20, 0, 0)
            setLineSpacing(4f, 1.2f)
        }
        tvPosisi = TextView(this).apply {
            textSize = 13f
            setTextColor(0xFF94A3B8.toInt())
            gravity = Gravity.END
            setPadding(0, 16, 0, 0)
        }
        kartu.addView(tvKategori)
        kartu.addView(tvIsi)
        kartu.addView(tvPesan)
        kartu.addView(tvPosisi)
        root.addView(kartu)

        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 24 }
        }
        nav.addView(Button(this).apply {
            text = "‹ Sebelum"
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener {
                idx = (idx - 1).mod(list.size)
                pref.edit().putInt("h", pref.getInt("h", 0) - 1).apply()
                tampilkan()
                segarkanWidget(this@KutipanActivity)
            }
        })
        nav.addView(Button(this).apply {
            text = "Lanjut ›"
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener {
                idx = (idx + 1).mod(list.size)
                pref.edit().putInt("h", pref.getInt("h", 0) + 1).apply()
                tampilkan()
                segarkanWidget(this@KutipanActivity)
            }
        })
        root.addView(nav)

        root.addView(Button(this).apply {
            text = "Tutup"
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 16 }
            setOnClickListener { finish() }
        })

        tampilkan()
        setContentView(ScrollView(this).apply {
            setBackgroundColor(0xFF0A1428.toInt())
            addView(root)
        })
    }

    private fun tampilkan() {
        val bagian = list[idx].split("|")
        if (bagian.size >= 4) {
            tvKategori.text = "${bagian[0]}  •  ${bagian[1]}"
            tvIsi.text = "\"${bagian[2]}\""
            tvPesan.text = bagian[3]
        } else {
            tvKategori.text = "KUTIPAN"
            tvIsi.text = list[idx]
            tvPesan.text = ""
        }
        tvPosisi.text = "${idx + 1} / ${list.size}"
    }
}
