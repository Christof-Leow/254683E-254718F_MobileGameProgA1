package com.nyp.scaffoldingapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nyp.scaffoldingapp.data.*
import com.nyp.scaffoldingapp.ui.pages.*
import com.nyp.scaffoldingapp.ui.theme.ScaffoldingTheme
import com.nyp.scaffoldingapp.viewmodel.*
import androidx.compose.foundation.lazy.rememberLazyListState

/**
 * The four bottom tabs. An enum keeps the list in one place — add a tab here
 * and the navigation bar updates itself.
 */
enum class Tab(val label: String, @DrawableRes val icon: Int) {
    HOME("Home", R.drawable.ic_home),
    NEARBY("Nearby", R.drawable.ic_list),
    CART("Cart", R.drawable.ic_star),
    PROFILE("Profile", R.drawable.ic_email)
}

enum class AppScreen {
    START,
    LOGIN,
    REGISTER,
    HOME,
    CHECKOUT,
    CONFIRMATION,
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ScaffoldingTheme {

                // tracks if user is still on start screen
                var currentScreen by rememberSaveable {
                    mutableStateOf(AppScreen.START)
                }

                var checkoutRestaurant by rememberSaveable {
                    mutableStateOf("")
                }

                var checkoutAddress by rememberSaveable {
                    mutableStateOf("")
                }

                var checkoutSubtotal by rememberSaveable {
                    mutableDoubleStateOf(0.0)
                }

                var checkoutDeliveryFee by rememberSaveable {
                    mutableDoubleStateOf(0.0)
                }

                var checkoutTotal by rememberSaveable {
                    mutableDoubleStateOf(0.0)
                }

                when (currentScreen) {

                    AppScreen.START -> {
                        StartScreenContent(
                            onGetStarted = {
                                currentScreen = AppScreen.LOGIN
                            }
                        )
                    }

                    AppScreen.LOGIN -> {
                        LoginScreenContent(
                            onLogin = {
                                currentScreen = AppScreen.HOME
                            },
                            onRegisterClick = {
                                currentScreen = AppScreen.REGISTER
                            },
                            onBackClick = {
                                currentScreen = AppScreen.START
                            }
                        )
                    }

                    AppScreen.REGISTER -> {
                        RegisterScreenContent(
                            onRegistered = {
                                currentScreen = AppScreen.LOGIN
                            },
                            onLoginClick = {
                                currentScreen = AppScreen.LOGIN
                            },
                            onBackClick = {
                                currentScreen = AppScreen.LOGIN
                            }
                        )
                    }

                    AppScreen.HOME -> {

                        AppScaffold(

                            onLogout = {
                                currentScreen = AppScreen.START
                            },

                            onCheckout = {
                                    restaurant,
                                    address,
                                    subtotal,
                                    fee,
                                    total ->

                                checkoutRestaurant = restaurant
                                checkoutAddress = address
                                checkoutSubtotal = subtotal
                                checkoutDeliveryFee = fee
                                checkoutTotal = total

                                currentScreen = AppScreen.CHECKOUT
                            }
                        )
                    }

                    AppScreen.CHECKOUT -> {

                        CheckoutScreen(
                            restaurantName = checkoutRestaurant,
                            address = checkoutAddress,
                            subtotal = checkoutSubtotal,
                            deliveryFee = checkoutDeliveryFee,
                            total = checkoutTotal,

                            onBackClick = {
                                currentScreen = AppScreen.HOME
                            },

                            onPayNow = {

                                currentScreen = AppScreen.CONFIRMATION
                            }
                        )
                    }

                    AppScreen.CONFIRMATION -> {
//                        ConfirmationScreen(
//                            restaurantName = checkoutRestaurant,
//                            total = checkoutTotal,
//                            onDone = {
//                                currentScreen = AppScreen.HOME
//                            }
//                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AppScaffold(
    onLogout: () -> Unit = {},
    onCheckout: (
        String,
        String,
        Double,
        Double,
        Double
    ) -> Unit
) {
    // rotation screws this up for some reason so i need this.
    var selectedTab by rememberSaveable { mutableStateOf(Tab.HOME) }

    // keep the search and filters when switching tabs
    var homeSearch by rememberSaveable { mutableStateOf("") }
    var homeFilter by rememberSaveable { mutableStateOf("All") }
    var nearbySearch by rememberSaveable { mutableStateOf("") }

    // keep the scroll position when switching tabs
    val homeListState = rememberLazyListState()
    val nearbyListState = rememberLazyListState()

    val viewModel: DashViewModel = viewModel()
    val state by viewModel.state.collectAsState()

    // back from other tabs returns to home and back from home exits
    BackHandler(enabled = selectedTab != Tab.HOME) {
        selectedTab = Tab.HOME
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        icon = {
                            // Icon() tints the image with the theme colour,
                            // which is what gives you selected / unselected
                            // states for free. Use Image() instead if you
                            // want the picture's own colours.
                            Icon(
                                painter = painterResource(tab.icon),
                                contentDescription = tab.label
                            )
                        },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { padding ->
        // Use the padding Scaffold gives you, or your content hides behind
        // the navigation bar.
        Box(Modifier.padding(padding).fillMaxSize()) {

            val current = state

            // only get the food list when data is ready
            val foods = if (current is UiState.Ready) {
                viewModel.getFoods(current.data)
            } else {
                emptyList()
            }

            when (selectedTab) {

                Tab.HOME -> HomeScreen(
                    foods = foods,
                    favouriteIds = viewModel.favouriteIds,
                    appliedCoupon = viewModel.appliedCoupon,
                    onToggleFavourite = { id ->
                        viewModel.toggleFavourite(id)
                    },
                    onApplyCoupon = { code ->
                        viewModel.appliedCoupon = code
                    },
                    onAddToCart = { food, qty ->
                        viewModel.addToCart(food, qty)
                    },
                    isLoading = current is UiState.Loading,
                    errorMessage = if (current is UiState.Failed) {
                        current.message
                    } else {
                        null
                    },
                    onRetry = { viewModel.load() },

                    // keep the search filters and scroll position
                    search = homeSearch,
                    onSearchChange = { homeSearch = it },
                    selectedFilter = homeFilter,
                    onFilterChange = { homeFilter = it },
                    listState = homeListState
                )

                Tab.NEARBY -> {

                    // only get the outlets when the data is ready
                    val restaurants = if (current is UiState.Ready) {
                        viewModel.getRestaurants(current.data)
                    } else {
                        emptyList()
                    }

                    val selectedRestaurant = if (current is UiState.Ready) {
                        current.data.restaurants.find {
                            it.id == viewModel.selectedRestaurantId &&
                                    it.isActive
                        }
                    } else {
                        null
                    }

                    NearbyScreen(
                        restaurants = restaurants,
                        selectedRestaurantId = viewModel.selectedRestaurantId,
                        orderMode = viewModel.orderMode,

                        onChangeOrderMode = { mode ->
                            if (selectedRestaurant != null) {

                                if (mode == OrderMode.DELIVERY &&
                                    selectedRestaurant.supportsDelivery
                                ) {
                                    viewModel.changeOrderMode(mode)

                                } else if (mode == OrderMode.PICKUP &&
                                    selectedRestaurant.supportsPickup
                                ) {
                                    viewModel.changeOrderMode(mode)
                                }
                            }
                        },

                        onSelectRestaurant = { outlet ->

                            if (current is UiState.Ready) {
                                val restaurant = current.data.restaurants.find {
                                    it.id == outlet.id
                                }

                                if (restaurant != null) {
                                    viewModel.selectRestaurant(restaurant)
                                }
                            }
                        },

                        isLoading = current is UiState.Loading,

                        errorMessage = if (current is UiState.Failed) {
                            current.message
                        } else {
                            null
                        },

                        onRetry = { viewModel.load() },

                        // keep the search and scroll position
                        query = nearbySearch,
                        onQueryChange = { nearbySearch = it },
                        listState = nearbyListState
                    )
                }

                Tab.CART -> {

                    val selectedRestaurant = if (current is UiState.Ready) {
                        current.data.restaurants.find {
                            it.id == viewModel.selectedRestaurantId &&
                                    it.isActive
                        }
                    } else {
                        null
                    }

                    CartScreen(
                        cartItems = viewModel.cartItems,
                        selectedRestaurantName = selectedRestaurant?.name
                            ?: "No outlet selected",
                        orderMode = viewModel.orderMode,
                        appliedCoupon = viewModel.appliedCoupon,

                        onUpdateQuantity = { foodId, delta ->
                            viewModel.updateQuantity(foodId, delta)
                        },

                        onRemoveItem = { foodId ->
                            viewModel.removeItem(foodId)
                        },

                        onBrowseMenu = {
                            selectedTab = Tab.HOME
                        },

                        onProceedToCheckout = {
                                subtotal,
                                deliveryFee,
                                total ->

                            if (selectedRestaurant != null) {

                                onCheckout(
                                    selectedRestaurant.name,
                                    "2 Ang Mo Kio Ave 8",
                                    subtotal,
                                    deliveryFee,
                                    total
                                )
                            }
                        }
                    )
                }

                Tab.PROFILE -> ProfileScreen(
                    userName = "Aniq", // placeholder, i dont even know if we are having account system
                    userEmail = "aniq@gmail.com",
                    orders = viewModel.orders,
                    faqs = SampleData.faqs,
                    onLogout = {
                        viewModel.logout()
                        onLogout()
                    }
                )
            }
        }
    }
}

// placeholder boxes while waiting for the api
@Composable
fun LoadingSkeleton() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            "Loading restaurant data...",
            style = MaterialTheme.typography.titleMedium
        )

        Spacer(Modifier.height(16.dp))

        Box(
            Modifier
                .fillMaxWidth()
                .height(140.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        )

        Spacer(Modifier.height(20.dp))

        for (i in 0 until 4) {
            Row(
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    Modifier
                        .size(80.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                )

                Spacer(Modifier.width(12.dp))

                Column {
                    Box(
                        Modifier
                            .fillMaxWidth(0.7f)
                            .height(20.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    )

                    Spacer(Modifier.height(10.dp))

                    Box(
                        Modifier
                            .fillMaxWidth(0.4f)
                            .height(16.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

// show error message and retry button
@Composable
fun LoadingError(
    message: String,
    onRetry: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(message)

        Spacer(Modifier.height(12.dp))

        Button(onClick = onRetry) {
            Text("Retry")
        }
    }
}

@Preview(showBackground = true)
@Composable
fun LoadingSkeletonPreview() {
    ScaffoldingTheme {
        LoadingSkeleton()
    }
}

@Preview(showBackground = true)
@Composable
fun LoadingErrorPreview() {
    ScaffoldingTheme {
        LoadingError(
            message = "Could not load data. Try again.",
            onRetry = {}
        )
    }
}