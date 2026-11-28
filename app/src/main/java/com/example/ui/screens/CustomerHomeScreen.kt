package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Product
import com.example.data.model.ProductCategory
import com.example.ui.components.AmarDokanHomeHeader
import com.example.ui.components.ProductDetailBottomSheet
import com.example.ui.components.ProductStoreCard
import com.example.ui.components.PromoBannerCard
import com.example.ui.state.AmarDokanUiModel
import com.example.ui.theme.ForestGreenPrimary

@Composable
fun CustomerHomeScreen(
    model: AmarDokanUiModel,
    onSearchChange: (String) -> Unit,
    onCategorySelect: (ProductCategory?) -> Unit,
    onAddProduct: (Product) -> Unit,
    onRemoveProduct: (Product) -> Unit,
    onApplyBannerCoupon: (String) -> Unit,
    onOpenNotifications: () -> Unit,
    onToggleAdminMode: () -> Unit,
    onGoToCart: () -> Unit
) {
    var selectedProduct by remember { mutableStateOf<Product?>(null) }
    val cartQtyMap = remember(model.cartItems) {
        model.cartItems.associate { it.productId to it.quantity }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            AmarDokanHomeHeader(
                storeProfile = model.storeProfile,
                unreadNotifications = model.unreadNotificationCount,
                isAdmin = model.isAdmin,
                isAdminMode = model.isAdminMode,
                onNotificationsClick = onOpenNotifications,
                onToggleAdminMode = onToggleAdminMode
            )
        }

        item {
            OutlinedTextField(
                value = model.searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("সবজি, চাল, ডাল বা ফল খুঁজুন...") },
                leadingIcon = {
                    Icon(Icons.Filled.Search, contentDescription = "খুঁজুন")
                },
                trailingIcon = {
                    if (model.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Filled.Clear, contentDescription = "মুছুন")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ForestGreenPrimary,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("home_search_input")
            )
        }

        // Promotional Banners
        val activeBanners = model.banners.filter { it.active }
        if (activeBanners.isNotEmpty()) {
            item {
                Column {
                    Text(
                        text = "আমার দোকান বিশেষ অফার",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(activeBanners, key = { it.id }) { banner ->
                            PromoBannerCard(
                                banner = banner,
                                onApplyCoupon = onApplyBannerCoupon
                            )
                        }
                    }
                }
            }
        }

        // Visual Category Showcase Cards
        item {
            Column {
                Text(
                    text = "বিভাগ অনুযায়ী বাজার করুন",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        VisualCategoryCard(
                            title = "তাজা সবজি",
                            drawableRes = R.drawable.img_cat_vegetables,
                            selected = model.selectedCategory == ProductCategory.VEGETABLES,
                            onClick = {
                                onCategorySelect(
                                    if (model.selectedCategory == ProductCategory.VEGETABLES) null
                                    else ProductCategory.VEGETABLES
                                )
                            }
                        )
                    }
                    item {
                        VisualCategoryCard(
                            title = "মুদি ও চাল-ডাল",
                            drawableRes = R.drawable.img_cat_grocery,
                            selected = model.selectedCategory == ProductCategory.GROCERY,
                            onClick = {
                                onCategorySelect(
                                    if (model.selectedCategory == ProductCategory.GROCERY) null
                                    else ProductCategory.GROCERY
                                )
                            }
                        )
                    }
                    item {
                        VisualCategoryCard(
                            title = "ফল ও দুগ্ধজাত",
                            drawableRes = R.drawable.img_cat_fruits_dairy,
                            selected = model.selectedCategory == ProductCategory.FRUITS_DAIRY,
                            onClick = {
                                onCategorySelect(
                                    if (model.selectedCategory == ProductCategory.FRUITS_DAIRY) null
                                    else ProductCategory.FRUITS_DAIRY
                                )
                            }
                        )
                    }
                }
            }
        }

        // Category Filter Chips
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = model.selectedCategory == null,
                        onClick = { onCategorySelect(null) },
                        label = { Text("সব পণ্য (${model.products.count { it.available }})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ForestGreenPrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
                items(ProductCategory.entries) { category ->
                    FilterChip(
                        selected = model.selectedCategory == category,
                        onClick = {
                            onCategorySelect(if (model.selectedCategory == category) null else category)
                        },
                        label = { Text(category.labelBn) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ForestGreenPrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }

        // Quick Cart Summary Strip if cart is non-empty
        if (model.cartCount > 0) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable(onClick = onGoToCart)
                        .testTag("home_cart_strip")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.ShoppingBag,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "${model.cartCount} টি পণ্য কার্টে • ৳${model.cartSubtotal.toInt()}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Text(
                            text = "কার্ট দেখুন →",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Product Listing Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = model.selectedCategory?.labelBn ?: "আজকের তাজা সবজি ও নিত্যপণ্য",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${model.filteredProducts.size} টি আইটেম",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (model.filteredProducts.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "কোনো পণ্য পাওয়া যায়নি",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "অন্য নাম লিখে খুঁজুন অথবা সব ক্যাটাগরি দেখুন।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(model.filteredProducts, key = { it.id }) { product ->
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    ProductStoreCard(
                        product = product,
                        cartQuantity = cartQtyMap[product.id] ?: 0L,
                        onAdd = { onAddProduct(product) },
                        onRemove = { onRemoveProduct(product) },
                        onCardClick = { selectedProduct = product }
                    )
                }
            }
        }
    }

    selectedProduct?.let { prod ->
        val freshProd = model.products.firstOrNull { it.id == prod.id } ?: prod
        ProductDetailBottomSheet(
            product = freshProd,
            cartQuantity = cartQtyMap[freshProd.id] ?: 0L,
            onAdd = { onAddProduct(freshProd) },
            onRemove = { onRemoveProduct(freshProd) },
            onDismiss = { selectedProduct = null }
        )
    }
}

@Composable
private fun VisualCategoryCard(
    title: String,
    drawableRes: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (selected) 4.dp else 1.dp),
        modifier = Modifier
            .width(138.dp)
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Image(
                painter = painterResource(id = drawableRes),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(78.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (selected) ForestGreenPrimary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}
