package com.nyp.scaffoldingapp.data

import androidx.annotation.DrawableRes
import com.nyp.scaffoldingapp.R

// some parts of this file are not "sample" anymore

// combine apifood, api category and api menu item from apimodels.kt (the relevant info for ui)
data class FoodItem(
    val id: Int,
    val name: String,
    val category: String,
    val price: Double,
    val rating: Double,
    val prepMins: Int,
    val isHalal: Boolean,
    val description: String,
    @DrawableRes val imageRes: Int, // @drawableres = integer is supposed to reference a drawable resource (just to check mistakes) (imageres is falback)
    val imageUrl: String = "",
    val isStartingPrice: Boolean = false, // for when it doesnt know the price yet (no outlet selected, so goes lowest price)
    val isAvailable: Boolean = true, // default value (constructor)
    val availableOutletCount: Int = 1,
    val isSpicy: Boolean = false,
    val allergens: List<String> = emptyList(), // create empty list (read only) by default (NO NULL!!!!!)
    val nearestOutletKm: Double? = null
)

// data class for one restaurant outlet (ui)
data class Restaurant(
    val id: Int,
    val name: String,
    val address: String,
    val distanceKm: Double?, // actually calculate it this time (also null if no location because 0.0km is false info)
    val hours: String, // from opening time and closingtime
    val promoTag: String,
    val imageUrl: String = "",
    val isOpen: Boolean = true,
    val deliveryFee: Double = 0.0, // cents to dollars
    val deliveryRadiusKm: Double = 0.0,
    val foodPrice: Double? = null,

    // if change outlet and have similar valid food
    val compatibleSubtotal: Double? = null, // new price for updated outlet
    val removedCount: Int = 0 // count of food that is removed when changing new outlet

)

// data class for one item inside the cart (class may be replaced cause we use .copy for quantity)
data class CartItem(
    val food: FoodItem,
    val quantity: Int // related to user cart (not food) (compose will detect the change)
)

// enum for pickup or delivery choice (if i use string, may have accidental mistakes)
enum class OrderMode(val label: String) {
    DELIVERY("Delivery"),
    PICKUP("Takeaway")
}

// about completed order so that user can view it in their order history
// structured like this (order > items > cartitem > fooditem) (has-a relationship)
data class Order(
    val id: Int,
    val restaurantName: String, // outlet that received the order
    val itemCount: Int,
    val total: Double, // amount paid
    val mode: OrderMode = OrderMode.PICKUP,
    val items: List<CartItem> = emptyList(),
    val placedAt: Long = System.currentTimeMillis(), // return current system time in miliseconds (1 jan 1970 utc) (long because number too big)
    val deliveryFee: Double = 0.0, // plus 0 for takeaway
    val discount: Double = 0.0,
    val paymentMethod: String = "",
    val address: String = ""
)

// data class for one faq row
data class FaqItem(
    val id: Int,
    val question: String,
    val answer: String
)

// no longer used but previews still use for testing
object SampleData { // singleton
    val foods = listOf( // listof = read only list
        // swap ic launcher foreground with your food drawables once added
        FoodItem(1, "Nasi Lemak", "Malay", 4.00, 4.7, 12, true, "Coconut rice with crispy ikan bilis, egg, peanuts, and sambal chilli.", R.drawable.food_nasi_lemak),
        FoodItem(2, "Wonton", "Chinese", 5.60, 4.5, 10, false, "Crispy fried dumplings served with sweet chilli dipping sauce.", R.drawable.ic_launcher_foreground),
        FoodItem(3, "Laksa", "Local", 7.50, 4.8, 15, true, "Rich spicy coconut curry noodle soup topped with prawns and egg.", R.drawable.ic_launcher_foreground),
        FoodItem(4, "Chicken Rice", "Chinese", 5.00, 4.9, 10, true, "Poached chicken over fragrant garlic ginger rice with chilli sauce.", R.drawable.ic_launcher_foreground),
        FoodItem(5, "Bak Kut Teh", "Chinese", 6.20, 4.6, 18, false, "Traditional peppery herbal soup simmered until tender.", R.drawable.ic_launcher_foreground)
    )

    val restaurants = listOf(
        Restaurant(1, "Dash & Dine @ AMK St 44", "2 Ang Mo Kio Dr, Singapore 567720", 0.4, "8am - 10pm", "LUNCH HOUR 30% OFF"),
        Restaurant(2, "Malay Cuisine @ AMK Hub", "53 Ang Mo Kio Ave 3, Singapore 569933", 0.9, "9am - 10pm", "15% OFF AniqCoupon"),
        Restaurant(3, "Central Expw Express Stall", "10 Ang Mo Kio St 65, Singapore 569059", 1.5, "7am - 9pm", "FREE PICKUP")
    )

    val faqs = listOf(
        FaqItem(1, "How do I place an order?", "Browse the Menu, select an outlet and order method, then add food to your cart."),
        FaqItem(2, "Can I switch between Delivery and Pickup?", "Yes, open outlet selection from Home or Menu and choose Delivery or Takeaway."),
        FaqItem(3, "Where can I see my past orders?", "Open Order history in Profile after confirming payment.")
    )
}