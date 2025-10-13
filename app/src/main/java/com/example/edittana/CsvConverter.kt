// File: CsvHelper.kt (หรือชื่ออื่นที่เหมาะสม)
package com.example.edittana // หรือ package ของคุณ

import android.content.Context
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileWriter

object CsvJsonHelper {

    /**
     * สร้าง JSON string สำหรับรายการซื้อที่มีหลายรายการสินค้า
     * @param cartItems ลิสต์ของ CartItem (สมมติว่า CartItem มี product ที่มี id, name, price และ CartItem มี quantity)
     * @return JSON string ของลิสต์รายการสินค้า
     */
    fun createPurchaseItemListJson(cartItems: List<com.example.edittana.CartItem>): String {
        val itemsJsonArray = JSONArray()
        cartItems.forEach { cartItem ->
            // --- แก้ไขทั้งหมด: ดึงข้อมูลจาก cartItem โดยตรง ---
            val itemJson = JSONObject()
            itemJson.put("itemId", cartItem.id)   // <--- ใช้ productId
            itemJson.put("itemName", cartItem.name) // <--- ใช้ productName
            itemJson.put("quantity", cartItem.quantity)
            itemJson.put("unitPrice", cartItem.price)      // <--- ใช้ price (ราคาที่ล็อกไว้)
            itemJson.put("lineTotal", cartItem.total)      // <--- ใช้ total (ยอดรวมที่คำนวณแล้ว)
            itemsJsonArray.put(itemJson)
        }
        return itemsJsonArray.toString()
    }


    /**
     * สร้าง JSON string สำหรับรายการเดี่ยว (ขาย, จ่าย, การเงิน)
     * @param itemId ID ของรายการ
     * @param itemName ชื่อ/คำอธิบายของรายการ
     * @param quantity จำนวน (ปกติคือ 1)
     * @param unitPrice ราคาต่อหน่วย/ยอดเงิน
     * @return JSON string ของลิสต์ที่มีรายการเดียว
     */
    fun createSingleEntryItemListJson(
        itemId: String,
        itemName: String,
        quantity: Double,
        unitPrice: Double,
        lineTotal: Double,
    ): String {
        val itemJson = JSONObject()
        itemJson.put("itemId", itemId)
        itemJson.put("itemName", itemName)
        itemJson.put("quantity", quantity)
        itemJson.put("unitPrice", unitPrice)
        itemJson.put("lineTotal", quantity * unitPrice) // คำนวณ lineTotal

        val listJsonArray = JSONArray()
        listJsonArray.put(itemJson)
        return listJsonArray.toString()
    }

    fun saveTransactionJsonL(
        context: Context,
        transactionType: String,      // "ซื้อ", "ขาย", "จ่าย"
        relatedParty: String,         // ชื่อผู้ขาย, ชื่อลูกค้า
        paymentMethod: String,
        cartItems: List<CartItem>,    // **รับเป็น List เสมอ** (ถ้ามีชิ้นเดียว ก็ส่ง List ที่มี 1 item)
        cartTotal: Double
    ): Result<String> { // คืนค่าเป็น Result เพื่อบอกผลลัพธ์
        Log.d("CsvJsonHelper", "เริ่มต้นกระบวนการบันทึก Transaction ประเภท: $transactionType")

        if (cartItems.isEmpty()) {
            Log.w("CsvJsonHelper", "ตะกร้าว่างเปล่า ยกเลิกการบันทึก")
            return Result.failure(Exception("ไม่มีสินค้าในตะกร้าที่จะบันทึก"))
        }

        return try {
            val transactionId =
                "${transactionType.first().uppercaseChar()}-${System.currentTimeMillis()}"
            val timestamp = System.currentTimeMillis()

            // ยอด "ซื้อ" หรือ "จ่าย" ควรเป็นค่าลบ, "ขาย" เป็นบวก
            val totalAmount = when (transactionType.lowercase()) {
                "ซื้อ", "จ่าย" -> -cartTotal
                else -> cartTotal // "ขาย" หรืออื่นๆ
            }

            // --- ใช้ฟังก์ชันสร้าง itemListJson ที่เหมาะสม ---
            val itemListJsonString = createPurchaseItemListJson(cartItems)

            val mainDescription = cartItems.firstOrNull()?.name ?: "สินค้าหลายรายการ"
            val totalQuantity = cartItems.sumOf { it.quantity }
            val averageUnitPrice =
                if (totalQuantity > 0 && totalAmount != 0.0) totalAmount / totalQuantity else 0.0

            // สร้าง JSON Object หลัก
            val transactionJson = JSONObject().apply {
                put("transactionId", transactionId)
                put("timestamp", timestamp)
                put("itemDescription", mainDescription)
                put("transactionType", transactionType)
                put("quantity", totalQuantity)
                put("unitPrice", averageUnitPrice)
                put("totalAmount", totalAmount)
                put("paymentMethod", paymentMethod)
                put("relatedParty", relatedParty.ifBlank { "ไม่ระบุ" })
                put("itemListJson", itemListJsonString)
            }

            val jsonStringDataRow = transactionJson.toString() + "\n"
            Log.d("CsvJsonHelper", "JSON Line to write: $jsonStringDataRow")

            val fileName = "transactions_log.jsonl"
            val file = File(context.filesDir, fileName)

            // เขียนไฟล์
            FileWriter(file, true).use { writer ->
                writer.append(jsonStringDataRow)
            }

            Log.i("CsvJsonHelper", "บันทึก Transaction (ID: $transactionId) สำเร็จ")
            Result.success(transactionId) // ส่ง transactionId กลับไปเมื่อสำเร็จ

        } catch (e: Exception) {
            Log.e("CsvJsonHelper", "เกิดข้อผิดพลาดในการบันทึก Transaction: ${e.message}", e)
            Result.failure(e)
        }
    }

//แปลงการบันทึกค่าซื้อเป็นฟังก์ชันเพิ่ม

 /*   suspend fun savePurchaseTransactionJsonL(
        context: Context,
        sellerName: String,
        paymentMethod: String,
        cartItems: List<CartItem>, // สมมติว่า CartItem มีข้อมูลเพียงพอ
        cartTotal: Double,
    ): Result<String> { // คืนค่าเป็น Result เพื่อบอกความสำเร็จ (พร้อม ID) หรือความล้มเหลว
        Log.d("CsvJsonHelper", "เริ่มต้นกระบวนการบันทึก Transaction การซื้อ...")

        if (cartItems.isEmpty()) {
            Log.w("CsvJsonHelper", "ตะกร้าว่างเปล่า ยกเลิกการบันทึก")
            return Result.failure(Exception("ไม่มีสินค้าในตะกร้าที่จะบันทึก"))
        }

        return try {
            val purchaseId = "P-${System.currentTimeMillis()}"
            val timestamp = System.currentTimeMillis()
            val currentTotalAmount = cartTotal * -1

            // --- ใช้ฟังก์ชันใน Helper เดียวกันสร้าง itemListJson ---
            val itemListJsonString = createPurchaseItemListJson(cartItems)

            val mainPurchaseDescription = cartItems.firstOrNull()?.name?.let {
                "$it"
            } ?: "ซื้อสินค้าหลายรายการจาก ${sellerName.ifBlank { "ไม่ระบุ" }}"

            val totalQuantity = cartItems.sumOf { it.quantity }
            val averageUnitPrice =
                if (totalQuantity > 0 && currentTotalAmount != 0.0) currentTotalAmount / totalQuantity else 0.0

            // สร้าง JSON Object
            val transactionJson = JSONObject().apply {
                put("transactionId", purchaseId)
                put("timestamp", timestamp)
                put("itemDescription", mainPurchaseDescription)
                put("transactionType", "ซื้อ")
                put("quantity", totalQuantity)
                put("unitPrice", averageUnitPrice)
                put("totalAmount", currentTotalAmount)
                put("paymentMethod", paymentMethod)
                put("relatedParty", sellerName.trim())
                put("itemListJson", itemListJsonString)
            }

            val jsonStringDataRow = transactionJson.toString() + "\n"
            Log.d("CsvJsonHelper", "JSON Line to write: $jsonStringDataRow")

            val fileName = "transactions_log.jsonl"
            val directory = context.filesDir
            if (!directory.exists()) {
                directory.mkdirs()
            }
            val file = File(directory, fileName)

            // เขียนไฟล์
            FileWriter(file, true).use { writer ->
                writer.append(jsonStringDataRow)
            }

            Log.i("CsvJsonHelper", "บันทึก Transaction (ID: $purchaseId) สำเร็จ")
            Result.success(purchaseId) // ส่ง purchaseId กลับไปเมื่อสำเร็จ

        } catch (e: IOException) {
            Log.e("CsvJsonHelper", "IOException ขณะเขียนไฟล์: ${e.message}", e)
            Result.failure(e)
        } catch (e: Exception) {
            Log.e("CsvJsonHelper", "เกิดข้อผิดพลาดทั่วไป: ${e.message}", e)
            Result.failure(e)
        }
    }*/
}



