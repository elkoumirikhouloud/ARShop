package com.example.arshop

/** A very simple shopping cart kept in memory. */
class Cart {
    private val items = mutableListOf<Pair<Product, String>>() // product + chosen color name

    val count: Int get() = items.size
    val total: Double get() = items.sumOf { it.first.price }

    fun add(product: Product, colorName: String) {
        items.add(product to colorName)
    }

    fun clear() {
        items.clear()
    }

    /** One line per (product, color) with its quantity, e.g. "2 x Nordic Sofa (Brown) - 798,00 €". */
    fun lines(): List<String> =
        items.groupingBy { it }.eachCount().map { (item, qty) ->
            val (product, color) = item
            "$qty x ${product.name} ($color) - ${formatPrice(product.price * qty)}"
        }
}
