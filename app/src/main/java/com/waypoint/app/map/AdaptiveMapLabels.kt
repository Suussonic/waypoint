package com.waypoint.app

import org.json.JSONArray
import org.json.JSONObject
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.PropertyFactory.textSize
import org.maplibre.android.style.layers.PropertyFactory.textAllowOverlap
import org.maplibre.android.style.layers.SymbolLayer
import kotlin.math.max
import kotlin.math.roundToInt

/** Scale by the actual display's longest dimension in dp, with bounded, stable steps. */
internal const val DEFAULT_ADAPTIVE_NAME_STRENGTH = 30

internal fun adaptiveMapLabelScale(enabled: Boolean, widthDp: Float, heightDp: Float, strength: Int): Float {
    if (!enabled) return 1f
    val longest = max(widthDp, heightDp).takeIf { it.isFinite() && it > 0f } ?: 400f
    val screenBoost = .1f + ((longest - 400f) / 1000f).coerceIn(0f, .6f)
    return 1f + (screenBoost * strength.coerceIn(0, 100) / 100f * 100f).roundToInt() / 100f
}

/** Original zoom expressions are retained so toggling never compounds sizes. */
internal class AdaptiveMapLabels(styleJson: String) {
    private var roadAllowOverlap = false
    private val sizes = buildMap<String, Any> {
        val layers = JSONObject(styleJson).getJSONArray("layers")
        for (i in 0 until layers.length()) {
            val layer = layers.getJSONObject(i)
            if (layer.optString("type") != "symbol") continue
            val layout = layer.optJSONObject("layout") ?: continue
            if (!layout.has("text-field")) continue
            if (layer.optString("id") == "waypoint-road-labels") {
                roadAllowOverlap = layout.optBoolean("text-allow-overlap", false)
            }
            val size = layout.opt("text-size")
            when (size) {
                is Number -> put(layer.getString("id"), size.toFloat())
                is JSONArray -> {
                    require(size.optString(0) == "interpolate" && size.optJSONArray(2)?.optString(0) == "zoom") {
                        "Unsupported map label size expression in ${layer.getString("id")}"
                    }
                    require(size.length() >= 7 && (size.length() - 3) % 2 == 0)
                    put(layer.getString("id"), size.toString())
                }
                null -> continue
                else -> error("Unsupported map label size in ${layer.getString("id")}")
            }
        }
    }

    fun apply(style: Style, scale: Float) {
        sizes.forEach { (id, original) ->
            val layer = style.getLayerAs<SymbolLayer>(id) ?: return@forEach
            when (original) {
                is Float -> layer.setProperties(textSize(original * scale))
                is String -> layer.setProperties(textSize(scaledMapLabelExpression(original, scale)))
            }
            style.getLayerAs<SymbolLayer>("waypoint-road-labels")
                ?.setProperties(textAllowOverlap(if (scale > 1f) true else roadAllowOverlap))
        }
    }
}

internal fun scaledMapLabelExpression(original: String, scale: Float): Expression {
    val expression = JSONArray(original)
    if (scale != 1f) {
        for (index in 4 until expression.length() step 2) {
            expression.put(index, JSONArray().put("*").put(expression.get(index)).put(scale.toDouble()))
        }
    }
    return Expression.Converter.convert(expression.toString())
}

internal fun mapLabelSize(stops: List<Pair<Float, Float>>, scale: Float): Expression =
    Expression.interpolate(Expression.linear(), Expression.zoom(),
        *stops.map { (zoom, size) -> Expression.stop(zoom, size * scale) }.toTypedArray())
