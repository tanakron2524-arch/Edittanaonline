package com.example.edittana.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bill")
data class Bill(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val timestamp: Long,
    val sumTotal: Double,
    val payment: String,
    val status: String,
    val note: String?
)