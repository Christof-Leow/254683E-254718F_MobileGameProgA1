package com.nyp.scaffoldingapp.ui.pages

import androidx.compose.ui.Alignment
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import com.nyp.scaffoldingapp.R
import com.nyp.scaffoldingapp.ui.components.OnlineImage
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nyp.scaffoldingapp.data.*
import com.nyp.scaffoldingapp.ui.theme.ScaffoldingTheme

@Composable
fun CouponScreen(promotions: List<ApiPromotion>, onSelect: (ApiPromotion) -> Unit, onBack: () -> Unit,
    isLoading: Boolean = false, error: String? = null, onRetry: () -> Unit = {},
    foods: List<ApiFood> = emptyList(), restaurants: List<ApiRestaurant> = emptyList(),
    menuItems: List<ApiMenuItem> = emptyList(), categories: List<ApiCategory> = emptyList()) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            TextButton(onClick = onBack) { Text("Back to food") }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_dash_coupon), contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Coupons", style = MaterialTheme.typography.headlineSmall)
            }
        }
        if (isLoading) item { CircularProgressIndicator() }
        else if (error != null) item { Text(error); Button(onClick = onRetry) { Icon(painterResource(R.drawable.ic_dash_refresh), contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Retry") } }
        else if (promotions.isEmpty()) item { Text("No coupons available right now") }
        else items(promotions, key = { it.id }) { promotion ->
            Card(onClick = { onSelect(promotion) }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CouponFoodImages(promotion, foods, restaurants, menuItems, categories)
                    Text(promotion.title, style = MaterialTheme.typography.titleMedium)
                    Text(promotion.description)
                    HorizontalDivider(Modifier.padding(vertical = 2.dp))
                    Text(promotion.coupon?.code.orEmpty(), color = MaterialTheme.colorScheme.primary)
                    Text("Ends ${promotion.endDate}")
                }
            }
        }
    }
}

@Composable
fun PromotionDetailScreen(promotion: ApiPromotion?, categories: List<ApiCategory>, foods: List<ApiFood>,
    restaurants: List<ApiRestaurant>, onBack: () -> Unit, onBrowse: () -> Unit,
    menuItems: List<ApiMenuItem> = emptyList()) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { TextButton(onClick = onBack) { Icon(painterResource(R.drawable.ic_dash_back), contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Back") } }
        if (promotion == null) item { Text("This offer is unavailable") }
        else {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CouponFoodImages(promotion, foods, restaurants, menuItems, categories)
                    Text(promotion.title, style = MaterialTheme.typography.headlineSmall)
                    Text(promotion.description)
                    Text("Valid until ${promotion.endDate}", style = MaterialTheme.typography.bodySmall)
                }
            }
            val coupon = promotion.coupon
            if (coupon != null) item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(painterResource(R.drawable.ic_dash_coupon), contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Coupon code: ${coupon.code}", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(if (coupon.discountType == "PERCENTAGE") "${coupon.discountValue}% off eligible food" else "${moneyText(coupon.discountValue)} off eligible food")
                    HorizontalDivider(Modifier.padding(vertical = 4.dp))
                    Text("Requirements", style = MaterialTheme.typography.titleMedium)
                    Text("Minimum spend on included food: ${moneyText(coupon.minimumSpendCents)}")
                    coupon.maximumDiscountCents?.let { Text("Maximum discount: ${moneyText(it)}") }
                    coupon.categoryId?.let { id -> Text("Category: ${categories.find { it.id == id }?.name ?: "Unavailable category"}") }
                    coupon.foodId?.let { id -> Text("Food: ${foods.find { it.id == id }?.name ?: "Unavailable food"}") }
                    coupon.restaurantId?.let { id -> Text("Outlet: ${restaurants.find { it.id == id }?.name ?: "Unavailable outlet"}") }
                    Text(when (coupon.orderType) { "PICKUP" -> "Takeaway only"; "DELIVERY" -> "Delivery only"; else -> "Delivery and takeaway" })
                    HorizontalDivider(Modifier.padding(vertical = 4.dp))
                    Text("How to use", style = MaterialTheme.typography.titleMedium)
                    Text("Choose this coupon and add the food included in the offer to your cart.")
                    Text("The discount will apply once you meet the requirements.")
                    Text("Only one coupon per order. Delivery fees are not discounted.", style = MaterialTheme.typography.bodySmall)
                }
            }
            item { Button(onClick = onBrowse, modifier = Modifier.fillMaxWidth()) { Text(if (coupon == null) "Browse menu" else "Use coupon") } }
        }
    }
}

// get examples from all outlets because the user may not have picked one yet
private fun getCouponExamples(promotion: ApiPromotion, foods: List<ApiFood>,
    restaurants: List<ApiRestaurant>, menuItems: List<ApiMenuItem>, categories: List<ApiCategory>): List<ApiFood> {
    val coupon = promotion.coupon ?: return emptyList()
    return foods.filter { food ->
        food.isActive && categories.any { it.id == food.categoryId && it.isActive } &&
            couponMatchesFood(coupon, food) && menuItems.any { item ->
                item.foodId == food.id && item.isAvailable && restaurants.any { outlet ->
                    outlet.id == item.restaurantId && outlet.isActive &&
                        ((outlet.supportsPickup && couponMatchesOrder(coupon, outlet.id, OrderMode.PICKUP)) ||
                            (outlet.supportsDelivery && item.deliveryPriceCents != null &&
                                couponMatchesOrder(coupon, outlet.id, OrderMode.DELIVERY)))
                }
            }
    }.distinctBy { it.id }
}

@Composable
private fun CouponFoodImages(promotion: ApiPromotion, foods: List<ApiFood>,
    restaurants: List<ApiRestaurant>, menuItems: List<ApiMenuItem>, categories: List<ApiCategory>) {
    // remember the random food so the images do not keep changing during recomposition
    val examples = remember(promotion, foods, restaurants, menuItems, categories) {
        getCouponExamples(promotion, foods, restaurants, menuItems, categories).shuffled().take(2)
    }
    if (examples.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            examples.forEach { food ->
                Column(Modifier.weight(1f)) {
                    OnlineImage(food.imageUrl, R.drawable.food_nasi_lemak, food.name,
                        Modifier.fillMaxWidth().height(120.dp).clip(MaterialTheme.shapes.medium))
                    Text(food.name, style = MaterialTheme.typography.bodySmall,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        Text("Eligible food examples", style = MaterialTheme.typography.labelSmall)
    }
}

private val previewOffer = ApiPromotion(1, "15% off", "Selected food", "", "2026-11-01", "2027-06-30", true, true,
    ApiCoupon("DEMO", "PERCENTAGE", 15, 500, 500, null, null, null, "ALL"))

@Preview(showBackground = true)
@Composable
fun CouponScreenPreview() { ScaffoldingTheme { CouponScreen(listOf(previewOffer), {}, {}) } }

@Preview(showBackground = true)
@Composable
fun PromotionDetailPreview() { ScaffoldingTheme { PromotionDetailScreen(previewOffer, emptyList(), emptyList(), emptyList(), {}, {}) } }

@Preview(showBackground = true)
@Composable
private fun CouponFoodImagesPreview() {
    ScaffoldingTheme {
        CouponFoodImages(previewOffer,
            listOf(ApiFood(1, 1, "Nasi Lemak", "", "", true, false, emptyList(), 4.8, true)),
            listOf(ApiRestaurant(1, "Outlet", "", "", 0.0, 0.0, "", "00:00", "00:00", true, true, 250, 5.0, true)),
            listOf(ApiMenuItem(1, 1, 1, 500, 550, 15, true)),
            listOf(ApiCategory(1, "Malay Cuisine", 1, true)))
    }
}
