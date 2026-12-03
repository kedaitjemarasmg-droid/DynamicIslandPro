package com.dynamicisland.pro

/** Pure interaction/configuration rules so CI can test them without a phone. */
internal object IslandBehavior {
    fun shouldDismissSwipe(dxPx: Float, dyPx: Float, thresholdPx: Float, enabled: Boolean): Boolean {
        if (!enabled || thresholdPx <= 0f) return false
        return kotlin.math.abs(dxPx) > thresholdPx || dyPx < -thresholdPx
    }

    fun popupSeconds(value: Int): Int = value.coerceIn(2, 12)
    fun islandWidthDp(value: Int): Int = value.coerceIn(240, 380)
    fun topOffsetDp(value: Int): Int = value.coerceIn(0, 80)
    fun notificationTitle(value: String): String = value.take(48)
    fun notificationBody(value: String): String = value.take(180)
}
