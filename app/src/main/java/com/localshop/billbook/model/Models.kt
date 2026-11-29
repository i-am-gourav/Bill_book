package com.localshop.billbook.model

data class Product(
    val id: Long = 0,
    val name: String,
    val price: Double
)

data class BillItem(
    val productName: String,
    val price: Double,
    var quantity: Int
) {
    val total: Double
        get() = price * quantity
}

data class Bill(
    val id: Long = 0,
    val billNumber: String,
    val timestamp: Long,
    val items: List<BillItem>,
    val subtotal: Double,
    val discountAmount: Double,
    val taxAmount: Double,
    val totalAmount: Double,
    val customerPhone: String = ""
)

data class ShopProfile(
    val shopName: String,
    val shopPhone: String,
    val upiId: String
)
