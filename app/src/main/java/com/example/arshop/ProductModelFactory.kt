package com.example.arshop

import android.content.Context
import android.net.Uri
import android.util.Log
import com.google.ar.sceneform.math.Vector3
import com.google.ar.sceneform.rendering.Color
import com.google.ar.sceneform.rendering.Material
import com.google.ar.sceneform.rendering.MaterialFactory
import com.google.ar.sceneform.rendering.ModelRenderable
import com.google.ar.sceneform.rendering.Renderable
import com.google.ar.sceneform.rendering.ShapeFactory
import java.util.concurrent.CompletableFuture

/**
 * Builds the 3D model of a product. Two possibilities:
 *  1. Real 3D model: a .glb file from app/src/main/assets/models/ (made in Blender or downloaded).
 *  2. Simple blocks (cubes, cylinders) built from the catalog sizes.
 *
 * If the .glb file is missing or broken, we fall back to blocks, so the app never crashes.
 * Each part is placed so that the bottom of the product touches the floor (y = 0).
 */
object ProductModelFactory {

    /**
     * All parts of a model.
     * mainMaterial is used to change the color (blocks only, null for real models).
     * isRealModel = true when the .glb file was loaded.
     */
    class Model(val parts: List<Renderable>, val mainMaterial: Material?, val isRealModel: Boolean)

    private const val TAG = "ProductModelFactory"
    private const val ACCENT_COLOR = 0xFF424242.toInt() // legs, lamp pole...

    fun build(context: Context, product: Product, colorIndex: Int): CompletableFuture<Model> {
        val path = product.model ?: return buildBlocks(context, product, colorIndex)

        // glTF binary (.glb) loaded directly from the assets folder by Filament (Sceneform's 3D engine)
        return ModelRenderable.builder()
            .setSource(context, Uri.parse(path))
            .setIsFilamentGltf(true)
            .build()
            .thenApply<Model?> { renderable -> Model(listOf(renderable), null, isRealModel = true) }
            .exceptionally { error ->
                Log.w(TAG, "Could not load $path, using blocks instead", error)
                null
            }
            .thenCompose<Model> { model ->
                if (model != null) CompletableFuture.completedFuture(model)
                else buildBlocks(context, product, colorIndex)
            }
    }

    private fun buildBlocks(context: Context, product: Product, colorIndex: Int): CompletableFuture<Model> {
        val mainFuture = MaterialFactory.makeOpaqueWithColor(context, Color(product.colors[colorIndex]))
        val accentFuture = MaterialFactory.makeOpaqueWithColor(context, Color(ACCENT_COLOR))
        return mainFuture.thenCombine(accentFuture) { main, accent ->
            Model(makeParts(product, main, accent), main, isRealModel = false)
        }
    }

    private fun makeParts(p: Product, main: Material, accent: Material): List<Renderable> {
        val w = p.widthM
        val d = p.depthM
        val h = p.heightM

        fun cube(sx: Float, sy: Float, sz: Float, cx: Float, cy: Float, cz: Float, m: Material) =
            ShapeFactory.makeCube(Vector3(sx, sy, sz), Vector3(cx, cy, cz), m)

        return when (p.shape) {
            Shape.BOX -> listOf(cube(w, h, d, 0f, h / 2, 0f, main))

            Shape.CYLINDER -> listOf(ShapeFactory.makeCylinder(w / 2, h, Vector3(0f, h / 2, 0f), main))

            Shape.SPHERE -> listOf(ShapeFactory.makeSphere(h / 2, Vector3(0f, h / 2, 0f), main))

            Shape.TABLE -> {
                val top = 0.04f
                val leg = 0.05f
                val legH = h - top
                val x = w / 2 - leg / 2
                val z = d / 2 - leg / 2
                listOf(
                    cube(w, top, d, 0f, h - top / 2, 0f, main),
                    cube(leg, legH, leg, x, legH / 2, z, accent),
                    cube(leg, legH, leg, -x, legH / 2, z, accent),
                    cube(leg, legH, leg, x, legH / 2, -z, accent),
                    cube(leg, legH, leg, -x, legH / 2, -z, accent)
                )
            }

            Shape.SOFA -> {
                val seatH = h * 0.5f
                val backD = d * 0.2f
                val arm = 0.15f
                val armH = seatH + 0.15f
                listOf(
                    cube(w, seatH, d, 0f, seatH / 2, 0f, main),                               // seat
                    cube(w, h - seatH, backD, 0f, seatH + (h - seatH) / 2, -d / 2 + backD / 2, main), // back
                    cube(arm, armH, d, w / 2 - arm / 2, armH / 2, 0f, main),                  // right arm
                    cube(arm, armH, d, -w / 2 + arm / 2, armH / 2, 0f, main)                  // left arm
                )
            }

            Shape.SHELF -> {
                val t = 0.03f
                val levels = 4
                val sides = listOf(
                    cube(t, h, d, w / 2 - t / 2, h / 2, 0f, main),
                    cube(t, h, d, -w / 2 + t / 2, h / 2, 0f, main),
                    cube(w, h, 0.01f, 0f, h / 2, -d / 2 + 0.005f, accent)                     // back panel
                )
                val boards = (0 until levels).map { i ->
                    val y = t / 2 + i * (h - t) / (levels - 1)
                    cube(w, t, d, 0f, y, 0f, main)
                }
                sides + boards
            }

            Shape.LAMP -> {
                val baseH = 0.03f
                val shadeH = 0.25f
                val poleH = h - shadeH
                listOf(
                    ShapeFactory.makeCylinder(w / 2 * 0.7f, baseH, Vector3(0f, baseH / 2, 0f), accent),
                    ShapeFactory.makeCylinder(0.015f, poleH, Vector3(0f, poleH / 2, 0f), accent),
                    ShapeFactory.makeCylinder(w / 2, shadeH, Vector3(0f, h - shadeH / 2, 0f), main)
                )
            }
        }
    }
}
