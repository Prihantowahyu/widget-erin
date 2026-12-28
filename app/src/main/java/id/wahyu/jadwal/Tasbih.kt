package id.wahyu.jadwal

private val DZIKIR = arrayOf("Subhanallah", "Alhamdulillah", "Allahu Akbar")
val NAMA_MODE_TASBIH = arrayOf("33-33-33", "Istighfar 100x", "Bebas", "Jalalah 100x")

fun teksTasbih(n: Int, mode: Int = 0): String = when (mode) {
    1 -> "Istighfar  ${n % 100}/100\nTotal $n"
    2 -> "Dzikir Bebas\nTotal $n"
    3 -> "لَا إِلٰهَ إِلَّا اللّٰهُ\nJalalah  ${n % 100}/100  •  Total $n"
    else -> "${DZIKIR[n / 33 % 3]}  ${n % 33}/33\nTotal $n"
}

fun selesaiTasbih(n: Int, mode: Int = 0): String? = when (mode) {
    1 -> if (n > 0 && n % 100 == 0) "Istighfar 100x selesai" else null
    2 -> null
    3 -> if (n > 0 && n % 100 == 0) "Dzikir Jalalah 100x selesai" else null
    else -> if (n > 0 && n % 33 == 0) "${DZIKIR[(n / 33 - 1) % 3]} 33x selesai" else null
}
