package com.example.edittana.bill

import java.nio.charset.Charset

/**
 * Object ที่ทำหน้าที่เป็น "ผู้เชี่ยวชาญด้านการจัดวาง" โดยเฉพาะ
 * รับ String ที่มีแท็ก และแปลงเป็นชุดคำสั่ง ByteArray ที่พร้อมพิมพ์
 */
object ReceiptFormatter {

    // กำหนดค่าความกว้างของกระดาษขนาดต่างๆ (เป็นจำนวนตัวอักษร)
    const val WIDTH_80MM = 48
    const val WIDTH_58MM = 32

    // คำสั่ง ESC/POS สำหรับจัดตำแหน่ง
    private val ALIGN_LEFT = byteArrayOf(0x1B, 0x61, 0)
    private val ALIGN_CENTER = byteArrayOf(0x1B, 0x61, 1)
    private val ALIGN_RIGHT = byteArrayOf(0x1B, 0x61, 2)

    /**
     * ฟังก์ชันหลักที่ ViewModel จะเรียกใช้
     * @param textWithTags คือ String ดิบๆ จาก BillGenerator
     * @param paperWidthChars คือความกว้างกระดาษที่ต้องการ (ใช้ค่า 80mm เป็นดีฟอลต์)
     * @return List ของ ByteArray ที่พร้อมส่งไปให้ PrinterHelper
     */
    fun format(textWithTags: String, paperWidthChars: Int = WIDTH_80MM): List<ByteArray> {
        val commands = mutableListOf<ByteArray>()
        val thaiCharset = Charset.forName("CP874")

        textWithTags.lines().forEach { line ->
            var processedLine = line
            var alignmentCommand = ALIGN_LEFT // จัดซ้ายเป็นค่าเริ่มต้น

            // 1. แยกคำสั่งจัดวางหลักออกจากบรรทัด
            when {
                line.startsWith("[C]") -> {
                    alignmentCommand = ALIGN_CENTER
                    processedLine = line.substring(3)
                }
                line.startsWith("[L]") -> {
                    alignmentCommand = ALIGN_LEFT
                    processedLine = line.substring(3)
                }
                line.startsWith("[R]") -> {
                    alignmentCommand = ALIGN_RIGHT
                    processedLine = line.substring(3)
                }
            }

            // 2. จัดการแท็กย่อย [LL], [CC], [RR] โดยใช้ฟังก์ชันที่ปรับปรุงแล้ว
            val finalLine = if (processedLine.contains("[LL]") || processedLine.contains("[CC]") || processedLine.contains("[RR]")) {
                formatLineWithSubTags(processedLine, paperWidthChars)
            } else {
                processedLine
            }

            // 3. เพิ่มคำสั่งจัดวางและข้อมูลบรรทัดลงใน List
            commands.add(alignmentCommand)
            commands.add((finalLine + "\n").toByteArray(thaiCharset))
        }
        return commands
    }

    /**
     * ฟังก์ชันที่ใช้หลักการ "วัดจากขอบขวา" เพื่อจัดคอลัมน์
     */
    private fun formatLineWithSubTags(line: String, paperWidth: Int): String {
        val delimiter = "||--||"
        val tempLine = line.replace("[LL]", "").replace("[CC]", delimiter).replace("[RR]", delimiter)
        val parts = tempLine.split(delimiter)
        if (parts.isEmpty()) return ""

        val leftText = parts.getOrElse(0) { "" }
        val centerText = if (parts.size == 3) parts.getOrElse(1) { "" } else ""
        val rightText = if (parts.size >= 2) parts.last() else ""

        return when (parts.size) {
            3 -> { // กรณี [LL]...[CC]...[RR] เช่น "รายการ", "จำนวน", "รวม"
                // --- หลักการใหม่: วัดจากขวา ---
                // 1. กำหนดความกว้างของแต่ละคอลัมน์จากขวาไปซ้าย
                val rightColumnWidth = 12  // คอลัมน์ "รวม" กว้าง 10 ตัวอักษร
                val centerColumnWidth = 20 // คอลัมน์ "จำนวน" กว้าง 10 ตัวอักษร

                // 2. เตรียมข้อความแต่ละส่วนให้พร้อม
                val paddedRightText = rightText.padStart(rightColumnWidth) // เติมช่องว่างข้างหน้าให้ครบ 10
                val paddedCenterText = centerText.padStart(centerColumnWidth) // เติมช่องว่างข้างหน้าให้ครบ 10

                // 3. คำนวณความกว้างที่เหลือสำหรับคอลัมน์ซ้าย (ชื่อสินค้า)
                val leftColumnMaxWidth = paperWidth - paddedCenterText.length - paddedRightText.length
                val truncatedLeftText = if (leftText.length > leftColumnMaxWidth) {
                    leftText.substring(0, leftColumnMaxWidth) // ถ้าชื่อยาวไป ให้ตัดออก
                } else {
                    leftText
                }

                // 4. เติมช่องว่างตรงกลางระหว่างคอลัมน์ซ้ายและคอลัมน์กลาง
                val spaceBetween = " ".repeat(maxOf(0, leftColumnMaxWidth - truncatedLeftText.length))

                // 5. ประกอบร่างทั้งหมดเข้าด้วยกัน
                truncatedLeftText + spaceBetween + paddedCenterText + paddedRightText
            }
            2 -> { // กรณี [LL]...[RR] เช่น "รวมทั้งหมด", "ยอดเงิน"
                val totalPadding = paperWidth - (leftText.length + rightText.length)
                leftText + " ".repeat(maxOf(0, totalPadding)) + rightText
            }
            else -> { // กรณีอื่นๆ ที่มีแค่ [LL]
                leftText
            }
        }
    }
}
