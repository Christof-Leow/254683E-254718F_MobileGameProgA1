package com.nyp.scaffoldingapp.data

enum class MenuSort(val label: String) {
    RATING("Highest rated"),
    PRICE_LOW("Lowest price"),
    PRICE_HIGH("Highest price"),
    NAME("Name A to Z"),
    NEAREST("Nearest available outlet")
}

// sort the available food first then put sold out food at the bottom (from kotlin standard library)
fun sortMenuFoods(foods: List<FoodItem>, sort: MenuSort): List<FoodItem> {
    val sorted = when (sort) { // when = switch case but can return value
        MenuSort.RATING -> foods.sortedByDescending { it.rating }
        MenuSort.PRICE_LOW -> foods.sortedBy { it.price } // it = fooditem (use the price property of each food to determine its position in the sorted list)
        MenuSort.PRICE_HIGH -> foods.sortedByDescending { it.price }
        MenuSort.NAME -> foods.sortedBy { it.name.lowercase() }

        // ?: = if value on the left is null, use value on right instead (elvis operator)
        // double.positive_infinity = value larger than double
        MenuSort.NEAREST -> foods.sortedBy { it.nearestOutletKm ?: Double.POSITIVE_INFINITY }
    }

    // sold out food should appear at bottom regardless of sorting options
    return sorted.filter { it.isAvailable } + sorted.filter { !it.isAvailable }
}
