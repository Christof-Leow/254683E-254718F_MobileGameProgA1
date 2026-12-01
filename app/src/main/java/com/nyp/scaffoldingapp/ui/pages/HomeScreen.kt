package com.nyp.scaffoldingapp.ui.pages

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nyp.scaffoldingapp.R
import com.nyp.scaffoldingapp.data.*
import com.nyp.scaffoldingapp.ui.components.OnlineImage
import com.nyp.scaffoldingapp.ui.theme.ScaffoldingTheme

// home is a landing page instead of the full food menu
@Composable
fun HomeScreen(
    outletLabel: String,
    onBrowseMenu: () -> Unit,
    onSelectOutlet: (OrderMode?) -> Unit,
    modifier: Modifier = Modifier,
    promotions: List<ApiPromotion> = emptyList(),
    topFoods: List<FoodItem> = emptyList(),
    activeOrder: Order? = null,
    onSelectFood: (FoodItem) -> Unit = {},
    onTrackOrder: () -> Unit = {},
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onRetry: () -> Unit = {},
    listState: LazyListState = rememberLazyListState()
) {
    // save the id instead of the whole promotion so rotation still works
    var selectedPromotionId by rememberSaveable { mutableStateOf<Int?>(null) }
    val selectedPromotion = promotions.find { it.id == selectedPromotionId }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Dash & Dine", style = MaterialTheme.typography.headlineMedium)
                Text("What are you craving today?")
                OutlinedButton(onClick = { onSelectOutlet(null) }, modifier = Modifier.fillMaxWidth()) {
                    Text(outletLabel)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { onSelectOutlet(OrderMode.DELIVERY) }, modifier = Modifier.weight(1f)) {
                        Text("Delivery")
                    }
                    Button(onClick = { onSelectOutlet(OrderMode.PICKUP) }, modifier = Modifier.weight(1f)) {
                        Text("Takeaway")
                    }
                }
                TextButton(onClick = onBrowseMenu, modifier = Modifier.align(Alignment.End)) {
                    Text("Browse full menu")
                }
            }
        }
        if (activeOrder != null) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Your active order", style = MaterialTheme.typography.titleMedium)
                        Text("Order #${activeOrder.id} · ${activeOrder.restaurantName}")
                        Text(activeOrder.status.label)
                        TextButton(onClick = onTrackOrder) { Text("Track order") }
                    }
                }
            }
        }
        item { Text("Promotions", style = MaterialTheme.typography.titleLarge) }
        // only the online sections need to wait for the api
        if (isLoading) {
            item { HomeLoadingRow() }
        } else if (errorMessage != null) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(errorMessage)
                    OutlinedButton(onClick = onRetry) { Text("Retry") }
                }
            }
        } else if (promotions.isEmpty()) {
            item { Text("No promotions available right now") }
        } else {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(promotions, key = { it.id }) { promotion ->
                        HomePromotionCard(promotion, { selectedPromotionId = promotion.id })
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Top Rated Picks", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                TextButton(onClick = onBrowseMenu) { Text("View menu") }
            }
        }
        if (isLoading) {
            item { HomeLoadingRow() }
        } else if (errorMessage != null) {
            item { Text("Food is unavailable until the data is loaded") }
        } else if (topFoods.isEmpty()) {
            item { Text("No food available for this outlet and order method") }
        } else {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(topFoods, key = { it.id }) { food ->
                        HomeFoodCard(food, { onSelectFood(food) })
                    }
                }
            }
        }
        item {
            // the actual game and rewards will be added in assignment 2
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Dash for Discounts", style = MaterialTheme.typography.titleLarge)
                    Text("Play a minigame and earn discounts on your food")
                    Text("Coming soon", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }

    // show the offer first without applying a coupon to the cart
    if (selectedPromotion != null) {
        AlertDialog(
            onDismissRequest = { selectedPromotionId = null },
            title = { Text(selectedPromotion.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(selectedPromotion.description)
                    Text("Ends ${selectedPromotion.endDate}")
                    val coupon = selectedPromotion.coupon
                    if (coupon != null) Text("Coupon code: ${coupon.code}")
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedPromotionId = null; onBrowseMenu() }) { Text("Browse menu") }
            },
            dismissButton = { TextButton(onClick = { selectedPromotionId = null }) { Text("Close") } }
        )
    }
}

@Composable
fun HomePromotionCard(promotion: ApiPromotion, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(onClick = onClick, modifier = modifier.width(280.dp)) {
        Column {
            // some promotions do not have an image yet so just show the text
            if (promotion.imageUrl.isNotBlank()) {
                OnlineImage(promotion.imageUrl, R.drawable.banner_food, promotion.title, Modifier.fillMaxWidth().height(100.dp))
            }
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(promotion.title, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(promotion.description, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text("View offer", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun HomeFoodCard(food: FoodItem, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(onClick = onClick, modifier = modifier.width(160.dp)) {
        Column {
            OnlineImage(food.imageUrl, food.imageRes, food.name, Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)))
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(food.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Rating ${food.rating}")
                Text((if (food.isStartingPrice) "From " else "") + "$" + String.format("%.2f", food.price), color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
fun HomeLoadingRow() {
    Row(Modifier.fillMaxWidth().height(120.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        CircularProgressIndicator()
    }
}

private val previewPromotion = ApiPromotion(1, "15% off Malay cuisine", "Enjoy a discount on selected food", "", "2026-11-01", "2027-06-30", true, true, null)

@Preview(showBackground = true)
@Composable
fun HomeScreenPreview() {
    ScaffoldingTheme {
        HomeScreen("Select an outlet", {}, {}, promotions = listOf(previewPromotion), topFoods = SampleData.foods)
    }
}

@Preview(showBackground = true)
@Composable
fun HomePromotionCardPreview() {
    ScaffoldingTheme { HomePromotionCard(previewPromotion, {}) }
}

@Preview(showBackground = true)
@Composable
fun HomeFoodCardPreview() {
    ScaffoldingTheme { HomeFoodCard(SampleData.foods.first(), {}) }
}

@Preview(showBackground = true)
@Composable
fun HomeLoadingRowPreview() {
    ScaffoldingTheme { HomeLoadingRow() }
}
