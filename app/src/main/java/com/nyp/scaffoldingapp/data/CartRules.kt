package com.nyp.scaffoldingapp.data

// food can be sold out or change price after it was added to the cart
fun findCartIssues(cart: List<CartItem>, latest: List<FoodItem>): Map<Int, String> {
    val issues = mutableMapOf<Int, String>()
    for (item in cart) {
        val food = latest.find { it.id == item.food.id && it.isAvailable }
        if (food == null) {
            issues[item.food.id] = "No longer available. Remove this item or change outlet."
        } else if (moneyCents(food.price) != moneyCents(item.food.price)) {
            issues[item.food.id] = "Price changed to ${moneyText(moneyCents(food.price))} each"
        }
    }
    return issues
}
