package com.tana.edittanaonline.data

data class Bill(
    val id: String = "",
    val timestamp: Long = 0L,
    val sumTotal: Double = 0.0,
    val payment: String = "",
    val status: String = "",
    val note: String? = null
)
