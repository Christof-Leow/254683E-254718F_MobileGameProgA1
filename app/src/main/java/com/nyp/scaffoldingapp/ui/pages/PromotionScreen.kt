package com.nyp.scaffoldingapp.ui.pages

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nyp.scaffoldingapp.data.*
import com.nyp.scaffoldingapp.ui.theme.ScaffoldingTheme

@Composable
fun CouponScreen(promotions: List<ApiPromotion>, onSelect: (ApiPromotion) -> Unit, onBack: () -> Unit,
    isLoading: Boolean = false, error: String? = null, onRetry: () -> Unit = {}) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            TextButton(onClick = onBack) { Text("Back to food") }
            Text("Coupons", style = MaterialTheme.typography.headlineSmall)
        }
        if (isLoading) item { CircularProgressIndicator() }
        else if (error != null) item { Text(error); Button(onClick = onRetry) { Text("Retry") } }
        else if (promotions.isEmpty()) item { Text("No coupons available right now") }
        else items(promotions, key = { it.id }) { promotion ->
            Card(onClick = { onSelect(promotion) }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(promotion.title, style = MaterialTheme.typography.titleMedium)
                    Text(promotion.description)
                    Text(promotion.coupon?.code.orEmpty(), color = MaterialTheme.colorScheme.primary)
                    Text("Ends ${promotion.endDate}")
                }
            }
        }
    }
}

@Composable
fun PromotionDetailScreen(promotion: ApiPromotion?, categories: List<ApiCategory>, foods: List<ApiFood>,
    restaurants: List<ApiRestaurant>, onBack: () -> Unit, onBrowse: () -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { TextButton(onClick = onBack) { Text("Back") } }
        if (promotion == null) item { Text("This offer is unavailable") }
        else {
            item {
                Text(promotion.title, style = MaterialTheme.typography.headlineSmall)
                Text(promotion.description)
                Text("Valid until ${promotion.endDate}")
            }
            val coupon = promotion.coupon
            if (coupon != null) item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Coupon code: ${coupon.code}", style = MaterialTheme.typography.titleMedium)
                    Text(if (coupon.discountType == "PERCENTAGE") "${coupon.discountValue}% off eligible food" else "${moneyText(coupon.discountValue)} off eligible food")
                    Text("Minimum eligible spend: ${moneyText(coupon.minimumSpendCents)}")
                    coupon.maximumDiscountCents?.let { Text("Maximum discount: ${moneyText(it)}") }
                    coupon.categoryId?.let { id -> Text("Category: ${categories.find { it.id == id }?.name ?: "Unavailable category"}") }
                    coupon.foodId?.let { id -> Text("Food: ${foods.find { it.id == id }?.name ?: "Unavailable food"}") }
                    coupon.restaurantId?.let { id -> Text("Outlet: ${restaurants.find { it.id == id }?.name ?: "Unavailable outlet"}") }
                    Text(when (coupon.orderType) { "PICKUP" -> "Takeaway only"; "DELIVERY" -> "Delivery only"; else -> "Delivery and takeaway" })
                    Text("Delivery fees are excluded. One coupon per order.")
                    Text("Add food to your cart and enter this coupon code before checkout.")
                }
            }
            item { Button(onClick = onBrowse) { Text(if (coupon == null) "Browse menu" else "Browse eligible food") } }
        }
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
