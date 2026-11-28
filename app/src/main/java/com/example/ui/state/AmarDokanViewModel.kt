package com.example.ui.state

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.AmarDokanSeedData
import com.example.data.firebase.StoreRepository
import com.example.data.model.AppNotification
import com.example.data.model.Banner
import com.example.data.model.CartItem
import com.example.data.model.Coupon
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.Product
import com.example.data.model.ProductCategory
import com.example.data.model.StoreProfile
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.preferences.UserSettings
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CatalogFilters(
    val searchQuery: String = "",
    val selectedCategory: ProductCategory? = null
)

data class AmarDokanUiModel(
    val storeProfile: StoreProfile = AmarDokanSeedData.defaultStoreProfile,
    val products: List<Product> = emptyList(),
    val coupons: List<Coupon> = emptyList(),
    val banners: List<Banner> = emptyList(),
    val cartItems: List<CartItem> = emptyList(),
    val customerOrders: List<Order> = emptyList(),
    val adminOrders: List<Order> = emptyList(),
    val notifications: List<AppNotification> = emptyList(),
    val settings: UserSettings = UserSettings(),
    val isAdmin: Boolean = false,
    val isAdminMode: Boolean = false,
    val appliedCoupon: Coupon? = null,
    val searchQuery: String = "",
    val selectedCategory: ProductCategory? = null,
    val isSubmittingOrder: Boolean = false,
    val latestPlacedOrder: Order? = null,
    val statusBannerMessage: String? = null,
    val streamErrorMessage: String? = null
) {
    val cartCount: Int
        get() = cartItems.sumOf { it.quantity.toInt() }

    val cartSubtotal: Double
        get() = cartItems.sumOf { it.lineTotal }

    val cartDiscount: Double
        get() = appliedCoupon?.calculateDiscount(cartSubtotal) ?: 0.0

    val deliveryFee: Double
        get() = if (cartItems.isEmpty()) 0.0
        else if (cartSubtotal >= storeProfile.freeDeliveryThreshold) 0.0
        else storeProfile.deliveryFee.toDouble()

    val cartTotal: Double
        get() = (cartSubtotal - cartDiscount + deliveryFee).coerceAtLeast(0.0)

    val unreadNotificationCount: Int
        get() = notifications.count { !it.read }

    val filteredProducts: List<Product>
        get() = products.filter { product ->
            val matchesCategory = selectedCategory == null || product.categoryEnum == selectedCategory
            val q = searchQuery.trim()
            val matchesSearch = q.isEmpty() ||
                product.nameBn.contains(q, ignoreCase = true) ||
                product.nameEn.contains(q, ignoreCase = true) ||
                product.categoryEnum.labelBn.contains(q, ignoreCase = true)
            matchesCategory && matchesSearch && product.available
        }
}

class AmarDokanViewModel(
    private val repository: StoreRepository,
    private val prefsRepository: UserPreferencesRepository,
    val currentUserId: String,
    val currentUserEmail: String,
    val currentUserPhone: String,
    val currentUserName: String,
    private val isEmailVerified: Boolean
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(false)
    private val _isAdminMode = MutableStateFlow(false)
    private val _filters = MutableStateFlow(CatalogFilters())
    private val _appliedCouponCode = MutableStateFlow<String?>(null)
    private val _isSubmittingOrder = MutableStateFlow(false)
    private val _latestPlacedOrder = MutableStateFlow<Order?>(null)
    private val _statusMessage = MutableStateFlow<String?>(null)
    private val _adminOrders = MutableStateFlow<List<Order>>(emptyList())

    private fun <T> Flow<T>.unwrapFirestoreState(label: String): Flow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "$label লোড করা যায়নি"))
            }

    private val storeProfileFlow: StateFlow<UiState<StoreProfile>> = repository.observeStoreProfile()
        .unwrapFirestoreState("দোকান প্রোফাইল")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    private val productsFlow: StateFlow<UiState<List<Product>>> = repository.observeProducts()
        .unwrapFirestoreState("পণ্য তালিকা")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    private val couponsFlow: StateFlow<UiState<List<Coupon>>> = repository.observeCoupons()
        .unwrapFirestoreState("কুপন")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    private val bannersFlow: StateFlow<UiState<List<Banner>>> = repository.observeBanners()
        .unwrapFirestoreState("প্রমোশনাল ব্যানার")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    private val cartFlow: StateFlow<UiState<List<CartItem>>> = repository.observeCart(currentUserId)
        .unwrapFirestoreState("কার্ট")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    private val customerOrdersFlow: StateFlow<UiState<List<Order>>> = repository.observeCustomerOrders(currentUserId)
        .unwrapFirestoreState("অর্ডার")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    private val notificationsFlow: StateFlow<UiState<List<AppNotification>>> = repository.observeNotifications(currentUserId)
        .unwrapFirestoreState("নোটিফিকেশন")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    private val catalogGroup = combine(
        storeProfileFlow,
        productsFlow,
        couponsFlow,
        bannersFlow
    ) { profileState, prodState, couponState, bannerState ->
        CatalogBundle(profileState, prodState, couponState, bannerState)
    }

    private val userGroup = combine(
        cartFlow,
        customerOrdersFlow,
        notificationsFlow,
        prefsRepository.settingsFlow
    ) { cartState, ordersState, notifState, settings ->
        UserBundle(cartState, ordersState, notifState, settings)
    }

    private val localControlGroup = combine(
        _isAdmin,
        _isAdminMode,
        _filters,
        _appliedCouponCode,
        _isSubmittingOrder
    ) { admin, adminMode, filters, couponCode, submitting ->
        ControlBundle(admin, adminMode, filters, couponCode, submitting)
    }

    private val transientGroup = combine(
        _latestPlacedOrder,
        _statusMessage,
        _adminOrders
    ) { latestOrder, msg, adminOrders ->
        TransientBundle(latestOrder, msg, adminOrders)
    }

    val uiState: StateFlow<UiState<AmarDokanUiModel>> = combine(
        catalogGroup,
        userGroup,
        localControlGroup,
        transientGroup
    ) { cat, user, ctrl, trans ->
        val products = (cat.products as? UiState.Success)?.data ?: emptyList()
        val coupons = (cat.coupons as? UiState.Success)?.data ?: emptyList()
        val banners = (cat.banners as? UiState.Success)?.data ?: emptyList()
        val storeProfile = (cat.profile as? UiState.Success)?.data ?: AmarDokanSeedData.defaultStoreProfile
        val cart = (user.cart as? UiState.Success)?.data ?: emptyList()
        val orders = (user.orders as? UiState.Success)?.data ?: emptyList()
        val notifications = (user.notifications as? UiState.Success)?.data ?: emptyList()

        val firstError = listOf(
            cat.profile, cat.products, cat.coupons, cat.banners,
            user.cart, user.orders, user.notifications
        ).filterIsInstance<UiState.Error>().firstOrNull()

        val appliedCoupon = ctrl.appliedCouponCode?.let { code ->
            coupons.firstOrNull { it.code.equals(code, ignoreCase = true) && it.active }
        }

        if (cat.products is UiState.Loading && products.isEmpty() && firstError == null) {
            UiState.Loading
        } else {
            UiState.Success(
                AmarDokanUiModel(
                    storeProfile = storeProfile,
                    products = products,
                    coupons = coupons,
                    banners = banners,
                    cartItems = cart,
                    customerOrders = orders,
                    adminOrders = trans.adminOrders,
                    notifications = notifications,
                    settings = user.settings,
                    isAdmin = ctrl.isAdmin,
                    isAdminMode = ctrl.isAdmin && ctrl.isAdminMode,
                    appliedCoupon = appliedCoupon,
                    searchQuery = ctrl.filters.searchQuery,
                    selectedCategory = ctrl.filters.selectedCategory,
                    isSubmittingOrder = ctrl.isSubmittingOrder,
                    latestPlacedOrder = trans.latestPlacedOrder,
                    statusBannerMessage = trans.statusMessage,
                    streamErrorMessage = firstError?.message
                )
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = UiState.Loading
    )

    init {
        viewModelScope.launch {
            val authProvider = if (currentUserPhone.isNotBlank() && currentUserEmail.isBlank()) "PHONE" else "GOOGLE"
            repository.upsertUserProfile(
                uid = currentUserId,
                phoneNumber = currentUserPhone,
                displayName = currentUserName,
                email = currentUserEmail,
                authProvider = authProvider
            )
            if (currentUserPhone.isNotBlank()) {
                val currentSettings = prefsRepository.settingsFlow.first()
                if (currentSettings.savedPhone.isBlank()) {
                    prefsRepository.saveDeliveryInfo(currentUserPhone, currentSettings.savedAddress)
                }
            }
            repository.seedWelcomeNotificationIfEmpty(currentUserId)
            val admin = repository.checkIsAdmin(currentUserId, currentUserEmail, isEmailVerified)
            _isAdmin.value = admin
            if (admin) {
                repository.seedInitialStoreDataIfNeeded()
                launch {
                    repository.observeAllOrders()
                        .unwrapFirestoreState("সকল অর্ডার")
                        .collect { state ->
                            if (state is UiState.Success) {
                                _adminOrders.value = state.data
                            } else if (state is UiState.Error) {
                                _statusMessage.value = state.message
                            }
                        }
                }
            }
        }
    }

    fun setSearchQuery(query: String) {
        _filters.update { it.copy(searchQuery = query) }
    }

    fun selectCategory(category: ProductCategory?) {
        _filters.update { it.copy(selectedCategory = category) }
    }

    fun setAdminMode(enabled: Boolean) {
        if (_isAdmin.value) {
            _isAdminMode.value = enabled
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun clearLatestPlacedOrder() {
        _latestPlacedOrder.value = null
    }

    fun incrementProductInCart(product: Product) {
        val currentQty = (uiState.value as? UiState.Success)?.data?.cartItems
            ?.firstOrNull { it.productId == product.id }?.quantity ?: 0L
        if (product.stock <= 0L) {
            _statusMessage.value = "${product.nameBn} বর্তমানে স্টকে নেই"
            return
        }
        if (currentQty >= product.stock) {
            _statusMessage.value = "${product.nameBn}-এর সর্বোচ্চ স্টক (${product.stock}) কার্টে যোগ করা হয়েছে"
            return
        }
        viewModelScope.launch {
            repository.upsertCartItem(product, currentQty + 1L)
                .onFailure { _statusMessage.value = it.localizedMessage ?: "কার্ট আপডেট করা যায়নি" }
        }
    }

    fun decrementProductInCart(product: Product) {
        val currentQty = (uiState.value as? UiState.Success)?.data?.cartItems
            ?.firstOrNull { it.productId == product.id }?.quantity ?: 0L
        viewModelScope.launch {
            repository.upsertCartItem(product, (currentQty - 1L).coerceAtLeast(0L))
                .onFailure { _statusMessage.value = it.localizedMessage ?: "কার্ট আপডেট করা যায়নি" }
        }
    }

    fun updateCartItemQuantity(cartItem: CartItem, newQty: Long) {
        val products = (uiState.value as? UiState.Success)?.data?.products ?: emptyList()
        val product = products.firstOrNull { it.id == cartItem.productId }
            ?: Product(
                id = cartItem.productId,
                nameBn = cartItem.nameBn,
                nameEn = cartItem.nameEn,
                unit = cartItem.unit,
                price = cartItem.price,
                stock = 200L,
                imageKey = cartItem.imageKey
            )
        viewModelScope.launch {
            repository.upsertCartItem(product, newQty)
                .onFailure { _statusMessage.value = it.localizedMessage ?: "কার্ট আপডেট ব্যর্থ" }
        }
    }

    fun applyCouponCode(rawCode: String) {
        val code = rawCode.trim().uppercase()
        if (code.isEmpty()) {
            _statusMessage.value = "কুপন কোড লিখুন"
            return
        }
        val model = (uiState.value as? UiState.Success)?.data ?: return
        val coupon = model.coupons.firstOrNull { it.code.equals(code, ignoreCase = true) && it.active }
        if (coupon == null) {
            _statusMessage.value = "কুপন কোড '$code' সঠিক নয় বা মেয়াদোত্তীর্ণ"
            return
        }
        if (model.cartSubtotal < coupon.minOrderAmount) {
            _statusMessage.value = "এই কুপনের জন্য ন্যূনতম ৳${coupon.minOrderAmount.toInt()} অর্ডার প্রয়োজন"
            return
        }
        _appliedCouponCode.value = coupon.code
        _statusMessage.value = "কুপন ${coupon.code} সফলভাবে প্রয়োগ হয়েছে!"
    }

    fun clearCoupon() {
        _appliedCouponCode.value = null
    }

    fun placeOrder(
        phone: String,
        address: String,
        deliverySlot: String,
        paymentMethod: PaymentMethod,
        note: String
    ) {
        val model = (uiState.value as? UiState.Success)?.data ?: return
        if (!model.storeProfile.storeOpen) {
            _statusMessage.value = "আমার দোকান এখন সাময়িকভাবে বন্ধ আছে"
            return
        }
        if (model.cartItems.isEmpty()) {
            _statusMessage.value = "আপনার কার্ট খালি আছে"
            return
        }
        if (phone.trim().length < 5) {
            _statusMessage.value = "সঠিক মোবাইল নম্বর লিখুন"
            return
        }
        if (address.trim().length < 3) {
            _statusMessage.value = "সঠিক ডেলিভারি ঠিকানা লিখুন"
            return
        }

        viewModelScope.launch {
            _isSubmittingOrder.value = true
            prefsRepository.saveDeliveryInfo(phone.trim(), address.trim())
            val result = repository.placeOrder(
                userId = currentUserId,
                customerName = currentUserName.ifBlank { "আমার দোকান গ্রাহক" },
                customerEmail = currentUserEmail,
                phone = phone,
                deliveryAddress = address,
                deliverySlot = deliverySlot,
                paymentMethod = paymentMethod,
                cartItems = model.cartItems,
                productsById = model.products.associateBy { it.id },
                subtotal = model.cartSubtotal,
                discount = model.cartDiscount,
                deliveryFee = model.deliveryFee,
                total = model.cartTotal,
                couponCode = model.appliedCoupon?.code ?: "",
                note = note
            )
            _isSubmittingOrder.value = false
            result.onSuccess { placedOrder ->
                _appliedCouponCode.value = null
                _latestPlacedOrder.value = placedOrder
                _statusMessage.value = "অর্ডার #${placedOrder.orderNumber} সফলভাবে নিশ্চিত হয়েছে!"
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "অর্ডার সম্পন্ন করা যায়নি"
            }
        }
    }

    fun cancelCustomerOrder(orderId: String) {
        viewModelScope.launch {
            repository.cancelCustomerOrder(orderId)
                .onSuccess { _statusMessage.value = "অর্ডার বাতিল করা হয়েছে" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "অর্ডার বাতিল করা যায়নি" }
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(currentUserId, notificationId)
        }
    }

    fun toggleDarkMode(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setDarkMode(enabled) }
    }

    fun toggleOrderAlerts(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setOrderAlertsEnabled(enabled) }
    }

    fun togglePromoAlerts(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setPromoAlertsEnabled(enabled) }
    }

    // --- ADMIN ACTIONS ---

    fun saveProduct(product: Product) {
        viewModelScope.launch {
            repository.upsertProduct(product)
                .onSuccess { _statusMessage.value = "${product.nameBn} সংরক্ষিত হয়েছে" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "পণ্য সংরক্ষণ ব্যর্থ" }
        }
    }

    fun restockProduct(product: Product, delta: Long) {
        viewModelScope.launch {
            repository.restockProduct(product.id, product.stock + delta)
                .onSuccess { _statusMessage.value = "${product.nameBn}-এর স্টক আপডেট হয়েছে" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "স্টক আপডেট ব্যর্থ" }
        }
    }

    fun deleteProduct(product: Product) {
        viewModelScope.launch {
            repository.deleteProduct(product.id)
                .onSuccess { _statusMessage.value = "${product.nameBn} মুছে ফেলা হয়েছে" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "পণ্য মুছতে ব্যর্থ" }
        }
    }

    fun updateOrderStatus(order: Order, status: OrderStatus, note: String = order.note) {
        viewModelScope.launch {
            repository.updateOrderStatus(order, status, note)
                .onSuccess { _statusMessage.value = "অর্ডার #${order.orderNumber} -> ${status.labelBn}" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "অর্ডার স্ট্যাটাস আপডেট ব্যর্থ" }
        }
    }

    fun saveCoupon(coupon: Coupon) {
        viewModelScope.launch {
            repository.upsertCoupon(coupon)
                .onSuccess { _statusMessage.value = "কুপন ${coupon.code.uppercase()} সংরক্ষিত হয়েছে" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "কুপন সংরক্ষণ ব্যর্থ" }
        }
    }

    fun deleteCoupon(coupon: Coupon) {
        viewModelScope.launch {
            repository.deleteCoupon(coupon.id)
                .onSuccess { _statusMessage.value = "কুপন মুছে ফেলা হয়েছে" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "কুপন মুছতে ব্যর্থ" }
        }
    }

    fun saveBanner(banner: Banner) {
        viewModelScope.launch {
            repository.upsertBanner(banner)
                .onSuccess { _statusMessage.value = "ব্যানার সংরক্ষিত হয়েছে" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "ব্যানার সংরক্ষণ ব্যর্থ" }
        }
    }

    fun deleteBanner(banner: Banner) {
        viewModelScope.launch {
            repository.deleteBanner(banner.id)
                .onSuccess { _statusMessage.value = "ব্যানার মুছে ফেলা হয়েছে" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "ব্যানার মুছতে ব্যর্থ" }
        }
    }

    fun saveStoreProfile(profile: StoreProfile) {
        viewModelScope.launch {
            repository.updateStoreProfile(profile)
                .onSuccess { _statusMessage.value = "আমার দোকান প্রোফাইল আপডেট হয়েছে" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "প্রোফাইল আপডেট ব্যর্থ" }
        }
    }

    private data class CatalogBundle(
        val profile: UiState<StoreProfile>,
        val products: UiState<List<Product>>,
        val coupons: UiState<List<Coupon>>,
        val banners: UiState<List<Banner>>
    )

    private data class UserBundle(
        val cart: UiState<List<CartItem>>,
        val orders: UiState<List<Order>>,
        val notifications: UiState<List<AppNotification>>,
        val settings: UserSettings
    )

    private data class ControlBundle(
        val isAdmin: Boolean,
        val isAdminMode: Boolean,
        val filters: CatalogFilters,
        val appliedCouponCode: String?,
        val isSubmittingOrder: Boolean
    )

    private data class TransientBundle(
        val latestPlacedOrder: Order?,
        val statusMessage: String?,
        val adminOrders: List<Order>
    )

    private companion object {
        const val TAG = "AmarDokanVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
