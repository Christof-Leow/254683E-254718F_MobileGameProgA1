package com.nyp.scaffoldingapp.data

// use android time
import java.time.LocalTime // from java standard library
import java.time.ZoneId

// checks whether an outlet is currently open
// use singapore time even if the phone uses another time zone
fun isOutletOpen(outlet: ApiRestaurant, now: LocalTime = LocalTime.now(ZoneId.of("Asia/Singapore"))): Boolean { // my phone time zone was at US so i need this
    return try {
        val start = LocalTime.parse(outlet.openingTime)
        val end = LocalTime.parse(outlet.closingTime)
        // closing time can be after midnight
        if (start == end) true // for the 24/7 outlets
        else if (start < end) now >= start && now < end
        else now >= start || now < end // for weird timings like (18:00 to 03:00)
    } catch (e: java.time.format.DateTimeParseException) { // if invalid time somehow
        false
    }
}

data class UserCoordinates(val latitude: Double, val longitude: Double, val approximate: Boolean)

// for when changing outlets cause certain food to be removed from the cart or have differnet price
data class CartChange(val original: List<CartItem>, val updated: List<CartItem>, val oldFee: Double, val newFee: Double) {
    // old = item from og cart, it = cart from updated cart
    val removed = original.filter { old -> updated.none { it.food.id == old.food.id } } // none() = return true if not a single item match the condition
    val oldSubtotal = original.sumOf { it.food.price * it.quantity }
    val newSubtotal = updated.sumOf { it.food.price * it.quantity }
}

enum class OutletSort(val label: String) {
    NAME("Name A to Z"), NEAREST("Nearest"), FURTHEST("Furthest"), PRICE("Lowest food price"), TOTAL("Lowest estimated total")
}

fun sortOutlets(outlets: List<Restaurant>, sort: OutletSort): List<Restaurant> {
    val sorted = when (sort) {
        // ?: = if value on the left is null, use value on right instead (elvis operator)
        // double.positive_infinity = value larger than double
        // might have 2 different prices (selecting outlet or changing outlet)
        OutletSort.NAME -> outlets.sortedBy { it.name.lowercase() }
        OutletSort.NEAREST -> outlets.sortedBy { it.distanceKm ?: Double.POSITIVE_INFINITY }
        OutletSort.FURTHEST -> outlets.sortedByDescending { it.distanceKm ?: -1.0 } // -1.0 because positive infinity dont work (so just put unknown distance last)
        OutletSort.PRICE -> outlets.sortedBy { it.foodPrice ?: it.compatibleSubtotal ?: Double.POSITIVE_INFINITY }
        OutletSort.TOTAL -> outlets.sortedBy { (it.foodPrice ?: it.compatibleSubtotal ?: Double.POSITIVE_INFINITY) + it.deliveryFee } // includes delivery fee
    }
    return sorted.filter { it.isOpen } + sorted.filter { !it.isOpen } // move closed outlets to bottom
}
