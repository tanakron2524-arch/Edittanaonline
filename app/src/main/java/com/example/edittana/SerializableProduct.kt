package com.example.edittana

import java.io.Serializable

data class SerializableProduct(
    val id: String,
    val nickname: String,
    val name: String,
    val price: Double,
    val group: String?, // Nullable if a product might not have a group
    val imageUrl: String?  // Nullable if a product might not have an image path/URL

) : Serializable // Remove ": Serializable" if you don't need it

