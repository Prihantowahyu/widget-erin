package id.wahyu.jadwal

import android.content.SharedPreferences

// Format: KATEGORI|SUMBER|ISI (terjemah makna)|PESAN. Hanya Al-Qur'an serta hadits shahih/hasan.
val KUTIPAN_ISTRI = """
ILMU|QS. Al-'Alaq : 1-5|Bacalah dengan nama Tuhanmu yang menciptakan. Dia mengajar manusia apa yang tidak diketahuinya.|Mulai belajar dengan menyebut nama Allah.
ILMU|QS. Thaha : 114|Ya Tuhanku, tambahkanlah ilmu kepadaku.|Jadikan doa ini kebiasaan sebelum belajar.
ILMU|QS. Al-Mujadilah : 11|Allah meninggikan derajat orang yang beriman dan orang yang diberi ilmu.|Ilmumu berharga, di rumah maupun di luar rumah.
ILMU|QS. Az-Zumar : 9|Apakah sama orang yang mengetahui dengan orang yang tidak mengetahui?|Sempatkan belajar walau sebentar.
ILMU|QS. An-Nahl : 43|Bertanyalah kepada orang yang berilmu jika kamu tidak mengetahui.|Tidak perlu malu bertanya.
ILMU|QS. Al-Isra : 36|Janganlah mengikuti sesuatu yang tidak kamu ketahui.|Periksa dulu sebelum meneruskan kabar.
ILMU|QS. Fathir : 28|Di antara hamba Allah yang takut kepada-Nya adalah para ulama.|Ilmu yang baik menambah rasa takut kepada Allah.
ILMU|HR. Muslim No. 2699|Siapa menempuh jalan untuk mencari ilmu, Allah mudahkan baginya jalan ke surga.|Hadir di majelis ilmu atau menyimak dari rumah.
ILMU|HR. Bukhari No. 71 & Muslim No. 1037|Siapa dikehendaki Allah kebaikan, Allah pahamkan ia dalam agama.|Mintalah pemahaman, bukan sekadar hafalan.
ILMU|HR. Muslim No. 1631|Amal terputus saat wafat kecuali sedekah jariyah, ilmu yang bermanfaat, dan anak shalih yang mendoakan.|Ilmu yang diajarkan kepada anak terus mengalir.
ILMU|HR. Bukhari No. 5027|Sebaik-baik kalian adalah yang belajar Al-Qur'an dan mengajarkannya.|Baca bersama keluarga walau beberapa ayat.
ILMU|HR. Ibnu Majah No. 224 (dishahihkan Al-Albani)|Menuntut ilmu itu wajib atas setiap muslim.|Belajar adalah kewajiban, termasuk bagi muslimah.
ILMU|HR. Muslim No. 2722|Ya Allah, aku berlindung kepada-Mu dari ilmu yang tidak bermanfaat.|Pilih ilmu yang membawa kepada amal.
ADAB|QS. Al-Baqarah : 83|Ucapkanlah kata-kata yang baik kepada manusia.|Lembutkan tutur kata, terutama di rumah.
ADAB|QS. Al-Hujurat : 11|Jangan saling mengolok-olok, mencela, dan memanggil dengan gelar yang buruk.|Panggil keluarga dengan panggilan yang disukai.
ADAB|QS. Al-Hujurat : 12|Jauhilah banyak prasangka, jangan mencari-cari kesalahan, dan jangan menggunjing.|Tanyakan baik-baik sebelum menyimpulkan.
ADAB|QS. Al-Hujurat : 6|Jika datang suatu berita, telitilah kebenarannya.|Tahan jari sebelum membagikan.
ADAB|QS. Luqman : 18|Jangan memalingkan wajah karena sombong dan jangan berjalan dengan angkuh.|Rendah hati kepada siapa pun.
ADAB|QS. Al-Isra : 23|Berbuat baiklah kepada kedua orang tua dan ucapkan perkataan yang mulia.|Sapa orang tua dan mertua hari ini.
ADAB|QS. Fushshilat : 34|Tolaklah kejahatan dengan cara yang lebih baik.|Balas kesalahpahaman dengan kelembutan.
ADAB|HR. Bukhari No. 6018 & Muslim No. 47|Siapa beriman kepada Allah dan hari akhir, hendaklah berkata baik atau diam.|Saat marah, diam dulu.
ADAB|HR. Bukhari No. 13 & Muslim No. 45|Tidak sempurna iman seseorang sampai ia mencintai untuk saudaranya apa yang ia cintai untuk dirinya.|Perlakukan orang seperti ingin diperlakukan.
ADAB|HR. Bukhari No. 6114 & Muslim No. 2609|Orang kuat adalah yang mampu menguasai dirinya ketika marah.|Tarik napas dan berwudhu.
ADAB|HR. Muslim No. 2594|Kelembutan yang ada pada sesuatu akan menghiasinya.|Hiasi rumah dengan kelembutan.
ADAB|HR. Tirmidzi No. 1956 (dishahihkan Al-Albani)|Senyummu di hadapan saudaramu adalah sedekah bagimu.|Sambut keluarga dengan senyum.
ADAB|HR. Bukhari No. 9 & Muslim No. 35|Malu adalah bagian dari iman.|Jaga rasa malu dalam ucapan dan penampilan.
PEREMPUAN|QS. An-Nahl : 97|Laki-laki atau perempuan yang beramal shalih dalam keadaan beriman akan diberi kehidupan yang baik.|Setiap amalmu dinilai Allah.
PEREMPUAN|QS. Al-Ahzab : 35|Laki-laki dan perempuan yang taat, sabar, bersedekah, dan banyak berdzikir disediakan ampunan dan pahala besar.|Pintu kebaikan terbuka sama lebarnya.
PEREMPUAN|QS. Ali 'Imran : 195|Aku tidak menyia-nyiakan amal orang yang beramal di antara kamu, laki-laki maupun perempuan.|Lelahmu tidak sia-sia.
PEREMPUAN|QS. Ar-Rum : 21|Allah menciptakan pasangan agar kamu tenteram, dan menjadikan di antara kalian cinta dan kasih sayang.|Rawat cinta dengan perhatian kecil.
PEREMPUAN|QS. Al-Baqarah : 187|Mereka adalah pakaian bagimu, dan kamu adalah pakaian bagi mereka.|Suami istri saling menutupi dan menjaga.
PEREMPUAN|QS. An-Nisa : 19|Dan bergaullah dengan istri-istrimu secara baik.|Kebaikan dalam rumah tangga adalah perintah Allah.
PEREMPUAN|QS. At-Taubah : 71|Laki-laki dan perempuan beriman, sebagian mereka menjadi penolong bagi sebagian yang lain.|Saling bantu, jangan memikul sendirian.
PEREMPUAN|QS. Al-Furqan : 74|Ya Tuhan kami, anugerahkan pasangan dan keturunan sebagai penyejuk hati.|Doakan suami dan anak setiap hari.
PEREMPUAN|QS. At-Tahrim : 11|Istri Fir'aun berdoa agar dibangunkan rumah di sisi Allah dalam surga.|Teguhkan iman dalam keadaan apa pun.
PEREMPUAN|HR. Muslim No. 1467|Dunia adalah perhiasan, dan sebaik-baik perhiasan dunia adalah wanita shalihah.|Keshalihanmu lebih berharga dari perhiasan.
PEREMPUAN|HR. Ibnu Hibban No. 4163 (dishahihkan Al-Albani)|Wanita yang menjaga shalat lima waktu, puasa Ramadhan, kehormatannya, dan taat kepada suami, masuk surga dari pintu mana saja yang ia kehendaki.|Jaga yang wajib dengan istiqamah.
PEREMPUAN|HR. Tirmidzi No. 3895 (dishahihkan Al-Albani)|Sebaik-baik kalian adalah yang paling baik kepada keluarganya.|Kebaikan dimulai dari rumah.
PEREMPUAN|HR. Bukhari No. 5186 & Muslim No. 1468|Saling berwasiatlah untuk berbuat baik kepada wanita.|Engkau dimuliakan dan berhak diperlakukan baik.
PEREMPUAN|HR. Bukhari No. 893 & Muslim No. 1829|Seorang istri adalah pemimpin di rumah suaminya dan akan dimintai pertanggungjawaban.|Peranmu di rumah adalah amanah yang mulia.
""".trim()

// Mode Istri memakai kutipan di atas, kecuali pengguna sudah mengubah daftar kutipannya sendiri
fun sumberKutipan(pref: SharedPreferences): String {
    val simpanan = pref.getString("kutipan", null)
    val bawaan = if (pref.getBoolean("mode_istri", false)) KUTIPAN_ISTRI else HADITS
    return if (simpanan.isNullOrBlank() || simpanan == HADITS || simpanan == KUTIPAN_ISTRI) bawaan else simpanan
}
