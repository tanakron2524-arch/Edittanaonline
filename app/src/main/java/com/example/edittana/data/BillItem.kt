package com.example.edittana.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(
    tableName = "bill_item",
    foreignKeys = [ForeignKey(
        entity = Bill::class,
        parentColumns = ["id"],
        childColumns = ["billOwnerId"],
        onDelete = ForeignKey.CASCADE
    )]
)
data class BillItem(
    @PrimaryKey(autoGenerate = true) val itemId: Int = 0,
    val billOwnerId: Int,
    val productId: String?,
    val name: String,
    val price: Double,
    val quantity: Double,
    val timestamp: Long,
    val lineTotal: Double
)