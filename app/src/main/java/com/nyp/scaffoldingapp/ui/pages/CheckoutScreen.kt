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
    // rememberSaveable preserves the selected payment option across
    // configuration changes such as screen rotation.
    var paymentMethod by rememberSaveable {
        mutableStateOf(PaymentMethod.CASH)
    }

    // Delivery orders require a user-entered address while takeaway
    // orders reuse the outlet address supplied by the caller.
    var deliveryAddress by rememberSaveable { mutableStateOf("") }
    // Validation rules depend on the selected fulfilment method.
    // Delivery requires an address while takeaway does not.
    val needsAddress = orderMode == OrderMode.DELIVERY
    // Performs simple client-side validation to ensure an address
    // of reasonable length is entered before payment can proceed.
    val addressError = needsAddress && deliveryAddress.isNotBlank() && deliveryAddress.trim().length < 5
    // Combines address requirements into a single flag which controls
    // whether the Pay Now button can be enabled.
    val validAddress = !needsAddress || deliveryAddress.trim().length >= 5

    // Intercepts the Android system back button and routes it through
    // the same callback as the on-screen Back button for consistency.
    BackHandler {
        onBackClick()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            // Uses theme colours rather than fixed colours so the screen
            // automatically adapts to light and dark mode.
            .background(MaterialTheme.colorScheme.background)
            // Uses a scroll state so content remains accessible on smaller
            // screens where the keyboard or address field may reduce space.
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

        // Conditional rendering displays an editable address field for
        // delivery orders and a fixed outlet address for takeaway orders.
        if (needsAddress) {
            // Material text input used for delivery addresses.
            // Validation feedback is linked through isError and supportingText.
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

        // Order totals are calculated elsewhere and displayed here so
        // users can review charges before confirming payment.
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

        // The discount is shown as a separate line item to make
        // savings visible instead of silently modifying the subtotal.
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

        // Allows users to choose between simulated payment methods.
        // The selected option is stored in paymentMethod state.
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

            // Radio buttons provide mutually exclusive selection,
            // ensuring only one payment method can be active at a time.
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
        // Payments are simulated for demonstration purposes.
        // No real payment information is collected or processed.
        Text(
            text = "Demo payment only", style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(8.dp))

        // Submits the checkout details and passes the selected payment
        // method and fulfilment address back to the navigation flow.
        Button(
            // Uses the entered delivery address when delivery is selected,
            // otherwise reuses the outlet address for takeaway orders.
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