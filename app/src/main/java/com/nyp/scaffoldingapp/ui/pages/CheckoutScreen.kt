package com.nyp.scaffoldingapp.ui.pages

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
//import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.shape.RoundedCornerShape

import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

import com.nyp.scaffoldingapp.data.OrderMode
import com.nyp.scaffoldingapp.ui.theme.ScaffoldingTheme
import androidx.activity.compose.BackHandler

enum class PaymentMethod {
    CASH,
    CARD
}

@Composable
fun CheckoutScreen(
    restaurantName: String,
    address: String,
    subtotal: Double,
    deliveryFee: Double,
    total: Double,
    onBackClick: () -> Unit,
    // return the selected payment method and address to the order history
    onPayNow: (PaymentMethod, String) -> Unit,
    modifier: Modifier = Modifier,
    orderMode: OrderMode = OrderMode.DELIVERY,
    discount: Double = 0.0
) {
    var paymentMethod by rememberSaveable {
        mutableStateOf(PaymentMethod.CASH)
    }

    // delivery needs an address but takeaway uses the outlet address
    var deliveryAddress by rememberSaveable { mutableStateOf("") }
    val needsAddress = orderMode == OrderMode.DELIVERY
    val addressError = needsAddress && deliveryAddress.isNotBlank() && deliveryAddress.trim().length < 5
    val validAddress = !needsAddress || deliveryAddress.trim().length >= 5

    BackHandler {
        onBackClick()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            // the extra address field might push the pay button off smaller screens
            .verticalScroll(rememberScrollState())
            .padding(20.dp)

    ) {

        TextButton(
            onClick = onBackClick
        ) {
            Text(
                text = "← Back",
                color = MaterialTheme.colorScheme.primary
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Checkout",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Text(
            text = "Confirm & Pay",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = if (needsAddress) "Delivery address" else "Pickup location",
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        if (needsAddress) {
            OutlinedTextField(
                value = deliveryAddress,
                onValueChange = { deliveryAddress = it },
                label = { Text("Enter delivery address") },
                modifier = Modifier.fillMaxWidth(),
                isError = addressError,
                supportingText = {
                    Text(if (addressError) "Enter at least 5 characters" else "Demo only use a sample address")
                }
            )
        } else {
            Text(address)
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Restaurant",
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Text(
            text = restaurantName,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(24.dp))

        HorizontalDivider()

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Order Summary",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Subtotal",
                color = MaterialTheme.colorScheme.onBackground
            )

            Text(
                text = "$${String.format("%.2f", subtotal)}",
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // show the discount separately instead of reducing the subtotal itself
        if (discount > 0.0) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Discount",
                    color = MaterialTheme.colorScheme.onBackground
                    )
                Text(text = "-$${String.format("%.2f", discount)}",
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (needsAddress) "Delivery Fee" else "Takeaway Fee",
                color = MaterialTheme.colorScheme.onBackground
                )

            Text(
                text = "$${String.format("%.2f", deliveryFee)}",
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        HorizontalDivider()

        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {

            Text(
                text = "Total",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            Text(
                text = "$${String.format("%.2f", total)}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        Text(
            text = "Payment Method",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {

            RadioButton(
                selected = paymentMethod == PaymentMethod.CASH,
                onClick = {
                    paymentMethod = PaymentMethod.CASH
                }
            )

            Text(
                text = if (needsAddress) "Cash on Delivery" else "Cash at Pickup",
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {

            RadioButton(
                selected = paymentMethod == PaymentMethod.CARD,
                onClick = {
                    paymentMethod = PaymentMethod.CARD
                }
            )

            Text(
                text = "Credit Card",
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
        // payment is only simulated so do not collect real card details
        Text(
            text = "Demo payment only", style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = { onPayNow(paymentMethod, if (needsAddress) deliveryAddress.trim() else address) },
            enabled = validAddress,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(14.dp)
        ) {

            Text(
                text = "Pay Now",
                fontWeight = FontWeight.Bold
            )
        }
    }
}



@Preview(showBackground = true)
@Composable
fun CheckoutScreenPreview() {

    ScaffoldingTheme {

        CheckoutScreen(
            restaurantName = "Dash & Dine @ AMK",
            address = "2 Ang Mo Kio Ave 8",
            subtotal = 5.50,
            deliveryFee = 2.50,
            total = 8.00,
            onBackClick = {},
            onPayNow = { _, _ -> }
        )
    }
}