package com.example.edittana.bill

import android.content.Context
import android.widget.Toast
import com.example.edittana.setting.SettingsManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.OutputStream
import java.net.Socket

/**
 * Object ที่ได้รับการอัปเกรดให้เป็น "ตัวกลางเชื่อมต่อ" (Adapter)
 * เพื่อรักษา Backward Compatibility ตามหลักการที่ถูกต้อง
 */
object PrinterHelper {

    /**
     * [ฟังก์ชันสำหรับโลกเก่า]
     * ฟังก์ชันดั้งเดิมที่ PrintingPresenter เรียกใช้.
     * ตอนนี้มันทำหน้าที่เป็น "ตัวเชื่อม" โดยการรับ String ดิบๆ มา,
     * ส่งต่อให้ ReceiptFormatter จัดการ, แล้วจึงเรียกฟังก์ชันพิมพ์หลักของตัวเอง.
     */
    suspend fun printReceipt(context: Context, receiptText: String) {
        // 1. [เชื่อมต่อกับระบบใหม่] ส่ง String ดิบๆ ไปให้ ReceiptFormatter จัดการ
        val commands = ReceiptFormatter.format(receiptText, ReceiptFormatter.WIDTH_80MM)

        // 2. [เรียกตัวเอง] เรียกฟังก์ชันพิมพ์หลัก (printCommands) เพื่อส่ง "ชุดคำสั่ง" ที่ได้มาไปพิมพ์
        printCommands(context, commands)
    }

    /**
     * [ฟังก์ชันสำหรับโลกใหม่]
     * ฟังก์ชันพิมพ์หลักที่รับ "ชุดคำสั่ง" (List<ByteArray>) ที่จัดรูปแบบมาแล้ว
     * เพื่อส่งไปยังเครื่องพิมพ์โดยตรง โค้ดใหม่ๆ ในอนาคตสามารถเรียกใช้ฟังก์ชันนี้ได้เลย
     */
    suspend fun printCommands(context: Context, commands: List<ByteArray>) {
        val settingsManager = SettingsManager(context)
        val ipAddress = settingsManager.getPrinterIpAddress()
        val port = settingsManager.getPrinterPort()

        if (ipAddress.isNullOrBlank()) {
            withContext(Dispatchers.Main) {
                Toast.makeText(context, "กรุณาตั้งค่า IP Address", Toast.LENGTH_LONG).show()
            }
            return
        }

        withContext(Dispatchers.IO) {
            var socket: Socket? = null
            try {
                socket = Socket(ipAddress, port)
                socket.soTimeout = 5000
                val outputStream: OutputStream = socket.getOutputStream()

                // เตรียมและส่งคำสั่งพื้นฐาน
                outputStream.write(byteArrayOf(0x1B, 0x40)) // Initialize Printer
                outputStream.write(byteArrayOf(0x1B, 0x74, 21.toByte())) // Set Thai TIS-620
                outputStream.write(byteArrayOf(0x1B, 0x21, 0)) // Select Font A

                // วนลูปส่งคำสั่งทั้งหมดที่ได้รับมา
                commands.forEach { command ->
                    outputStream.write(command)
                }

                // ส่งคำสั่งตัดกระดาษ
                outputStream.write(byteArrayOf(0x1D, 0x56, 66, 0)) // Cut Paper

                outputStream.flush()
            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "พิมพ์ไม่ได้: ${e.message}", Toast.LENGTH_LONG).show()
                }
            } finally {
                socket?.close()
            }
        }
    }
}
