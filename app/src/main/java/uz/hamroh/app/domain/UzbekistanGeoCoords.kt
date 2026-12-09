package uz.hamroh.app.domain

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class GeoPointCoord(
  val lat: Double,
  val lon: Double,
)

object UzbekistanGeoCoords {

  private fun normalizeKey(raw: String): String =
    raw.lowercase()
      .replace("‘", "'")
      .replace("’", "'")
      .replace("`", "'")
      .replace("ʻ", "'")
      .replace("tumani", "")
      .replace("shahri", "")
      .replace("viloyati", "")
      .replace("respublikasi", "")
      .trim()

  private val districtCoords: Map<String, GeoPointCoord> =
    mapOf(
      // Toshkent
      "toshkent" to GeoPointCoord(41.2995, 69.2401),
      "chilonzor" to GeoPointCoord(41.2753, 69.2036),
      "yunusobod" to GeoPointCoord(41.3653, 69.2869),
      "sergeli" to GeoPointCoord(41.2248, 69.2226),
      "mirzo ulug'bek" to GeoPointCoord(41.3350, 69.3389),
      "olmazor" to GeoPointCoord(41.3512, 69.2186),
      "shayxontohur" to GeoPointCoord(41.3269, 69.2347),
      "yashnobod" to GeoPointCoord(41.2917, 69.3372),
      "yakksaroy" to GeoPointCoord(41.2817, 69.2614),
      "yakkasaroy" to GeoPointCoord(41.2817, 69.2614),
      "bektemir" to GeoPointCoord(41.2165, 69.3340),
      "uchtepa" to GeoPointCoord(41.2966, 69.1778),
      "mirobod" to GeoPointCoord(41.2896, 69.2775),
      "chirchiq" to GeoPointCoord(41.4689, 69.5822),
      "olmaliq" to GeoPointCoord(40.8447, 69.5983),
      "angren" to GeoPointCoord(41.0167, 70.1436),
      "bekobod" to GeoPointCoord(40.2208, 69.2697),
      "nurafshon" to GeoPointCoord(41.0422, 69.3578),
      "yangiyo'l" to GeoPointCoord(41.1120, 69.0471),
      // Qashqadaryo
      "qarshi" to GeoPointCoord(38.8606, 65.7891),
      "kitob" to GeoPointCoord(39.1180, 66.8856),
      "shahrisabz" to GeoPointCoord(39.0578, 66.8342),
      "yakkabog'" to GeoPointCoord(38.9767, 66.6836),
      "chiroqchi" to GeoPointCoord(39.0336, 66.5722),
      "g'uzor" to GeoPointCoord(38.6208, 66.2481),
      "koson" to GeoPointCoord(39.0375, 65.5850),
      "muborak" to GeoPointCoord(39.2553, 65.1528),
      "qamashi" to GeoPointCoord(38.8211, 66.4631),
      "nishon" to GeoPointCoord(38.6942, 65.6750),
      // Samarqand
      "samarqand" to GeoPointCoord(39.6542, 66.9597),
      "urgut" to GeoPointCoord(39.4022, 67.2431),
      "kattaqo'rg'on" to GeoPointCoord(39.8989, 66.2561),
      "jomboy" to GeoPointCoord(39.6989, 67.0933),
      "oqdaryo" to GeoPointCoord(39.8586, 66.7592),
      "bulung'ur" to GeoPointCoord(39.7647, 67.2714),
      "ishtixon" to GeoPointCoord(39.9664, 66.4861),
      "pastdarg'om" to GeoPointCoord(39.6761, 66.6808),
      // Buxoro
      "buxoro" to GeoPointCoord(39.7747, 64.4286),
      "g'ijduvon" to GeoPointCoord(40.1000, 64.6833),
      "kogon" to GeoPointCoord(39.7228, 64.5517),
      "vobkent" to GeoPointCoord(40.0303, 64.5150),
      "romitan" to GeoPointCoord(39.9344, 64.3794),
      // Surxondaryo
      "termiz" to GeoPointCoord(37.2242, 67.2783),
      "denov" to GeoPointCoord(38.2675, 67.8989),
      "sherobod" to GeoPointCoord(37.6744, 67.0072),
      "boysun" to GeoPointCoord(38.2083, 67.2067),
      "qumqo'rg'on" to GeoPointCoord(37.8286, 67.6003),
      // Farg'ona, Andijon, Namangan
      "farg'ona" to GeoPointCoord(40.3842, 71.7843),
      "qo'qon" to GeoPointCoord(40.5286, 70.9425),
      "marg'ilon" to GeoPointCoord(40.4711, 71.7247),
      "quva" to GeoPointCoord(40.5220, 72.0729),
      "andijon" to GeoPointCoord(40.7821, 72.3442),
      "asaka" to GeoPointCoord(40.6415, 72.2387),
      "xonobod" to GeoPointCoord(40.8086, 72.9992),
      "shahrixon" to GeoPointCoord(40.7133, 72.0572),
      "namangan" to GeoPointCoord(40.9983, 71.6726),
      "chust" to GeoPointCoord(41.0031, 71.2378),
      "pop" to GeoPointCoord(40.8736, 71.1089),
      // Jizzax, Sirdaryo, Navoiy, Xorazm, Qoraqalpog'iston
      "jizzax" to GeoPointCoord(40.1158, 67.8422),
      "zomin" to GeoPointCoord(39.9606, 68.3958),
      "do'stlik" to GeoPointCoord(40.5247, 68.0358),
      "gallaorol" to GeoPointCoord(40.0258, 67.5900),
      "g'allaorol" to GeoPointCoord(40.0258, 67.5900),
      "guliston" to GeoPointCoord(40.4897, 68.7842),
      "yangiyer" to GeoPointCoord(40.2750, 68.8225),
      "sirdaryo" to GeoPointCoord(40.8436, 68.6617),
      "navoiy" to GeoPointCoord(40.0844, 65.3792),
      "zarafshon" to GeoPointCoord(41.5772, 64.1981),
      "karmana" to GeoPointCoord(40.1333, 65.3667),
      "urganch" to GeoPointCoord(41.5500, 60.6333),
      "xiva" to GeoPointCoord(41.3783, 60.3639),
      "hazorasp" to GeoPointCoord(41.3194, 61.0742),
      "nukus" to GeoPointCoord(42.4619, 59.6166),
      "beruniy" to GeoPointCoord(41.6911, 60.7525),
      "to'rtko'l" to GeoPointCoord(41.5572, 61.0064),
      "xo'jayli" to GeoPointCoord(42.4004, 59.4500),
    )

  private val regionCenters: Map<String, GeoPointCoord> =
    mapOf(
      "toshkent" to GeoPointCoord(41.2995, 69.2401),
      "qashqadaryo" to GeoPointCoord(38.8606, 65.7891),
      "samarqand" to GeoPointCoord(39.6542, 66.9597),
      "buxoro" to GeoPointCoord(39.7747, 64.4286),
      "surxondaryo" to GeoPointCoord(37.2242, 67.2783),
      "farg'ona" to GeoPointCoord(40.3842, 71.7843),
      "andijon" to GeoPointCoord(40.7821, 72.3442),
      "namangan" to GeoPointCoord(40.9983, 71.6726),
      "jizzax" to GeoPointCoord(40.1158, 67.8422),
      "sirdaryo" to GeoPointCoord(40.4897, 68.7842),
      "navoiy" to GeoPointCoord(40.0844, 65.3792),
      "xorazm" to GeoPointCoord(41.5500, 60.6333),
      "qoraqalpog'iston" to GeoPointCoord(42.4619, 59.6166),
    )

  private val uzbekistanCenter = GeoPointCoord(40.35, 66.95)

  fun resolve(region: String, district: String): GeoPointCoord {
    val dKey = normalizeKey(district)
    if (dKey.isNotEmpty()) {
      districtCoords[dKey]?.let { return it }
      districtCoords.entries.firstOrNull { (k, _) -> dKey.contains(k) || k.contains(dKey) }?.let {
        return it.value
      }
    }
    val rKey = normalizeKey(region)
    if (rKey.isNotEmpty()) {
      regionCenters[rKey]?.let { return it }
      regionCenters.entries.firstOrNull { (k, _) -> rKey.contains(k) || k.contains(rKey) }?.let {
        return it.value
      }
    }
    return uzbekistanCenter
  }

  fun resolveRoute(route: String): Pair<GeoPointCoord, GeoPointCoord> {
    val parts = route.split("→").map { it.trim() }
    val from = resolve("", parts.getOrNull(0).orEmpty())
    val to = resolve("", parts.getOrNull(1).orEmpty())
    return from to to
  }

  fun distanceKm(a: GeoPointCoord, b: GeoPointCoord): Int {
    val r = 6371.0
    val dLat = Math.toRadians(b.lat - a.lat)
    val dLon = Math.toRadians(b.lon - a.lon)
    val lat1 = Math.toRadians(a.lat)
    val lat2 = Math.toRadians(b.lat)
    val h = sin(dLat / 2) * sin(dLat / 2) + cos(lat1) * cos(lat2) * sin(dLon / 2) * sin(dLon / 2)
    val c = 2 * atan2(sqrt(h), sqrt(1 - h))
    return (r * c).roundToInt().coerceAtLeast(1)
  }
}
