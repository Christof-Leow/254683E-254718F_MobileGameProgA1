package com.nyp.scaffoldingapp.data

// need this because i found out a design flaw
// food can be sold out or change price after it was added to the cart
fun findCartIssues(cart: List<CartItem>, latest: List<FoodItem>): Map<Int, String> {
    val issues = mutableMapOf<Int, String>()
    for (item in cart) {

        // find = search latest food list for a food that has same food id and is avaliable CURRENTLY
        // item.food.price is old price in cart and food.price is latest price
        val food = latest.find { it.id == item.food.id && it.isAvailable }
        if (food == null) {
            issues[item.food.id] = "No longer available. Remove this item or change outlet."
        } else if (moneyCents(food.price) != moneyCents(item.food.price)) {
            issues[item.food.id] = "Price changed to ${moneyText(moneyCents(food.price))} each"
        }
    }
    return issues // if empty which means its fine
}
