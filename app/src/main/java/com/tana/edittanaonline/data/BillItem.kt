package com.tana.edittanaonline.data

data class BillItem(
    val itemId: String = "",
    val productId: String? = null,
    val name: String = "",
    val price: Double = 0.0,
    val quantity: Double = 0.0,
    val timestamp: Long = 0L,
    val lineTotal: Double = 0.0
)
