package id.wahyu.jadwal

import android.content.SharedPreferences
import java.util.Calendar
import kotlin.math.*

data class KotaSholat(val nama: String, val lat: Double, val lon: Double, val tz: Double = 7.0)

val DAFTAR_KOTA = listOf(
    KotaSholat("KOTA MALANG", -7.98, 112.63, 7.0),
    KotaSholat("KAB. MALANG", -8.13, 112.57, 7.0),
    KotaSholat("KOTA BATU", -7.87, 112.53, 7.0),
    KotaSholat("KOTA SURABAYA", -7.25, 112.75, 7.0),
    KotaSholat("KOTA SIDOARJO", -7.45, 112.72, 7.0),
    KotaSholat("KOTA JAKARTA PUSAT", -6.18, 106.83, 7.0),
    KotaSholat("KOTA BANDUNG", -6.91, 107.61, 7.0),
    KotaSholat("KOTA YOGYAKARTA", -7.80, 110.36, 7.0),
    KotaSholat("KOTA SEMARANG", -6.97, 110.42, 7.0),
    KotaSholat("KOTA SURAKARTA", -7.57, 110.82, 7.0),
    KotaSholat("KOTA MEDAN", 3.59, 98.67, 7.0),
    KotaSholat("KOTA PALEMBANG", -2.99, 104.76, 7.0),
    KotaSholat("KOTA DENPASAR", -8.65, 115.22, 8.0),
    KotaSholat("KOTA MAKASSAR", -5.14, 119.41, 8.0),
    KotaSholat("KOTA BANJARMASIN", -3.32, 114.59, 8.0),
    KotaSholat("KOTA BALIKPAPAN", -1.24, 116.85, 8.0)
)

fun kotaAktif(pref: SharedPreferences): KotaSholat {
    val nama = pref.getString("kota_nama", null) ?: return DAFTAR_KOTA[0]
    val lat = pref.getString("kota_lat", null)?.toDoubleOrNull()
    val lon = pref.getString("kota_lon", null)?.toDoubleOrNull()
    val tz = pref.getString("kota_tz", null)?.toDoubleOrNull()
    if (lat != null && lon != null && tz != null) return KotaSholat(nama, lat, lon, tz)
    return DAFTAR_KOTA.firstOrNull { it.nama.equals(nama, true) } ?: DAFTAR_KOTA[0]
}

// Default: Malang, WIB. Subuh 20°, Isya 18°, ihtiyat 2 menit (dibulatkan ke atas). Hasil: menit sejak 00.00
fun sholat(c: Calendar, latDeg: Double = -7.98, lonDeg: Double = 112.63, tzHours: Double = 7.0): IntArray {
    val lat = Math.toRadians(latDeg)
    val a = (14 - (c.get(Calendar.MONTH) + 1)) / 12
    val y = c.get(Calendar.YEAR) + 4800 - a
    val mo = c.get(Calendar.MONTH) + 1 + 12 * a - 3
    val jd = c.get(Calendar.DAY_OF_MONTH) + (153 * mo + 2) / 5 + 365 * y + y / 4 - y / 100 + y / 400 - 32045
    val d = jd - 2451545.0
    val g = Math.toRadians(357.529 + 0.98560028 * d)
    val q = 280.459 + 0.98564736 * d
    val l = Math.toRadians(q + 1.915 * sin(g) + 0.020 * sin(2 * g))
    val e = Math.toRadians(23.439 - 0.00000036 * d)
    val ra = Math.toDegrees(atan2(cos(e) * sin(l), cos(l)))
    val eq = ((q - ra + 180).mod(360.0) - 180) * 4
    val dec = asin(sin(e) * sin(l))
    val noon = 720 - eq - lonDeg * 4 + tzHours * 60
    fun t(alt: Double): Double {
        val ratio = ((sin(alt) - sin(lat) * sin(dec)) / (cos(lat) * cos(dec))).coerceIn(-1.0, 1.0)
        return Math.toDegrees(acos(ratio)) * 4
    }
    fun r(x: Double) = ceil(x).toInt() + 2
    val ashar = atan(1 / (1 + tan(abs(lat - dec))))
    return intArrayOf(
        r(noon - t(Math.toRadians(-20.0))),
        r(noon - t(Math.toRadians(3.5))),
        r(noon),
        r(noon + t(ashar)),
        r(noon + t(Math.toRadians(-0.833))),
        r(noon + t(Math.toRadians(-18.0)))
    )
}
