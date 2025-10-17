package com.example.edittana.product

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "products")
data class Product(
    @PrimaryKey val id: String,
    val nickname: String,
    val name: String,
    val price: Double,
    val group: String?,
    val imageUrl: String?,
    val type: String?
)
