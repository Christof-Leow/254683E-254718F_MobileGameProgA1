package com.nyp.scaffoldingapp.ui.pages

import com.nyp.scaffoldingapp.R
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nyp.scaffoldingapp.data.*
import com.nyp.scaffoldingapp.ui.theme.ScaffoldingTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun money(amount: Double) = String.format(Locale.US, "$%.2f", amount)
private fun orderDate(order: Order) = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(order.placedAt))

@Composable
fun OrderSummaryCard(order: Order, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Order #${order.id}", style = MaterialTheme.typography.titleMedium)
            Text(order.restaurantName)
            Text("${order.mode.label} | ${order.itemCount} items | ${money(order.total)}")
            Text(orderDate(order), style = MaterialTheme.typography.bodySmall)
            Text(orderStatusLabel(order.mode), color = MaterialTheme.colorScheme.primary)
            Text("View details")
        }
    }
}

@Composable
fun OrderDetailsScreen(order: Order?, onBack: () -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { TextButton(onClick = onBack) { Icon(painterResource(R.drawable.ic_dash_back), contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Back") } }
        if (order == null) {
            item { Text("Order not found") }
        } else {
            item {
                Text("Order #${order.id}", style = MaterialTheme.typography.headlineMedium)
                Text(order.restaurantName)
                Text("${order.mode.label} | ${orderDate(order)}")
                if (order.address.isNotBlank()) {
                    Text(if (order.mode == OrderMode.DELIVERY) "Delivery address" else "Pickup location")
                    Text(order.address)
                }
                if (order.paymentMethod.isNotBlank()) {
                    Text("Payment: ${if (order.paymentMethod == "CARD") "Credit Card" else "Cash"} (demo)")
                }
            }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(orderStatusLabel(order.mode), style = MaterialTheme.typography.titleLarge)
                        Text("Completed order for this demo", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            item {
                Text("Order summary", style = MaterialTheme.typography.titleLarge)
                order.items.forEach { item ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                        Text("${item.quantity} x ${item.food.name}", Modifier.weight(1f))
                        Text(money(item.food.price * item.quantity))
                    }
                }
                if (order.items.isNotEmpty()) {
                    OrderAmountRow("Subtotal", order.items.sumOf { it.food.price * it.quantity })
                    OrderAmountRow("Discount", -order.discount)
                    OrderAmountRow("Delivery fee", order.deliveryFee)
                }
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                OrderAmountRow("Total", order.total)
            }
        }
    }
}

@Composable
private fun OrderAmountRow(label: String, amount: Double) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label)
        Text(money(amount))
    }
}

@Composable
fun OrderConfirmedScreen(order: Order?, onViewDetails: () -> Unit, onHome: () -> Unit) {
    // use the theme background and text color since this screen is outside the scaffold
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            if (order != null) Icon(painterResource(R.drawable.ic_dash_check), contentDescription = "Order confirmed", modifier = Modifier.size(48.dp))
            Text(if (order == null) "Order unavailable" else "Order confirmed", style = MaterialTheme.typography.headlineMedium)
            if (order != null) {
                Text("Order #${order.id}")
                Text(money(order.total))
                Spacer(Modifier.height(20.dp))
                Button(onClick = onViewDetails, modifier = Modifier.fillMaxWidth()) { Text("View order details") }
            }
            OutlinedButton(onClick = onHome, modifier = Modifier.fillMaxWidth()) { Text("Back to home") }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun OrderDetailsPreview() {
    ScaffoldingTheme { OrderDetailsScreen(Order(101, "Dash & Dine Yishun", 2, 13.50, OrderMode.DELIVERY), {}) }
}

@Preview(showBackground = true)
@Composable
fun OrderConfirmedPreview() {
    ScaffoldingTheme { OrderConfirmedScreen(Order(101, "Dash & Dine Yishun", 2, 13.50), {}, {}) }
}

@Preview(showBackground = true)
@Composable
fun OrderSummaryCardPreview() {
    ScaffoldingTheme { OrderSummaryCard(Order(101, "Dash & Dine Yishun", 2, 13.50), {}) }
}
