package com.nyp.scaffoldingapp.ui.pages

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.AlertDialog
import com.nyp.scaffoldingapp.data.CouponResult
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nyp.scaffoldingapp.data.CartItem
import com.nyp.scaffoldingapp.data.OrderMode
import com.nyp.scaffoldingapp.data.SampleData
import com.nyp.scaffoldingapp.ui.theme.ScaffoldingTheme
import com.nyp.scaffoldingapp.ui.components.OnlineImage

// cart screen showing selected outlet items and proceed button
@Composable
fun CartScreen(
    cartItems: List<CartItem>,
    selectedRestaurantName: String,
    orderMode: OrderMode?,
    appliedCoupon: String?,
    onUpdateQuantity: (Int, Int) -> Unit,
    onRemoveItem: (Int) -> Unit,
    onBrowseMenu: () -> Unit,
    onProceedToCheckout: (
        Double,  // subtotal
        Double,  // deliveryFee
        Double   // total
    ) -> Unit,
    modifier: Modifier = Modifier,
    outletDeliveryFee: Double = 2.50,
    onChangeOutlet: (() -> Unit)? = null,
    couponResult: CouponResult = CouponResult(),
    onApplyCoupon: (String) -> CouponResult = { CouponResult(message = "Coupon unavailable") },
    onRemoveCoupon: () -> Unit = {},
    canCheckout: Boolean = true
) {
    val subtotal = cartItems.sumOf { it.food.price * it.quantity }
    val deliveryFee = if (orderMode == OrderMode.DELIVERY && cartItems.isNotEmpty()) outletDeliveryFee else 0.0
    // check the discount again whenever the cart changes
    val discount = if (couponResult.valid) couponResult.discountCents / 100.0 else 0.0
    var showCoupon by rememberSaveable { mutableStateOf(false) }
    var couponInput by rememberSaveable { mutableStateOf("") }
    var couponError by rememberSaveable { mutableStateOf("") }
    val total = (subtotal - discount + deliveryFee).coerceAtLeast(0.0)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Your Cart",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = if (orderMode == null) selectedRestaurantName else "${orderMode.label} • $selectedRestaurantName",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary
        )

        if (onChangeOutlet != null) TextButton(onClick = onChangeOutlet) { Text("Change outlet or order method") }
        Spacer(modifier = Modifier.height(12.dp))

        if (cartItems.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("ur cart empty", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Button(onClick = onBrowseMenu) {
                    Text("Browse Menu")
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                items(cartItems, key = { it.food.id }) { item ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OnlineImage(
                                imageUrl = item.food.imageUrl,
                                fallbackRes = item.food.imageRes,
                                contentDescription = item.food.name,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.food.name, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "$${String.format("%.2f", item.food.price)}",
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedButton(onClick = { onUpdateQuantity(item.food.id, -1) }) { Text("-") }
                                    Text("${item.quantity}", modifier = Modifier.padding(horizontal = 10.dp))
                                    OutlinedButton(onClick = { onUpdateQuantity(item.food.id, 1) }) { Text("+") }
                                }
                            }
                            TextButton(onClick = { onRemoveItem(item.food.id) }) {
                                Text("Remove")
                            }
                        }
                    }
                }
            }

            Column(modifier = Modifier.padding(vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { couponInput = appliedCoupon.orEmpty(); couponError = ""; showCoupon = true }) {
                        Text(if (appliedCoupon == null) "Add coupon" else "Change coupon")
                    }
                    if (appliedCoupon != null) TextButton(onClick = onRemoveCoupon) { Text("Remove coupon") }
                }
                if (appliedCoupon != null && couponResult.valid) Text("Applied: $appliedCoupon", color = MaterialTheme.colorScheme.primary)
                if (appliedCoupon != null && !couponResult.valid) Text(couponResult.message + ". Update your cart or remove the coupon to continue.", color = MaterialTheme.colorScheme.error)
                if (!canCheckout && (appliedCoupon == null || couponResult.valid)) Text("Order data unavailable. Try again from the menu.")
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Subtotal")
                    Text("$${String.format("%.2f", subtotal)}")
                }
                if (discount > 0.0) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Coupon ($appliedCoupon)")
                        Text("-$${String.format("%.2f", discount)}")
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${orderMode?.label ?: "Order"} Fee")
                    Text("$${String.format("%.2f", deliveryFee)}")
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("$${String.format("%.2f", total)}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    enabled = canCheckout,
                    onClick = {
                        // later i link checkout screen here later
                        onProceedToCheckout(
                            subtotal,
                            deliveryFee,
                            total
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Proceed to payment", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
    if (showCoupon) {
        AlertDialog(
            onDismissRequest = { showCoupon = false },
            title = { Text("Enter coupon") },
            text = {
                OutlinedTextField(
                    value = couponInput,
                    onValueChange = { couponInput = it; couponError = "" },
                    label = { Text("Coupon code") },
                    singleLine = true,
                    isError = couponError.isNotEmpty(),
                    supportingText = { Text(couponError) }
                )
            },
            confirmButton = {
                Button(enabled = couponInput.isNotBlank(), onClick = {
                    val result = onApplyCoupon(couponInput)
                    if (result.valid) showCoupon = false else couponError = result.message
                }) { Text("Apply") }
            },
            dismissButton = { TextButton(onClick = { showCoupon = false }) { Text("Cancel") } }
        )
    }

}

// preview for cart screen
@Preview(showBackground = true)
@Composable
fun CartScreenPreview() {
    ScaffoldingTheme {
        CartScreen(
            cartItems = listOf(
                CartItem(SampleData.foods[0], 1),
                CartItem(SampleData.foods[2], 2)
            ),
            selectedRestaurantName = "Dash & Dine @ AMK St 44",
            orderMode = OrderMode.DELIVERY,
            appliedCoupon = "ANIQCOUPON",
            couponResult = CouponResult(150, "Coupon applied", true),
            onUpdateQuantity = { _, _ -> },
            onRemoveItem = {},
            onBrowseMenu = {},
            onProceedToCheckout = { _, _, _ -> }
        )
    }
}