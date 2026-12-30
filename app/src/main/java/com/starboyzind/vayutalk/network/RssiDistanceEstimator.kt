package com.starboyzind.vayutalk.network

import kotlin.math.pow
import kotlin.math.roundToInt

data class SignalMetrics(
    val rssiDbm: Int,
    val distanceMeters: Double,
    val strengthPercent: Int,
    val isWeakSignal: Boolean,
    val isCriticalDrop: Boolean
)

/**
 * Estimates approximate distance in meters from RSSI (dBm) using the
 * Log-Distance Path Loss model and triggers low-signal warnings.
 */
object RssiDistanceEstimator {

    private const val TX_POWER_DBM = -45.0
    private const val PATH_LOSS_EXPONENT = 2.7
    const val WEAK_SIGNAL_RSSI = -78
    const val CRITICAL_SIGNAL_RSSI = -88

    fun evaluate(rssiDbm: Int): SignalMetrics {
        val clampedRssi = rssiDbm.coerceIn(-100, -30)
        val ratio = (TX_POWER_DBM - clampedRssi) / (10.0 * PATH_LOSS_EXPONENT)
        val rawDistance = 10.0.pow(ratio).coerceIn(0.5, 150.0)
        val roundedDistance = (rawDistance * 10.0).roundToInt() / 10.0

        val strengthPercent = (((clampedRssi + 100) / 70.0) * 100.0)
            .roundToInt()
            .coerceIn(0, 100)

        return SignalMetrics(
            rssiDbm = clampedRssi,
            distanceMeters = roundedDistance,
            strengthPercent = strengthPercent,
            isWeakSignal = clampedRssi <= WEAK_SIGNAL_RSSI,
            isCriticalDrop = clampedRssi <= CRITICAL_SIGNAL_RSSI
        )
    }
}
