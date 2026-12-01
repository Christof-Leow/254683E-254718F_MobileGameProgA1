package com.nyp.scaffoldingapp.ui.pages

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nyp.scaffoldingapp.data.OrderMode
import com.nyp.scaffoldingapp.ui.theme.ScaffoldingTheme

// home is a landing page instead of the full food menu
@Composable
fun HomeScreen(
    outletLabel: String,
    onBrowseMenu: () -> Unit,
    onSelectOutlet: (OrderMode?) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
        Button(onClick = onBrowseMenu, modifier = Modifier.fillMaxWidth()) {
            Text("Browse Menu")
        }
    }
}

@Preview(showBackground = true)
@Composable
fun HomeScreenPreview() {
    ScaffoldingTheme {
        HomeScreen("Select an outlet", {}, {})
    }
}
