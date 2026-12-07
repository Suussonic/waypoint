package com.waypoint.app

import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.json.JSONArray
import org.junit.Test

class AdaptiveMapStylesTest {
    @Test fun everyBundledStyleHasSupportedLabelSizes() {
        val assets = InstrumentationRegistry.getInstrumentation().targetContext.assets
        val styles = assets.list("styles").orEmpty().filter { it.endsWith(".json") }
        assertTrue("No map styles found", styles.isNotEmpty())
        styles.forEach { name ->
            val json = assets.open("styles/$name").bufferedReader().use { it.readText() }
            AdaptiveMapLabels(json)
        }
    }

    @Test fun scalingPreservesZoomAndDataDependentStops() {
            val original = """["interpolate",["linear"],["zoom"],8,["match",["get","class"],"city",15,10],18,12]"""
            val scaled = JSONArray(scaledMapLabelExpression(original, 1.5f).toString())
            assertEquals("interpolate", scaled.getString(0))
            assertEquals("zoom", scaled.getJSONArray(2).getString(0))
            assertEquals(8, scaled.getInt(3))
            assertEquals("*", scaled.getJSONArray(4).getString(0))
            assertEquals("match", scaled.getJSONArray(4).getJSONArray(1).getString(0))
            assertEquals(1.5, scaled.getJSONArray(4).getDouble(2), 0.001)
            val restored = JSONArray(scaledMapLabelExpression(original, 1f).toString())
            assertEquals("match", restored.getJSONArray(4).getString(0))
            assertEquals(12, restored.getInt(6))
    }
}
