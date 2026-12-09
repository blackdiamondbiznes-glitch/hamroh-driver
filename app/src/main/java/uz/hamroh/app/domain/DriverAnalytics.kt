package uz.hamroh.app.domain

import uz.hamroh.app.model.BookingItem
import kotlin.math.roundToInt

data class EarningsChartBucket(
  val label: String,
  val grossSum: Int,
  val commissionSum: Int,
  val netSum: Int,
)

data class DriverAnalyticsSummary(
  val completedCount: Int,
  val activeCount: Int,
  val grossEarningsSum: Int,
  val estimatedCommissionSum: Int,
  val netEarningsSum: Int,
  val averageTripFare: Int,
  val completionRatePercent: Int,
  val topRoutesSummary: String,
  val buckets: List<EarningsChartBucket>,
  val recentCompletedBookings: List<BookingItem>,
)

object DriverAnalytics {

  fun compute(
    bookings: List<BookingItem>,
    commissionPercent: Double,
  ): DriverAnalyticsSummary {
    val completed = bookings.filter { it.rawStatus == "completed" }
    val active = bookings.count { it.rawStatus in listOf("confirmed", "in_progress") }
    val nonCancelledTotal = bookings.count { it.rawStatus != "cancelled" }

    val rate = (commissionPercent.coerceAtLeast(0.0)) / 100.0
    val grossSum = completed.sumOf { it.price.coerceAtLeast(0) }
    val commSum = (grossSum * rate).roundToInt()
    val netSum = (grossSum - commSum).coerceAtLeast(0)
    val avgFare = if (completed.isNotEmpty()) grossSum / completed.size else 0
    val completionPct =
      if (nonCancelledTotal > 0) ((completed.size * 100.0) / nonCancelledTotal).roundToInt().coerceIn(0, 100)
      else 0

    val topRoutes =
      completed
        .groupingBy { it.route }
        .eachCount()
        .entries
        .sortedByDescending { it.value }
        .take(3)
        .joinToString(", ") { "${it.key} (${it.value})" }

    val buckets =
      completed
        .groupBy { it.date.ifBlank { "Safar" } }
        .entries
        .take(6)
        .map { (dateLabel, items) ->
          val g = items.sumOf { it.price.coerceAtLeast(0) }
          val c = (g * rate).roundToInt()
          val n = (g - c).coerceAtLeast(0)
          val shortLbl = dateLabel.split(" ", "-").take(2).joinToString(" ").take(9)
          EarningsChartBucket(
            label = shortLbl.ifBlank { "Safar" },
            grossSum = g,
            commissionSum = c,
            netSum = n,
          )
        }
        .reversed()

    return DriverAnalyticsSummary(
      completedCount = completed.size,
      activeCount = active,
      grossEarningsSum = grossSum,
      estimatedCommissionSum = commSum,
      netEarningsSum = netSum,
      averageTripFare = avgFare,
      completionRatePercent = completionPct,
      topRoutesSummary = topRoutes,
      buckets = buckets,
      recentCompletedBookings = completed.take(5),
    )
  }
}
