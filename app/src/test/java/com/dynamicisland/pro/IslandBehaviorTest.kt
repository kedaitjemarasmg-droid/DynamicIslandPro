package com.dynamicisland.pro

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IslandBehaviorTest {
    @Test fun swipeDismissRequiresEnabledAndThreshold() {
        assertTrue(IslandBehavior.shouldDismissSwipe(60f, 0f, 48f, true))
        assertTrue(IslandBehavior.shouldDismissSwipe(0f, -60f, 48f, true))
        assertFalse(IslandBehavior.shouldDismissSwipe(20f, 0f, 48f, true))
        assertFalse(IslandBehavior.shouldDismissSwipe(80f, 0f, 48f, false))
    }

    @Test fun settingsAreClampedToSupportedRanges() {
        assertEquals(2, IslandBehavior.popupSeconds(-1))
        assertEquals(12, IslandBehavior.popupSeconds(99))
        assertEquals(240, IslandBehavior.islandWidthDp(100))
        assertEquals(380, IslandBehavior.islandWidthDp(500))
        assertEquals(0, IslandBehavior.topOffsetDp(-10))
        assertEquals(80, IslandBehavior.topOffsetDp(100))
    }

    @Test fun notificationTextIsBounded() {
        assertEquals(48, IslandBehavior.notificationTitle("x".repeat(80)).length)
        assertEquals(180, IslandBehavior.notificationBody("x".repeat(240)).length)
    }
}
