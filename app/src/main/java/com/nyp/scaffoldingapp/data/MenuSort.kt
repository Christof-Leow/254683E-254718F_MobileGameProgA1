package com.nyp.scaffoldingapp.data

enum class MenuSort(val label: String) {
    RATING("Highest rated"),
    PRICE_LOW("Lowest price"),
    PRICE_HIGH("Highest price"),
    NAME("Name A to Z"),
    NEAREST("Nearest available outlet")
}

// sort the available food first then put sold out food at the bottom
fun sortMenuFoods(foods: List<FoodItem>, sort: MenuSort): List<FoodItem> {
    val sorted = when (sort) {
        MenuSort.RATING -> foods.sortedByDescending { it.rating }
        MenuSort.PRICE_LOW -> foods.sortedBy { it.price }
        MenuSort.PRICE_HIGH -> foods.sortedByDescending { it.price }
        MenuSort.NAME -> foods.sortedBy { it.name.lowercase() }
        MenuSort.NEAREST -> foods.sortedBy { it.nearestOutletKm ?: Double.POSITIVE_INFINITY }
    }
    return sorted.filter { it.isAvailable } + sorted.filter { !it.isAvailable }
}
