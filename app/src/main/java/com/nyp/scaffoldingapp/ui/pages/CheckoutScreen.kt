package com.nyp.scaffoldingapp.ui.pages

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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

import com.nyp.scaffoldingapp.ui.theme.ScaffoldingTheme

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
    onPayNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    var paymentMethod by remember {
        mutableStateOf(PaymentMethod.CASH)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {

        TextButton(
            onClick = onBackClick
        ) {
            Text("← Back")
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Checkout",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Confirm & Pay",
            style = MaterialTheme.typography.titleMedium
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Location",
            fontWeight = FontWeight.Bold
        )

        Text(address)

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Restaurant",
            fontWeight = FontWeight.Bold
        )

        Text(restaurantName)

        Spacer(modifier = Modifier.height(24.dp))

        HorizontalDivider()

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Order Summary",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Subtotal")

            Text(
                "$${String.format("%.2f", subtotal)}"
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Delivery Fee")

            Text(
                "$${String.format("%.2f", deliveryFee)}"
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
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "$${String.format("%.2f", total)}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        Text(
            text = "Payment Method",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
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
                text = "Cash on Delivery"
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
                text = "Credit Card"
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        Button(
            onClick = onPayNow,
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
            onPayNow = {}
        )
    }
}