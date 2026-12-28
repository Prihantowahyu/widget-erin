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

// Tampilan teks murni (Arab, Latin, arti) untuk Niat Puasa Sunnah, Doa Belajar/Mengajar, dan Dzikir Pagi-Petang ringkas
class DoaActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val bagian = listOf(
            "1. Niat Puasa Sunnah" to listOf(
                Triple(
                    "نَوَيْتُ صَوْمَ يَوْمِ الْاِثْنَيْنِ سُنَّةً لِلّٰهِ تَعَالَى",
                    "Nawaitu shauma yaumil itsnaini sunnatan lillaahi ta'aalaa",
                    "Saya niat puasa sunnah hari Senin karena Allah Ta'ala."
                ),
                Triple(
                    "نَوَيْتُ صَوْمَ يَوْمِ الْخَمِيْسِ سُنَّةً لِلّٰهِ تَعَالَى",
                    "Nawaitu shauma yaumil khamiisi sunnatan lillaahi ta'aalaa",
                    "Saya niat puasa sunnah hari Kamis karena Allah Ta'ala."
                ),
                Triple(
                    "نَوَيْتُ صَوْمَ أَيَّامِ الْبِيْضِ سُنَّةً لِلّٰهِ تَعَالَى",
                    "Nawaitu shauma ayyaamil biidhi sunnatan lillaahi ta'aalaa",
                    "Saya niat puasa sunnah Ayyamul Bidh (tgl 13, 14, 15 Hijriah) karena Allah Ta'ala."
                )
            ),
            "2. Doa Belajar & Mengajar" to listOf(
                Triple(
                    "رَبِّ زِدْنِيْ عِلْمًا وَارْزُقْنِيْ فَهْمًا",
                    "Rabbi zidnii 'ilmaa warzuqnii fahmaa",
                    "Ya Allah, tambahkanlah kepadaku ilmu dan berilah aku pemahaman yang baik."
                ),
                Triple(
                    "رَبِّ اشْرَحْ لِيْ صَدْرِيْ وَيَسِّرْ لِيْ أَمْرِيْ وَاحْلُلْ عُقْدَةً مِنْ لِسَانِيْ يَفْقَهُوْا قَوْلِيْ",
                    "Rabbisyrah lii shadrii wa yassir lii amrii wahlul 'uqdatan min lisaanii yafqahuu qaulii",
                    "Ya Tuhanku, lapangkanlah dadaku, mudahkanlah urusanku, dan lepaskanlah kekakuan lidahku agar mereka mengerti perkataanku."
                ),
                Triple(
                    "اللّٰهُمَّ إِنِّيْ أَسْأَلُكَ عِلْمًا نَافِعًا وَرِزْقًا طَيِّبًا وَعَمَلًا مُتَقَبَّلًا",
                    "Allaahumma innii as-aluka 'ilman naafi'an wa rizqan thayyiban wa 'amalan mutaqabbalan",
                    "Ya Allah, sesungguhnya aku memohon kepada-Mu ilmu yang bermanfaat, rezeki yang baik, dan amal yang diterima."
                )
            ),
            "3. Dzikir Pagi & Petang Ringkas" to listOf(
                Triple(
                    "رَضِيْتُ بِاللّٰهِ رَبًّا وَبِالْإِسْلَامِ دِيْنًا وَبِمُحَمَّدٍ نَبِيًّا",
                    "Radhiitu billaahi rabbaa wa bil-islaami diinaa wa bi-muhammadin nabiyyaa (3×)",
                    "Aku ridha Allah sebagai Tuhanku, Islam sebagai agamaku, dan Muhammad sebagai Nabiku."
                ),
                Triple(
                    "بِسْمِ اللّٰهِ الَّذِيْ لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيْعُ الْعَلِيْمُ",
                    "Bismillaahilladzii laa yadhurru ma'asmihii syai-un fil ardhi wa laa fis samaa-i wa huwas samii'ul 'aliim (3×)",
                    "Dengan nama Allah yang bila disebut, segala sesuatu di bumi dan langit tidak berbahaya. Dialah Yang Maha Mendengar lagi Maha Mengetahui."
                ),
                Triple(
                    "يَا حَيُّ يَا قَيُّوْمُ بِرَحْمَتِكَ أَسْتَغِيْثُ، أَصْلِحْ لِيْ شَأْنِيْ كُلَّهُ وَلَا تَكِلْنِيْ إِلَى نَفْسِيْ طَرْفَةَ عَيْنٍ",
                    "Yaa hayyu yaa qayyuum bi-rahmatika astaghiits, ashlih lii sya-nii kullahuu wa laa takilnii ilaa nafsii tharfata 'ain",
                    "Wahai Yang Maha Hidup lagi Maha Berdiri Sendiri, dengan rahmat-Mu aku memohon pertolongan. Perbaikilah seluruh urusanku dan jangan serahkan aku pada diriku sendiri sekejap mata pun."
                )
            )
        )

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 56, 36, 48)
            setBackgroundColor(0xFF0A1428.toInt())
        }

        root.addView(TextView(this).apply {
            text = "Doa & Niat Harian"
            textSize = 24f
            setTextColor(0xFFFCD34D.toInt())
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        })
        root.addView(TextView(this).apply {
            text = "Teks Arab, Latin & Terjemahan"
            textSize = 14f
            setTextColor(0xFF5EEAD4.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 4, 0, 28)
        })

        for ((judulBagian, daftar) in bagian) {
            root.addView(TextView(this).apply {
                text = judulBagian
                textSize = 16f
                setTextColor(0xFF7DD3FC.toInt())
                typeface = Typeface.DEFAULT_BOLD
                setPadding(4, 20, 4, 10)
            })
            for ((arab, latin, arti) in daftar) {
                val kartu = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(28, 22, 28, 22)
                    background = GradientDrawable().apply {
                        setColor(0xFF102240.toInt())
                        setStroke(2, 0x667DD3FC.toInt())
                        cornerRadius = 24f
                    }
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = 16 }
                }
                kartu.addView(TextView(this).apply {
                    text = arab
                    textSize = 22f
                    setTextColor(0xFFFFFFFF.toInt())
                    gravity = Gravity.END
                    setLineSpacing(6f, 1.35f)
                })
                kartu.addView(TextView(this).apply {
                    text = latin
                    textSize = 14f
                    setTextColor(0xFFFCD34D.toInt())
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
                    setPadding(0, 14, 0, 6)
                    setLineSpacing(2f, 1.15f)
                })
                kartu.addView(TextView(this).apply {
                    text = arti
                    textSize = 14f
                    setTextColor(0xFFDCEBFF.toInt())
                    setLineSpacing(2f, 1.15f)
                })
                root.addView(kartu)
            }
        }

        root.addView(Button(this).apply {
            text = "Tutup"
            setOnClickListener { finish() }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 20 }
        })

        setContentView(ScrollView(this).apply {
            setBackgroundColor(0xFF0A1428.toInt())
            addView(root)
        })
    }
}
