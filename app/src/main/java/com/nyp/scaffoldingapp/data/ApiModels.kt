package com.nyp.scaffoldingapp.data

// all here contains the data classes that represent the information receive from the API

data class ApiCategory(
    val id: Int, // used val instead of var cause cannot be reassigned after initialization
    val name: String,
    val sortOrder: Int,
    val isActive: Boolean
)

// general info about each food (no price because apimenuitem cover that)
data class ApiFood(
    val id: Int,
    val categoryId: Int, // in id instead of name so if name change, its still valid
    val name: String,
    val description: String,
    val imageUrl: String,
    val isHalal: Boolean,
    val isSpicy: Boolean,
    val allergens: List<String>, // can have multiple so in a list string
    val rating: Double,
    val isActive: Boolean
)

// info about each restaurant outlet
data class ApiRestaurant(
    val id: Int,
    val name: String,
    val address: String,
    val postalCode: String,
    val latitude: Double,
    val longitude: Double,
    val imageUrl: String,
    val openingTime: String,
    val closingTime: String,
    val supportsPickup: Boolean,
    val supportsDelivery: Boolean,
    val deliveryFeeCents: Int, // in cents so can convert easily (else have floating point precision problems)
    val deliveryRadiusKm: Double,
    val isActive: Boolean
)

// food to a specific restaurant
data class ApiMenuItem( // how much does it cost at the outlet and is it avaliable
    val id: Int,
    val restaurantId: Int,
    val foodId: Int, // which food is being sold
    val pickupPriceCents: Int,
    val deliveryPriceCents: Int?, // ? = can be null (might not have delivery prices)
    val prepMins: Int,
    val isAvailable: Boolean
)

// store rules of coupon (calculation and checking in couponrules.kt)
data class ApiCoupon(
    val code: String, // coupon code
    val discountType: String, // percentage or fixed
    val discountValue: Int,
    val minimumSpendCents: Int,
    val maximumDiscountCents: Int?,

    // restrict
    val categoryId: Int?,
    val foodId: Int?,
    val restaurantId: Int?,
    val orderType: String
)

// promotional banners
data class ApiPromotion(
    val id: Int,
    val title: String,
    val description: String,
    val imageUrl: String,
    val startDate: String,
    val endDate: String,
    val isActive: Boolean,
    val showOnHome: Boolean,
    val coupon: ApiCoupon? // object, might not be used
)