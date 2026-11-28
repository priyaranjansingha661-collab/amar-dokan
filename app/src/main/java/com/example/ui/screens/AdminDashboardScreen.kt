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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Banner
import com.example.data.model.Coupon
import com.example.data.model.CouponDiscountType
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.Product
import com.example.data.model.StoreProfile
import com.example.ui.state.AmarDokanUiModel
import com.example.ui.theme.DeepForest
import com.example.ui.theme.ForestGreenPrimary
import com.example.ui.theme.HarvestAmber

@Composable
fun AdminDashboardScreen(
    model: AmarDokanUiModel,
    onExitAdminMode: () -> Unit,
    onSaveProduct: (Product) -> Unit,
    onRestockProduct: (Product, Long) -> Unit,
    onDeleteProduct: (Product) -> Unit,
    onUpdateOrderStatus: (Order, OrderStatus, String) -> Unit,
    onSaveCoupon: (Coupon) -> Unit,
    onDeleteCoupon: (Coupon) -> Unit,
    onSaveBanner: (Banner) -> Unit,
    onDeleteBanner: (Banner) -> Unit,
    onSaveStoreProfile: (StoreProfile) -> Unit,
    onReceiptCopied: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("ড্যাশবোর্ড", "পণ্য ও স্টক", "অর্ডার", "কুপন ও ব্যানার", "দোকান প্রোফাইল")

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = DeepForest,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "আমার দোকান • অ্যাডমিন ড্যাশবোর্ড",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Amar Dokan Store Management Panel",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD7F0DB)
                        )
                    }
                    OutlinedButton(onClick = onExitAdminMode) {
                        Icon(
                            Icons.Filled.Storefront,
                            contentDescription = null,
                            tint = Color.White
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("দোকান দেখুন", color = Color.White)
                    }
                }
            }
        }

        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            edgePadding = 12.dp,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = {
                        Text(
                            text = title,
                            fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                )
            }
        }

        when (selectedTab) {
            0 -> AdminOverviewTab(model = model, onRestock = onRestockProduct)
            1 -> AdminProductsTab(
                model = model,
                onSaveProduct = onSaveProduct,
                onRestock = onRestockProduct,
                onDeleteProduct = onDeleteProduct
            )
            2 -> AdminOrdersTab(
                model = model,
                onUpdateStatus = onUpdateOrderStatus,
                onReceiptCopied = onReceiptCopied
            )
            3 -> AdminMarketingTab(
                model = model,
                onSaveCoupon = onSaveCoupon,
                onDeleteCoupon = onDeleteCoupon,
                onSaveBanner = onSaveBanner,
                onDeleteBanner = onDeleteBanner
            )
            4 -> AdminStoreProfileTab(
                profile = model.storeProfile,
                onSaveProfile = onSaveStoreProfile
            )
        }
    }
}

@Composable
private fun AdminOverviewTab(
    model: AmarDokanUiModel,
    onRestock: (Product, Long) -> Unit
) {
    val totalRevenue = model.adminOrders
        .filter { it.statusEnum != OrderStatus.CANCELLED }
        .sumOf { it.total }
    val pendingOrders = model.adminOrders.count {
        it.statusEnum == OrderStatus.PENDING || it.statusEnum == OrderStatus.CONFIRMED || it.statusEnum == OrderStatus.PACKING
    }
    val lowStockProducts = model.products.filter { it.lowStock }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiCard(
                    title = "মোট বিক্রি",
                    value = "৳${totalRevenue.toInt()}",
                    subtitle = "${model.adminOrders.size} টি অর্ডার",
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    title = "চলমান অর্ডার",
                    value = "$pendingOrders",
                    subtitle = "ডেলিভারির অপেক্ষায়",
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiCard(
                    title = "মোট পণ্য",
                    value = "${model.products.size}",
                    subtitle = "${lowStockProducts.size} টি কম স্টক",
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    title = "সক্রিয় কুপন",
                    value = "${model.coupons.count { it.active }}",
                    subtitle = "${model.banners.count { it.active }} টি ব্যানার",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Text(
                text = "স্বল্প স্টক সতর্কতা (Low Stock Alerts)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (lowStockProducts.isEmpty()) {
            item {
                Card(shape = RoundedCornerShape(16.dp)) {
                    Text(
                        text = "সকল পণ্যের পর্যাপ্ত স্টক রয়েছে।",
                        modifier = Modifier.padding(16.dp),
                        color = ForestGreenPrimary
                    )
                }
            }
        } else {
            items(lowStockProducts, key = { it.id }) { prod ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(prod.nameBn, fontWeight = FontWeight.Bold)
                            Text(
                                text = "অবশিষ্ট স্টক: ${prod.stock}",
                                style = MaterialTheme.typography.bodySmall,
                                color = HarvestAmber
                            )
                        }
                        OutlinedButton(onClick = { onRestock(prod, 20L) }) {
                            Text("+২০ যোগ করুন")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = ForestGreenPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AdminMarketingTab(
    model: AmarDokanUiModel,
    onSaveCoupon: (Coupon) -> Unit,
    onDeleteCoupon: (Coupon) -> Unit,
    onSaveBanner: (Banner) -> Unit,
    onDeleteBanner: (Banner) -> Unit
) {
    var showAddCoupon by remember { mutableStateOf(false) }
    var showAddBanner by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("কুপন ব্যবস্থাপনা", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Button(
                    onClick = { showAddCoupon = true },
                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreenPrimary)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("নতুন কুপন")
                }
            }
        }

        items(model.coupons, key = { it.id }) { coupon ->
            Card(shape = RoundedCornerShape(16.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${coupon.code} • ${coupon.titleBn}", fontWeight = FontWeight.Bold)
                        Text(
                            text = "ছাড়: ${coupon.discountValue.toInt()} (${coupon.typeEnum.labelBn}) • ন্যূনতম: ৳${coupon.minOrderAmount.toInt()}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    IconButton(onClick = { onDeleteCoupon(coupon) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "মুছুন", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("প্রমোশনাল ব্যানার", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedButton(onClick = { showAddBanner = true }) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("নতুন ব্যানার")
                }
            }
        }

        items(model.banners, key = { it.id }) { banner ->
            Card(shape = RoundedCornerShape(16.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(banner.titleBn, fontWeight = FontWeight.Bold)
                        Text(banner.subtitleBn, style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = { onDeleteBanner(banner) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "মুছুন", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }

    if (showAddCoupon) {
        var code by remember { mutableStateOf("") }
        var titleBn by remember { mutableStateOf("") }
        var valueStr by remember { mutableStateOf("10") }
        var minStr by remember { mutableStateOf("200") }
        var type by remember { mutableStateOf(CouponDiscountType.PERCENT) }
        AlertDialog(
            onDismissRequest = { showAddCoupon = false },
            title = { Text("নতুন কুপন তৈরি করুন") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = code, onValueChange = { code = it.uppercase() }, label = { Text("কুপন কোড") }, singleLine = true)
                    OutlinedTextField(value = titleBn, onValueChange = { titleBn = it }, label = { Text("বিবরণ") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = type == CouponDiscountType.PERCENT, onClick = { type = CouponDiscountType.PERCENT }, label = { Text("% ছাড়") })
                        FilterChip(selected = type == CouponDiscountType.FLAT, onClick = { type = CouponDiscountType.FLAT }, label = { Text("৳ ছাড়") })
                    }
                    OutlinedTextField(value = valueStr, onValueChange = { valueStr = it.filter(Char::isDigit) }, label = { Text("পরিমাণ") }, singleLine = true)
                    OutlinedTextField(value = minStr, onValueChange = { minStr = it.filter(Char::isDigit) }, label = { Text("ন্যূনতম অর্ডার (৳)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveCoupon(
                        Coupon(
                            code = code.ifBlank { "SAVE15" },
                            titleBn = titleBn.ifBlank { "আমার দোকান বিশেষ ছাড়" },
                            discountType = type.name,
                            discountValue = valueStr.toDoubleOrNull() ?: 10.0,
                            minOrderAmount = minStr.toDoubleOrNull() ?: 200.0,
                            active = true
                        )
                    )
                    showAddCoupon = false
                }) { Text("সংরক্ষণ") }
            },
            dismissButton = { TextButton(onClick = { showAddCoupon = false }) { Text("বাতিল") } }
        )
    }

    if (showAddBanner) {
        var titleBn by remember { mutableStateOf("আমার দোকান সুপার অফার") }
        var subtitleBn by remember { mutableStateOf("তাজা সবজিতে বিশেষ ছাড়") }
        var badge by remember { mutableStateOf("বিশেষ অফার") }
        var couponCode by remember { mutableStateOf("AMARDOKAN10") }
        AlertDialog(
            onDismissRequest = { showAddBanner = false },
            title = { Text("নতুন প্রমোশনাল ব্যানার") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = titleBn, onValueChange = { titleBn = it }, label = { Text("শিরোনাম") }, singleLine = true)
                    OutlinedTextField(value = subtitleBn, onValueChange = { subtitleBn = it }, label = { Text("সাবটাইটেল") }, singleLine = true)
                    OutlinedTextField(value = badge, onValueChange = { badge = it }, label = { Text("ব্যাজ") }, singleLine = true)
                    OutlinedTextField(value = couponCode, onValueChange = { couponCode = it.uppercase() }, label = { Text("কুপন কোড") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveBanner(
                        Banner(
                            titleBn = titleBn,
                            subtitleBn = subtitleBn,
                            badgeText = badge,
                            couponCode = couponCode,
                            active = true,
                            sortOrder = (model.banners.size + 1).toLong()
                        )
                    )
                    showAddBanner = false
                }) { Text("সংরক্ষণ") }
            },
            dismissButton = { TextButton(onClick = { showAddBanner = false }) { Text("বাতিল") } }
        )
    }
}

@Composable
private fun AdminStoreProfileTab(
    profile: StoreProfile,
    onSaveProfile: (StoreProfile) -> Unit
) {
    var shopName by remember(profile) { mutableStateOf(profile.shopName) }
    var shopNameEn by remember(profile) { mutableStateOf(profile.shopNameEn) }
    var tagline by remember(profile) { mutableStateOf(profile.tagline) }
    var phone by remember(profile) { mutableStateOf(profile.phone) }
    var address by remember(profile) { mutableStateOf(profile.address) }
    var hours by remember(profile) { mutableStateOf(profile.openingHours) }
    var deliveryFeeStr by remember(profile) { mutableStateOf(profile.deliveryFee.toString()) }
    var freeThreshStr by remember(profile) { mutableStateOf(profile.freeDeliveryThreshold.toString()) }
    var storeOpen by remember(profile) { mutableStateOf(profile.storeOpen) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "আমার দোকান • স্টোর প্রোফাইল ও ডেলিভারি সেটিংস",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        item {
            OutlinedTextField(
                value = shopName,
                onValueChange = { shopName = it },
                label = { Text("দোকানের নাম (বাংলা)") },
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            OutlinedTextField(
                value = shopNameEn,
                onValueChange = { shopNameEn = it },
                label = { Text("Shop Name (English)") },
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            OutlinedTextField(
                value = tagline,
                onValueChange = { tagline = it },
                label = { Text("ট্যাগলাইন") },
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("হটলাইন ফোন") },
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text("দোকানের ঠিকানা") },
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            OutlinedTextField(
                value = hours,
                onValueChange = { hours = it },
                label = { Text("খোলা থাকার সময়") },
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = deliveryFeeStr,
                    onValueChange = { deliveryFeeStr = it.filter(Char::isDigit) },
                    label = { Text("ডেলিভারি চার্জ (৳)") },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = freeThreshStr,
                    onValueChange = { freeThreshStr = it.filter(Char::isDigit) },
                    label = { Text("ফ্রি ডেলিভারি সীমা (৳)") },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            Card(shape = RoundedCornerShape(14.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("দোকান খোলা আছে (অর্ডার গ্রহণ)", fontWeight = FontWeight.SemiBold)
                    Switch(checked = storeOpen, onCheckedChange = { storeOpen = it })
                }
            }
        }
        item {
            Button(
                onClick = {
                    onSaveProfile(
                        profile.copy(
                            shopName = shopName.ifBlank { "আমার দোকান" },
                            shopNameEn = shopNameEn.ifBlank { "Amar Dokan" },
                            tagline = tagline,
                            phone = phone,
                            address = address,
                            openingHours = hours,
                            deliveryFee = deliveryFeeStr.toLongOrNull() ?: 40L,
                            freeDeliveryThreshold = freeThreshStr.toLongOrNull() ?: 500L,
                            storeOpen = storeOpen
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = ForestGreenPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("স্টোর প্রোফাইল সংরক্ষণ করুন", fontWeight = FontWeight.Bold)
            }
        }
    }
}
