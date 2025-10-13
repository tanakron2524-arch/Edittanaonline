// ImageStorageManager.kt

// บรรทัดที่ 1: ชื่อ Package ที่ถูกต้องตามโครงสร้างที่คุณอธิบาย
package com.example.utils  // <<--- ตรวจสอบและแก้ไขให้เป็นแบบนี้

// บรรทัดที่ 2 เป็นต้นไป: คือ imports และตัว Object
import android.content.Context
import android.net.Uri
import android.util.Log
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream

object ImageStorageManager {

    private const val IMAGE_DIRECTORY_NAME = "images" // ชื่อ Sub-directory ที่จะเก็บรูป
    // สังเกตว่า imageDir จะถูกสร้างภายใต้ context.filesDir
    // ของแอปพลิเคชัน ไม่ว่า ImageStorageManager จะอยู่ที่ไหน
    // ดังนั้น รูปจะยังถูกเก็บในพื้นที่ของแอป com.example.mytanakorn

    fun saveImageToInternalStorage(context: Context, uri: Uri, desiredFileName: String? = null): String? {
        val inputStream: InputStream?
        try {
            // context ที่รับเข้ามาควรจะเป็น context ของแอปพลิเคชันหลัก (com.example.mytanakorn)
            // เพื่อให้ path ที่ได้จาก context.filesDir ชี้ไปที่ internal storage ของแอปหลัก
            inputStream = context.contentResolver.openInputStream(uri)
            if (inputStream == null) {
                Log.e("ImageStorageManager", "Failed to get InputStream from Uri: $uri")
                return null
            }

            // imageDir จะถูกสร้างใน context.filesDir ของแอปพลิเคชันที่เรียกใช้
            // เช่น /data/user/0/com.example.mytanakorn/files/images
            val imageDir = File(context.filesDir, IMAGE_DIRECTORY_NAME)
            if (!imageDir.exists()) {
                if (!imageDir.mkdirs()) {
                    Log.e("ImageStorageManager", "Failed to create directory: ${imageDir.absolutePath}")
                    return null
                }
            }

            val extension = getFileExtension(context, uri) ?: "jpg"
            val fileName = desiredFileName ?: "${System.currentTimeMillis()}.$extension"
            val imageFile = File(imageDir, fileName)

            val outputStream = FileOutputStream(imageFile)
            inputStream.copyTo(outputStream)

            inputStream.close()
            outputStream.close()

            Log.d("ImageStorageManager", "Image saved to: ${imageFile.absolutePath}")
            return imageFile.absolutePath
        } catch (e: Exception) {
            Log.e("ImageStorageManager", "Error saving image: ${e.message}", e)
            return null
        }
    }

    private fun getFileExtension(context: Context, uri: Uri): String? {
        return try {
            if (uri.scheme == "content") {
                val mime = context.contentResolver.getType(uri)
                mime?.substringAfterLast('/')
            } else {
                uri.lastPathSegment?.substringAfterLast('.', "")
            }
        } catch (e: Exception) {
            null
        }
    }

    fun deleteImageFromInternalStorage(filePath: String?): Boolean {
        if (filePath.isNullOrBlank()) return false
        return try {
            val file = File(filePath)
            if (file.exists()) {
                file.delete()
                Log.d("ImageStorageManager", "Image deleted: $filePath")
                true
            } else {
                Log.w("ImageStorageManager", "Image not found for deletion: $filePath")
                false
            }
        } catch (e: Exception) {
            Log.e("ImageStorageManager", "Error deleting image: ${e.message}", e)
            false
        }
    }
}
