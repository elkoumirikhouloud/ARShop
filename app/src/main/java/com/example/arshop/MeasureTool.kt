package com.example.arshop

import android.content.Context
import android.widget.TextView
import com.google.ar.core.HitResult
import com.google.ar.sceneform.Node
import com.google.ar.sceneform.Scene
import com.google.ar.sceneform.math.Quaternion
import com.google.ar.sceneform.math.Vector3
import com.google.ar.sceneform.rendering.Color
import com.google.ar.sceneform.rendering.MaterialFactory
import com.google.ar.sceneform.rendering.ShapeFactory
import com.google.ar.sceneform.rendering.ViewRenderable
import java.util.Locale

/**
 * AR tape measure: tap point A, tap point B, the app draws a line and shows the distance.
 * Useful in a shop app to check "will this sofa fit between my wall and my door?".
 *
 * The distance is computed from the 3D positions ARCore gives us (in meters):
 *   d = sqrt((xB-xA)^2 + (yB-yA)^2 + (zB-zA)^2)
 */
class MeasureTool(private val context: Context, private val scene: Scene) {

    private var firstPoint: Vector3? = null
    private val nodes = mutableListOf<Node>()

    /** Returns a short message for the hint bar. */
    fun onTap(hit: HitResult): String {
        val pose = hit.hitPose
        val point = Vector3(pose.tx(), pose.ty(), pose.tz())
        val start = firstPoint

        return if (start == null) {
            clear()                      // a new measure replaces the previous one
            addDot(point)
            firstPoint = point
            "Point A set - tap point B"
        } else {
            addDot(point)
            val distance = Vector3.subtract(point, start).length()
            addLine(start, point)
            addLabel(start, point, distance)
            firstPoint = null
            "Distance: ${format(distance)} - tap again for a new measure"
        }
    }

    fun clear() {
        nodes.forEach { it.setParent(null) }
        nodes.clear()
        firstPoint = null
    }

    private fun addDot(position: Vector3) {
        MaterialFactory.makeOpaqueWithColor(context, Color(0xFFFFEB3B.toInt())).thenAccept { m ->
            val node = Node()
            node.renderable = ShapeFactory.makeSphere(0.012f, Vector3.zero(), m)
            node.setParent(scene)
            node.worldPosition = position
            nodes.add(node)
        }
    }

    private fun addLine(a: Vector3, b: Vector3) {
        val diff = Vector3.subtract(b, a)
        MaterialFactory.makeOpaqueWithColor(context, Color(0xFFFFEB3B.toInt())).thenAccept { m ->
            val node = Node()
            // a thin box as long as the distance, then rotated to point from A to B
            node.renderable = ShapeFactory.makeCube(Vector3(0.006f, 0.006f, diff.length()), Vector3.zero(), m)
            node.setParent(scene)
            node.worldPosition = Vector3.add(a, b).scaled(0.5f)
            node.worldRotation = Quaternion.lookRotation(diff.normalized(), Vector3.up())
            nodes.add(node)
        }
    }

    private fun addLabel(a: Vector3, b: Vector3, distance: Float) {
        ViewRenderable.builder().setView(context, R.layout.label).build().thenAccept { r ->
            r.isShadowCaster = false
            r.view.findViewById<TextView>(R.id.label_text).text = format(distance)
            val node = FaceCameraNode()
            node.renderable = r
            node.setParent(scene)
            node.worldPosition = Vector3.add(Vector3.add(a, b).scaled(0.5f), Vector3(0f, 0.08f, 0f))
            nodes.add(node)
        }
    }

    private fun format(meters: Float): String =
        if (meters < 1f) String.format(Locale.FRANCE, "%.0f cm", meters * 100)
        else String.format(Locale.FRANCE, "%.2f m", meters)
}
