package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ProductCategory(val labelBn: String, val labelEn: String) {
    VEGETABLES("তাজা সবজি", "Fresh Vegetables"),
    GROCERY("মুদি ও চাল-ডাল", "Grocery & Staples"),
    FRUITS_DAIRY("ফল ও দুগ্ধজাত", "Fruits & Dairy"),
    SPICES_OIL("মশলা ও তেল", "Spices & Oil"),
    PROTEIN("মাছ, ডিম ও মাংস", "Protein & Eggs");

    companion object {
        fun fromRaw(raw: String?): ProductCategory =
            entries.firstOrNull { it.name == raw } ?: VEGETABLES
    }
}

enum class OrderStatus(val labelBn: String, val stepIndex: Int) {
    PENDING("অপেক্ষমাণ", 0),
    CONFIRMED("নিশ্চিত হয়েছে", 1),
    PACKING("প্যাকিং চলছে", 2),
    OUT_FOR_DELIVERY("ডেলিভারির পথে", 3),
    DELIVERED("ডেলিভারি সম্পন্ন", 4),
    CANCELLED("বাতিল", -1);

    companion object {
        fun fromRaw(raw: String?): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class PaymentMethod(val labelBn: String) {
    CASH_ON_DELIVERY("ক্যাশ অন ডেলিভারি"),
    BKASH("বিকাশ (bKash)"),
    NAGAD("নগদ (Nagad)");

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: CASH_ON_DELIVERY
    }
}

enum class CouponDiscountType(val labelBn: String) {
    PERCENT("শতাংশ (%)"),
    FLAT("নির্দিষ্ট টাকা (৳)");

    companion object {
        fun fromRaw(raw: String?): CouponDiscountType =
            entries.firstOrNull { it.name == raw } ?: FLAT
    }
}

@Keep
@IgnoreExtraProperties
data class StoreProfile(
    @DocumentId val id: String = "",
    val shopName: String = "আমার দোকান",
    val shopNameEn: String = "Amar Dokan",
    val tagline: String = "তাজা সবজি ও নিত্যপণ্য আপনার দোরগোড়ায়",
    val phone: String = "+880 1712-345678",
    val email: String = "support@amardokan.com",
    val address: String = "বাড়ি ২৪, রোড ৫, ধানমন্ডি, ঢাকা-১২০৫",
    val openingHours: String = "সকাল ৭:০০ - রাত ১০:০০",
    val deliveryFee: Long = 40L,
    val freeDeliveryThreshold: Long = 500L,
    val estimatedDeliveryMins: Long = 35L,
    val storeOpen: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toWriteMap(): Map<String, Any> = mapOf(
        "shopName" to shopName.trim().ifBlank { "আমার দোকান" },
        "shopNameEn" to shopNameEn.trim().ifBlank { "Amar Dokan" },
        "tagline" to tagline.trim(),
        "phone" to phone.trim(),
        "email" to email.trim(),
        "address" to address.trim(),
        "openingHours" to openingHours.trim(),
        "deliveryFee" to deliveryFee,
        "freeDeliveryThreshold" to freeDeliveryThreshold,
        "estimatedDeliveryMins" to estimatedDeliveryMins,
        "storeOpen" to storeOpen,
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val nameBn: String = "",
    val nameEn: String = "",
    val category: String = ProductCategory.VEGETABLES.name,
    val unit: String = "১ কেজি",
    val price: Double = 0.0,
    val originalPrice: Double = 0.0,
    val stock: Long = 0L,
    val lowStockThreshold: Long = 10L,
    val description: String = "",
    val imageKey: String = "tomato",
    val featured: Boolean = false,
    val available: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: ProductCategory
        get() = ProductCategory.fromRaw(category)

    val discountPercent: Int
        get() = if (originalPrice > price && originalPrice > 0.0) {
            (((originalPrice - price) / originalPrice) * 100).toInt()
        } else 0

    val lowStock: Boolean
        get() = stock <= lowStockThreshold

    fun toCreateMap(): Map<String, Any> = mapOf(
        "nameBn" to nameBn.trim(),
        "nameEn" to nameEn.trim(),
        "category" to category,
        "unit" to unit.trim(),
        "price" to price,
        "originalPrice" to maxOf(originalPrice, price),
        "stock" to stock.coerceAtLeast(0L),
        "lowStockThreshold" to lowStockThreshold.coerceAtLeast(0L),
        "description" to description.trim(),
        "imageKey" to imageKey,
        "featured" to featured,
        "available" to available,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toAdminUpdateMap(): Map<String, Any> = mapOf(
        "nameBn" to nameBn.trim(),
        "nameEn" to nameEn.trim(),
        "category" to category,
        "unit" to unit.trim(),
        "price" to price,
        "originalPrice" to maxOf(originalPrice, price),
        "stock" to stock.coerceAtLeast(0L),
        "lowStockThreshold" to lowStockThreshold.coerceAtLeast(0L),
        "description" to description.trim(),
        "imageKey" to imageKey,
        "featured" to featured,
        "available" to available,
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class Coupon(
    @DocumentId val id: String = "",
    val code: String = "",
    val titleBn: String = "",
    val discountType: String = CouponDiscountType.PERCENT.name,
    val discountValue: Double = 0.0,
    val minOrderAmount: Double = 0.0,
    val active: Boolean = true,
    val expiryText: String = "৩১ ডিসেম্বর ২০২৬",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val typeEnum: CouponDiscountType
        get() = CouponDiscountType.fromRaw(discountType)

    fun calculateDiscount(subtotal: Double): Double {
        if (!active || subtotal < minOrderAmount) return 0.0
        val raw = when (typeEnum) {
            CouponDiscountType.PERCENT -> subtotal * (discountValue / 100.0)
            CouponDiscountType.FLAT -> discountValue
        }
        return raw.coerceIn(0.0, subtotal)
    }

    fun toCreateMap(): Map<String, Any> = mapOf(
        "code" to code.trim().uppercase(),
        "titleBn" to titleBn.trim(),
        "discountType" to discountType,
        "discountValue" to discountValue,
        "minOrderAmount" to minOrderAmount,
        "active" to active,
        "expiryText" to expiryText.trim(),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class Banner(
    @DocumentId val id: String = "",
    val titleBn: String = "",
    val subtitleBn: String = "",
    val badgeText: String = "বিশেষ অফার",
    val couponCode: String = "",
    val active: Boolean = true,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "titleBn" to titleBn.trim(),
        "subtitleBn" to subtitleBn.trim(),
        "badgeText" to badgeText.trim(),
        "couponCode" to couponCode.trim().uppercase(),
        "active" to active,
        "sortOrder" to sortOrder,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class CartItem(
    @DocumentId val id: String = "",
    val productId: String = "",
    val nameBn: String = "",
    val nameEn: String = "",
    val unit: String = "",
    val price: Double = 0.0,
    val quantity: Long = 1L,
    val imageKey: String = "tomato",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val lineTotal: Double
        get() = price * quantity

    fun toWriteMap(): Map<String, Any> = mapOf(
        "productId" to productId,
        "nameBn" to nameBn,
        "nameEn" to nameEn,
        "unit" to unit,
        "price" to price,
        "quantity" to quantity,
        "imageKey" to imageKey,
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class OrderItem(
    val productId: String = "",
    val nameBn: String = "",
    val unit: String = "",
    val quantity: Long = 1L,
    val unitPrice: Double = 0.0,
    val lineTotal: Double = 0.0
) {
    fun toMap(): Map<String, Any> = mapOf(
        "productId" to productId,
        "nameBn" to nameBn,
        "unit" to unit,
        "quantity" to quantity,
        "unitPrice" to unitPrice,
        "lineTotal" to lineTotal
    )
}

@Keep
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val userId: String = "",
    val orderNumber: String = "",
    val customerName: String = "",
    val customerEmail: String = "",
    val phone: String = "",
    val deliveryAddress: String = "",
    val deliverySlot: String = "",
    val paymentMethod: String = PaymentMethod.CASH_ON_DELIVERY.name,
    val items: List<OrderItem> = emptyList(),
    val subtotal: Double = 0.0,
    val discount: Double = 0.0,
    val deliveryFee: Double = 0.0,
    val total: Double = 0.0,
    val couponCode: String = "",
    val status: String = OrderStatus.PENDING.name,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: OrderStatus
        get() = OrderStatus.fromRaw(status)

    val paymentMethodEnum: PaymentMethod
        get() = PaymentMethod.fromRaw(paymentMethod)
}

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val type: String = "ORDER",
    val orderId: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "title" to title.trim(),
        "message" to message.trim(),
        "type" to type,
        "orderId" to orderId,
        "read" to read,
        "createdAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val phoneNumber: String = "",
    val displayName: String = "",
    val email: String = "",
    val authProvider: String = "PHONE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
