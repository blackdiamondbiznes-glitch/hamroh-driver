package uz.hamroh.app.domain

import uz.hamroh.app.model.PassengerRequestItem
import uz.hamroh.app.model.SortOption
import uz.hamroh.app.model.TripItem

object HomeSearch {
  fun filterAndSortTrips(
    trips: List<TripItem>,
    fromDist: String,
    toDist: String,
    dateISO: String,
    party: Int,
    sortBy: SortOption,
    currentUserId: String = "",
    fromReg: String = "",
    toReg: String = "",
  ): List<TripItem> {
    val base =
      trips.filter { trip ->
        (currentUserId.isBlank() || trip.driverId != currentUserId) &&
          (fromReg.isBlank() || trip.fromReg.isBlank() || trip.fromReg.equals(fromReg, ignoreCase = true)) &&
          (toReg.isBlank() || trip.toReg.isBlank() || trip.toReg.equals(toReg, ignoreCase = true)) &&
          (fromDist.isBlank() || trip.from.equals(fromDist, ignoreCase = true)) &&
          (toDist.isBlank() || trip.to.equals(toDist, ignoreCase = true)) &&
          (dateISO.isBlank() || trip.dateISO == dateISO) &&
          (trip.seats - trip.taken) >= party
      }
    return when (sortBy) {
      SortOption.EARLIEST -> base.sortedBy { it.sort }
      SortOption.CHEAPEST -> base.sortedBy { it.price }
      SortOption.RATING -> base.sortedByDescending { it.rating }
    }
  }

  fun filterPassengerRequests(
    requests: List<PassengerRequestItem>,
    fromDist: String = "",
    toDist: String = "",
    currentUserId: String = "",
  ): List<PassengerRequestItem> {
    return requests.filter { req ->
      if (currentUserId.isNotBlank() && req.passengerId == currentUserId) return@filter false
      if (fromDist.isBlank() && toDist.isBlank()) return@filter true
      val parts = req.route.split(" → ")
      val reqFrom = parts.getOrNull(0).orEmpty()
      val reqTo = parts.getOrNull(1).orEmpty()
      (fromDist.isBlank() || reqFrom.equals(fromDist, ignoreCase = true)) &&
        (toDist.isBlank() || reqTo.equals(toDist, ignoreCase = true))
    }
  }
}
