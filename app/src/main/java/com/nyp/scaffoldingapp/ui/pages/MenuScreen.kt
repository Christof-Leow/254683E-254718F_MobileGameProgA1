package com.nyp.scaffoldingapp.ui.pages

import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import com.nyp.scaffoldingapp.R
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nyp.scaffoldingapp.data.FoodItem
import com.nyp.scaffoldingapp.data.MenuSort
import com.nyp.scaffoldingapp.data.sortMenuFoods
import com.nyp.scaffoldingapp.data.SampleData
import com.nyp.scaffoldingapp.ui.components.FoodRow
import com.nyp.scaffoldingapp.ui.theme.ScaffoldingTheme
import com.nyp.scaffoldingapp.ui.components.OnlineImage
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState

// menu screen with search filters and food list
@Composable
fun MenuScreen(
    foods: List<FoodItem>,
    favouriteIds: Set<Int>,
    onToggleFavourite: (Int) -> Unit,
    onSelectFood: (FoodItem) -> Unit,
    onSelectOutlet: () -> Unit = {},
    outletLabel: String = "All outlets",
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onRetry: () -> Unit = {},
    search: String = "",
    onSearchChange: (String) -> Unit = {},
    selectedFilter: String = "All",
    onFilterChange: (String) -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    categories: List<String> = emptyList(),
    selectedCategory: String? = null,
    onCategoryChange: (String?) -> Unit = {},
    sort: MenuSort = MenuSort.RATING,
    onSortChange: (MenuSort) -> Unit = {},
    canSortByDistance: Boolean = false,
    onBrowseCoupons: () -> Unit = {},
    offerLabel: String? = null,
    onClearOffer: () -> Unit = {}
) {
    var showSort by rememberSaveable { mutableStateOf(false) }
    
    // does the little searching and filtering thing here
    // it MUST pass 3 checks = search, filter and category
    val filters = listOf("All", "Halal", "Under $5", "Favourites")
    val filtered = foods.filter { item ->
        val matchesSearch = item.name.contains(search.trim(), ignoreCase = true) ||
            item.description.contains(search.trim(), ignoreCase = true)
        val matchesFilter = when (selectedFilter) {
            "Halal" -> item.isHalal
            "Under $5" -> item.price < 5.0
            "Favourites" -> item.id in favouriteIds
            else -> true
        }
        matchesSearch && matchesFilter && (selectedCategory == null || item.category == selectedCategory)
    }

    // keep sold out food at the bottom regardless of the chosen sort
    val activeSort = if (sort == MenuSort.NEAREST && !canSortByDistance) MenuSort.RATING else sort
    val sorted = sortMenuFoods(filtered, activeSort) // from menu sort

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Menu",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Box {
                TextButton(onClick = { showSort = true }) { Icon(painterResource(R.drawable.ic_dash_sort), contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Sort: ${activeSort.label}") }
                DropdownMenu(expanded = showSort, onDismissRequest = { showSort = false }) {
                    MenuSort.entries.filter { it != MenuSort.NEAREST || canSortByDistance }.forEach { option ->
                        DropdownMenuItem(text = { Text(option.label) }, onClick = {
                            onSortChange(option)
                            showSort = false
                        })
                    }
                }
            }
        }

        TextButton(onClick = onBrowseCoupons) { Icon(painterResource(R.drawable.ic_dash_coupon), contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Browse coupons") }
        if (offerLabel != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Text(offerLabel); Text("Showing food included in this offer", style = MaterialTheme.typography.bodySmall) }
                TextButton(onClick = onClearOffer) { Text("Clear offer") }
            }
        }
        TextButton(onClick = onSelectOutlet) { Text(outletLabel + "  >") }

        OutlinedTextField(
            value = search,
            onValueChange = onSearchChange,
            placeholder = { Text("What food do you want?") },
            leadingIcon = { Icon(painterResource(R.drawable.ic_dash_search), contentDescription = null, modifier = Modifier.size(18.dp)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(10.dp))

        // categories come from the api instead of being hardcoded
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                if (selectedCategory == null) Button(onClick = { onCategoryChange(null) }) { Text("All categories") }
                else OutlinedButton(onClick = { onCategoryChange(null) }) { Text("All categories") }
            }
            items(categories, key = { it }) { category ->
                if (selectedCategory == category) Button(onClick = { onCategoryChange(category) }) { Text(category) }
                else OutlinedButton(onClick = { onCategoryChange(category) }) { Text(category) }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))

        // horizontal filter buttons
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filters) { filter ->
                if (selectedFilter == filter) {
                    Button(
                        onClick = { onFilterChange(filter) },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) { Text(filter) }
                } else {
                    OutlinedButton(
                        onClick = { onFilterChange(filter) },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) { Text(filter) }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // only show loading for the food list
        if (isLoading) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                for (i in 0 until 5) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(96.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant
                            )
                    )
                }
            }
        } else if (errorMessage != null) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(errorMessage)

                Spacer(modifier = Modifier.height(12.dp))

                Button(onClick = onRetry) {
                    Icon(painterResource(R.drawable.ic_dash_refresh), contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Retry")
                }
            }
        } else if (filtered.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("No food matches your search.", style = MaterialTheme.typography.bodyLarge)
                TextButton(onClick = {
                    onSearchChange("")
                    onFilterChange("All")
                    onCategoryChange(null)
                }) {
                    Text("Reset Filters")
                }
            }
        } else {
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(sorted, key = { it.id }) { food ->
                    FoodRow(
                        food = food,
                        isFavourite = food.id in favouriteIds,
                        onSelect = { onSelectFood(food) },
                        onToggleFavourite = { onToggleFavourite(food.id) },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }

}

// detail view when user taps a dish
@Composable
fun FoodDetailView(
    food: FoodItem,
    isFavourite: Boolean,
    onBack: () -> Unit,
    onToggleFavourite: () -> Unit,
    onAddToCart: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onChooseOutlet: () -> Unit = {},
    outletLabel: String = "All outlets"
) {
    var quantity by rememberSaveable { mutableIntStateOf(1) }
    var showAddedDialog by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            OutlinedButton(onClick = onBack) { Icon(painterResource(R.drawable.ic_dash_back), contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Back") }
            TextButton(onClick = onToggleFavourite) {
                Icon(painterResource(if (isFavourite) R.drawable.ic_dash_favourite_filled else R.drawable.ic_dash_favourite), contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(if (isFavourite) "Saved" else "Save")
            }
        }

        // scroll the food info while keeping the order button at the bottom
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Spacer(modifier = Modifier.height(12.dp))

            OnlineImage(
                imageUrl = food.imageUrl,
                fallbackRes = food.imageRes,
                contentDescription = food.name,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(16.dp))
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = food.name,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                // only choose quantity once the actual price is known
                if (!food.isStartingPrice && food.isAvailable) Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = { if (quantity > 1) quantity-- }) { Icon(painterResource(R.drawable.ic_dash_minus), contentDescription = "Decrease quantity", modifier = Modifier.size(24.dp)) }
                    Text(
                        text = "$quantity",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                    OutlinedButton(onClick = { quantity++ }) { Icon(painterResource(R.drawable.ic_dash_plus), contentDescription = "Increase quantity", modifier = Modifier.size(24.dp)) }
                }
            }

            Text(
                text = if (food.isStartingPrice || !food.isAvailable) "★ ${food.rating}" else "★ ${food.rating} • ${food.prepMins} mins prep",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 6.dp)
            )

            Text(
                text = food.description,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(top = 6.dp)
            )

            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            Text("Food information", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Text(food.category, style = MaterialTheme.typography.titleMedium)
            Text(if (food.isHalal) "Halal" else "Not marked halal")
            Text(if (food.isSpicy) "Spicy" else "Not spicy")
            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            Text("Allergens", style = MaterialTheme.typography.titleMedium)
            Text(if (food.allergens.isEmpty()) "No allergens listed" else food.allergens.joinToString(", "))
            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            Text("Order from", style = MaterialTheme.typography.titleMedium)
            Text(outletLabel)
            if (!food.isAvailable) Text("Sold out at this outlet", color = MaterialTheme.colorScheme.error)
            else if (food.isStartingPrice) Text("Available at ${food.availableOutletCount} outlet(s). Choose an outlet to see the price.")
            TextButton(onClick = onChooseOutlet) { Text("Choose outlet") }
        }
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = (if (food.isStartingPrice) "From " else "") +
                    "$${String.format("%.2f", food.price * (if (food.isStartingPrice || !food.isAvailable) 1 else quantity))}",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Button(
                onClick = {
                    if (food.isStartingPrice || !food.isAvailable) onChooseOutlet() else showAddedDialog = true
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(50.dp)
            ) {
                Text(if (food.isStartingPrice || !food.isAvailable) "Choose Outlet" else "Add To Cart", fontWeight = FontWeight.Bold)
            }
        }
    }

    // popup to confirm the quantity before adding to cart
    if (showAddedDialog && food.isAvailable && !food.isStartingPrice) {
        AlertDialog( // ALERT! (so got popup)
            onDismissRequest = { showAddedDialog = false },
            title = { Text("Add to Cart?") },
            text = { Text("Add ${quantity}x ${food.name} to your cart?") },
            confirmButton = {
                Button(onClick = {
                    showAddedDialog = false
                    onAddToCart(quantity)
                }) {
                    Text("Proceed")
                }
            }
        )
    }
}

// preview for menu screen
@Preview(showBackground = true)
@Composable
fun MenuScreenPreview() {
    ScaffoldingTheme {
        MenuScreen(
            foods = SampleData.foods,
            favouriteIds = setOf(1, 3),
            onToggleFavourite = {},
            onSelectFood = {},
            categories = SampleData.foods.map { it.category }.distinct()
        )
    }
}

// preview for food detail screen
@Preview(showBackground = true)
@Composable
fun FoodDetailPreview() {
    ScaffoldingTheme {
        FoodDetailView(
            food = SampleData.foods.first(),
            isFavourite = true,
            onBack = {},
            onToggleFavourite = {},
            onAddToCart = {}
        )
    }
}