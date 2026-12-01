package com.nyp.scaffoldingapp.data

import java.time.LocalTime
import java.time.ZoneId

// use singapore time even if the phone uses another time zone
fun isOutletOpen(outlet: ApiRestaurant, now: LocalTime = LocalTime.now(ZoneId.of("Asia/Singapore"))): Boolean {
    return try {
        val start = LocalTime.parse(outlet.openingTime)
        val end = LocalTime.parse(outlet.closingTime)
        // closing time can be after midnight
        if (start == end) true
        else if (start < end) now >= start && now < end
        else now >= start || now < end
    } catch (e: java.time.format.DateTimeParseException) {
        false
    }
}

data class UserCoordinates(val latitude: Double, val longitude: Double, val approximate: Boolean)

data class CartChange(val original: List<CartItem>, val updated: List<CartItem>, val oldFee: Double, val newFee: Double) {
    val removed = original.filter { old -> updated.none { it.food.id == old.food.id } }
    val oldSubtotal = original.sumOf { it.food.price * it.quantity }
    val newSubtotal = updated.sumOf { it.food.price * it.quantity }
}

enum class OutletSort(val label: String) {
    NAME("Name A to Z"), NEAREST("Nearest"), FURTHEST("Furthest"), PRICE("Lowest food price"), TOTAL("Lowest estimated total")
}

fun sortOutlets(outlets: List<Restaurant>, sort: OutletSort): List<Restaurant> {
    val sorted = when (sort) {
        OutletSort.NAME -> outlets.sortedBy { it.name.lowercase() }
        OutletSort.NEAREST -> outlets.sortedBy { it.distanceKm ?: Double.POSITIVE_INFINITY }
        OutletSort.FURTHEST -> outlets.sortedByDescending { it.distanceKm ?: -1.0 }
        OutletSort.PRICE -> outlets.sortedBy { it.foodPrice ?: it.compatibleSubtotal ?: Double.POSITIVE_INFINITY }
        OutletSort.TOTAL -> outlets.sortedBy { (it.foodPrice ?: it.compatibleSubtotal ?: Double.POSITIVE_INFINITY) + it.deliveryFee }
    }
    return sorted.filter { it.isOpen } + sorted.filter { !it.isOpen }
}
