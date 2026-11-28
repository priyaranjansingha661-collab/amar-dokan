package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.ui.components.OrderReceiptDialog
import com.example.ui.state.AmarDokanUiModel
import com.example.ui.theme.ForestGreenPrimary
import com.example.ui.theme.HarvestAmber
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun CustomerOrdersScreen(
    model: AmarDokanUiModel,
    onCancelOrder: (String) -> Unit,
    onReceiptCopied: () -> Unit
) {
    var receiptOrder by remember { mutableStateOf<Order?>(null) }

    if (model.customerOrders.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Filled.LocalShipping,
                    contentDescription = "কোনো অর্ডার নেই",
                    tint = ForestGreenPrimary,
                    modifier = Modifier.size(58.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "এখনো কোনো অর্ডার করা হয়নি",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "আমার দোকান থেকে অর্ডার করলে এখানে লাইভ স্ট্যাটাস ও রসিদ দেখতে পাবেন।",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "আমার দোকান • আপনার অর্ডারসমূহ (${model.customerOrders.size})",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }

        items(model.customerOrders, key = { it.id }) { order ->
            CustomerOrderCard(
                order = order,
                onViewReceipt = { receiptOrder = order },
                onCancelOrder = { onCancelOrder(order.id) }
            )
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

@Composable
private fun CustomerOrderCard(
    order: Order,
    onViewReceipt: () -> Unit,
    onCancelOrder: () -> Unit
) {
    val status = order.statusEnum
    val statusColor = when (status) {
        OrderStatus.DELIVERED -> ForestGreenPrimary
        OrderStatus.CANCELLED -> MaterialTheme.colorScheme.error
        OrderStatus.OUT_FOR_DELIVERY, OrderStatus.CONFIRMED, OrderStatus.PACKING -> HarvestAmber
        OrderStatus.PENDING -> Color(0xFF2E7D32)
    }
    val dateLabel = order.createdAt?.toDate()?.let {
        SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(it)
    } ?: "এইমাত্র"

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "অর্ডার #${order.orderNumber}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "আমার দোকান • $dateLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    color = statusColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = status.labelBn,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }

            if (status != OrderStatus.CANCELLED) {
                Spacer(modifier = Modifier.height(12.dp))
                OrderProgressTimeline(currentStep = status.stepIndex)
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

            order.items.take(3).forEach { item ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${item.nameBn} (${item.unit}) × ${item.quantity}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "৳${item.lineTotal.toInt()}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            if (order.items.size > 3) {
                Text(
                    text = "+ আরও ${order.items.size - 3} টি পণ্য",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "ঠিকানা: ${order.deliveryAddress} (${order.deliverySlot})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (order.note.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "নোট: ${order.note}",
                    style = MaterialTheme.typography.bodySmall,
                    color = ForestGreenPrimary
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "সর্বমোট",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "৳${order.total.toInt()}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = ForestGreenPrimary
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (status == OrderStatus.PENDING) {
                        TextButton(onClick = onCancelOrder) {
                            Text("বাতিল", color = MaterialTheme.colorScheme.error)
                        }
                    }
                    OutlinedButton(
                        onClick = onViewReceipt,
                        modifier = Modifier.testTag("view_receipt_${order.id}")
                    ) {
                        Icon(
                            Icons.Filled.ReceiptLong,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("রসিদ দেখুন")
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderProgressTimeline(currentStep: Int) {
    val steps = listOf("গৃহীত", "নিশ্চিত", "প্যাকিং", "পথে", "সম্পন্ন")
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        steps.forEachIndexed { idx, label ->
            val reached = idx <= currentStep
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = label,
                    tint = if (reached) ForestGreenPrimary else MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (reached) ForestGreenPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (reached) FontWeight.Bold else FontWeight.Normal
                )
            }
        }
    }
}
