package com.waypoint.app

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AdaptiveMapStylesTest {
    @Test fun everyBundledStyleHasSupportedLabelSizes() {
        val stylesDirectory=File("src/main/assets/styles")
        val styles=stylesDirectory.listFiles().orEmpty().filter { it.extension=="json" }
        assertTrue("No map styles found in ${stylesDirectory.absolutePath}",styles.isNotEmpty())
        styles.forEach { file ->
            val labels=AdaptiveMapLabels(file.readText())
            assertTrue("${file.name} has unsupported text-size expressions: ${labels.unsupportedLayerIds}",
                labels.unsupportedLayerIds.isEmpty())
        }
    }
}
