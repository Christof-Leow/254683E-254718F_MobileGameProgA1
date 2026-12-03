package com.nyp.scaffoldingapp.ui.pages

import androidx.compose.ui.draw.rotate
import androidx.compose.ui.Alignment
import com.nyp.scaffoldingapp.R
import androidx.compose.ui.res.painterResource
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nyp.scaffoldingapp.data.*
import com.nyp.scaffoldingapp.ui.theme.ScaffoldingTheme

@Composable
fun ProfileScreen(
    userName: String,
    userEmail: String,
    orders: List<Order>,
    faqs: List<FaqItem>,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
    onSelectOrder: (Order) -> Unit = {},
    onBrowseMenu: () -> Unit = {}
) {
    var expandedFaqId by rememberSaveable { mutableStateOf<Int?>(null) }
    var showLogout by rememberSaveable { mutableStateOf(false) }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text("Profile", style = MaterialTheme.typography.headlineMedium) }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(R.drawable.ic_dash_profile), contentDescription = null, modifier = Modifier.size(36.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(userName, style = MaterialTheme.typography.titleLarge)
                        Text(userEmail)
                    }
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_dash_history), contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Order history", style = MaterialTheme.typography.titleLarge)
            }
        }
        if (orders.isEmpty()) item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("No orders yet", style = MaterialTheme.typography.titleMedium)
                    Text("Your completed orders will appear here.")
                    TextButton(onClick = onBrowseMenu) { Text("Browse menu") }
                }
            }
        }
        items(orders, key = { it.id }) { order -> OrderSummaryCard(order, { onSelectOrder(order) }) }
        item { Text("FAQs", style = MaterialTheme.typography.titleLarge) }
        items(faqs, key = { "faq${it.id}" }) { faq ->
            Card(onClick = { expandedFaqId = if (expandedFaqId == faq.id) null else faq.id }, modifier = Modifier.fillMaxWidth().animateContentSize()) {
                Column(Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(faq.question, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Icon(painterResource(R.drawable.ic_dash_chevron_down), contentDescription = if (expandedFaqId == faq.id) "Collapse" else "Expand", modifier = Modifier.size(24.dp).rotate(if (expandedFaqId == faq.id) 180f else 0f))
                    }
                    AnimatedVisibility(expandedFaqId == faq.id) { Text(faq.answer, Modifier.padding(top = 8.dp)) } // animation
                }
            }
        }
        item { OutlinedButton(onClick = { showLogout = true }, modifier = Modifier.fillMaxWidth()) { Icon(painterResource(R.drawable.ic_dash_logout), contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Logout") } }
    }
    if (showLogout) AlertDialog(
        onDismissRequest = { showLogout = false },
        title = { Text("Logout?") },
        text = { Text("Your local cart and order history will be cleared.") },
        confirmButton = { TextButton(onClick = { showLogout = false; onLogout() }) { Icon(painterResource(R.drawable.ic_dash_logout), contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Logout") } },
        dismissButton = { TextButton(onClick = { showLogout = false }) { Text("Cancel") } }
    )
}

@Preview(showBackground = true)
@Composable
fun ProfileScreenPreview() {
    ScaffoldingTheme {
        ProfileScreen("Aniq", "aniq@gmail.com", listOf(Order(101, "Dash & Dine Yishun", 3, 15.18)), SampleData.faqs, {})
    }
}
