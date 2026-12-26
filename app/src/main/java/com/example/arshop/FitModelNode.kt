package com.example.arshop

import com.google.ar.sceneform.FrameTime
import com.google.ar.sceneform.Node
import com.google.ar.sceneform.collision.Box
import com.google.ar.sceneform.math.Vector3
import kotlin.math.max

/**
 * Holds a real 3D model (.glb) and resizes it to the REAL size written in the catalog.
 *
 * Why? A model downloaded from the internet or made in Blender can be in any unit
 * (1 unit = 1 m, 1 cm, 1 inch...). We read its bounding box (the smallest box around it),
 * then compute a scale factor so its footprint matches the catalog size:
 *
 *     scale = biggest real side (m) / biggest model side (model units)
 *
 * We also move it so that it is centered on the anchor and its bottom touches the floor.
 * The bounding box is only known once the model is attached to the scene, so we check each frame
 * until it is available, then do the fit once.
 */
class FitModelNode(
    private val product: Product,
    private val onFitted: (realHeightM: Float) -> Unit
) : Node() {

    private var fitted = false

    override fun onUpdate(frameTime: FrameTime) {
        super.onUpdate(frameTime)
        if (fitted) return
        val box = renderable?.collisionShape as? Box ?: return

        val size = box.size
        val center = box.center
        val modelFootprint = max(size.x, size.z)
        if (modelFootprint <= 0f) return

        val scale = max(product.widthM, product.depthM) / modelFootprint
        localScale = Vector3(scale, scale, scale)
        localPosition = Vector3(
            -center.x * scale,
            -(center.y - size.y / 2f) * scale,   // bottom of the model on the floor
            -center.z * scale
        )
        fitted = true
        onFitted(size.y * scale)
    }
}
