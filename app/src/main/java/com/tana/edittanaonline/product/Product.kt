package com.tana.edittanaonline.product

data class Product(
    val id: String = "",
    val nickname: String = "",
    val name: String = "",
    val price: Double = 0.0,
    val group: String? = null,
    val imageUrl: String? = null,
    val type: String? = null
)
