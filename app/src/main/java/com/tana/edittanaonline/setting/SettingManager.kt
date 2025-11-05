package com.tana.edittanaonline.setting

import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

class SettingsManager(context: Context) {

    // สร้าง SharedPreferences object
    private val prefs: SharedPreferences = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)

    companion object {
        const val PRINTER_IP_ADDRESS = "printer_ip_address"
        const val PRINTER_PORT = "printer_port"
        const val RECEIPT_SHOPNAME = "receipt_shopname"
        const val RECEIPT_HEADER = "receipt_header" // <<< เพิ่ม Key ตรงนี้
        const val RECEIPT_PHONE = "receipt_phone"
        const val RECEIPT_CUION = "receipt_cuion"
        const val AUTO_PRINT = "auto_print"
    }

    // ฟังก์ชันสำหรับบันทึก IP ของเครื่องพิมพ์
    @SuppressLint("UseKtx")
    fun savePrinterIpAddress(ipAddress: String) {
        prefs.edit().putString(PRINTER_IP_ADDRESS, ipAddress).apply()
    }

    // ฟังก์ชันสำหรับดึง IP ของเครื่องพิมพ์
    fun getPrinterIpAddress(): String? {
        return prefs.getString(PRINTER_IP_ADDRESS, null) // คืนค่า null ถ้ายังไม่มี
    }

    // ฟังก์ชันสำหรับบันทึก Port ของเครื่องพิมพ์ (ส่วนใหญ่คือ 9100)
    fun savePrinterPort(port: Int) {
        prefs.edit().putInt(PRINTER_PORT, port).apply()
    }

    // ฟังก์ชันสำหรับดึง Port ของเครื่องพิมพ์
    fun getPrinterPort(): Int {
        return prefs.getInt(PRINTER_PORT, 9100) // 9100 เป็นค่า default ที่นิยมใช้
    }
    // ในไฟล์ SettingManager.kt

    fun saveReceiptShopName(shopName: String) {
        // ใช้ "prefs" ที่เรามีอยู่แล้ว
        prefs.edit { putString(RECEIPT_SHOPNAME, shopName) }
    }
    fun getReceiptShopName(): String? {
        // ใช้ "prefs" ที่เรามีอยู่แล้ว
        return prefs.getString(RECEIPT_SHOPNAME, null)
    }
    fun saveReceiptHeader(header: String) {
        // ใช้ "prefs" ที่เรามีอยู่แล้ว
        prefs.edit().putString(RECEIPT_HEADER, header).apply()
    }

    fun getReceiptHeader(): String? {
        // ใช้ "prefs" ที่เรามีอยู่แล้ว
        return prefs.getString(RECEIPT_HEADER, null)
    }
    fun saveReceiptPhone(phone: String) {
        // ใช้ "prefs" ที่เรามีอยู่แล้ว
        prefs.edit().putString(RECEIPT_PHONE, phone).apply()
    }
    fun getReceiptPhone(): String? {
        // ใช้ "prefs" ที่เรามีอยู่แล้ว
        return prefs.getString(RECEIPT_PHONE, null)
    }
    fun saveReceiptCuion(cuion: String) {
        // ใช้ "prefs" ที่เรามีอยู่แล้ว
        prefs.edit().putString(RECEIPT_CUION, cuion).apply()
    }
    fun getReceiptCuion(): String? {
        // ใช้ "prefs" ที่เรามีอยู่แล้ว
        return prefs.getString(RECEIPT_CUION, null)
    }
    fun saveAutoPrint(autoPrint: Boolean) {
        // ใช้ "prefs" ที่เรามีอยู่แล้ว
        prefs.edit().putBoolean(AUTO_PRINT, autoPrint).apply()
    }
    fun getAutoPrint(): Boolean {
        // ใช้ "prefs" ที่เรามีอยู่แล้ว
        return prefs.getBoolean(AUTO_PRINT, true)
    }
    fun getPrinterWidthDots(): Int {
        // คุณอาจจะเพิ่มหน้าจอให้ผู้ใช้ตั้งค่านี้ในอนาคตได้
        // แต่ตอนนี้เราจะกำหนดค่าตายตัวไปก่อน
        return 576 // <--- สำหรับเครื่องพิมพ์ 80mm
    }

}
