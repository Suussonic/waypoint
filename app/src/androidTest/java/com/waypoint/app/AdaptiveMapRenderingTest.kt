package com.waypoint.app

import android.graphics.Rect
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.SymbolLayer

class AdaptiveMapRenderingTest {
    private fun findMap(view: View): MapView? {
        if (view is MapView) return view
        if (view is ViewGroup) for (i in 0 until view.childCount) findMap(view.getChildAt(i))?.let { return it }
        return null
    }

    @Test fun labelSizesUpdateAndRestoreWithoutReloadingTheStyle() {
        val inst = InstrumentationRegistry.getInstrumentation()
        val state = mutableStateOf(NavState(world = World.NIGHT_CITY))
        var map: MapLibreMap? = null
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                (activity.application as WaypointApplication).navigation.setVisible(false)
                activity.setContent { WorldMap(state.value, {}, {}, Modifier.fillMaxSize()) }
            }
            SystemClock.sleep(4000)
            scenario.onActivity { activity -> findMap(activity.window.decorView)!!.getMapAsync { map = it } }
            var before: String? = null
            repeat(40) {
                if (before == null) {
                    inst.runOnMainSync {
                        before = map?.style?.getLayerAs<SymbolLayer>("waypoint-road-labels")?.textSize?.expression?.toString()
                    }
                    if (before == null) SystemClock.sleep(250)
                }
            }
            assertNotNull("Road label expression", before)
            inst.runOnMainSync { state.value = state.value.copy(adaptiveNameSize = true) }
            SystemClock.sleep(1000)
            var enlarged: String? = null
            inst.runOnMainSync { enlarged = map?.style?.getLayerAs<SymbolLayer>("waypoint-road-labels")?.textSize?.expression?.toString() }
            assertNotEquals("Enabled size should change", before, enlarged)
            inst.runOnMainSync {
                assertEquals(true, map!!.style!!.getLayerAs<SymbolLayer>("waypoint-road-labels")!!.textAllowOverlap.value)
                state.value = state.value.copy(adaptiveNameStrength = 100)
            }
            SystemClock.sleep(1000)
            inst.runOnMainSync {
                assertNotEquals(enlarged, map!!.style!!.getLayerAs<SymbolLayer>("waypoint-road-labels")!!.textSize.expression.toString())
            }
            inst.runOnMainSync { state.value = state.value.copy(adaptiveNameSize = false) }
            SystemClock.sleep(1000)
            var restored: String? = null
            inst.runOnMainSync { restored = map?.style?.getLayerAs<SymbolLayer>("waypoint-road-labels")?.textSize?.expression?.toString() }
            assertEquals("Original size should be restored", before, restored)
            inst.runOnMainSync {
                assertEquals(false, map!!.style!!.getLayerAs<SymbolLayer>("waypoint-road-labels")!!.textAllowOverlap.value)
            }
        }
    }

    @Test fun projectedMapUpdatesLabelsAndUsesWiderNightCityRoute() {
        val inst = InstrumentationRegistry.getInstrumentation()
        var view: WaypointCarLiveMap? = null
        var map: MapLibreMap? = null
        val camera = CameraPosition.Builder().target(LatLng(51.5, -.12)).zoom(16.0).build()
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            try {
                scenario.onActivity { activity ->
                    (activity.application as WaypointApplication).navigation.setVisible(false)
                    val carView = WaypointCarLiveMap(activity, WaypointCarOverlay(activity))
                    view = carView
                    activity.setContentView(carView)
                    carView.start()
                    carView.update(NavState(world = World.NIGHT_CITY), camera, Rect(0, 0, 800, 480), false, true)
                    findMap(carView)!!.getMapAsync { map = it }
                }
                var before: String? = null
                repeat(60) {
                    if (before == null) {
                        inst.runOnMainSync {
                            before = map?.style?.getLayerAs<SymbolLayer>("waypoint-road-labels")?.textSize?.expression?.toString()
                        }
                        if (before == null) SystemClock.sleep(250)
                    }
                }
                assertNotNull("Projected road labels", before)
                inst.runOnMainSync {
                    val width = map!!.style!!.getLayerAs<LineLayer>("car-route-line")!!.lineWidth.expression
                    assertNotNull("Night City route width should vary with zoom", width)
                    assertTrue(width.toString().contains("zoom"))
                    view!!.update(NavState(world = World.NIGHT_CITY, adaptiveNameSize = true),
                        camera, Rect(0, 0, 800, 480), false, true)
                }
                SystemClock.sleep(300)
                inst.runOnMainSync {
                    val after = map!!.style!!.getLayerAs<SymbolLayer>("waypoint-road-labels")!!.textSize.expression.toString()
                    assertNotEquals("Projected labels should enlarge", before, after)
                    assertEquals(true, map!!.style!!.getLayerAs<SymbolLayer>("waypoint-road-labels")!!.textAllowOverlap.value)
                    view!!.update(NavState(world = World.NIGHT_CITY), camera, Rect(0, 0, 800, 480), false, true)
                    assertEquals(before, map!!.style!!.getLayerAs<SymbolLayer>("waypoint-road-labels")!!.textSize.expression.toString())
                    assertEquals(false, map!!.style!!.getLayerAs<SymbolLayer>("waypoint-road-labels")!!.textAllowOverlap.value)
                }
            } finally {
                scenario.onActivity { view?.destroy() }
            }
        }
    }
}
