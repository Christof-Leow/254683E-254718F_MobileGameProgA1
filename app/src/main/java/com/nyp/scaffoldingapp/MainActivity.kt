package com.nyp.scaffoldingapp

import com.nyp.scaffoldingapp.R
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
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
    HOME("Home", R.drawable.ic_dash_home),
    MENU("Menu", R.drawable.ic_dash_menu),
    CART("Cart", R.drawable.ic_dash_cart),
    PROFILE("Profile", R.drawable.ic_dash_profile)
}

// Simple navigation state machine.
// Each enum value represents a top-level screen in the application.
// Navigation occurs by changing the currentScreen state.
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
                val dashViewModel: DashViewModel = viewModel()
                var confirmedOrderId by rememberSaveable { mutableStateOf<Int?>(null) }
                var returnTab by rememberSaveable { mutableStateOf(Tab.HOME) }
                // only keep the entered email for the current demo session
                var loginEmail by rememberSaveable { mutableStateOf("") }

                // Stores the current state of the application's navigation state machine.
                // Compose automatically recomposes and swaps screens when this value changes.
                var currentScreen by rememberSaveable {
                    mutableStateOf(AppScreen.START)
                }

                // Checkout information is temporarily stored before navigating
                // away from the Home screen so it can be reused by the checkout flow.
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

                // State machine dispatcher.
                // The active screen is selected based on the current navigation state.
                // Each branch represents a possible application state and defines
                // the transitions to neighbouring states.
                when (currentScreen) {

                    // Initial application state.
                    // User is directed to the login flow after selecting Get Started.
                    AppScreen.START -> {
                        StartScreenContent(
                            onGetStarted = {
                                currentScreen = AppScreen.LOGIN
                            }
                        )
                    }

                    // Authentication state.
                    // Successful login transitions to HOME while registration
                    // requests transition to REGISTER.
                    AppScreen.LOGIN -> {
                        LoginScreenContent(
                            // Store the entered email for the current session and
                            // transition into the main application.
                            onLogin = { email ->
                                loginEmail = email
                                currentScreen = AppScreen.HOME
                            },
                            // Transition to the registration state.
                            onRegisterClick = {
                                currentScreen = AppScreen.REGISTER
                            },
                            onBackClick = {
                                currentScreen = AppScreen.START
                            }
                        )
                    }

                    // Account registration state.
                    // Users may return to LOGIN after registration or by selecting the login link.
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

                    // Primary application state.
                    // Hosts the AppScaffold navigation system and allows users
                    // to initiate the checkout flow.
                    AppScreen.HOME -> {

                        AppScaffold(
                            viewModel = dashViewModel,
                            initialTab = returnTab,
                            userEmail = loginEmail,
                            initialOrderId = confirmedOrderId,
                            onInitialOrderOpened = { confirmedOrderId = null },
                            // Clears temporary session data and returns the application
                            // to its initial START state.
                            onLogout = {
                                loginEmail = ""
                                returnTab = Tab.HOME
                                confirmedOrderId = null
                                currentScreen = AppScreen.START
                            },

                            // Capture checkout information before changing states.
                            // This preserves the order summary while moving from HOME
                            // to CHECKOUT.
                            onCheckout = { restaurant,
                                           address,
                                           subtotal,
                                           fee,
                                           total ->

                                checkoutRestaurant = restaurant
                                checkoutAddress = address
                                checkoutSubtotal = subtotal
                                checkoutDeliveryFee = fee
                                checkoutTotal = total

                                returnTab = Tab.CART
                                currentScreen = AppScreen.CHECKOUT
                            }
                        )
                    }

                    // Checkout state.
                    // Allows users to review their order before payment and
                    // either return to HOME or continue to CONFIRMATION.
                    AppScreen.CHECKOUT -> {
                        // Override the Android back button to follow the same
                        // navigation path as the checkout Back button.
                        BackHandler { currentScreen = AppScreen.HOME }

                        CheckoutScreen(
                            restaurantName = checkoutRestaurant,
                            address = checkoutAddress,
                            subtotal = checkoutSubtotal,
                            deliveryFee = checkoutDeliveryFee,
                            total = checkoutTotal,
                            orderMode = dashViewModel.orderMode ?: OrderMode.PICKUP,
                            // checkout now shows the original subtotal and discount separately
                            discount = (checkoutSubtotal + checkoutDeliveryFee - checkoutTotal).coerceAtLeast(0.0),

                            onBackClick = {
                                currentScreen = AppScreen.HOME
                            },

                            onPayNow = { paymentMethod, address ->
                                // Create the order only after payment confirmation.
                                // The returned order ID is used by the confirmation screen
                                // and later to open the correct order in Profile.
                                val id = dashViewModel.placeOrder(checkoutRestaurant, checkoutTotal, checkoutDeliveryFee, paymentMethod.name, address)
                                // Payment complete.
                                // Store the created order ID and transition to the
                                // confirmation state.
                                if (id != null) {
                                    confirmedOrderId = id
                                    returnTab = Tab.PROFILE
                                    currentScreen = AppScreen.CONFIRMATION
                                } else {
                                    currentScreen = AppScreen.HOME
                                }
                            }
                        )
                    }

                    // Final checkout state.
                    // Displays a successful order confirmation and provides
                    // routes back into the application.
                    AppScreen.CONFIRMATION -> {
                        // Leaving confirmation clears the temporary order reference
                        // and returns the user to the main application.
                        BackHandler { confirmedOrderId = null; currentScreen = AppScreen.HOME }
                        OrderConfirmedScreen(
                            order = dashViewModel.orders.find { it.id == confirmedOrderId },
                            onViewDetails = { currentScreen = AppScreen.HOME },
                            onHome = { confirmedOrderId = null; returnTab = Tab.HOME; currentScreen = AppScreen.HOME }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AppScaffold(
    onLogout: () -> Unit = {}, // return nothing
    onCheckout: (String, String, Double, Double, Double) -> Unit,
    viewModel: DashViewModel = viewModel(),
    initialTab: Tab = Tab.HOME,
    initialOrderId: Int? = null,
    onInitialOrderOpened: () -> Unit = {},
    userEmail: String = ""
) {
    // rotation screws this up for some reason so i need this.
    var selectedTab by rememberSaveable { mutableStateOf(initialTab) }
    var selectedOrderId by rememberSaveable { mutableStateOf(initialOrderId) }
    LaunchedEffect(initialOrderId) { if (initialOrderId != null) onInitialOrderOpened() }

    // keep the search and filters when switching tabs
    var menuSearch by rememberSaveable { mutableStateOf("") }
    var menuFilter by rememberSaveable { mutableStateOf("All") }
    var menuCategory by rememberSaveable { mutableStateOf<String?>(null) }
    var menuSort by rememberSaveable { mutableStateOf(MenuSort.RATING) }
    var showCoupons by rememberSaveable { mutableStateOf(false) }
    var selectedPromotionId by rememberSaveable { mutableStateOf<Int?>(null) }
    var filterPromotionId by rememberSaveable { mutableStateOf<Int?>(null) }
    var outletSearch by rememberSaveable { mutableStateOf("") }

    // REMEMBER scroll positions when switching tabs
    val homeListState = rememberLazyListState()
    val menuListState = rememberLazyListState()
    val outletListState = rememberLazyListState()

    // keep the food id here so outlet selection can return to the same food
    var selectedFoodId by rememberSaveable { mutableStateOf<Int?>(null) }
    var showOutlets by rememberSaveable { mutableStateOf(false) }

    // only change the actual order method after the user confirms an outlet
    var pendingMode by rememberSaveable { mutableStateOf<OrderMode?>(null) }
    var pendingOutletId by rememberSaveable { mutableStateOf<Int?>(null) }
    var openMenuAfterOutlet by rememberSaveable { mutableStateOf(false) }

    val state by viewModel.state.collectAsState() // observe state from dashviewmodel
    val current = state
    val data = (current as? UiState.Ready)?.data
    val foods = if (data != null) viewModel.getFoods(data) else emptyList()
    val promotions = if (data != null) viewModel.getPromotions(data) else emptyList()
    val selectedPromotion = promotions.find { it.id == selectedPromotionId }
    val filterPromotion = promotions.find { it.id == filterPromotionId }
    val menuFoods = if (data != null && filterPromotion != null) viewModel.promotionFoods(data, filterPromotion) else foods
    val couponResult = viewModel.couponResult(data, viewModel.appliedCoupon)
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

    // prepare and open outlet selection screen
    fun openOutlets(mode: OrderMode?) {
        pendingMode = mode ?: viewModel.orderMode
        outletSearch = ""
        outletListState.requestScrollToItem(0)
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
        if (!viewModel.selectRestaurant(outlet, mode)) return
        if (openMenuAfterOutlet) {
            filterPromotionId = null
            showCoupons = false
            selectedTab = Tab.MENU
        }
        closeOutlets()
    }

    // close the extra screen first before going back to home
    BackHandler(enabled = selectedOrderId != null || showOutlets || selectedFoodId != null || selectedPromotionId != null || (selectedTab == Tab.MENU && showCoupons) || selectedTab != Tab.HOME) {
        when {
            selectedOrderId != null -> selectedOrderId = null
            showOutlets -> closeOutlets()
            selectedFoodId != null -> selectedFoodId = null
            selectedPromotionId != null -> selectedPromotionId = null
            selectedTab == Tab.MENU && showCoupons -> showCoupons = false
            else -> selectedTab = Tab.HOME
        }
    }

    Scaffold(
        bottomBar = {
            // only show the navigation bar on the four main pages
            if (selectedOrderId == null && !showOutlets && selectedFoodId == null && selectedPromotionId == null) {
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
            if (selectedOrderId != null) {
                OrderDetailsScreen(
                    order = viewModel.orders.find { it.id == selectedOrderId },
                    onBack = { selectedOrderId = null }
                )
            } else if (showOutlets) {
                val restaurants = if (data != null) {
                    viewModel.getRestaurants(data, pendingMode, selectedFoodId)
                } else emptyList()

                OutletSelectionScreen(
                    restaurants = restaurants,
                    selectedRestaurantId = viewModel.selectedRestaurantId,
                    orderMode = pendingMode,
                    onChangeOrderMode = { pendingMode = it; outletListState.requestScrollToItem(0) },
                    coordinates = viewModel.userCoordinates,
                    onLocationChanged = { viewModel.userCoordinates = it },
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
            } else if (selectedPromotionId != null) {
                PromotionDetailScreen(
                    promotion = selectedPromotion,
                    categories = data?.categories.orEmpty(), foods = data?.foods.orEmpty(), restaurants = data?.restaurants.orEmpty(),
                    menuItems = data?.menuItems.orEmpty(),
                    onBack = { selectedPromotionId = null },
                    onBrowse = {
                        // keep the coupon selected even before the user adds food
                        selectedPromotion?.coupon?.let { viewModel.appliedCoupon = it.code }
                        filterPromotionId = if (selectedPromotion?.coupon != null) selectedPromotionId else null
                        selectedPromotionId = null
                        selectedTab = Tab.MENU
                        showCoupons = false
                        menuSearch = ""
                        menuFilter = "All"
                        menuCategory = null
                        menuListState.requestScrollToItem(0)
                    }
                )
            } else if (selectedFoodId != null) {
                val food = (if (selectedTab == Tab.MENU && filterPromotion != null) menuFoods else foods).find { it.id == selectedFoodId }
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
                        if (errorMessage != null) Button(onClick = { viewModel.load() }) { Icon(painterResource(R.drawable.ic_dash_refresh), contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Retry") }
                        TextButton(onClick = { selectedFoodId = null }) { Icon(painterResource(R.drawable.ic_dash_back), contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Back") }
                    }
                }
            } else {
                when (selectedTab) {
                    Tab.HOME -> HomeScreen(
                        outletLabel = outletLabel,
                        onBrowseMenu = { filterPromotionId = null; showCoupons = false; selectedTab = Tab.MENU },
                        onSelectOutlet = { openOutlets(it) },
                        promotions = if (data != null) viewModel.getHomePromotions(data) else emptyList(),
                        topFoods = viewModel.getTopRatedFoods(foods),
                        onSelectFood = { selectedFoodId = it.id },
                        onSelectPromotion = { selectedPromotionId = it.id },
                        isLoading = current is UiState.Loading,
                        errorMessage = errorMessage,
                        onRetry = { viewModel.load() },
                        listState = homeListState
                    )

                    Tab.MENU -> if (showCoupons) {
                        CouponScreen(promotions.filter { it.coupon != null }, { selectedPromotionId = it.id }, { showCoupons = false },
                            current is UiState.Loading, errorMessage, { viewModel.load() },
                            foods = data?.foods.orEmpty(), restaurants = data?.restaurants.orEmpty(),
                            menuItems = data?.menuItems.orEmpty(), categories = data?.categories.orEmpty())
                    } else MenuScreen(
                        foods = menuFoods,
                        onBrowseCoupons = { showCoupons = true },
                        offerLabel = filterPromotion?.title,
                        onClearOffer = { filterPromotionId = null; menuListState.requestScrollToItem(0) },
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
                                // reset the scroll when the new list is shown
                                menuListState.requestScrollToItem(0)
                            }
                        },
                        sort = menuSort,
                        canSortByDistance = viewModel.userCoordinates != null && viewModel.selectedRestaurantId == null,
                        onSortChange = { sort ->
                            if (menuSort != sort) {
                                menuSort = sort
                                // reset the scroll when the new list is shown
                                menuListState.requestScrollToItem(0)
                            }
                        }
                    )

                    Tab.CART -> CartScreen(
                        cartItems = viewModel.cartItems,
                        selectedRestaurantName = selectedRestaurant?.name ?: "No outlet selected",
                        orderMode = viewModel.orderMode,
                        appliedCoupon = viewModel.appliedCoupon,
                        couponResult = couponResult,
                        onApplyCoupon = { viewModel.applyCoupon(data, it) },
                        onRemoveCoupon = { viewModel.appliedCoupon = null },
                        canCheckout = viewModel.cartProblem(data) == null,
                        cartChecked = viewModel.cartChecked,
                        cartIssues = viewModel.cartIssues(data),
                        cartProblem = viewModel.cartProblem(data),
                        checking = current is UiState.Loading,
                        checkError = errorMessage,
                        onCheckOrder = { viewModel.load(checkCart = true) },
                        onAcceptPrices = { if (data != null) viewModel.acceptCartPrices(data) },
                        outletDeliveryFee = (selectedRestaurant?.deliveryFeeCents ?: 0) / 100.0,
                        onChangeOutlet = { openOutlets(null) },
                        onUpdateQuantity = { foodId, delta -> viewModel.updateQuantity(foodId, delta) },
                        onRemoveItem = { viewModel.removeItem(it) },
                        onBrowseMenu = { filterPromotionId = null; showCoupons = false; selectedTab = Tab.MENU },
                        onProceedToCheckout = { subtotal, deliveryFee, total ->
                            if (selectedRestaurant != null && viewModel.cartChecked && viewModel.cartProblem((viewModel.state.value as? UiState.Ready)?.data) == null) {
                                onCheckout(
                                    selectedRestaurant.name,
                                    // use the selected outlet address for takeaway
                                    selectedRestaurant.address,
                                    subtotal,
                                    deliveryFee,
                                    total
                                )
                            }
                        }
                    )

                    Tab.PROFILE -> ProfileScreen(
                        // use the part before the at sign as a display name for now
                        userName = userEmail.substringBefore("@").ifBlank { "Guest" },
                        userEmail = userEmail,
                        orders = viewModel.orders,
                        faqs = SampleData.faqs,
                        onSelectOrder = { selectedOrderId = it.id },
                        onBrowseMenu = { filterPromotionId = null; showCoupons = false; selectedTab = Tab.MENU },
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
    if (data != null && pendingOutlet != null && mode != null) {
        val change = viewModel.previewCartChange(data, pendingOutlet, mode)
        // show what will change before touching the cart
        AlertDialog(
            onDismissRequest = { pendingOutletId = null },
            title = { Text("Change your order?") },
            text = {
                Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                    Text("${pendingOutlet.name} - ${mode.label}")
                    change.original.forEach { old ->
                        val new = change.updated.find { it.food.id == old.food.id }
                        Text(if (new == null) "${old.food.name} x${old.quantity} - will be removed"
                        else "${old.food.name} x${old.quantity}: $${String.format("%.2f", old.food.price)} to $${String.format("%.2f", new.food.price)} each")
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Subtotal: $${String.format("%.2f", change.oldSubtotal)} to $${String.format("%.2f", change.newSubtotal)}")
                    Text("Delivery fee: $${String.format("%.2f", change.oldFee)} to $${String.format("%.2f", change.newFee)}")
                    Text("Total before discounts: $${String.format("%.2f", change.oldSubtotal + change.oldFee)} to $${String.format("%.2f", change.newSubtotal + change.newFee)}")
                    if (viewModel.appliedCoupon != null) Text("Your coupon will be checked again")
                }
            },
            confirmButton = {
                Button(enabled = isOutletOpen(pendingOutlet), onClick = { chooseOutlet(pendingOutlet, mode) }) { Text("Change") }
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



@Preview(showBackground = true)
@Composable
fun LoadingSkeletonPreview() {
    ScaffoldingTheme {
        LoadingSkeleton()
    }
}

