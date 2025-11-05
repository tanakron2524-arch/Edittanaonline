package com.tana.edittanaonline.pay

// PayData.kt


import android.content.Context
import android.util.Log
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File
import java.io.FileReader
import java.io.FileWriter
import java.io.IOException

object PayData {
    private const val PAYMENTS_FILE_NAME = "payments.json" // <--- ชื่อไฟล์ใหม่

    fun loadPaymentItems(context: Context): List<PayItem> {
        val file = File(context.filesDir, PAYMENTS_FILE_NAME)
        if (!file.exists()) {
            Log.i("PayData", "$PAYMENTS_FILE_NAME not found, returning empty list.")
            return emptyList()
        }
        return try {
            FileReader(file).use { reader ->
                val listType = object : TypeToken<ArrayList<PayItem>>() {}.type
                Gson().fromJson(reader, listType) ?: emptyList()
            }
        } catch (e: IOException) {
            Log.e("PayData", "Error loading payment items from $PAYMENTS_FILE_NAME", e)
            emptyList()
        }
    }

    fun savePaymentItems(context: Context, items: List<PayItem>) {
        val file = File(context.filesDir, PAYMENTS_FILE_NAME)
        try {
            FileWriter(file).use { writer ->
                Gson().toJson(items, writer)
                Log.i("PayData", "Successfully saved ${items.size} payment items to $PAYMENTS_FILE_NAME.")
            }
        } catch (e: IOException) {
            Log.e("PayData", "Error saving payment items to $PAYMENTS_FILE_NAME", e)
        }
    }
}
