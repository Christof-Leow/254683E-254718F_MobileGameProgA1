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
import kotlinx.coroutines.launch

/**
 * The four bottom tabs. An enum keeps the list in one place — add a tab here
 * and the navigation bar updates itself.
 */
enum class Tab(val label: String, @DrawableRes val icon: Int) {
    HOME("Home", R.drawable.ic_home),
    MENU("Menu", R.drawable.ic_list),
    CART("Cart", R.drawable.ic_star),
    PROFILE("Profile", R.drawable.ic_email)
}

enum class AppScreen {
    START,
    LOGIN,
    REGISTER,
    HOME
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
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AppScaffold(
    onLogout: () -> Unit = {}
) {
    // rotation screws this up for some reason so i need this.
    var selectedTab by rememberSaveable { mutableStateOf(Tab.HOME) }

    // keep the search and filters when switching tabs
    var menuSearch by rememberSaveable { mutableStateOf("") }
    var menuFilter by rememberSaveable { mutableStateOf("All") }
    var menuCategory by rememberSaveable { mutableStateOf<String?>(null) }
    var menuSort by rememberSaveable { mutableStateOf(MenuSort.RATING) }
    var outletSearch by rememberSaveable { mutableStateOf("") }

    // keep the scroll position when switching tabs
    val homeListState = rememberLazyListState()
    val menuListState = rememberLazyListState()
    // scroll to the top when the user changes the category or sort
    val menuScrollScope = rememberCoroutineScope()
    val outletListState = rememberLazyListState()

    // keep the food id here so outlet selection can return to the same food
    var selectedFoodId by rememberSaveable { mutableStateOf<Int?>(null) }
    var showOutlets by rememberSaveable { mutableStateOf(false) }
    // only change the actual order method after the user confirms an outlet
    var pendingMode by rememberSaveable { mutableStateOf<OrderMode?>(null) }
    var pendingOutletId by rememberSaveable { mutableStateOf<Int?>(null) }
    var openMenuAfterOutlet by rememberSaveable { mutableStateOf(false) }

    val viewModel: DashViewModel = viewModel()
    val state by viewModel.state.collectAsState()
    val current = state
    val data = (current as? UiState.Ready)?.data
    val foods = if (data != null) viewModel.getFoods(data) else emptyList()
    val selectedRestaurant = data?.restaurants?.find {
        it.id == viewModel.selectedRestaurantId && it.isActive
    }
    val outletLabel = if (viewModel.selectedRestaurantId == null) {
        "Select an outlet"
    } else {
        val name = selectedRestaurant?.name ?: "Selected outlet"
        "$name - ${viewModel.orderMode?.label.orEmpty()}"
    }
    val errorMessage = (current as? UiState.Failed)?.message

    fun openOutlets(mode: OrderMode?) {
        pendingMode = mode ?: viewModel.orderMode
        outletSearch = ""
        // go to the menu after using the delivery or takeaway button on home
        openMenuAfterOutlet = selectedTab == Tab.HOME && mode != null && selectedFoodId == null
        showOutlets = true
    }

    fun closeOutlets() {
        showOutlets = false
        pendingOutletId = null
        openMenuAfterOutlet = false
    }

    fun chooseOutlet(outlet: ApiRestaurant, mode: OrderMode) {
        val readyData = data ?: return
        if (!viewModel.canSelectOutlet(readyData, outlet, mode, selectedFoodId)) return
        viewModel.selectRestaurant(outlet, mode)
        if (openMenuAfterOutlet) selectedTab = Tab.MENU
        closeOutlets()
    }

    // close the extra screen first before going back to home
    BackHandler(enabled = showOutlets || selectedFoodId != null || selectedTab != Tab.HOME) {
        when {
            showOutlets -> closeOutlets()
            selectedFoodId != null -> selectedFoodId = null
            else -> selectedTab = Tab.HOME
        }
    }

    Scaffold(
        bottomBar = {
            // only show the navigation bar on the four main pages
            if (!showOutlets && selectedFoodId == null) {
                NavigationBar {
                    Tab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            icon = {
                                Icon(painter = painterResource(tab.icon), contentDescription = tab.label)
                            },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            if (showOutlets) {
                val restaurants = if (data != null) {
                    viewModel.getRestaurants(data, pendingMode, selectedFoodId)
                } else emptyList()

                OutletSelectionScreen(
                    restaurants = restaurants,
                    selectedRestaurantId = viewModel.selectedRestaurantId,
                    orderMode = pendingMode,
                    onChangeOrderMode = { pendingMode = it },
                    onSelectRestaurant = { outlet ->
                        val restaurant = data?.restaurants?.find { it.id == outlet.id }
                        val mode = pendingMode
                        if (restaurant != null && mode != null) {
                            // changing the outlet or mode can affect everything in the cart
                            if (viewModel.cartItems.isNotEmpty() &&
                                (viewModel.selectedRestaurantId != restaurant.id || viewModel.orderMode != mode)
                            ) {
                                pendingOutletId = restaurant.id
                            } else {
                                chooseOutlet(restaurant, mode)
                            }
                        }
                    },
                    isLoading = current is UiState.Loading,
                    errorMessage = errorMessage,
                    onRetry = { viewModel.load() },
                    query = outletSearch,
                    onQueryChange = { outletSearch = it },
                    listState = outletListState,
                    onBack = { closeOutlets() },
                    onBrowseAll = if (selectedFoodId == null && viewModel.cartItems.isEmpty() &&
                        viewModel.selectedRestaurantId != null) {
                        {
                            viewModel.clearOrderingContext()
                            selectedTab = Tab.MENU
                            closeOutlets()
                        }
                    } else null
                )
            } else if (selectedFoodId != null) {
                val food = foods.find { it.id == selectedFoodId }
                if (food != null) {
                    FoodDetailView(
                        food = food,
                        isFavourite = food.id in viewModel.favouriteIds,
                        onBack = { selectedFoodId = null },
                        onToggleFavourite = { viewModel.toggleFavourite(food.id) },
                        onChooseOutlet = { openOutlets(null) },
                        outletLabel = outletLabel,
                        onAddToCart = { qty ->
                            viewModel.addToCart(food, qty)
                            selectedFoodId = null
                        }
                    )
                } else if (current is UiState.Loading) {
                    LoadingSkeleton()
                } else {
                    Column(Modifier.padding(16.dp)) {
                        Text(errorMessage ?: "This food is no longer available")
                        if (errorMessage != null) Button(onClick = { viewModel.load() }) { Text("Retry") }
                        TextButton(onClick = { selectedFoodId = null }) { Text("Back") }
                    }
                }
            } else {
                when (selectedTab) {
                    Tab.HOME -> HomeScreen(
                        outletLabel = outletLabel,
                        onBrowseMenu = { selectedTab = Tab.MENU },
                        onSelectOutlet = { openOutlets(it) },
                        promotions = if (data != null) viewModel.getHomePromotions(data) else emptyList(),
                        topFoods = viewModel.getTopRatedFoods(foods),
                        activeOrder = viewModel.orders.firstOrNull { it.status != OrderStatus.COMPLETED },
                        onSelectFood = { selectedFoodId = it.id },
                        onTrackOrder = { selectedTab = Tab.PROFILE },
                        isLoading = current is UiState.Loading,
                        errorMessage = errorMessage,
                        onRetry = { viewModel.load() },
                        listState = homeListState
                    )

                    Tab.MENU -> MenuScreen(
                        foods = foods,
                        favouriteIds = viewModel.favouriteIds,
                        onToggleFavourite = { viewModel.toggleFavourite(it) },
                        onSelectFood = { selectedFoodId = it.id },
                        onSelectOutlet = { openOutlets(null) },
                        outletLabel = if (viewModel.selectedRestaurantId == null) "All outlets" else outletLabel,
                        isLoading = current is UiState.Loading,
                        errorMessage = errorMessage,
                        onRetry = { viewModel.load() },
                        search = menuSearch,
                        onSearchChange = { menuSearch = it },
                        selectedFilter = menuFilter,
                        onFilterChange = { menuFilter = it },
                        listState = menuListState,
                        categories = data?.categories?.filter { it.isActive }?.sortedBy { it.sortOrder }?.map { it.name } ?: emptyList(),
                        selectedCategory = menuCategory,
                        onCategoryChange = { category ->
                            if (menuCategory != category) {
                                menuCategory = category
                                menuScrollScope.launch { menuListState.scrollToItem(0) }
                            }
                        },
                        sort = menuSort,
                        onSortChange = { sort ->
                            if (menuSort != sort) {
                                menuSort = sort
                                menuScrollScope.launch { menuListState.scrollToItem(0) }
                            }
                        }
                    )

                    Tab.CART -> CartScreen(
                        cartItems = viewModel.cartItems,
                        selectedRestaurantName = selectedRestaurant?.name ?: "No outlet selected",
                        orderMode = viewModel.orderMode,
                        appliedCoupon = viewModel.appliedCoupon,
                        onUpdateQuantity = { foodId, delta -> viewModel.updateQuantity(foodId, delta) },
                        onRemoveItem = { viewModel.removeItem(it) },
                        onBrowseMenu = { selectedTab = Tab.MENU },
                        onProceedToCheckout = { subtotal, deliveryFee, total ->
                            // temporary order placement until checkout screen is linked
                            if (selectedRestaurant != null) {
                                viewModel.placeOrder(selectedRestaurant.name, total)
                                selectedTab = Tab.PROFILE
                            }
                        }
                    )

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

    val pendingOutlet = data?.restaurants?.find { it.id == pendingOutletId }
    val mode = pendingMode
    if (pendingOutlet != null && mode != null) {
        // ask first instead of clearing the cart straight away
        AlertDialog(
            onDismissRequest = { pendingOutletId = null },
            title = { Text("Change your order?") },
            text = { Text("Changing outlet or order method will clear your cart for now.") },
            confirmButton = {
                Button(onClick = { chooseOutlet(pendingOutlet, mode) }) { Text("Change") }
            },
            dismissButton = {
                TextButton(onClick = { pendingOutletId = null }) { Text("Cancel") }
            }
        )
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