package id.wahyu.jadwal

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

private class DoaKeluarga(val judul: String, val arab: String, val arti: String, val sumber: String)

private val DOA_KELUARGA = listOf(
    DoaKeluarga("Keluarga penyejuk hati",
        "رَبَّنَا هَبْ لَنَا مِنْ أَزْوَاجِنَا وَذُرِّيَّاتِنَا قُرَّةَ أَعْيُنٍ وَاجْعَلْنَا لِلْمُتَّقِينَ إِمَامًا",
        "Ya Tuhan kami, anugerahkan pasangan dan keturunan sebagai penyejuk hati, dan jadikan kami pemimpin bagi orang bertakwa.",
        "QS. Al-Furqan : 74"),
    DoaKeluarga("Untuk kedua orang tua",
        "رَبِّ ارْحَمْهُمَا كَمَا رَبَّيَانِي صَغِيرًا",
        "Ya Tuhanku, sayangilah keduanya sebagaimana mereka mendidikku waktu kecil.",
        "QS. Al-Isra : 24"),
    DoaKeluarga("Memohon anak yang shalih",
        "رَبِّ هَبْ لِي مِنَ الصَّالِحِينَ",
        "Ya Tuhanku, anugerahkan kepadaku anak yang termasuk orang shalih.",
        "QS. Ash-Shaffat : 100"),
    DoaKeluarga("Anak yang menjaga shalat",
        "رَبِّ اجْعَلْنِي مُقِيمَ الصَّلَاةِ وَمِنْ ذُرِّيَّتِي رَبَّنَا وَتَقَبَّلْ دُعَاءِ",
        "Ya Tuhanku, jadikan aku dan keturunanku orang yang tetap mendirikan shalat, dan terimalah doaku.",
        "QS. Ibrahim : 40"),
    DoaKeluarga("Perlindungan untuk anak",
        "أُعِيذُكُمَا بِكَلِمَاتِ اللَّهِ التَّامَّةِ مِنْ كُلِّ شَيْطَانٍ وَهَامَّةٍ وَمِنْ كُلِّ عَيْنٍ لَامَّةٍ",
        "Aku memohonkan perlindungan untuk kalian berdua dengan kalimat Allah yang sempurna dari setan, binatang berbisa, dan pandangan mata yang jahat.",
        "HR. Bukhari No. 3371 (lafaz untuk dua anak)"),
    DoaKeluarga("Ibu hamil: keturunan yang baik",
        "رَبِّ هَبْ لِي مِنْ لَدُنْكَ ذُرِّيَّةً طَيِّبَةً إِنَّكَ سَمِيعُ الدُّعَاءِ",
        "Ya Tuhanku, berilah aku dari sisi-Mu keturunan yang baik. Sungguh Engkau Maha Mendengar doa.",
        "QS. Ali 'Imran : 38 (doa Nabi Zakariya)"),
    DoaKeluarga("Memohon kemudahan urusan",
        "رَبِّ اشْرَحْ لِي صَدْرِي وَيَسِّرْ لِي أَمْرِي",
        "Ya Tuhanku, lapangkanlah dadaku dan mudahkanlah urusanku.",
        "QS. Thaha : 25-26"),
    DoaKeluarga("Ampunan untuk keluarga",
        "رَبَّنَا اغْفِرْ لِي وَلِوَالِدَيَّ وَلِلْمُؤْمِنِينَ يَوْمَ يَقُومُ الْحِسَابُ",
        "Ya Tuhan kami, ampunilah aku, kedua orang tuaku, dan orang-orang beriman pada hari perhitungan.",
        "QS. Ibrahim : 41")
)

class DoaKeluargaActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val kolom = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 60, 40, 60)
        }
        fun teks(isi: String, ukuran: Float, warna: String, rata: Int = Gravity.START) {
            kolom.addView(TextView(this).apply {
                text = isi
                textSize = ukuran
                setTextColor(Color.parseColor(warna))
                gravity = rata
                setPadding(0, 8, 0, 8)
            })
        }
        teks("Doa Keluarga, Anak & Ibu Hamil", 20f, "#F9A8D4", Gravity.CENTER)
        DOA_KELUARGA.forEach {
            teks(it.judul, 17f, "#FCD34D")
            teks(it.arab, 25f, "#FFFFFF", Gravity.END)
            teks(it.arti, 16f, "#FCE7F3")
            teks(it.sumber, 13f, "#D8B4C8")
        }
        setContentView(ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#2D0B1E"))
            addView(kolom)
        })
    }
}
