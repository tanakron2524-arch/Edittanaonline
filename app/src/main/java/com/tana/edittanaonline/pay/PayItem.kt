package com.tana.edittanaonline.pay

import java.util.Date
import java.util.UUID

data class PayItem(
    val id: String= UUID.randomUUID().toString(),
    val date: Date,
    val payname: String, // คำอธิบายรายการจ่าย
    val amount: Double,
    val categoryOfPayment: String?, // หมวดหมู่ย่อย (เช่น "อาหาร")
    val paymentMethod: String?
)