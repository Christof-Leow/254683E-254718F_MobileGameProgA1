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
    object Loading : UiState
    data class Ready(val data: DashData) : UiState
    data class Failed(val message: String) : UiState
}

// stores all the data from the api
data class DashData(
    val categories: List<ApiCategory>,
    val foods: List<ApiFood>,
    val restaurants: List<ApiRestaurant>,
    val menuItems: List<ApiMenuItem>,
    val promotions: List<ApiPromotion>
)

class DashViewModel : ViewModel() {

    private val _state = MutableStateFlow<UiState>(UiState.Loading)
    val state: StateFlow<UiState> = _state

    // null means the user has not picked an outlet or order method yet
    var selectedRestaurantId by mutableStateOf<Int?>(null)
        private set
    var orderMode by mutableStateOf<OrderMode?>(null)
        private set
    var favouriteIds by mutableStateOf(emptySet<Int>())
    var appliedCoupon by mutableStateOf<String?>(null)

    var userCoordinates by mutableStateOf<UserCoordinates?>(null)

    val cartItems = mutableStateListOf<CartItem>()
    val orders = mutableStateListOf<Order>()

    var cartChecked by mutableStateOf(false)
        private set

    init {
        load()
    }

    private var loadJob: Job? = null

    fun load(checkCart: Boolean = false) {
        loadJob?.cancel()
        cartChecked = false
        val checkedItems = cartItems.toList()
        val checkedOutlet = selectedRestaurantId
        val checkedMode = orderMode
        _state.value = UiState.Loading
        loadJob = viewModelScope.launch {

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

            } catch (e: SocketTimeoutException) {
                _state.value = UiState.Failed(
                    "The server took too long to respond. Try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = UiState.Failed(
                    "Could not load data. Check your connection and try again."
                )
            }
        }
    }

    // get the price only if the outlet supports this order method
    private fun getPrice(item: ApiMenuItem, outlet: ApiRestaurant, mode: OrderMode?): Int? {
        val pickup = if (outlet.supportsPickup) item.pickupPriceCents else null
        val delivery = if (outlet.supportsDelivery) item.deliveryPriceCents else null

        return when (mode) {
            OrderMode.PICKUP -> pickup
            OrderMode.DELIVERY -> delivery
            null -> listOfNotNull(pickup, delivery).minOrNull()
        }
    }

    // show all food until the user picks an outlet
    fun getFoods(data: DashData, restaurantId: Int? = selectedRestaurantId, mode: OrderMode? = orderMode): List<FoodItem> {
        val foods = mutableListOf<FoodItem>()

        for (food in data.foods) {
            if (!food.isActive) continue
            val category = data.categories.find { it.id == food.categoryId && it.isActive }
                ?: continue

            var cheapestPrice: Int? = null
            var unavailablePrice: Int? = null
            var prepMins = 0
            val availableOutlets = mutableSetOf<Int>()
            var nearestDistance: Double? = null

            // count each outlet once even if it has more than one menu item for the food
            for (item in data.menuItems) {
                if (item.foodId != food.id) continue
                if (restaurantId != null && item.restaurantId != restaurantId) continue
                val outlet = data.restaurants.find { it.id == item.restaurantId && it.isActive }
                    ?: continue
                val price = getPrice(item, outlet, mode) ?: continue
                if (!item.isAvailable) {
                    if (unavailablePrice == null || price < unavailablePrice) unavailablePrice = price
                    continue
                }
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
            if (price == null) continue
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
                imageRes = image,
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
    fun getTopRatedFoods(foods: List<FoodItem>): List<FoodItem> {
        return foods.filter { it.isAvailable }.sortedWith(compareByDescending<FoodItem> { it.rating }.thenBy { it.name }).take(5)
    }

    fun getPromotions(data: DashData): List<ApiPromotion> {
        return data.promotions.filter { isPromotionActive(it) }
    }

    fun getHomePromotions(data: DashData): List<ApiPromotion> {
        return getPromotions(data).filter { it.showOnHome }
    }

    // find the offer again using the latest data instead of trusting the entered code
    fun couponResult(data: DashData?, code: String?): CouponResult {
        if (code.isNullOrBlank()) return CouponResult(message = "Enter a coupon code")
        if (data == null) return CouponResult(message = "Coupon cannot be checked while data is unavailable")
        val promotion = data.promotions.find { it.coupon?.code?.equals(code.trim(), true) == true }
        return calculateCoupon(promotion, cartItems, data.foods, selectedRestaurantId, orderMode)
    }

    fun applyCoupon(data: DashData?, code: String): CouponResult {
        val result = couponResult(data, code)
        if (result.valid) {
            cartChecked = false
            appliedCoupon = data?.promotions?.find { it.coupon?.code?.equals(code.trim(), true) == true }?.coupon?.code
        }
        return result
    }

    // filter the normal menu by the food included in the offer
    fun promotionFoods(data: DashData, promotion: ApiPromotion): List<FoodItem> {
        val coupon = promotion.coupon ?: return getFoods(data)
        val eligibleIds = data.foods.filter { couponMatchesFood(coupon, it) }.map { it.id }
        return getFoods(data).filter { it.id in eligibleIds }
    }

    // only show outlets that can sell the selected food using the chosen mode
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

    // check the food and prices before changing anything in the cart
    fun previewCartChange(data: DashData, outlet: ApiRestaurant, mode: OrderMode): CartChange {
        val available = getFoods(data, outlet.id, mode).filter { it.isAvailable }
        val updated = cartItems.mapNotNull { old ->
            val food = available.find { it.id == old.food.id }
            if (food == null) null else old.copy(food = food)
        }
        val oldOutlet = data.restaurants.find { it.id == selectedRestaurantId }
        val oldFee = if (orderMode == OrderMode.DELIVERY && cartItems.isNotEmpty()) (oldOutlet?.deliveryFeeCents ?: 0) / 100.0 else 0.0
        val newFee = if (mode == OrderMode.DELIVERY && updated.isNotEmpty()) outlet.deliveryFeeCents / 100.0 else 0.0
        return CartChange(cartItems.toList(), updated, oldFee, newFee)
    }

    // android returns the distance in metres so convert it to kilometres
    private fun distanceTo(outlet: ApiRestaurant): Double? {
        val location = userCoordinates ?: return null
        if (outlet.latitude !in -90.0..90.0 || outlet.longitude !in -180.0..180.0) return null
        val result = FloatArray(1)
        android.location.Location.distanceBetween(location.latitude, location.longitude, outlet.latitude, outlet.longitude, result)
        return result[0] / 1000.0
    }

    fun getRestaurants(data: DashData, mode: OrderMode? = null, foodId: Int? = null): List<Restaurant> {
        val restaurants = mutableListOf<Restaurant>()
        for (outlet in data.restaurants) {
            if (!canSelectOutlet(data, outlet, mode, foodId)) continue
            val distance = distanceTo(outlet)
            val price = if (foodId != null) data.menuItems.filter {
                it.restaurantId == outlet.id && it.foodId == foodId && it.isAvailable
            }.mapNotNull { getPrice(it, outlet, mode) }.minOrNull()?.div(100.0) else null
            val change = if (mode != null && cartItems.isNotEmpty()) previewCartChange(data, outlet, mode) else null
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

    fun selectRestaurant(restaurant: ApiRestaurant, mode: OrderMode): Boolean {
        cartChecked = false
        val current = _state.value as? UiState.Ready ?: return false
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

    // go back to browsing all food only when there is no active cart
    fun clearOrderingContext() {
        cartChecked = false
        if (cartItems.isNotEmpty()) return
        selectedRestaurantId = null
        orderMode = null
    }

    fun toggleFavourite(id: Int) {
        favouriteIds = if (id in favouriteIds) {
            favouriteIds - id
        } else {
            favouriteIds + id
        }
    }

    fun addToCart(food: FoodItem, qty: Int) {
        cartChecked = false
        // do not add food using the starting price from the global menu
        if (selectedRestaurantId == null || orderMode == null || qty <= 0) return
        val current = _state.value as? UiState.Ready ?: return
        val actualFood = getFoods(current.data).find { it.id == food.id && it.isAvailable } ?: return
        val index = cartItems.indexOfFirst {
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

    fun updateQuantity(foodId: Int, delta: Int) {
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

    fun removeItem(foodId: Int) {
        cartChecked = false
        cartItems.removeAll {
            it.food.id == foodId
        }
        if (cartItems.isEmpty()) appliedCoupon = null
    }

    // compare the food in the cart with the latest menu from the server
    fun cartIssues(data: DashData?): Map<Int, String> {
        if (data == null) return emptyMap()
        return findCartIssues(cartItems, getFoods(data))
    }

    // do not silently change the price the user agreed to earlier
    fun acceptCartPrices(data: DashData) {
        val latest = getFoods(data)
        for (index in cartItems.indices) {
            val old = cartItems[index]
            val food = latest.find { it.id == old.food.id && it.isAvailable } ?: continue
            cartItems[index] = old.copy(food = food)
        }
        cartChecked = false
    }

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

    private var nextOrderId = 101

    // only call this after the checkout screen confirms the order
    fun placeOrder(restaurantName: String, total: Double, deliveryFee: Double, paymentMethod: String, address: String): Int? {
        val mode = orderMode ?: return null
        if (cartItems.isEmpty()) return null
        val id = nextOrderId++
        // copy the cart before clearing it or the order history would lose its food
        val items = cartItems.toList()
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
            discount = (subtotal + deliveryFee - total).coerceAtLeast(0.0),
            // save the checkout choices with the order so they do not change later
            paymentMethod = paymentMethod,
            address = address
        ))
        cartItems.clear()
        appliedCoupon = null
        cartChecked = false

        return id
    }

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