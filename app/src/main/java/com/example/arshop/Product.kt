package com.example.arshop

import android.content.Context
import org.json.JSONObject
import java.util.Locale

/** The 3D shape used to draw a product. Composite shapes are built from several simple blocks. */
enum class Shape { BOX, CYLINDER, SPHERE, TABLE, SOFA, SHELF, LAMP }

/**
 * One product of the shop catalog.
 * Sizes are stored in centimeters (like on a real product sheet) and converted to meters for AR,
 * because ARCore works in meters: 1 unit in the scene = 1 real meter.
 */
data class Product(
    val id: String,
    val name: String,
    val category: String,
    val price: Double,
    val widthCm: Int,
    val depthCm: Int,
    val heightCm: Int,
    val shape: Shape,
    /** Path of a real 3D model in assets (e.g. "models/sofa.glb"), or null to use simple blocks. */
    val model: String?,
    val description: String,
    val colors: List<Int>,
    val colorNames: List<String>
) {
    val widthM get() = widthCm / 100f
    val depthM get() = depthCm / 100f
    val heightM get() = heightCm / 100f

    val priceText get() = formatPrice(price)
    val sizeText get() = "$widthCm x $depthCm x $heightCm cm (W x D x H)"
}

fun formatPrice(value: Double): String = String.format(Locale.FRANCE, "%.2f €", value)

/** Reads the catalog from app/src/main/assets/products.json. Add a product there, no code change needed. */
object Catalog {
    fun load(context: Context): List<Product> {
        val text = context.assets.open("products.json").bufferedReader().use { it.readText() }
        val array = JSONObject(text).getJSONArray("products")
        return (0 until array.length()).map { i ->
            val o = array.getJSONObject(i)
            val colors = o.getJSONArray("colors")
            val names = o.getJSONArray("colorNames")
            Product(
                id = o.getString("id"),
                name = o.getString("name"),
                category = o.getString("category"),
                price = o.getDouble("price"),
                widthCm = o.getInt("widthCm"),
                depthCm = o.getInt("depthCm"),
                heightCm = o.getInt("heightCm"),
                shape = Shape.valueOf(o.getString("shape").uppercase(Locale.ROOT)),
                model = o.optString("model").takeIf { it.isNotBlank() },
                description = o.getString("description"),
                colors = (0 until colors.length()).map { android.graphics.Color.parseColor(colors.getString(it)) },
                colorNames = (0 until names.length()).map { names.getString(it) }
            )
        }
    }
}
