package com.example.data.firebase

import com.example.data.model.Banner
import com.example.data.model.Coupon
import com.example.data.model.CouponDiscountType
import com.example.data.model.Product
import com.example.data.model.ProductCategory
import com.example.data.model.StoreProfile

object AmarDokanSeedData {
    val defaultStoreProfile = StoreProfile(
        id = "amar_dokan_main",
        shopName = "আমার দোকান",
        shopNameEn = "Amar Dokan",
        tagline = "তাজা সবজি ও নিত্যপণ্য আপনার দোরগোড়ায়",
        phone = "+880 1712-345678",
        email = "support@amardokan.com",
        address = "বাড়ি ২৪, রোড ৫, ধানমন্ডি, ঢাকা-১২০৫",
        openingHours = "সকাল ৭:০০ - রাত ১০:০০",
        deliveryFee = 40L,
        freeDeliveryThreshold = 500L,
        estimatedDeliveryMins = 35L,
        storeOpen = true
    )

    val starterProducts: List<Pair<String, Product>> = listOf(
        "prod_tomato" to Product(
            nameBn = "দেশি লাল টমেটো",
            nameEn = "Fresh Red Tomato",
            category = ProductCategory.VEGETABLES.name,
            unit = "১ কেজি",
            price = 60.0,
            originalPrice = 75.0,
            stock = 48L,
            lowStockThreshold = 10L,
            description = "মাঠ থেকে সরাসরি সংগৃহীত রসালো ও তাজা দেশি লাল টমেটো।",
            imageKey = "tomato",
            featured = true,
            available = true
        ),
        "prod_spinach" to Product(
            nameBn = "তাজা পালং শাক",
            nameEn = "Organic Spinach",
            category = ProductCategory.VEGETABLES.name,
            unit = "১ আঁটি",
            price = 35.0,
            originalPrice = 40.0,
            stock = 32L,
            lowStockThreshold = 8L,
            description = "কীটনাশকমুক্ত সবুজ ও কচি পালং শাক, প্রতিদিন সকালে তোলা।",
            imageKey = "spinach",
            featured = true,
            available = true
        ),
        "prod_potato" to Product(
            nameBn = "ডায়মন্ড আলু",
            nameEn = "Diamond Potato",
            category = ProductCategory.VEGETABLES.name,
            unit = "১ কেজি",
            price = 45.0,
            originalPrice = 52.0,
            stock = 90L,
            lowStockThreshold = 15L,
            description = "পরিষ্কার ও বাছাইকৃত মুন্সিগঞ্জের তাজা আলু।",
            imageKey = "potato",
            featured = true,
            available = true
        ),
        "prod_brinjal" to Product(
            nameBn = "তাল বেগুন",
            nameEn = "Fresh Brinjal",
            category = ProductCategory.VEGETABLES.name,
            unit = "৫০০ গ্রাম",
            price = 40.0,
            originalPrice = 50.0,
            stock = 26L,
            lowStockThreshold = 8L,
            description = "ভর্তা ও ভাজির জন্য উপযুক্ত নরম ও তাজা তাল বেগুন।",
            imageKey = "brinjal",
            featured = false,
            available = true
        ),
        "prod_okra" to Product(
            nameBn = "কচি ঢেঁড়স",
            nameEn = "Tender Okra",
            category = ProductCategory.VEGETABLES.name,
            unit = "৫০০ গ্রাম",
            price = 38.0,
            originalPrice = 45.0,
            stock = 30L,
            lowStockThreshold = 8L,
            description = "প্রতিদিন সকালের ক্ষেত থেকে আনা কচি ঢেঁড়স।",
            imageKey = "okra",
            featured = false,
            available = true
        ),
        "prod_chili" to Product(
            nameBn = "দেশি কাঁচা মরিচ",
            nameEn = "Green Chili",
            category = ProductCategory.VEGETABLES.name,
            unit = "২৫০ গ্রাম",
            price = 30.0,
            originalPrice = 35.0,
            stock = 40L,
            lowStockThreshold = 10L,
            description = "ঝাল ও সুগন্ধি দেশি কাঁচা মরিচ।",
            imageKey = "chili",
            featured = false,
            available = true
        ),
        "prod_miniket_rice" to Product(
            nameBn = "মিনিকেট চাল (প্রিমিয়াম)",
            nameEn = "Miniket Rice 5kg",
            category = ProductCategory.GROCERY.name,
            unit = "৫ কেজি",
            price = 365.0,
            originalPrice = 395.0,
            stock = 25L,
            lowStockThreshold = 5L,
            description = "আমার দোকান-এর বাছাইকৃত ঝরঝরে ও সুস্বাদু প্রিমিয়াম মিনিকেট চাল।",
            imageKey = "rice",
            featured = true,
            available = true
        ),
        "prod_masoor_dal" to Product(
            nameBn = "দেশি মসুর ডাল",
            nameEn = "Red Masoor Dal",
            category = ProductCategory.GROCERY.name,
            unit = "১ কেজি",
            price = 135.0,
            originalPrice = 150.0,
            stock = 42L,
            lowStockThreshold = 10L,
            description = "পরিষ্কার ও বাছাইকৃত দানাদার দেশি মসুর ডাল।",
            imageKey = "dal",
            featured = false,
            available = true
        ),
        "prod_mustard_oil" to Product(
            nameBn = "খাঁটি ঘানি ভাঙা সরিষার তেল",
            nameEn = "Pure Mustard Oil",
            category = ProductCategory.SPICES_OIL.name,
            unit = "১ লিটার",
            price = 285.0,
            originalPrice = 320.0,
            stock = 18L,
            lowStockThreshold = 6L,
            description = "১০০% খাঁটি ও ঝাঁঝালো কাঠের ঘানি ভাঙা সরিষার তেল।",
            imageKey = "oil",
            featured = true,
            available = true
        ),
        "prod_onion" to Product(
            nameBn = "দেশি পেঁয়াজ",
            nameEn = "Local Red Onion",
            category = ProductCategory.SPICES_OIL.name,
            unit = "১ কেজি",
            price = 85.0,
            originalPrice = 95.0,
            stock = 60L,
            lowStockThreshold = 12L,
            description = "শুকনো ও ঝাঁঝালো ফরিদপুরের দেশি পেঁয়াজ।",
            imageKey = "onion",
            featured = false,
            available = true
        ),
        "prod_mango" to Product(
            nameBn = "হিমসাগর আম",
            nameEn = "Himsagar Mango",
            category = ProductCategory.FRUITS_DAIRY.name,
            unit = "১ কেজি",
            price = 140.0,
            originalPrice = 165.0,
            stock = 22L,
            lowStockThreshold = 6L,
            description = "ফরমালিনমুক্ত মিষ্টি ও সুগন্ধি রাজশাহীর হিমসাগর আম।",
            imageKey = "mango",
            featured = true,
            available = true
        ),
        "prod_milk" to Product(
            nameBn = "খাঁটি গরুর দুধ",
            nameEn = "Fresh Farm Milk",
            category = ProductCategory.FRUITS_DAIRY.name,
            unit = "১ লিটার",
            price = 95.0,
            originalPrice = 105.0,
            stock = 15L,
            lowStockThreshold = 5L,
            description = "প্রতিদিন সকালের তাজা ও ঘন খামারের গরুর দুধ।",
            imageKey = "milk",
            featured = false,
            available = true
        ),
        "prod_eggs" to Product(
            nameBn = "খামারের তাজা ডিম",
            nameEn = "Farm Fresh Eggs",
            category = ProductCategory.PROTEIN.name,
            unit = "১২ পিস (১ ডজন)",
            price = 145.0,
            originalPrice = 160.0,
            stock = 35L,
            lowStockThreshold = 8L,
            description = "পুষ্টিকর ও বাছাইকৃত তাজা লাল ডিম।",
            imageKey = "egg",
            featured = true,
            available = true
        ),
        "prod_rui_fish" to Product(
            nameBn = "তাজা রুই মাছ (কাটা)",
            nameEn = "Fresh Rui Fish",
            category = ProductCategory.PROTEIN.name,
            unit = "১ কেজি",
            price = 380.0,
            originalPrice = 420.0,
            stock = 7L,
            lowStockThreshold = 10L,
            description = "পরিষ্কার করে কাটা তাজা নদীর রুই মাছ।",
            imageKey = "fish",
            featured = false,
            available = true
        )
    )

    val starterCoupons: List<Pair<String, Coupon>> = listOf(
        "coupon_amardokan10" to Coupon(
            code = "AMARDOKAN10",
            titleBn = "আমার দোকান স্বাগতম ১০% ছাড়",
            discountType = CouponDiscountType.PERCENT.name,
            discountValue = 10.0,
            minOrderAmount = 200.0,
            active = true,
            expiryText = "৩১ ডিসেম্বর ২০২৬"
        ),
        "coupon_fresh50" to Coupon(
            code = "FRESH50",
            titleBn = "তাজা সবজিতে ৳৫০ ইনস্ট্যান্ট ছাড়",
            discountType = CouponDiscountType.FLAT.name,
            discountValue = 50.0,
            minOrderAmount = 450.0,
            active = true,
            expiryText = "৩০ নভেম্বর ২০২৬"
        )
    )

    val starterBanners: List<Pair<String, Banner>> = listOf(
        "banner_welcome" to Banner(
            titleBn = "আমার দোকান তাজা সবজি উৎসব",
            subtitleBn = "AMARDOKAN10 কোডে পান ১০% ছাড় ও দ্রুত ডেলিভারি",
            badgeText = "নতুন অফার",
            couponCode = "AMARDOKAN10",
            active = true,
            sortOrder = 1L
        ),
        "banner_free_delivery" to Banner(
            titleBn = "৳৫০০+ অর্ডারে ফ্রি ডেলিভারি!",
            subtitleBn = "আমার দোকান থেকে প্রতিদিনের বাজার ঘরে বসেই মাত্র ৩৫ মিনিটে",
            badgeText = "ফ্রি ডেলিভারি",
            couponCode = "FRESH50",
            active = true,
            sortOrder = 2L
        )
    )
}
