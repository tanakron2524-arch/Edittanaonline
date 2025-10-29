package com.example.edittana.bill

import android.annotation.SuppressLint
import android.content.Context
import com.example.edittana.data.BillWithItems
import com.example.edittana.setting.SettingsManager
import java.text.DecimalFormat
import java.util.Calendar
import kotlin.math.abs

object BillGenerator {

    @SuppressLint("DefaultLocale")
    fun generateBillContent(context: Context, billWithItems: BillWithItems): String {
        val sb = StringBuilder()
        val settingsManager = SettingsManager(context)
        val separator = "-".repeat(48) // Using a fixed width based on the printer's capability

        // 1. Header
        val storeName = settingsManager.getReceiptShopName()
        val address = settingsManager.getReceiptHeader()
        val phone = settingsManager.getReceiptPhone()
        val calendar = Calendar.getInstance().apply {
            timeInMillis = billWithItems.bill.timestamp
        }

        // 2. ดึงข้อมูล วัน, เดือน, ปี (ค.ศ.), ชั่วโมง, นาที
        val day = calendar.get(Calendar.DAY_OF_MONTH)
        val month = calendar.get(Calendar.MONTH) + 1 // เดือนจะเริ่มนับจาก 0 ดังนั้นต้องบวก 1
        val christianYear = calendar.get(Calendar.YEAR)
        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        val minute = calendar.get(Calendar.MINUTE)

        // 3. แปลงปี ค.ศ. เป็น พ.ศ. (หัวใจสำคัญ)
        val buddhistYear = christianYear + 543

        // 4. ประกอบร่างข้อความวันที่ขึ้นมาใหม่ด้วยตัวเอง
        //    ใช้ String.format เพื่อให้เลขมี 0 นำหน้าเสมอ (เช่น 07, 09)
        val displayDate = String.format(
            "%02d/%02d/%d %02d:%02d",
            day, month, buddhistYear, hour, minute
        )
        sb.append("[C]<b>[BIG]$storeName</b>\n")
        if (!address.isNullOrBlank()) sb.append("[L]$address\n")
        if (!phone.isNullOrBlank()) sb.append("[L]โทร : $phone\n")
        sb.append("[L]ลำดับ : ${billWithItems.bill.id}\n")
        sb.append("[L]วันที่ : $displayDate\n")
        sb.append("$separator\n")

        // 2. Items (Using [CC] and [RR] for columns)
        val totalFormatter = DecimalFormat("#,##0.#")

        // Header - <<< แก้ไขหัวตาราง >>>
        sb.append("<b>[LL]รายการ[ราคา][CC]จำนวน[RR]รวม</b>\n")
        sb.append("$separator\n")

        // Item loop - <<< แก้ไขรูปแบบรายการสินค้า >>>
        for (item in billWithItems.items) {
            val formattedPrice = totalFormatter.format(item.price) // จัดรูปแบบราคาต่อหน่วย
            val itemNameWithPrice = "${item.name}[$formattedPrice]"
            val quantity = totalFormatter.format(item.quantity)
            val total = totalFormatter.format(item.lineTotal)
            sb.append("<b>[LL]$itemNameWithPrice[CC]$quantity[RR]$total</b>\n")
        }
        sb.append("$separator\n")

        // 3. Footer
        val customFooter = settingsManager.getReceiptCuion()
        val formattedTotal = totalFormatter.format(abs(billWithItems.bill.sumTotal))

        sb.append("[C]<b>[BIG]รวมทั้งหมด: $formattedTotal</b>\n")
        if(!customFooter.isNullOrBlank()) {
            sb.append("\n")
            sb.append("<b>[C]$customFooter\n")
        }
        sb.append("\n") // Feed paper before cut

        return sb.toString()
    }
}
