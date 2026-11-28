package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.Banner
import com.example.data.model.Product
import com.example.data.model.ProductCategory
import com.example.data.model.StoreProfile
import com.example.ui.theme.DeepForest
import com.example.ui.theme.EmeraldLeaf
import com.example.ui.theme.ForestGreenPrimary
import com.example.ui.theme.HarvestAmber

@Composable
fun AmarDokanSplashOverlay(visible: Boolean) {
    var animateLogo by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (animateLogo) 1f else 0.78f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "splash_scale"
    )
    LaunchedEffect(Unit) { animateLogo = true }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(DeepForest, ForestGreenPrimary, EmeraldLeaf)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(32.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = DeepForest,
                    shadowElevation = 14.dp,
                    modifier = Modifier
                        .size(124.dp)
                        .scale(scale)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_amar_dokan_logo),
                        contentDescription = "আমার দোকান ব্র্যান্ড লোগো",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                }
                Spacer(modifier = Modifier.height(22.dp))
                Text(
                    text = "আমার দোকান",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "Amar Dokan",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFFD7F0DB)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = Color.White.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "তাজা সবজি ও নিত্যপণ্য • দ্রুত ডেলিভারি",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun AmarDokanHomeHeader(
    storeProfile: StoreProfile,
    unreadNotifications: Int,
    isAdmin: Boolean,
    isAdminMode: Boolean,
    onNotificationsClick: () -> Unit,
    onToggleAdminMode: () -> Unit
) {
    Surface(
        color = ForestGreenPrimary,
        shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
        tonalElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = DeepForest,
                        modifier = Modifier.size(46.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_amar_dokan_logo),
                            contentDescription = "আমার দোকান",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.clip(CircleShape)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = storeProfile.shopName.ifBlank { "আমার দোকান" },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                color = if (storeProfile.storeOpen) Color(0xFF81C784) else Color(0xFFFFB4AB),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = if (storeProfile.storeOpen) "খোলা" else "বন্ধ",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DeepForest,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "${storeProfile.shopNameEn.ifBlank { "Amar Dokan" }} • ${storeProfile.estimatedDeliveryMins} মিনিটে ডেলিভারি",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD7F0DB),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isAdmin) {
                        FilterChip(
                            selected = isAdminMode,
                            onClick = onToggleAdminMode,
                            label = {
                                Text(
                                    text = if (isAdminMode) "ক্রেতা" else "অ্যাডমিন",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (isAdminMode) Icons.Filled.Storefront else Icons.Filled.AdminPanelSettings,
                                    contentDescription = "মোড পরিবর্তন",
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = Color.White.copy(alpha = 0.16f),
                                labelColor = Color.White,
                                iconColor = Color.White,
                                selectedContainerColor = HarvestAmber,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White
                            ),
                            border = null,
                            modifier = Modifier.testTag("toggle_admin_mode_chip")
                        )
                    }

                    IconButton(
                        onClick = onNotificationsClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("notifications_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadNotifications > 0) {
                                    Badge(containerColor = HarvestAmber, contentColor = Color.White) {
                                        Text("$unreadNotifications")
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Notifications,
                                contentDescription = "আমার দোকান নোটিফিকেশন",
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PromoBannerCard(
    banner: Banner,
    onApplyCoupon: (String) -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = DeepForest),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier
            .width(305.dp)
            .clickable {
                if (banner.couponCode.isNotBlank()) {
                    onApplyCoupon(banner.couponCode)
                }
            }
    ) {
        Box(modifier = Modifier.height(142.dp)) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_banner),
                contentDescription = banner.titleBn,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                alpha = 0.36f
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(DeepForest.copy(alpha = 0.92f), ForestGreenPrimary.copy(alpha = 0.65f))
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    color = HarvestAmber,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = banner.badgeText.ifBlank { "আমার দোকান অফার" },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Column {
                    Text(
                        text = banner.titleBn,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = banner.subtitleBn,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFE5F4E7),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun ProductVisualAvatar(
    imageKey: String,
    category: ProductCategory,
    modifier: Modifier = Modifier
) {
    val emoji = when (imageKey.lowercase()) {
        "tomato" -> "🍅"
        "spinach" -> "🥬"
        "potato" -> "🥔"
        "brinjal" -> "🍆"
        "okra" -> "🫑"
        "chili" -> "🌶️"
        "rice" -> "🍚"
        "dal" -> "🫘"
        "oil" -> "🫙"
        "onion" -> "🧅"
        "mango" -> "🥭"
        "milk" -> "🥛"
        "egg" -> "🥚"
        "fish" -> "🐟"
        else -> when (category) {
            ProductCategory.VEGETABLES -> "🥦"
            ProductCategory.GROCERY -> "🌾"
            ProductCategory.FRUITS_DAIRY -> "🍎"
            ProductCategory.SPICES_OIL -> "🧄"
            ProductCategory.PROTEIN -> "🥚"
        }
    }
    val bgColor = when (category) {
        ProductCategory.VEGETABLES -> Color(0xFFE1F3E2)
        ProductCategory.GROCERY -> Color(0xFFFFF3DC)
        ProductCategory.FRUITS_DAIRY -> Color(0xFFE3F2FD)
        ProductCategory.SPICES_OIL -> Color(0xFFFCE8D5)
        ProductCategory.PROTEIN -> Color(0xFFF3E5F5)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        modifier = modifier
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Text(text = emoji, fontSize = 32.sp)
        }
    }
}

@Composable
fun ProductStoreCard(
    product: Product,
    cartQuantity: Long,
    onAdd: () -> Unit,
    onRemove: () -> Unit,
    onCardClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCardClick)
            .testTag("product_card_${product.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                ProductVisualAvatar(
                    imageKey = product.imageKey,
                    category = product.categoryEnum,
                    modifier = Modifier.size(72.dp)
                )
                if (product.discountPercent > 0) {
                    Surface(
                        color = HarvestAmber,
                        shape = RoundedCornerShape(bottomEnd = 10.dp, topStart = 12.dp),
                        modifier = Modifier.align(Alignment.TopStart)
                    ) {
                        Text(
                            text = "-${product.discountPercent}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = product.nameBn,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${product.unit} • ${product.categoryEnum.labelBn}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "৳${product.price.toInt()}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (product.originalPrice > product.price) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "৳${product.originalPrice.toInt()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textDecoration = TextDecoration.LineThrough
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    if (product.stock <= 0L) {
                        Text(
                            text = "স্টক শেষ",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold
                        )
                    } else if (product.lowStock) {
                        Text(
                            text = "সল্প স্টক (${product.stock})",
                            style = MaterialTheme.typography.labelSmall,
                            color = HarvestAmber,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            if (cartQuantity <= 0L) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (product.stock > 0L) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(enabled = product.stock > 0L, onClick = onAdd)
                        .testTag("add_to_cart_${product.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "${product.nameBn} কার্টে যোগ করুন",
                            tint = if (product.stock > 0L) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "যোগ",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (product.stock > 0L) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onRemove,
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("dec_cart_${product.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Remove,
                                contentDescription = "কমান",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Text(
                            text = "$cartQuantity",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        IconButton(
                            onClick = onAdd,
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("inc_cart_${product.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "বাড়ান",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }
    }
}
