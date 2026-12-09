package uz.hamroh.app.domain

import uz.hamroh.app.data.model.GeoDistrictDto

object Geo {
  fun groupDistricts(rows: List<GeoDistrictDto>): Map<String, List<String>> {
    if (rows.isEmpty()) return emptyMap()
    val grouped = LinkedHashMap<String, MutableList<String>>()
    val sorted =
      rows.sortedWith(
        compareBy<GeoDistrictDto> { it.regionId ?: Int.MAX_VALUE }
          .thenBy { it.regionName }
          .thenBy { it.name }
      )
    for (row in sorted) {
      val reg = row.regionName.trim()
      val dist = row.name.trim()
      if (reg.isEmpty() || dist.isEmpty()) continue
      val list = grouped.getOrPut(reg) { mutableListOf() }
      if (dist !in list) list.add(dist)
    }
    return grouped
  }

  fun findRegionForDistrict(regionsMap: Map<String, List<String>>, district: String): String? =
    regionsMap.entries.firstOrNull { (_, districts) -> district in districts }?.key

  fun pickDefaultRoute(regionsMap: Map<String, List<String>>): Pair<Pair<String, String>, Pair<String, String>>? {
    if (regionsMap.isEmpty()) return null
    val flat =
      regionsMap.entries.flatMap { (reg, dists) -> dists.map { reg to it } }
    if (flat.isEmpty()) return null
    val toshkent =
      flat.firstOrNull { (reg, dist) ->
        reg.contains("Toshkent", ignoreCase = true) && dist.contains("shah", ignoreCase = true)
      } ?: flat.firstOrNull { (reg, _) -> reg.contains("Toshkent", ignoreCase = true) }
    val samarqand =
      flat.firstOrNull { (reg, dist) ->
        reg.contains("Samarqand", ignoreCase = true) && dist.contains("shah", ignoreCase = true)
      } ?: flat.firstOrNull { (reg, _) -> reg.contains("Samarqand", ignoreCase = true) }
    if (toshkent != null && samarqand != null && toshkent.first != samarqand.first) {
      return toshkent to samarqand
    }
    val from = toshkent ?: flat.first()
    val fromShort = InputFormat.shortDistrict(from.second)
    val to =
      flat.firstOrNull { it.first != from.first && InputFormat.shortDistrict(it.second) != fromShort }
        ?: flat.firstOrNull { it.first != from.first }
        ?: flat.firstOrNull { InputFormat.shortDistrict(it.second) != fromShort }
        ?: flat.firstOrNull { it.second != from.second }
        ?: from
    return from to to
  }
}
