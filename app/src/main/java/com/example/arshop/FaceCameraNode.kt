package com.example.arshop

import com.google.ar.sceneform.FrameTime
import com.google.ar.sceneform.Node
import com.google.ar.sceneform.math.Quaternion
import com.google.ar.sceneform.math.Vector3

/**
 * A node that always turns to face the phone camera ("billboard").
 * Used for text labels, so the user can read them from any side of the product.
 */
class FaceCameraNode : Node() {
    override fun onUpdate(frameTime: FrameTime) {
        super.onUpdate(frameTime)
        val scene = scene ?: return
        val direction = Vector3.subtract(scene.camera.worldPosition, worldPosition)
        worldRotation = Quaternion.lookRotation(direction, Vector3.up())
    }
}
