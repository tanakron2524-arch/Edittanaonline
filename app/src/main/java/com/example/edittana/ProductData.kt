package com.example.edittana



// Ensure this import points to your SerializableProduct in MyTanakorn
import android.content.Context
import android.util.Log
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File
import java.io.IOException
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets

object ProductData {
    private const val INTERNAL_FILE_NAME = "mytanakorn_products.json" // Changed filename for clarity

    fun loadProducts(context: Context): List<SerializableProduct> {
        Log.d("ProductData", "Attempting to load products from: $INTERNAL_FILE_NAME")
        val file = File(context.filesDir, INTERNAL_FILE_NAME)

        if (!file.exists()) {
            Log.w("ProductData", "File '$INTERNAL_FILE_NAME' does not exist. Returning empty list.")
            return emptyList()
        }

        return try {
            file.inputStream().use { inputStream ->
                InputStreamReader(inputStream, StandardCharsets.UTF_8).use { reader ->
                    val productListType = object : TypeToken<List<SerializableProduct>>() {}.type
                    Gson().fromJson<List<SerializableProduct>>(reader, productListType)?.filterNotNull() ?: emptyList()
                }
            }
        } catch (e: Exception) {
            Log.e("ProductData", "Error loading products from '$INTERNAL_FILE_NAME'.", e)
            emptyList()
        }
    }

    fun saveProducts(context: Context, products: List<SerializableProduct>) {
        Log.d("ProductData", "Attempting to save ${products.size} products to $INTERNAL_FILE_NAME")
        val file = File(context.filesDir, INTERNAL_FILE_NAME)
        try {
            val jsonString = Gson().toJson(products)
            file.outputStream().use { outputStream ->
                OutputStreamWriter(outputStream, StandardCharsets.UTF_8).use { writer ->
                    writer.write(jsonString)
                }
            }
            Log.i("ProductData", "Successfully saved products to '$INTERNAL_FILE_NAME'.")
        } catch (e: IOException) {
            Log.e("ProductData", "Failed to save products to '$INTERNAL_FILE_NAME'", e)
        }
    }

    fun clearAllProducts(context: Context) {
        Log.d("ProductData", "Attempting to clear all products from $INTERNAL_FILE_NAME")
        try {
            saveProducts(context, emptyList()) // Easiest way is to save an empty list
        } catch (e: Exception) {
            Log.e("ProductData", "Error clearing products", e)
        }
    }
}

