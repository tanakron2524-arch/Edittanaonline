package com.example.edittana.bill

import android.content.Context

object BillGenerator {

    data class ItemDetail(
        val itemName: String,
        val quantity: Double,
        val unitPrice: Double,
        val lineTotal: Double // << **เพิ่มตัวนี้เข้ามา**
    )

    fun generateBillContent(
        context: Context,
        items: List<ItemDetail>,
        totalAmount: String,
        transactionType: String, // Kept for compatibility
        relatedParty: String,    // Kept for compatibility
        paymentMethod: String,   // Kept for compatibility
        transactionId: String,
        displayDate: String
    ): String {
        val sb = StringBuilder()
        val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)

        val storeName = prefs.getString("receipt_shopname", "ชื่อร้าน") ?: "ชื่อร้าน"
        val phoneNumber = prefs.getString("receipt_phone", "") ?: ""
        val receiptCuion = prefs.getString("receipt_cuion", "ขอบคุณที่ใช้บริการ") ?: "ขอบคุณที่ใช้บริการ"

        val separator = "-".repeat(48)

        // --- ส่วนหัว --- 
        if (storeName.isNotBlank()) {
            sb.append("[C][BIG]<b>$storeName</b>\n")
        }
        if (phoneNumber.isNotBlank()) {
            sb.append("เบอร์โทร : $phoneNumber\n")
        }
        if (transactionId.isNotBlank()) {
            sb.append("ID: $transactionId\n")
        }
        if (displayDate.isNotBlank()) {
            sb.append("วันที่: $displayDate\n")
        }
        sb.append("[C]$separator\n")

        // --- ส่วนรายการสินค้า ---
        sb.append("<b>รายการ[ราคา][CC]จำนวน[RR]รวม</b>\n")
        sb.append("[C]$separator\n")

        // วนลูปรายการสินค้า
        items.forEach { item ->

            // **บังคับให้ราคารวมเป็น String ที่จัดรูปแบบแล้ว**
            val finalLineTotalString: String = "%,.0f".format(item.lineTotal)

            // **บังคับให้จำนวนเป็น String ที่จัดรูปแบบแล้ว**
            val finalQtyString: String = "%.1f".format(item.quantity)

            // **บังคับให้ราคาต่อหน่วยเป็น String ที่จัดรูปแบบแล้ว**
            val finalPriceString: String = "%,.1f".format(item.unitPrice)

            sb.append("${item.itemName}[$finalPriceString][CC]$finalQtyString[RR]$finalLineTotalString\n")
        }
        sb.append("[C]$separator\n")

        // --- ส่วนท้าย ---
        val formattedTotal = "%,.0f".format(totalAmount.toDoubleOrNull() ?: 0.0) + " บาท"

        sb.append("[BIG]<b>รวมทั้งหมด   $formattedTotal</b>\n")

        // ข้อความท้ายบิล
        if (receiptCuion.isNotBlank()) {
            sb.append("\n[C]$receiptCuion\n\n")
        }

        return sb.toString()
    }
}
