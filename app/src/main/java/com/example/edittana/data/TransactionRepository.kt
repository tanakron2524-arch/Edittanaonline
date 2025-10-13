package com.example.edittana.data

import android.content.Context
import android.util.Log
import com.example.edittana.bill.ParsedPurchaseItemDetail // Import ตัวที่สมบูรณ์แล้ว
import com.example.edittana.bill.ParsedPurchaseRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.FileReader
import java.io.IOException

// Repository ทำหน้าที่เป็น "แหล่งข้อมูลความจริงเพียงแหล่งเดียว" (Single Source of Truth)
class PurchaseRepository(private val context: Context) {

    // **หัวใจสำคัญ**
    // ฟังก์ชันนี้จะทำหน้าที่อ่านไฟล์และแปลงข้อมูลที่ซับซ้อนทั้งหมด
    // แล้วคืนค่าเป็นข้อมูลที่ "พร้อมใช้งานที่สุด"
    suspend fun getEnrichedPurchaseItems(): List<ParsedPurchaseItemDetail> {
        val records = loadPurchasesFromJsonLines(context)
        // ใช้ flatMap เพื่อแปลงจาก List<Record> ไปเป็น List<Item> ที่แบนราบ
        return records.flatMap { it.items }
    }

    //
    // --- โค้ด loadPurchasesFromJsonLines ทั้งหมดจาก ReportViewModel.kt ย้ายมาไว้ที่นี่ ---
    //
    private suspend fun loadPurchasesFromJsonLines(context: Context): List<ParsedPurchaseRecord> {
        return withContext(Dispatchers.IO) {
            val purchases = mutableListOf<ParsedPurchaseRecord>()
            val fileName = "transactions_log.jsonl"
            val file = File(context.filesDir, fileName)

            if (!file.exists()) {
                Log.w("PurchaseRepository", "$fileName not found.")
                return@withContext emptyList()
            }

            try {
                BufferedReader(FileReader(file)).useLines { lines ->
                    lines.forEach { line ->
                        if (line.isNotBlank()) {
                            try {
                                val jsonObject = JSONObject(line)
                                val timestamp = jsonObject.getLong("timestamp")
                                val transactionType = jsonObject.getString("transactionType")
                                val paymentMethod = jsonObject.getString("paymentMethod")

                                val itemsJsonString = jsonObject.getString("itemListJson")
                                val itemsList = mutableListOf<ParsedPurchaseItemDetail>()
                                try {
                                    val jsonArray = JSONArray(itemsJsonString)
                                    for (i in 0 until jsonArray.length()) {
                                        val itemObj = jsonArray.getJSONObject(i)
                                        itemsList.add(
                                            ParsedPurchaseItemDetail(
                                                transactionId = itemObj.optString("timestamp", itemObj.optString("productId")),

                                                productId = itemObj.optString("itemId", itemObj.optString("productId")),

                                                productName = itemObj.optString("itemName", itemObj.optString("productName")),
                                                quantity = itemObj.optDouble("quantity", 0.0),
                                                unitPrice = itemObj.optDouble("unitPrice", 0.0),
                                                lineTotal = itemObj.optDouble("lineTotal", itemObj.optDouble("price", 0.0)),
                                                // ข้อมูลที่เพิ่มเข้ามาก็ถูกจัดการที่นี่เรียบร้อย
                                                timestamp = timestamp,
                                                transactionType = transactionType,
                                                paymentMethod = paymentMethod
                                            )
                                        )
                                    }
                                } catch (e: org.json.JSONException) {
                                    Log.e("PurchaseRepository", "Error parsing items JSON: ${e.message}")
                                }

                                purchases.add(
                                    ParsedPurchaseRecord(
                                        transactionId = jsonObject.getString("transactionId"),
                                        itemDescription = jsonObject.optString("itemDescription", "N/A"),
                                        relatedParty = jsonObject.getString("relatedParty"),
                                        totalAmount = jsonObject.getDouble("totalAmount"),
                                        items = itemsList,
                                        // field อื่นๆ ที่ ParsedPurchaseRecord ต้องการ
                                        timestamp = timestamp,
                                        transactionType = transactionType,
                                        paymentMethod = paymentMethod,
                                        quantity = jsonObject.optDouble("quantity", 0.0),
                                        unitPrice = jsonObject.optDouble("unitPrice", 0.0)
                                    )
                                )
                            } catch (e: org.json.JSONException) {
                                Log.e("PurchaseRepository", "Error parsing JSON line: $line", e)
                            }
                        }
                    }
                }
            } catch (e: IOException) {
                Log.e("PurchaseRepository", "Error reading $fileName", e)
                throw e // โยน Exception ให้ ViewModel จัดการ
            }
            purchases
        }
    }
}
