package com.example.edittana.bill

import android.content.Context

object BillGenerator {

    // Data class สำหรับรับข้อมูล Item ที่จะพิมพ์ (ทุกคนต้องใช้ฟอร์แมตนี้)
    data class ItemDetail(
        val itemName: String,
        val quantity: Double,
        val unitPrice: Double
    )

    fun generateBillContent(
        context: Context,
        items: List<ItemDetail>,
        totalAmount: String,
        transactionType: String,
        relatedParty: String,
        paymentMethod: String,
        transactionId: String,
        displayDate: String
    ): String {
        val sb = StringBuilder()

// 1. เข้าถึง SharedPreferences ผ่าน context ที่ได้รับเข้ามา
        val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)

// 2. ดึงค่าแต่ละตัวออกมา โดยใช้ Key ที่คุณเคยบอก และใส่ค่าดีฟอลต์ไว้
        val storeName = prefs.getString("receipt_shopname", "ชื่อร้าน") ?: "ชื่อร้าน"
        val address = prefs.getString("receipt_header", "") ?: ""
        val phoneNumber = prefs.getString("receipt_phone", "") ?: ""
        val receiptCuion = prefs.getString("receipt_cuion", "ขอบคุณที่ใช้บริการ") ?: "ขอบคุณที่ใช้บริการ"
        val receiptFooter = prefs.getString("receipt_footer", "") ?: ""



        // *** สร้างเส้นคั่นขนาด 48 ตัวอักษรตามที่คุณต้องการ ***
        val lineSeparator = "-".repeat(48)

        // --- ส่วนหัว (จัดเรียงใหม่ และไม่แสดงค่าว่าง) ---
        // ชื่อร้าน (แสดงเสมอ)
        sb.append("[C]$storeName\n")

        // ที่อยู่ (แสดงก็ต่อเมื่อมีข้อมูล)
        if (address.isNotBlank()) {
            sb.append("[C]$address\n")
        }

        // เบอร์โทร (แสดงก็ต่อเมื่อมีข้อมูล)
        if (phoneNumber.isNotBlank()) {
            sb.append("[C]$phoneNumber\n")
        }

        sb.append("\n") // เว้นบรรทัดก่อนรายละเอียด

        // ID, ประเภท, วันที่ (จัดชิดซ้าย)
        sb.append("[L]ID: $transactionId\n")
        sb.append("[L]การ: $transactionType\n")
        sb.append("[L]วันที่: $displayDate\n")
        sb.append("[C]$lineSeparator\n")

        // --- ส่วนรายการสินค้า (ใช้แท็กย่อย) ---
        sb.append("[L][LL]รายการ[ราคา][CC]จำนวน[RR]รวม\n")
        sb.append("[C]$lineSeparator\n")

        items.forEach { item ->
            val formattedQty = "%.1f".format(item.quantity)
            val formattedPrice = "%,.0f".format(item.unitPrice) // สร้างราคาต่อหน่วย
            val lineTotal = "%,.0f".format(item.quantity * item.unitPrice)

            val itemLine = "[L][LL]${item.itemName}[$formattedPrice][CC]$formattedQty[RR]$lineTotal\n"
            sb.append(itemLine)
        }
        sb.append("[C]$lineSeparator\n")

        // --- ส่วนท้าย ---
        val formattedTotal = "%,.0f".format(totalAmount.toDoubleOrNull() ?: 0.0)
        sb.append("[L][LL]รวมทั้งหมด[CC]$formattedTotal บาท\n")

        sb.append("[C]\n")
        sb.append("[C]$receiptCuion\n\n")

        return sb.toString()
    }
}