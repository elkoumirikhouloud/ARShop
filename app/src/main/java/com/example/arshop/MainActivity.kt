package com.example.arshop

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.ar.core.HitResult
import com.google.ar.core.Plane
import com.google.ar.core.TrackingState
import com.google.ar.sceneform.AnchorNode
import com.google.ar.sceneform.Node
import com.google.ar.sceneform.math.Vector3
import com.google.ar.sceneform.rendering.Color
import com.google.ar.sceneform.rendering.Material
import com.google.ar.sceneform.rendering.MaterialFactory
import com.google.ar.sceneform.rendering.ViewRenderable
import com.google.ar.sceneform.ux.ArFragment
import com.google.ar.sceneform.ux.TransformableNode

/**
 * AR Shop - "try furniture at home before you buy it".
 *
 * AR concepts used (for the report):
 *  - Markerless tracking: ARCore finds the floor and tables with the camera + motion sensors.
 *  - Superimposition: real-size 3D products and labels are drawn over the live camera image.
 *
 * Main features:
 *  1. Catalog of 15 products loaded from assets/products.json, filtered by category
 *  2. Real 3D models (.glb, Kenney Furniture Kit) shown at real size (no scaling allowed -> honest preview)
 *  3. Tap a placed product -> info card: change color, add to cart, delete
 *  4. Shopping cart with total price
 *  5. Measure mode: tap 2 points on the floor to measure a distance
 */
class MainActivity : AppCompatActivity() {

    private companion object {
        const val ALL = "All"
    }

    /** A product placed in the room, with everything needed to edit it later. */
    private class PlacedProduct(
        val product: Product,
        val anchorNode: AnchorNode,
        val model: TransformableNode,
        val material: Material?,       // null for real 3D models (they keep their own colors)
        var colorIndex: Int
    ) {
        val isRealModel get() = material == null
        val colorName get() = if (isRealModel) "Original" else product.colorNames[colorIndex]
    }

    private lateinit var arFragment: ArFragment
    private lateinit var hint: TextView
    private lateinit var infoCard: View
    private lateinit var infoTitle: TextView
    private lateinit var infoDetails: TextView
    private lateinit var cartButton: Button
    private lateinit var measureButton: Button
    private var measureTool: MeasureTool? = null   // created once the AR view exists
    private var arViewReady = false

    private var catalog: List<Product> = emptyList()
    private val catalogButtons = mutableMapOf<String, Button>()
    private val categoryButtons = mutableMapOf<String, Button>()
    private var selectedProduct: Product? = null
    private val placed = mutableListOf<PlacedProduct>()
    private var current: PlacedProduct? = null   // product shown in the info card
    private val cart = Cart()
    private var measureMode = false
    private var floorFound = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        arFragment = supportFragmentManager.findFragmentById(R.id.ar_fragment) as ArFragment
        hint = findViewById(R.id.hint)
        infoCard = findViewById(R.id.info_card)
        infoTitle = findViewById(R.id.info_title)
        infoDetails = findViewById(R.id.info_details)
        cartButton = findViewById(R.id.btn_cart)
        measureButton = findViewById(R.id.btn_measure)

        catalog = Catalog.load(this)
        buildCategoryBar()

        measureButton.setOnClickListener { toggleMeasureMode() }
        cartButton.setOnClickListener { showCart() }
        findViewById<Button>(R.id.btn_clear).setOnClickListener { clearAll() }

        findViewById<Button>(R.id.btn_color).setOnClickListener { current?.let { nextColor(it) } }
        findViewById<Button>(R.id.btn_add_cart).setOnClickListener { current?.let { addToCart(it) } }
        findViewById<Button>(R.id.btn_delete).setOnClickListener { current?.let { delete(it) } }
        findViewById<Button>(R.id.btn_close).setOnClickListener { hideInfo() }

        // Tap on a detected surface: measure, or place the selected product
        arFragment.setOnTapArPlaneListener { hitResult, _, _ ->
            when {
                measureMode -> measureTool?.let { hint.text = it.onTap(hitResult) }
                selectedProduct == null -> toast("Pick a product in the bar below first")
                else -> placeProduct(hitResult, selectedProduct!!)
            }
        }

        // The AR view (ArSceneView) is created by the fragment LATER than this onCreate.
        // Using arFragment.arSceneView here would crash (null). So we wait until the
        // fragment's view exists, then set up everything that needs the 3D scene.
        arFragment.viewLifecycleOwnerLiveData.observe(this) { owner ->
            if (owner != null && !arViewReady && arFragment.arSceneView != null) {
                arViewReady = true
                onArViewReady()
            }
        }
    }

    /** Called once, when the AR camera view and its 3D scene exist. */
    private fun onArViewReady() {
        val sceneView = arFragment.arSceneView
        measureTool = MeasureTool(this, sceneView.scene)

        // Every frame: check if ARCore has found a surface yet (only to update the hint once)
        sceneView.scene.addOnUpdateListener {
            if (!floorFound) {
                val session = sceneView.session ?: return@addOnUpdateListener
                floorFound = session.getAllTrackables(Plane::class.java)
                    .any { it.trackingState == TrackingState.TRACKING }
                if (floorFound) hint.text = "Surface found! Pick a product, then tap the floor"
            }
        }
    }

    // ---------- Category bar + catalog bar ----------

    /** One button "All" + one per category (taken from products.json, in order of appearance). */
    private fun buildCategoryBar() {
        val bar = findViewById<LinearLayout>(R.id.category_bar)
        val categories = listOf(ALL) + catalog.map { it.category }.distinct()
        categories.forEach { category ->
            val button = Button(this).apply {
                text = category
                isAllCaps = false
                textSize = 12f
                setOnClickListener { showCategory(category) }
            }
            bar.addView(button)
            categoryButtons[category] = button
        }
        showCategory(ALL)
    }

    /** Rebuilds the product bar with only the products of this category. */
    private fun showCategory(category: String) {
        categoryButtons.forEach { (name, button) ->
            val color = if (name == category) 0xFF90CAF9.toInt() else 0xFFE0E0E0.toInt()
            button.backgroundTintList = ColorStateList.valueOf(color)
        }
        val bar = findViewById<LinearLayout>(R.id.catalog_bar)
        bar.removeAllViews()
        catalogButtons.clear()
        catalog.filter { category == ALL || it.category == category }.forEach { product ->
            val button = Button(this).apply {
                text = "${product.name}\n${product.priceText}"
                isAllCaps = false
                setOnClickListener { selectProduct(product) }
            }
            bar.addView(button)
            catalogButtons[product.id] = button
        }
        selectedProduct?.let { highlightSelected(it) }
    }

    private fun selectProduct(product: Product) {
        if (measureMode) toggleMeasureMode()
        selectedProduct = product
        highlightSelected(product)
        hint.text = "${product.name} (${product.sizeText}) - tap the floor to place it"
    }

    private fun highlightSelected(product: Product) {
        catalogButtons.forEach { (id, button) ->
            val color = if (id == product.id) 0xFF4CAF50.toInt() else 0xFFE0E0E0.toInt()
            button.backgroundTintList = ColorStateList.valueOf(color)
        }
    }

    // ---------- Place a product ----------

    private fun placeProduct(hitResult: HitResult, product: Product) {
        val anchorNode = AnchorNode(hitResult.createAnchor())
        anchorNode.setParent(arFragment.arSceneView.scene)

        ProductModelFactory.build(this, product, colorIndex = 0)
            .thenAccept { built ->
                // Move + rotate with fingers. Scaling is OFF: the product must stay at its real size.
                val model = TransformableNode(arFragment.transformationSystem)
                model.scaleController.isEnabled = false
                model.setParent(anchorNode)

                val item = PlacedProduct(product, anchorNode, model, built.mainMaterial, 0)
                val onTap = Node.OnTapListener { _, _ -> model.select(); showInfo(item) }

                if (built.isRealModel) {
                    // Real .glb model: resized to its real catalog size, label added once we know its height
                    val holder = FitModelNode(product) { realHeight -> addLabel(model, product, realHeight) }
                    holder.renderable = built.parts.first()
                    holder.setParent(model)
                    holder.setOnTapListener(onTap)
                } else {
                    // Simple blocks, already built at real size
                    built.parts.forEach { renderable ->
                        val part = Node()
                        part.renderable = renderable
                        part.setParent(model)
                        part.setOnTapListener(onTap)
                    }
                    addLabel(model, product, product.heightM)
                }
                model.setOnTapListener(onTap)

                placed.add(item)
                model.select()
                showInfo(item)
            }
            .exceptionally {
                anchorNode.setParent(null)
                toast("Could not create the 3D model")
                null
            }
    }

    /** Floating label above the product: name + price, always facing the user. */
    private fun addLabel(parent: Node, product: Product, heightM: Float) {
        ViewRenderable.builder().setView(this, R.layout.label).build().thenAccept { r ->
            r.isShadowCaster = false
            r.view.findViewById<TextView>(R.id.label_text).text = "${product.name}\n${product.priceText}"
            val label = FaceCameraNode()
            label.renderable = r
            label.setParent(parent)
            label.localPosition = Vector3(0f, heightM + 0.15f, 0f)
        }
    }

    // ---------- Info card actions ----------

    private fun showInfo(item: PlacedProduct) {
        current = item
        val p = item.product
        infoTitle.text = "${p.name} - ${p.priceText}"
        infoDetails.text = "${p.category} | ${p.sizeText}\n" +
            "Color: ${item.colorName}" + (if (item.isRealModel) " (real 3D model)" else "") +
            "\n${p.description}"
        infoCard.visibility = View.VISIBLE
    }

    private fun hideInfo() {
        current = null
        infoCard.visibility = View.GONE
    }

    private fun nextColor(item: PlacedProduct) {
        val material = item.material
        if (material == null) {
            toast("Real 3D model: it keeps its original colors")
            return
        }
        item.colorIndex = (item.colorIndex + 1) % item.product.colors.size
        material.setFloat3(MaterialFactory.MATERIAL_COLOR, Color(item.product.colors[item.colorIndex]))
        showInfo(item)
    }

    private fun addToCart(item: PlacedProduct) {
        cart.add(item.product, item.colorName)
        updateCartButton()
        toast("${item.product.name} added to cart")
    }

    private fun delete(item: PlacedProduct) {
        item.anchorNode.anchor?.detach()
        item.anchorNode.setParent(null)
        placed.remove(item)
        hideInfo()
    }

    // ---------- Cart ----------

    private fun updateCartButton() {
        cartButton.text = "Cart (${cart.count})"
    }

    private fun showCart() {
        val message = if (cart.count == 0) "Your cart is empty."
        else cart.lines().joinToString("\n") + "\n\nTotal: ${formatPrice(cart.total)}"

        AlertDialog.Builder(this)
            .setTitle("Shopping cart")
            .setMessage(message)
            .setPositiveButton("OK", null)
            .setNegativeButton("Empty cart") { _, _ -> cart.clear(); updateCartButton() }
            .show()
    }

    // ---------- Measure mode ----------

    private fun toggleMeasureMode() {
        measureMode = !measureMode
        measureButton.text = if (measureMode) "Measure: ON" else "Measure: OFF"
        if (measureMode) {
            hideInfo()
            hint.text = "Measure mode: tap point A on the floor"
        } else {
            measureTool?.clear()
            hint.text = "Pick a product, then tap the floor"
        }
    }

    // ---------- Clear ----------

    private fun clearAll() {
        placed.forEach {
            it.anchorNode.anchor?.detach()
            it.anchorNode.setParent(null)
        }
        placed.clear()
        measureTool?.clear()
        hideInfo()
        hint.text = "Pick a product, then tap the floor"
    }

    private fun toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
}
