package com.tana.edittanaonline.print

// พิมพ์เขียวสำหรับ "รายการ" แต่ละแถว (แกะมาจาก Row ใน Column ที่วนลูป)
data class PrintRow(
    val column1: String, // สำหรับ "สินค้า [ราคา]"
    val column2: String, // สำหรับ "จำนวน"
    val column3: String  // สำหรับ "รวม"
)

// พิมพ์เขียวสำหรับ "ข้อมูลทั้งหน้า" (แกะมาจาก Composable ทั้งหมด)
data class ReceiptBlueprint(
    // --- Header ---
    val shopName: String,
    val title: String,          // "ใบเสร็จรับเงิน" หรือ "รายงานสรุป..."
    val shopPhone: String,      // "เบอร์ : ..."
    val date: String,           // "วันที่ : ..."

    // --- Table Labels (ส่วนนี้เรากำหนดค่า default ได้เลย) ---
    val tableHeaderCol1: String = "สินค้า [ราคา]",
    val tableHeaderCol2: String = "จำนวน",
    val tableHeaderCol3: String = "รวม",

    // --- Content ---
    val rows: List<PrintRow>,

    // --- Footer ---
    val summaryTitle: String = "ยอดรวม:",
    val summaryValue: String,
    val footerMessage: String
)
