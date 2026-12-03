package com.nyp.scaffoldingapp.viewmodel

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nyp.scaffoldingapp.R
import com.nyp.scaffoldingapp.data.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.net.SocketTimeoutException

sealed interface UiState {
    object Loading : UiState // store nothing
    data class Ready(val data: DashData) : UiState // need all downloaded data
    data class Failed(val message: String) : UiState // need error message
}

// stores all the data from the api
data class DashData(
    val categories: List<ApiCategory>,
    val foods: List<ApiFood>,
    val restaurants: List<ApiRestaurant>,
    val menuItems: List<ApiMenuItem>,
    val promotions: List<ApiPromotion>
)

class DashViewModel : ViewModel() { // inherit from viewmodel class

    // mutablestateflow = variable that holds a value
    // and other parts of app observe changes to that value
    private val _state = MutableStateFlow<UiState>(UiState.Loading)
    val state: StateFlow<UiState> = _state

    // null means the user has not picked an outlet or order method yet
    // mutablestateof = can observe changes to variable
    // by = access value directly (no need dot)
    var selectedRestaurantId by mutableStateOf<Int?>(null)
        private set // make other script cannot change (only viewmodel script)
    var orderMode by mutableStateOf<OrderMode?>(null)
        private set
    var favouriteIds by mutableStateOf(emptySet<Int>()) // set so no duplicate elements unlike list
    var appliedCoupon by mutableStateOf<String?>(null)

    var userCoordinates by mutableStateOf<UserCoordinates?>(null)

    val cartItems = mutableStateListOf<CartItem>() //mutablestatelistof so can observce list changes
    val orders = mutableStateListOf<Order>()

    var cartChecked by mutableStateOf(false)
        private set

    private var loadJob: Job? = null // keep reference to a running coroutine so can stop later (player refresh while loading)

    init {
        load()
    }

    fun load(checkCart: Boolean = false) {
        loadJob?.cancel() // cancel loading coroutine (if have)
        cartChecked = false
        val checkedItems = cartItems.toList()
        val checkedOutlet = selectedRestaurantId
        val checkedMode = orderMode
        _state.value = UiState.Loading

        loadJob = viewModelScope.launch { // DOWNLOAD ALL DATA! (runs on main thread, will switch inside)

            try {
                val categories = DashApi.fetchCategories()
                val foods = DashApi.fetchFoods()
                val restaurants = DashApi.fetchRestaurants()
                val menuItems = DashApi.fetchMenuItems()
                val promotions = DashApi.fetchPromotions()

                val data = DashData(
                    categories,
                    foods,
                    restaurants,
                    menuItems,
                    promotions
                )

                _state.value = UiState.Ready(data)
                cartChecked = checkCart && checkedItems == cartItems &&
                    checkedOutlet == selectedRestaurantId && checkedMode == orderMode

            } catch (e: SocketTimeoutException) { // display a timeout message
                _state.value = UiState.Failed(
                    "The server took too long to respond. Try again."
                )
            } catch (e: CancellationException) { // allow coroutine cancel to continue
                throw e
            } catch (e: Exception) {
                _state.value = UiState.Failed( // some generic error
                    "Could not load data. Check your connection and try again."
                )
            }
        }
    }

    // determine the correct price of a food based on the outlet and order method
    // if  outlet dont support delivery, the delivery price become null
    private fun getPrice(item: ApiMenuItem, outlet: ApiRestaurant, mode: OrderMode?): Int? {
        val pickup = if (outlet.supportsPickup) item.pickupPriceCents else null
        val delivery = if (outlet.supportsDelivery) item.deliveryPriceCents else null

        return when (mode) {
            OrderMode.PICKUP -> pickup
            OrderMode.DELIVERY -> delivery

            // listofnotnull = create list without null values
            // minornull = find smallest value or return null if list empty
            null -> listOfNotNull(pickup, delivery).minOrNull()
        }
    }

    // show all food until the user picks an outlet
    // combine all food info into fooditem objects
    fun getFoods(data: DashData, restaurantId: Int? = selectedRestaurantId, mode: OrderMode? = orderMode): List<FoodItem> {
        val foods = mutableListOf<FoodItem>()

        for (food in data.foods) {
            // skip food if inactive
            if (!food.isActive) continue

            // find category using categoryID
            val category = data.categories.find { it.id == food.categoryId && it.isActive }
                ?: continue

            // temporary variables to reset
            var cheapestPrice: Int? = null
            var unavailablePrice: Int? = null
            var prepMins = 0
            val availableOutlets = mutableSetOf<Int>()
            var nearestDistance: Double? = null

            // goes through every food and search through menu item to find where that food is sold
            for (item in data.menuItems) {
                if (item.foodId != food.id) continue
                if (restaurantId != null && item.restaurantId != restaurantId) continue
                val outlet = data.restaurants.find { it.id == item.restaurantId && it.isActive }
                    ?: continue
                val price = getPrice(item, outlet, mode) ?: continue

                // remember price of unavaliable food but skip for avaliable outlets and price
                // for displaying sold out food when browsing outlet
                if (!item.isAvailable) {
                    if (unavailablePrice == null || price < unavailablePrice) unavailablePrice = price
                    continue
                }

                // find cheapest and nearest avaliable options
                availableOutlets.add(outlet.id)
                val distance = distanceTo(outlet)
                if (distance != null && (nearestDistance == null || distance < nearestDistance)) nearestDistance = distance
                if (cheapestPrice == null || price < cheapestPrice) {
                    cheapestPrice = price
                    prepMins = item.prepMins
                }
            }

            // show sold out food only when looking at a specific outlet
            val price = cheapestPrice ?: if (restaurantId != null) unavailablePrice else null
            if (price == null) continue // if found an available price, use it
            // local images for now
            val image = if (food.id == 101) R.drawable.food_nasi_lemak
            else R.drawable.ic_launcher_foreground

            foods.add(FoodItem(
                id = food.id,
                name = food.name,
                category = category.name,
                price = price / 100.0,
                rating = food.rating,
                prepMins = prepMins,
                isHalal = food.isHalal,
                description = food.description,
                imageRes = image, //fallback image
                imageUrl = food.imageUrl,
                isStartingPrice = restaurantId == null || mode == null,
                isAvailable = cheapestPrice != null,
                availableOutletCount = availableOutlets.size,
                isSpicy = food.isSpicy,
                allergens = food.allergens,
                nearestOutletKm = nearestDistance
            ))
        }
        return foods
    }

    // use ratings since we do not have actual sales data
    // for top rated picks section
    // thenby = secondary sorting (name)
    fun getTopRatedFoods(foods: List<FoodItem>): List<FoodItem> {
        return foods.filter { it.isAvailable }.sortedWith(compareByDescending<FoodItem> { it.rating }.thenBy { it.name }).take(5)
    }

    // return all promotion that are currently active
    fun getPromotions(data: DashData): List<ApiPromotion> {
        return data.promotions.filter { isPromotionActive(it) }
    }

    // get all active promotion then keep those that should appear on home screen (reused alot)
    fun getHomePromotions(data: DashData): List<ApiPromotion> {
        return getPromotions(data).filter { it.showOnHome }
    }

    // find promotions matching the coupon code entered by customer and passes it to calculatecoupon()
    fun couponResult(data: DashData?, code: String?): CouponResult {

        // isNullorBlank = check whether string is null, empty or only white space
        // equals SHOULD compare strings and ignore uppercase and lowercase difference
        if (code.isNullOrBlank()) return CouponResult(message = "Enter a coupon code")
        if (data == null) return CouponResult(message = "Coupon cannot be checked while data is unavailable")
        val promotion = data.promotions.find { it.coupon?.code?.equals(code.trim(), true) == true }
        return calculateCoupon(promotion, cartItems, data.foods, selectedRestaurantId, orderMode)
    }

    // store coupon if valid
    fun applyCoupon(data: DashData?, code: String): CouponResult {
        val result = couponResult(data, code)
        if (result.valid) {
            cartChecked = false
            appliedCoupon = data?.promotions?.find { it.coupon?.code?.equals(code.trim(), true) == true }?.coupon?.code
        }
        return result
    }

    // returns food that qualify for promotion
    fun promotionFoods(data: DashData, promotion: ApiPromotion): List<FoodItem> {
        val coupon = promotion.coupon ?: return getFoods(data)

        // map() transform every element in a collection into something else
        // so it convert a list of apifood object inito a list containing ONLY their IDS
        val eligibleIds = data.foods.filter { couponMatchesFood(coupon, it) }.map { it.id }
        return getFoods(data).filter { it.id in eligibleIds }
    }

    // check whether an outlet is suitable for customer current requirement
    fun canSelectOutlet(data: DashData, outlet: ApiRestaurant, mode: OrderMode?, foodId: Int?): Boolean {
        if (!outlet.isActive) return false
        if (mode == OrderMode.DELIVERY && !outlet.supportsDelivery) return false
        if (mode == OrderMode.PICKUP && !outlet.supportsPickup) return false
        if (!outlet.supportsDelivery && !outlet.supportsPickup) return false
        return foodId == null || data.menuItems.any {
            it.restaurantId == outlet.id && it.foodId == foodId && it.isAvailable &&
                getPrice(it, outlet, mode) != null
        }
    }

    // preview what would happen to the cart if customer switch outlet (does not modify cart)
    fun previewCartChange(data: DashData, outlet: ApiRestaurant, mode: OrderMode): CartChange {
        val available = getFoods(data, outlet.id, mode).filter { it.isAvailable }
        val updated = cartItems.mapNotNull { old ->
            val food = available.find { it.id == old.food.id }
            if (food == null) null else old.copy(food = food)
        }
        val oldOutlet = data.restaurants.find { it.id == selectedRestaurantId }
        val oldFee = if (orderMode == OrderMode.DELIVERY && cartItems.isNotEmpty()) (oldOutlet?.deliveryFeeCents ?: 0) / 100.0 else 0.0
        val newFee = if (mode == OrderMode.DELIVERY && updated.isNotEmpty()) outlet.deliveryFeeCents / 100.0 else 0.0
        return CartChange(cartItems.toList(), updated, oldFee, newFee) // FROM OUTLETRULES.KT
    }

    // calculates approximate distance between android location and outlet
    private fun distanceTo(outlet: ApiRestaurant): Double? {
        val location = userCoordinates ?: return null
        if (outlet.latitude !in -90.0..90.0 || outlet.longitude !in -180.0..180.0) return null
        val result = FloatArray(1) // create array for only 1 float
        android.location.Location.distanceBetween(location.latitude, location.longitude, outlet.latitude, outlet.longitude, result)
        return result[0] / 1000.0 // for some reason android distance in metres so i need change to km
    }

    // loop through every restaurant skip incompatible one and calculate their distance
    fun getRestaurants(data: DashData, mode: OrderMode? = null, foodId: Int? = null): List<Restaurant> {
        val restaurants = mutableListOf<Restaurant>()
        for (outlet in data.restaurants) {
            if (!canSelectOutlet(data, outlet, mode, foodId)) continue
            val distance = distanceTo(outlet)

            // find avaliable menu items matching outlet and food
            // mapnotnull = get valid prices, then find cheapest price and change cents to dollars
            val price = if (foodId != null) data.menuItems.filter {
                it.restaurantId == outlet.id && it.foodId == foodId && it.isAvailable
            }.mapNotNull { getPrice(it, outlet, mode) }.minOrNull()?.div(100.0) else null

            // calculate cart preview
            val change = if (mode != null && cartItems.isNotEmpty()) previewCartChange(data, outlet, mode) else null

            // create restaurant object
            restaurants.add(Restaurant(
                id = outlet.id,
                name = outlet.name,
                address = "${outlet.address}, Singapore ${outlet.postalCode}",
                distanceKm = distance,
                hours = "${outlet.openingTime} - ${outlet.closingTime}",
                promoTag = "",
                imageUrl = outlet.imageUrl,
                isOpen = isOutletOpen(outlet),
                deliveryFee = if (mode == OrderMode.DELIVERY) outlet.deliveryFeeCents / 100.0 else 0.0,
                deliveryRadiusKm = outlet.deliveryRadiusKm,
                foodPrice = price,
                compatibleSubtotal = change?.newSubtotal,
                removedCount = change?.removed?.size ?: 0
            ))
        }
        return restaurants
    }

    // change selected outlet and update the cart
    fun selectRestaurant(restaurant: ApiRestaurant, mode: OrderMode): Boolean {
        cartChecked = false
        val current = _state.value as? UiState.Ready ?: return false // as? = safe cast (convert object into a specified type and return null if isnt type)
        if (!canSelectOutlet(current.data, restaurant, mode, null) || !isOutletOpen(restaurant)) return false
        // only update the cart after the user confirms the changes
        if (selectedRestaurantId != restaurant.id || orderMode != mode) {
            val change = previewCartChange(current.data, restaurant, mode)
            val hadItems = cartItems.isNotEmpty()
            cartItems.clear()
            cartItems.addAll(change.updated)
            // choosing the first outlet should not remove the coupon before adding food
            if (hadItems && cartItems.isEmpty()) appliedCoupon = null
        }
        selectedRestaurantId = restaurant.id
        orderMode = mode
        return true
    }

    // allows customer to return to browsing the global menu, but only if their cart is empty
    fun clearOrderingContext() {
        cartChecked = false
        if (cartItems.isNotEmpty()) return
        selectedRestaurantId = null
        orderMode = null
    }

    // if food ID already exist in set, remove it. else, add it
    fun toggleFavourite(id: Int) {
        favouriteIds = if (id in favouriteIds) {
            favouriteIds - id
        } else {
            favouriteIds + id
        }
    }

    // make sure customer has selected an outlet, selected an order method, enter valid quantity and loaded api data
    // then retrieve actual food info for that outlet
    fun addToCart(food: FoodItem, qty: Int) {
        cartChecked = false
        // do not add food using the starting price from the global menu
        if (selectedRestaurantId == null || orderMode == null || qty <= 0) return
        val current = _state.value as? UiState.Ready ?: return
        val actualFood = getFoods(current.data).find { it.id == food.id && it.isAvailable } ?: return
        val index = cartItems.indexOfFirst { // find the index of the first matching item (-1 if nothing)
            it.food.id == food.id
        }

        if (index >= 0) {
            cartItems[index] = cartItems[index].copy(
                food = actualFood,
                quantity = (cartItems[index].quantity + qty.coerceAtMost(99)).coerceAtMost(99)
            )
        } else {
            cartItems.add(CartItem(actualFood, qty.coerceAtMost(99)))
        }
    }
    // if new quantity reach 0, remove item, otherwise update it
    fun updateQuantity(foodId: Int, delta: Int) { // delta = amount of change
        cartChecked = false
        val index = cartItems.indexOfFirst {
            it.food.id == foodId
        }

        if (index >= 0) {
            val newQty = cartItems[index].quantity + delta

            if (newQty <= 0) {
                cartItems.removeAt(index)
            } else {
                cartItems[index] = cartItems[index].copy(
                    quantity = newQty.coerceAtMost(99)
                )
            }
        }
        if (cartItems.isEmpty()) appliedCoupon = null
    }

    // remove every cart item matching food id (if cart empty, remove applied coupon)
    fun removeItem(foodId: Int) {
        cartChecked = false
        cartItems.removeAll {
            it.food.id == foodId
        }
        if (cartItems.isEmpty()) appliedCoupon = null
    }

    // passes the existing cart and latest food info into it
    // returns map of food ids and their corresponding error messages
    fun cartIssues(data: DashData?): Map<Int, String> {
        if (data == null) return emptyMap()
        return findCartIssues(cartItems, getFoods(data))
    }

    // update cart with latest avaliable food info after player accept price changes
    fun acceptCartPrices(data: DashData) {
        val latest = getFoods(data)
        for (index in cartItems.indices) { // indices = cartitems.size or something
            val old = cartItems[index]
            val food = latest.find { it.id == old.food.id && it.isAvailable } ?: continue
            cartItems[index] = old.copy(food = food)
        }
        cartChecked = false // might need to be checked again whenever something changes
    }

    // last validation!! before allowing player to checkout
    fun cartProblem(data: DashData?): String? {
        if (data == null) return "Order data unavailable"
        if (cartItems.isEmpty()) return "Your cart is empty"
        val outlet = data.restaurants.find { it.id == selectedRestaurantId && it.isActive }
            ?: return "Choose an available outlet"
        val mode = orderMode ?: return "Choose an order method"
        if (!canSelectOutlet(data, outlet, mode, null)) return "This order method is no longer available"
        if (!isOutletOpen(outlet)) return "This outlet is closed. Choose another outlet."
        if (cartIssues(data).isNotEmpty()) return "Review the changes to your cart"
        if (appliedCoupon != null && !couponResult(data, appliedCoupon).valid) return "Review your coupon"
        return null
    }

    private var nextOrderId = 101 // generate order id starting from 101

    // convert current cart into completed order and adds to order history
    fun placeOrder(restaurantName: String, total: Double, deliveryFee: Double, paymentMethod: String, address: String): Int? {
        val mode = orderMode ?: return null
        if (cartItems.isEmpty()) return null
        val id = nextOrderId++ // next order will +1
        // copy the cart before clearing it or the order history would lose its food
        val items = cartItems.toList() // no mutable cart list because it will clear order food info
        val subtotal = items.sumOf { it.food.price * it.quantity }
        orders.add(0, Order(
            id = id,
            restaurantName = restaurantName,
            itemCount = items.sumOf { it.quantity },
            total = total,
            // orders go straight into history for this demo
            mode = mode,
            items = items,
            deliveryFee = deliveryFee,
            discount = (subtotal + deliveryFee - total).coerceAtLeast(0.0), //coerceatleast = basically mathf.max()
            // save the checkout choices with the order so they do not change later
            paymentMethod = paymentMethod,
            address = address
        ))
        cartItems.clear()
        appliedCoupon = null
        cartChecked = false

        return id
    }

    // clear literally everything of player's session info when they log out
    fun logout() {
        cartChecked = false
        selectedRestaurantId = null
        orderMode = null
        cartItems.clear()
        orders.clear()
        userCoordinates = null
        favouriteIds = emptySet()
        appliedCoupon = null
    }
}