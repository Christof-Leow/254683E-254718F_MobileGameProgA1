package com.nyp.scaffoldingapp.ui.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nyp.scaffoldingapp.data.OrderMode
import com.nyp.scaffoldingapp.data.Restaurant
import com.nyp.scaffoldingapp.data.SampleData
import com.nyp.scaffoldingapp.ui.theme.ScaffoldingTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Alignment

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState

// images
import androidx.compose.ui.draw.clip
import com.nyp.scaffoldingapp.R
import com.nyp.scaffoldingapp.ui.components.OnlineImage

// screen for searching nearby outlets and toggling delivery or pickup
@Composable
fun NearbyScreen(
    restaurants: List<Restaurant>,
    selectedRestaurantId: Int,
    orderMode: OrderMode,
    onChangeOrderMode: (OrderMode) -> Unit,
    onSelectRestaurant: (Restaurant) -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onRetry: () -> Unit = {},
    query: String = "",
    onQueryChange: (String) -> Unit = {},
    listState: LazyListState = rememberLazyListState()
) {
    val filtered = restaurants.filter {
        it.name.contains(query, ignoreCase = true) ||
                it.address.contains(query, ignoreCase = true)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Nearby Restaurants",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(10.dp))

        // delivery vs pickup toggle buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OrderMode.entries.forEach { mode ->
                if (orderMode == mode) {
                    Button(
                        onClick = { onChangeOrderMode(mode) },
                        enabled = !isLoading && errorMessage == null,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(mode.label)
                    }
                } else {
                    OutlinedButton(
                        onClick = { onChangeOrderMode(mode) },
                        enabled = !isLoading && errorMessage == null,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(mode.label)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text("Search location e.g. Ang Mo Kio") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        // only show loading for the restaurant list
        if (isLoading) {

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                for (i in 0 until 3) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant
                            )
                    )
                }
            }

        } else if (errorMessage != null) {

            // show error if the restaurant data could not load
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(errorMessage)

                Spacer(modifier = Modifier.height(12.dp))

                Button(onClick = onRetry) {
                    Text("Retry")
                }
            }

        } else if (restaurants.isEmpty()) {

            Text(
                text = "No outlets are available right now.",
                modifier = Modifier.padding(top = 24.dp)
            )

        } else if (filtered.isEmpty()) {
            Text(
                text = "No nearby outlets match \"$query\".",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(top = 24.dp)
            )
        } else {
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(filtered, key = { it.id }) { outlet ->
                    val isSelected = outlet.id == selectedRestaurantId
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {

                            // show the outlet image
                            OnlineImage(
                                imageUrl = outlet.imageUrl,
                                fallbackRes = R.drawable.ic_launcher_foreground,
                                contentDescription = outlet.name,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = outlet.promoTag,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = outlet.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                            Text(
                                text = outlet.address,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${outlet.distanceKm} km away • Open ${outlet.hours}",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
                            )

                            if (isSelected) {
                                OutlinedButton(
                                    onClick = {},
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Selected Outlet") }
                            } else {
                                Button(
                                    onClick = { onSelectRestaurant(outlet) },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Select for Order") }
                            }
                        }
                    }
                }
            }
        }
    }
}

// preview for nearby outlets screen
@Preview(showBackground = true)
@Composable
fun NearbyScreenPreview() {
    ScaffoldingTheme {
        NearbyScreen(
            restaurants = SampleData.restaurants,
            selectedRestaurantId = 1,
            orderMode = OrderMode.DELIVERY,
            onChangeOrderMode = {},
            onSelectRestaurant = {}
        )
    }
}