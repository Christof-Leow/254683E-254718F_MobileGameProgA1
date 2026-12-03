package com.nyp.scaffoldingapp.ui.pages

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.ui.res.painterResource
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
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import com.nyp.scaffoldingapp.data.OutletSort
import com.nyp.scaffoldingapp.data.UserCoordinates
import com.nyp.scaffoldingapp.data.sortOutlets
import com.nyp.scaffoldingapp.ui.components.OutletLocation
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

// choose an outlet and order method before ordering
@Composable
fun OutletSelectionScreen(
    restaurants: List<Restaurant>,
    selectedRestaurantId: Int?,
    orderMode: OrderMode?,
    onChangeOrderMode: (OrderMode) -> Unit,
    onSelectRestaurant: (Restaurant) -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onRetry: () -> Unit = {},
    query: String = "",
    onQueryChange: (String) -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    onBack: () -> Unit = {},
    onBrowseAll: (() -> Unit)? = null,
    coordinates: UserCoordinates? = null,
    onLocationChanged: (UserCoordinates?) -> Unit = {}
) {
    var sort by rememberSaveable { mutableStateOf(OutletSort.NAME) }
    var showSort by remember { mutableStateOf(false) }
    val options = OutletSort.entries.filter {
        when (it) {
            // i think just determine which sorting options should be avaliable
            OutletSort.NEAREST, OutletSort.FURTHEST -> coordinates != null
            OutletSort.PRICE, OutletSort.TOTAL -> restaurants.any { r -> r.foodPrice != null || r.compatibleSubtotal != null } && orderMode != null
            else -> true
        }
    }
    val actualSort = if (sort in options) sort else OutletSort.NAME
    val filtered = sortOutlets(restaurants, actualSort).filter {
        it.name.contains(query, ignoreCase = true) ||
                it.address.contains(query, ignoreCase = true)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            OutlinedButton(onClick = onBack) { Icon(painterResource(R.drawable.ic_dash_back), contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Back") }
            if (onBrowseAll != null) {
                OutlinedButton(onClick = onBrowseAll) { Text("Browse All Outlets") }
            }
        }

        Text(
            text = "Select an Outlet",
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
                        Icon(painterResource(if (mode == OrderMode.DELIVERY) R.drawable.ic_dash_delivery else R.drawable.ic_dash_pickup), contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(mode.label)
                    }
                } else {
                    OutlinedButton(
                        onClick = { onChangeOrderMode(mode) },
                        enabled = !isLoading && errorMessage == null,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(painterResource(if (mode == OrderMode.DELIVERY) R.drawable.ic_dash_delivery else R.drawable.ic_dash_pickup), contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(mode.label)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (orderMode == null) Text("Choose delivery or takeaway first")
        OutletLocation(coordinates, onLocationChanged)
        Box {
            OutlinedButton(onClick = { showSort = true }) { Icon(painterResource(R.drawable.ic_dash_sort), contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Sort: ${actualSort.label}") }
            DropdownMenu(expanded = showSort, onDismissRequest = { showSort = false }) {
                options.forEach { option ->
                    DropdownMenuItem(text = { Text(option.label) }, onClick = {
                        sort = option
                        showSort = false
                        listState.requestScrollToItem(0)
                    })
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text("Search location e.g. Ang Mo Kio") },
            leadingIcon = { Icon(painterResource(R.drawable.ic_dash_search), contentDescription = null, modifier = Modifier.size(18.dp)) },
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
                    Icon(painterResource(R.drawable.ic_dash_refresh), contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Retry")
                }
            }

        } else if (restaurants.isEmpty()) {

            Text(
                text = "No outlets are available for this selection.",
                modifier = Modifier.padding(top = 24.dp)
            )

        } else if (filtered.isEmpty()) {
            Text(
                text = "No outlets match \"$query\".",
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
                                fallbackRes = R.drawable.ic_dash_store_placeholder,
                                contentDescription = outlet.name,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            if (outlet.promoTag.isNotBlank()) Text(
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
                            Row(Modifier.padding(top = 4.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(painterResource(R.drawable.ic_dash_clock), contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(if (outlet.hours.substringBefore(" - ") == outlet.hours.substringAfter(" - ") && " - " in outlet.hours) "Open 24 hours" else "Opening hours: ${outlet.hours}", style = MaterialTheme.typography.bodySmall)
                            }

                            HorizontalDivider(Modifier.padding(vertical = 8.dp))
                            Text(if (outlet.isOpen) "Open" else "Closed", fontWeight = FontWeight.Bold)
                            Text(outlet.distanceKm?.let { "Estimated distance: ${String.format("%.1f", it)} km" } ?: "Use your location to see the distance")
                            if (orderMode == OrderMode.DELIVERY) {
                                Text("Delivery fee: $${String.format("%.2f", outlet.deliveryFee)}")
                                val distance = outlet.distanceKm
                                Text(when {
                                    distance == null -> "Delivery range not checked yet"
                                    distance > outlet.deliveryRadiusKm -> "You may be too far from this outlet for delivery"
                                    else -> "You appear to be within delivery range"
                                }, style = MaterialTheme.typography.bodySmall)
                            }
                            outlet.foodPrice?.let { Text("Food price: $${String.format("%.2f", it)}") }
                            outlet.compatibleSubtotal?.let { Text("Cart subtotal at this outlet: $${String.format("%.2f", it)}") }
                            if (outlet.removedCount > 0) Text("${outlet.removedCount} food types unavailable from your cart")
                            val price = outlet.foodPrice ?: outlet.compatibleSubtotal
                            if (price != null && orderMode != null) Text("Estimated total: $${String.format("%.2f", price + outlet.deliveryFee)}")
                            HorizontalDivider(Modifier.padding(vertical = 10.dp))
                            Button(
                                onClick = { onSelectRestaurant(outlet) },
                                enabled = orderMode != null && outlet.isOpen,
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(if (!outlet.isOpen) "Closed" else if (isSelected) "Use this outlet" else "Select outlet") }
                        }
                    }
                }
            }
        }
    }
}

// preview for outlet selection
@Preview(showBackground = true)
@Composable
fun OutletSelectionScreenPreview() {
    ScaffoldingTheme {
        OutletSelectionScreen(
            restaurants = SampleData.restaurants,
            selectedRestaurantId = 1,
            orderMode = OrderMode.DELIVERY,
            onChangeOrderMode = {},
            onSelectRestaurant = {}
        )
    }
}