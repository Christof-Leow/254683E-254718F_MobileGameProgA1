package com.nyp.scaffoldingapp.viewmodel

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nyp.scaffoldingapp.R
import com.nyp.scaffoldingapp.data.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.net.SocketTimeoutException
import java.time.LocalDate
import java.time.format.DateTimeParseException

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

    val cartItems = mutableStateListOf<CartItem>()
    val orders = mutableStateListOf<Order>()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.value = UiState.Loading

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
    fun getFoods(data: DashData): List<FoodItem> {
        val foods = mutableListOf<FoodItem>()

        for (food in data.foods) {
            if (!food.isActive) continue
            val category = data.categories.find { it.id == food.categoryId && it.isActive }
                ?: continue

            var cheapestPrice: Int? = null
            var unavailablePrice: Int? = null
            var prepMins = 0
            val availableOutlets = mutableSetOf<Int>()

            // count each outlet once even if it has more than one menu item for the food
            for (item in data.menuItems) {
                if (item.foodId != food.id) continue
                if (selectedRestaurantId != null && item.restaurantId != selectedRestaurantId) continue
                val outlet = data.restaurants.find { it.id == item.restaurantId && it.isActive }
                    ?: continue
                val price = getPrice(item, outlet, orderMode) ?: continue
                if (!item.isAvailable) {
                    if (unavailablePrice == null || price < unavailablePrice) unavailablePrice = price
                    continue
                }
                availableOutlets.add(outlet.id)
                if (cheapestPrice == null || price < cheapestPrice) {
                    cheapestPrice = price
                    prepMins = item.prepMins
                }
            }

            // show sold out food only when looking at a specific outlet
            val price = cheapestPrice ?: if (selectedRestaurantId != null) unavailablePrice else null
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
                isStartingPrice = selectedRestaurantId == null || orderMode == null,
                isAvailable = cheapestPrice != null,
                availableOutletCount = availableOutlets.size,
                isSpicy = food.isSpicy,
                allergens = food.allergens
            ))
        }
        return foods
    }

    // use ratings since we do not have actual sales data
    fun getTopRatedFoods(foods: List<FoodItem>): List<FoodItem> {
        return foods.filter { it.isAvailable }.sortedWith(compareByDescending<FoodItem> { it.rating }.thenBy { it.name }).take(5)
    }

    // only show promotions that are active today and meant for home
    fun getHomePromotions(data: DashData, today: LocalDate = LocalDate.now()): List<ApiPromotion> {
        return data.promotions.filter { promotion ->
            if (!promotion.isActive || !promotion.showOnHome) {
                false
            } else {
                // parse the dates from the api so expired offers are not shown
                try {
                    val start = LocalDate.parse(promotion.startDate)
                    val end = LocalDate.parse(promotion.endDate)
                    !today.isBefore(start) && !today.isAfter(end)
                } catch (e: DateTimeParseException) {
                    false
                }
            }
        }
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

    // get all active outlets
    fun getRestaurants(data: DashData, mode: OrderMode? = null, foodId: Int? = null): List<Restaurant> {
        val restaurants = mutableListOf<Restaurant>()

        for (outlet in data.restaurants) {

            if (canSelectOutlet(data, outlet, mode, foodId)) {
                restaurants.add(
                    Restaurant(
                        id = outlet.id,
                        name = outlet.name,
                        address = "${outlet.address}, Singapore ${outlet.postalCode}",
                        distanceKm = 0.0,
                        hours = "${outlet.openingTime} - ${outlet.closingTime}",
                        promoTag = "",
                        imageUrl = outlet.imageUrl
                    )
                )
            }
        }

        return restaurants
    }

    fun selectRestaurant(restaurant: ApiRestaurant, mode: OrderMode) {
        val current = _state.value as? UiState.Ready ?: return
        if (!canSelectOutlet(current.data, restaurant, mode, null)) return

        // one cart should only have food from one outlet and order method
        if (selectedRestaurantId != restaurant.id || orderMode != mode) {
            if (cartItems.isNotEmpty()) {
                cartItems.clear()
                appliedCoupon = null
            }
        }
        selectedRestaurantId = restaurant.id
        orderMode = mode
    }

    // go back to browsing all food only when there is no active cart
    fun clearOrderingContext() {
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
                quantity = cartItems[index].quantity + qty
            )
        } else {
            cartItems.add(CartItem(actualFood, qty))
        }
    }

    fun updateQuantity(foodId: Int, delta: Int) {
        val index = cartItems.indexOfFirst {
            it.food.id == foodId
        }

        if (index >= 0) {
            val newQty = cartItems[index].quantity + delta

            if (newQty <= 0) {
                cartItems.removeAt(index)
            } else {
                cartItems[index] = cartItems[index].copy(
                    quantity = newQty
                )
            }
        }
    }

    fun removeItem(foodId: Int) {
        cartItems.removeAll {
            it.food.id == foodId
        }
    }

    // temporary order placement until checkout screen is linked
    fun placeOrder(restaurantName: String, total: Double) {

        if (cartItems.isNotEmpty()) {

            var itemCount = 0

            for (item in cartItems) {
                itemCount += item.quantity
            }

            orders.add(
                0,
                Order(
                    id = 100 + orders.size + 1,
                    restaurantName = restaurantName,
                    itemCount = itemCount,
                    total = total,
                    status = OrderStatus.PREPARING
                )
            )

            cartItems.clear()
            appliedCoupon = null
        }
    }

    fun logout() {
        selectedRestaurantId = null
        orderMode = null
        cartItems.clear()
        orders.clear()
        favouriteIds = emptySet()
        appliedCoupon = null
    }
}