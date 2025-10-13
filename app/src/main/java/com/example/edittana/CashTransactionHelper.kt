package com.example.edittana

//import androidx.media3.common.util.Log

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.File
import java.io.FileWriter
import java.io.IOException

object CashTransactionHelper {

    fun saveCashTransaction(
        context: Context, // <<< 1. เพิ่ม context เป็นพารามิเตอร์
        amount: Double,
        description: String,
        transactionType: String,
        paymentMethod: String,
        relatedParty: String

    ) {
        val currentTimestamp = System.currentTimeMillis()
        val transactionIdPrefix = if (transactionType == "รับเงิน") "R_IN" else "E_OUT"
        val transactionIdForJsonl = "$transactionIdPrefix-${currentTimestamp}"
        val totalAmountForJsonl = if (transactionType == "เงิน") amount else -amount

        val singleItemJsonString =
            CsvJsonHelper.createSingleEntryItemListJson(
                itemId = "${transactionType.replace(" ", "_").uppercase()}_${
                    description.take(10).uppercase().replace(" ", "_")
                }",
                itemName = description,
                quantity = 1.0,
                unitPrice = amount,
                lineTotal = amount
            )

        val transactionJson = JSONObject()
        try {
            transactionJson.put("transactionId", transactionIdForJsonl)
            transactionJson.put("timestamp", currentTimestamp)
            transactionJson.put("itemDescription", description)
            transactionJson.put("transactionType", transactionType)
            transactionJson.put("quantity", 1.0)
            transactionJson.put("unitPrice", amount)
            transactionJson.put("totalAmount", totalAmountForJsonl)
            transactionJson.put("paymentMethod", paymentMethod)
            transactionJson.put("relatedParty", relatedParty)
            transactionJson.put("itemListJson", singleItemJsonString)

            val jsonLineData = transactionJson.toString() + "\n"
            Log.i("CashHelper_Save", "JSON Line: $jsonLineData")

            // 2. ใช้ GlobalScope.launch แทน scope ที่เคยรับมา
            GlobalScope.launch(Dispatchers.IO) {
                try {
                    val fileName = "transactions_log.jsonl"
                    // 3. ใช้ context ที่รับมาเพื่อหาตำแหน่งไฟล์
                    val file = File(context.filesDir, fileName)
                    FileWriter(file, true).use { writer -> writer.append(jsonLineData) }

                    Log.i("CashHelper_SaveSuccess", "$description saved.")
                } catch (e: IOException) {
                    Log.e("CashHelper_SaveError", "Error saving: ${e.message}", e)
                }
            }
        } catch (e: org.json.JSONException) {
            Log.e("CashHelper_JsonError", "Error creating JSON: ${e.message}", e)
        }
    }
}
