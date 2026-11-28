package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.AppNotification
import com.example.data.model.Banner
import com.example.data.model.CartItem
import com.example.data.model.Coupon
import com.example.data.model.Order
import com.example.data.model.OrderItem
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.Product
import com.example.data.model.StoreProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class StoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("সাইন-ইন প্রয়োজন।")
    }

    private fun <T> Flow<T>.logFirestoreErrors(
        operationType: OperationType,
        path: String,
        expectedUid: String
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    suspend fun checkIsAdmin(uid: String, email: String?, emailVerified: Boolean): Boolean {
        if (emailVerified && email.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)) {
            return true
        }
        return try {
            val doc = db.collection("admins").document(uid).get().await()
            doc.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    suspend fun upsertUserProfile(
        uid: String,
        phoneNumber: String,
        displayName: String,
        email: String,
        authProvider: String
    ): Result<Unit> {
        val path = "users/$uid"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid)
            val docRef = db.collection("users").document(uid)
            val snapshot = docRef.get().await()
            val normalizedProvider = if (authProvider == "GOOGLE") "GOOGLE" else "PHONE"
            val trimmedName = displayName.trim().take(100)
            val trimmedPhone = phoneNumber.trim().take(30)
            val trimmedEmail = email.trim().take(120)
            if (!snapshot.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "phoneNumber" to trimmedPhone,
                        "displayName" to trimmedName,
                        "email" to trimmedEmail,
                        "authProvider" to normalizedProvider,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val existingName = snapshot.getString("displayName").orEmpty()
                val existingPhone = snapshot.getString("phoneNumber").orEmpty()
                val existingEmail = snapshot.getString("email").orEmpty()
                val effectiveName = if (trimmedName.isNotBlank() && trimmedName != "আমার দোকান গ্রাহক") {
                    trimmedName
                } else {
                    existingName.ifBlank { trimmedName }
                }
                val effectivePhone = trimmedPhone.ifBlank { existingPhone }
                val effectiveEmail = trimmedEmail.ifBlank { existingEmail }
                docRef.update(
                    mapOf(
                        "phoneNumber" to effectivePhone,
                        "displayName" to effectiveName,
                        "email" to effectiveEmail,
                        "authProvider" to normalizedProvider,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeStoreProfile(): Flow<StoreProfile> = flow {
        val uid = requireUserId()
        val path = "store_profile/$MAIN_STORE_PROFILE_ID"
        emitAll(
            db.collection("store_profile").document(MAIN_STORE_PROFILE_ID)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        StoreProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: AmarDokanSeedData.defaultStoreProfile
                }
                .logFirestoreErrors(OperationType.GET, path, uid)
        )
    }

    fun observeProducts(): Flow<List<Product>> = flow {
        val uid = requireUserId()
        val path = "products"
        emitAll(
            db.collection("products")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Product::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(compareByDescending<Product> { it.featured }.thenBy { it.nameBn })
                }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeCoupons(): Flow<List<Coupon>> = flow {
        val uid = requireUserId()
        val path = "coupons"
        emitAll(
            db.collection("coupons")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Coupon::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.code }
                }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeBanners(): Flow<List<Banner>> = flow {
        val uid = requireUserId()
        val path = "banners"
        emitAll(
            db.collection("banners")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Banner::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.sortOrder }
                }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeCart(userId: String): Flow<List<CartItem>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$userId/cart"
        emitAll(
            db.collection("users").document(userId).collection("cart")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CartItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.nameBn }
                }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeCustomerOrders(userId: String): Flow<List<Order>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "orders"
        emitAll(
            db.collection("orders")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Order::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeAllOrders(): Flow<List<Order>> = flow {
        val uid = requireUserId()
        val path = "orders"
        emitAll(
            db.collection("orders")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Order::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeNotifications(userId: String): Flow<List<AppNotification>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$userId/notifications"
        emitAll(
            db.collection("users").document(userId).collection("notifications")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AppNotification::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    suspend fun seedInitialStoreDataIfNeeded(): Result<Unit> {
        return try {
            requireUserId()
            val profileRef = db.collection("store_profile").document(MAIN_STORE_PROFILE_ID)
            val profileSnap = profileRef.get().await()
            if (!profileSnap.exists()) {
                profileRef.set(AmarDokanSeedData.defaultStoreProfile.toWriteMap()).await()
            }

            val existingProducts = db.collection("products").limit(1).get().await()
            if (existingProducts.isEmpty) {
                val batch = db.batch()
                AmarDokanSeedData.starterProducts.forEach { (docId, product) ->
                    batch.set(db.collection("products").document(docId), product.toCreateMap())
                }
                AmarDokanSeedData.starterCoupons.forEach { (docId, coupon) ->
                    batch.set(db.collection("coupons").document(docId), coupon.toCreateMap())
                }
                AmarDokanSeedData.starterBanners.forEach { (docId, banner) ->
                    batch.set(db.collection("banners").document(docId), banner.toCreateMap())
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "seed")
            Result.failure(e)
        }
    }

    suspend fun seedWelcomeNotificationIfEmpty(userId: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val colRef = db.collection("users").document(userId).collection("notifications")
            val existing = colRef.limit(1).get().await()
            if (existing.isEmpty) {
                val welcome = AppNotification(
                    title = "আমার দোকান-এ স্বাগতম!",
                    message = "AMARDOKAN10 কোড ব্যবহার করে প্রথম অর্ডারে ১০% ছাড় পান। তাজা সবজি এখন আপনার হাতের নাগালে।",
                    type = "PROMO",
                    orderId = "",
                    read = false
                )
                colRef.document("welcome_amar_dokan").set(welcome.toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$userId/notifications")
            Result.failure(e)
        }
    }

    suspend fun upsertCartItem(product: Product, newQuantity: Long): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("সাইন-ইন প্রয়োজন"))
        val path = "users/$uid/cart/${product.id}"
        return try {
            require(product.id.isNotBlank()) { "পণ্য আইডি খালি হতে পারবে না" }
            val docRef = db.collection("users").document(uid).collection("cart").document(product.id)
            if (newQuantity <= 0L) {
                docRef.delete().await()
            } else {
                val clampedQty = newQuantity.coerceAtMost(product.stock.coerceAtLeast(1L)).coerceAtMost(200L)
                val item = CartItem(
                    productId = product.id,
                    nameBn = product.nameBn,
                    nameEn = product.nameEn,
                    unit = product.unit,
                    price = product.price,
                    quantity = clampedQty,
                    imageKey = product.imageKey
                )
                docRef.set(item.toWriteMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun clearCart(userId: String, cartItems: List<CartItem>): Result<Unit> {
        val path = "users/$userId/cart"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val batch = db.batch()
            cartItems.forEach { item ->
                val docId = item.id.ifBlank { item.productId }
                if (docId.isNotBlank()) {
                    batch.delete(db.collection("users").document(uid).collection("cart").document(docId))
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun placeOrder(
        userId: String,
        customerName: String,
        customerEmail: String,
        phone: String,
        deliveryAddress: String,
        deliverySlot: String,
        paymentMethod: PaymentMethod,
        cartItems: List<CartItem>,
        productsById: Map<String, Product>,
        subtotal: Double,
        discount: Double,
        deliveryFee: Double,
        total: Double,
        couponCode: String,
        note: String
    ): Result<Order> {
        val orderId = "ord_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val path = "orders/$orderId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "ব্যবহারকারীর পরিচয় মেলেনি" }
            require(cartItems.isNotEmpty()) { "কার্ট খালি আছে" }
            require(phone.trim().length in 5..30) { "সঠিক মোবাইল নম্বর দিন" }
            require(deliveryAddress.trim().length in 3..300) { "সঠিক ডেলিভারি ঠিকানা দিন" }

            val orderNumber = "AD-${(1000..9999).random()}"
            val orderItems = cartItems.map { item ->
                OrderItem(
                    productId = item.productId,
                    nameBn = item.nameBn,
                    unit = item.unit,
                    quantity = item.quantity,
                    unitPrice = item.price,
                    lineTotal = item.lineTotal
                )
            }

            val payload = mapOf(
                "userId" to uid,
                "orderNumber" to orderNumber,
                "customerName" to customerName.trim().ifBlank { "আমার দোকান গ্রাহক" }.take(100),
                "customerEmail" to customerEmail.trim().take(120),
                "phone" to phone.trim().take(30),
                "deliveryAddress" to deliveryAddress.trim().take(300),
                "deliverySlot" to deliverySlot.trim().take(80),
                "paymentMethod" to paymentMethod.name,
                "items" to orderItems.map { it.toMap() },
                "subtotal" to subtotal,
                "discount" to discount,
                "deliveryFee" to deliveryFee,
                "total" to total,
                "couponCode" to couponCode.trim().uppercase().take(30),
                "status" to OrderStatus.PENDING.name,
                "note" to note.trim().take(300),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            val orderRef = db.collection("orders").document(orderId)
            batch.set(orderRef, payload)

            cartItems.forEach { item ->
                val prod = productsById[item.productId]
                if (prod != null) {
                    val newStock = (prod.stock - item.quantity).coerceAtLeast(0L)
                    batch.update(
                        db.collection("products").document(prod.id),
                        mapOf(
                            "stock" to newStock,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                val cartDocId = item.id.ifBlank { item.productId }
                if (cartDocId.isNotBlank()) {
                    batch.delete(db.collection("users").document(uid).collection("cart").document(cartDocId))
                }
            }

            val notifId = "notif_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            val notif = AppNotification(
                title = "আমার দোকান: অর্ডার #$orderNumber গৃহীত",
                message = "আপনার মোট ৳${total.toInt()} টাকার অর্ডার সফলভাবে গৃহীত হয়েছে।",
                type = "ORDER",
                orderId = orderId,
                read = false
            )
            batch.set(
                db.collection("users").document(uid).collection("notifications").document(notifId),
                notif.toCreateMap()
            )

            batch.commit().await()

            Result.success(
                Order(
                    id = orderId,
                    userId = uid,
                    orderNumber = orderNumber,
                    customerName = customerName,
                    customerEmail = customerEmail,
                    phone = phone,
                    deliveryAddress = deliveryAddress,
                    deliverySlot = deliverySlot,
                    paymentMethod = paymentMethod.name,
                    items = orderItems,
                    subtotal = subtotal,
                    discount = discount,
                    deliveryFee = deliveryFee,
                    total = total,
                    couponCode = couponCode,
                    status = OrderStatus.PENDING.name,
                    note = note
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelCustomerOrder(orderId: String): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank())
            db.collection("orders").document(orderId).update(
                mapOf(
                    "status" to OrderStatus.CANCELLED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(userId: String, notificationId: String): Result<Unit> {
        val path = "users/$userId/notifications/$notificationId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).collection("notifications")
                .document(notificationId)
                .update(mapOf("read" to true))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- ADMIN OPERATIONS ---

    suspend fun upsertProduct(product: Product): Result<Unit> {
        val docId = product.id.ifBlank {
            "prod_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        }
        val path = "products/$docId"
        return try {
            requireUserId()
            require(product.nameBn.trim().isNotEmpty()) { "পণ্যের বাংলা নাম দিন" }
            require(product.price > 0) { "পণ্যের মূল্য ০ এর বেশি হতে হবে" }
            val docRef = db.collection("products").document(docId)
            if (product.id.isBlank()) {
                docRef.set(product.toCreateMap()).await()
            } else {
                docRef.update(product.toAdminUpdateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun restockProduct(productId: String, newStock: Long): Result<Unit> {
        val path = "products/$productId"
        return try {
            requireUserId()
            db.collection("products").document(productId).update(
                mapOf(
                    "stock" to newStock.coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProduct(productId: String): Result<Unit> {
        val path = "products/$productId"
        return try {
            requireUserId()
            db.collection("products").document(productId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(order: Order, newStatus: OrderStatus, adminNote: String): Result<Unit> {
        val path = "orders/${order.id}"
        return try {
            requireUserId()
            val batch = db.batch()
            batch.update(
                db.collection("orders").document(order.id),
                mapOf(
                    "status" to newStatus.name,
                    "note" to adminNote.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (order.userId.isNotBlank()) {
                val notifId = "notif_${UUID.randomUUID().toString().replace("-", "").take(12)}"
                val notif = AppNotification(
                    title = "আমার দোকান: অর্ডার #${order.orderNumber}",
                    message = "আপনার অর্ডারের বর্তমান অবস্থা: ${newStatus.labelBn}",
                    type = "ORDER",
                    orderId = order.id,
                    read = false
                )
                batch.set(
                    db.collection("users").document(order.userId)
                        .collection("notifications").document(notifId),
                    notif.toCreateMap()
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertCoupon(coupon: Coupon): Result<Unit> {
        val docId = coupon.id.ifBlank {
            "cpn_${UUID.randomUUID().toString().replace("-", "").take(10)}"
        }
        val path = "coupons/$docId"
        return try {
            requireUserId()
            require(coupon.code.trim().length >= 2) { "কুপন কোড কমপক্ষে ২ অক্ষরের হতে হবে" }
            val docRef = db.collection("coupons").document(docId)
            if (coupon.id.isBlank()) {
                docRef.set(coupon.toCreateMap()).await()
            } else {
                docRef.update(
                    mapOf(
                        "code" to coupon.code.trim().uppercase(),
                        "titleBn" to coupon.titleBn.trim(),
                        "discountType" to coupon.discountType,
                        "discountValue" to coupon.discountValue,
                        "minOrderAmount" to coupon.minOrderAmount,
                        "active" to coupon.active,
                        "expiryText" to coupon.expiryText.trim(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCoupon(couponId: String): Result<Unit> {
        val path = "coupons/$couponId"
        return try {
            requireUserId()
            db.collection("coupons").document(couponId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertBanner(banner: Banner): Result<Unit> {
        val docId = banner.id.ifBlank {
            "bnr_${UUID.randomUUID().toString().replace("-", "").take(10)}"
        }
        val path = "banners/$docId"
        return try {
            requireUserId()
            require(banner.titleBn.trim().isNotEmpty()) { "ব্যানারের শিরোনাম দিন" }
            val docRef = db.collection("banners").document(docId)
            if (banner.id.isBlank()) {
                docRef.set(banner.toCreateMap()).await()
            } else {
                docRef.update(
                    mapOf(
                        "titleBn" to banner.titleBn.trim(),
                        "subtitleBn" to banner.subtitleBn.trim(),
                        "badgeText" to banner.badgeText.trim(),
                        "couponCode" to banner.couponCode.trim().uppercase(),
                        "active" to banner.active,
                        "sortOrder" to banner.sortOrder,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBanner(bannerId: String): Result<Unit> {
        val path = "banners/$bannerId"
        return try {
            requireUserId()
            db.collection("banners").document(bannerId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateStoreProfile(profile: StoreProfile): Result<Unit> {
        val path = "store_profile/$MAIN_STORE_PROFILE_ID"
        return try {
            requireUserId()
            db.collection("store_profile").document(MAIN_STORE_PROFILE_ID)
                .set(profile.toWriteMap())
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    companion object {
        const val MAIN_STORE_PROFILE_ID = "amar_dokan_main"
        const val BOOTSTRAP_ADMIN_EMAIL = "priyaranjansingha880@gmail.com"
    }
}
