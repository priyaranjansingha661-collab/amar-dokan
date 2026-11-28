package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.Product
import com.example.data.model.ProductCategory
import com.example.ui.components.OrderReceiptDialog
import com.example.ui.components.ProductVisualAvatar
import com.example.ui.state.AmarDokanUiModel
import com.example.ui.theme.ForestGreenPrimary
import com.example.ui.theme.HarvestAmber

@Composable
fun AdminProductsTab(
    model: AmarDokanUiModel,
    onSaveProduct: (Product) -> Unit,
    onRestock: (Product, Long) -> Unit,
    onDeleteProduct: (Product) -> Unit
) {
    var editingProduct by remember { mutableStateOf<Product?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "পণ্য ও ইনভেন্টরি (${model.products.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Button(
                    onClick = { editingProduct = Product() },
                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreenPrimary)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("নতুন পণ্য")
                }
            }
        }

        items(model.products, key = { it.id }) { product ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProductVisualAvatar(
                        imageKey = product.imageKey,
                        category = product.categoryEnum,
                        modifier = Modifier.size(52.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = product.nameBn,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${product.unit} • ৳${product.price.toInt()} • স্টক: ${product.stock}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (product.lowStock) HarvestAmber else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = { onRestock(product, 10L) }) {
                        Text("+১০ স্টক", color = ForestGreenPrimary)
                    }
                    IconButton(onClick = { editingProduct = product }) {
                        Icon(Icons.Filled.Edit, contentDescription = "সম্পাদনা")
                    }
                    IconButton(onClick = { onDeleteProduct(product) }) {
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = "মুছুন",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }

    editingProduct?.let { target ->
        ProductEditorDialog(
            initial = target,
            onDismiss = { editingProduct = null },
            onSave = { updated ->
                onSaveProduct(updated)
                editingProduct = null
            }
        )
    }
}

@Composable
private fun ProductEditorDialog(
    initial: Product,
    onDismiss: () -> Unit,
    onSave: (Product) -> Unit
) {
    var nameBn by remember { mutableStateOf(initial.nameBn) }
    var nameEn by remember { mutableStateOf(initial.nameEn) }
    var unit by remember { mutableStateOf(initial.unit.ifBlank { "১ কেজি" }) }
    var priceStr by remember { mutableStateOf(if (initial.price > 0) initial.price.toInt().toString() else "60") }
    var origPriceStr by remember { mutableStateOf(if (initial.originalPrice > 0) initial.originalPrice.toInt().toString() else "70") }
    var stockStr by remember { mutableStateOf(initial.stock.toString()) }
    var description by remember { mutableStateOf(initial.description) }
    var category by remember { mutableStateOf(initial.categoryEnum) }
    var featured by remember { mutableStateOf(initial.featured) }
    var available by remember { mutableStateOf(initial.available) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "নতুন পণ্য যোগ করুন" else "পণ্য সম্পাদনা") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = nameBn,
                    onValueChange = { nameBn = it },
                    label = { Text("বাংলা নাম") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = nameEn,
                    onValueChange = { nameEn = it },
                    label = { Text("English Name") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = unit,
                    onValueChange = { unit = it },
                    label = { Text("একক (যেমন: ১ কেজি)") },
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = priceStr,
                        onValueChange = { priceStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text("মূল্য (৳)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = origPriceStr,
                        onValueChange = { origPriceStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text("পূর্বমূল্য (৳)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = stockStr,
                    onValueChange = { stockStr = it.filter { ch -> ch.isDigit() } },
                    label = { Text("স্টক সংখ্যা") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("বিবরণ") },
                    maxLines = 2
                )
                Text("ক্যাটাগরি", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ProductCategory.entries) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.labelBn) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("ফিচার্ড পণ্য")
                    Switch(checked = featured, onCheckedChange = { featured = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("বিক্রির জন্য উপলব্ধ")
                    Switch(checked = available, onCheckedChange = { available = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val price = priceStr.toDoubleOrNull()?.coerceAtLeast(1.0) ?: 50.0
                    val orig = origPriceStr.toDoubleOrNull()?.coerceAtLeast(price) ?: price
                    val stock = stockStr.toLongOrNull() ?: 20L
                    onSave(
                        initial.copy(
                            nameBn = nameBn.ifBlank { "নতুন পণ্য" },
                            nameEn = nameEn.ifBlank { "Grocery Item" },
                            category = category.name,
                            unit = unit.ifBlank { "১ কেজি" },
                            price = price,
                            originalPrice = orig,
                            stock = stock,
                            description = description,
                            featured = featured,
                            available = available
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = ForestGreenPrimary)
            ) {
                Text("সংরক্ষণ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        }
    )
}

@Composable
fun AdminOrdersTab(
    model: AmarDokanUiModel,
    onUpdateStatus: (Order, OrderStatus, String) -> Unit,
    onReceiptCopied: () -> Unit
) {
    var statusFilter by remember { mutableStateOf<OrderStatus?>(null) }
    var receiptOrder by remember { mutableStateOf<Order?>(null) }
    val filtered = remember(model.adminOrders, statusFilter) {
        if (statusFilter == null) model.adminOrders
        else model.adminOrders.filter { it.statusEnum == statusFilter }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = statusFilter == null,
                        onClick = { statusFilter = null },
                        label = { Text("সব (${model.adminOrders.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ForestGreenPrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
                items(OrderStatus.entries) { st ->
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = if (statusFilter == st) null else st },
                        label = { Text(st.labelBn) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ForestGreenPrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }

        items(filtered, key = { it.id }) { order ->
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "অর্ডার #${order.orderNumber} • ৳${order.total.toInt()}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${order.customerName} (${order.phone})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = order.statusEnum.labelBn,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = ForestGreenPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "ঠিকানা: ${order.deliveryAddress} (${order.deliverySlot})",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(OrderStatus.entries) { next ->
                            FilterChip(
                                selected = order.statusEnum == next,
                                onClick = {
                                    if (order.statusEnum != next) {
                                        onUpdateStatus(order, next, "আমার দোকান থেকে আপডেট: ${next.labelBn}")
                                    }
                                },
                                label = { Text(next.labelBn) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(onClick = { receiptOrder = order }) {
                        Icon(Icons.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("অর্ডার রসিদ")
                    }
                }
            }
        }
    }

    receiptOrder?.let { selected ->
        OrderReceiptDialog(
            order = selected,
            storeProfile = model.storeProfile,
            onDismiss = { receiptOrder = null },
            onCopied = onReceiptCopied
        )
    }
}
