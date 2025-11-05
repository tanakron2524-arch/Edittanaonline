package com.tana.edittanaonline.bill

import android.content.Context
import android.graphics.Bitmap
import android.widget.Toast
// ลบ import ที่ไม่ได้ใช้ออกไป
// import androidx.compose.ui.graphics.Canvas
// import androidx.compose.ui.graphics.Matrix
// import androidx.compose.ui.graphics.Paint
import com.tana.edittanaonline.setting.SettingsManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.OutputStream
import java.net.Socket
import java.nio.charset.Charset

object PrinterHelper {

    suspend fun printReceipt(context: Context, receiptText: String) {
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

                outputStream.write(EscPosCommands.INITIALIZE_PRINTER)
                outputStream.write(EscPosCommands.SET_THAI_CHARACTER_PAGE)

                EscPosCommandProcessor.processAndWrite(outputStream, receiptText)

                outputStream.write(EscPosCommands.CUT_PAPER)
                outputStream.write(EscPosCommands.BUZZER) // Beep the buzzer after cutting

                outputStream.flush()
                outputStream.close()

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

    // ย้ายฟังก์ชัน printBitmap เข้ามาใน PrinterHelper object
    suspend fun printBitmap(context: Context, bitmap: Bitmap) {
        val settingsManager = SettingsManager(context)
        val ipAddress = settingsManager.getPrinterIpAddress()
        val port = settingsManager.getPrinterPort()

        // ตอนนี้บรรทัดนี้จะทำงานได้ถูกต้องแล้ว เพราะเราเพิ่มฟังก์ชันใน SettingsManager แล้ว
        val printerWidthDots = settingsManager.getPrinterWidthDots()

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

                // 1. ปรับขนาด Bitmap ให้เต็มความกว้างของเครื่องพิมพ์
                val scaledBitmap = EscPosBitmap.getResizedBitmap(bitmap, printerWidthDots)

                // 2. แปลง Bitmap ที่ "ปรับขนาดแล้ว" เป็นชุดคำสั่ง ESC/POS
                val printData = EscPosBitmap.bitmapToBytes(scaledBitmap)

                // 3. ส่งข้อมูลรูปภาพไปพิมพ์
                outputStream.write(printData)

                // 4. ตัดกระดาษ
                outputStream.write(EscPosCommands.CUT_PAPER)
                outputStream.write(EscPosCommands.BUZZER)
                outputStream.flush()

            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "พิมพ์รูปภาพไม่ได้: ${e.message}", Toast.LENGTH_LONG).show()
                }
            } finally {
                socket?.close()
            }
        }
    }
}
private object EscPosCommands {
    val INITIALIZE_PRINTER = byteArrayOf(0x1B, 0x40) // ESC @
    val SET_THAI_CHARACTER_PAGE = byteArrayOf(0x1B, 0x74, 21) // ESC t n=21 for TIS-620
    val CUT_PAPER = byteArrayOf(0x1D, 0x56, 66, 0) // GS V
    val BUZZER = byteArrayOf(0x1B, 0x42, 0x03, 0x03) // ESC B count duration

    val ALIGN_LEFT = byteArrayOf(0x1B, 0x61, 0)   // ESC a 0
    val ALIGN_CENTER = byteArrayOf(0x1B, 0x61, 1) // ESC a 1
    val ALIGN_RIGHT = byteArrayOf(0x1B, 0x61, 2)  // ESC a 2

    val BOLD_ON = byteArrayOf(0x1B, 0x45, 1)  // ESC E 1
    val BOLD_OFF = byteArrayOf(0x1B, 0x45, 0) // ESC E 0

    val TEXT_NORMAL = byteArrayOf(0x1D, 0x21, 0x00)
    val TEXT_BIG = byteArrayOf(0x1D, 0x21, 0x11) // Double Height + Double Width
    val TEXT_MEDIUM = byteArrayOf(0x1D, 0x21, 0x10) // Double Width

    val NEW_LINE: ByteArray = "\n".toByteArray(Charset.forName("TIS-620"))

    fun setAbsolutePosition(dots: Int): ByteArray {
        val nL = dots % 256
        val nH = dots / 256
        return byteArrayOf(0x1B, 0x24, nL.toByte(), nH.toByte())
    }
}

private object EscPosCommandProcessor {
    private val thaiCharset = Charset.forName("TIS-620")
    private const val LINE_WIDTH_DOTS = 576 // For 80mm paper

    fun processAndWrite(outputStream: OutputStream, text: String) {
        text.lines().forEach { line ->
            var processedLine = line

            val isBig = processedLine.contains("[BIG]").also { if (it) processedLine = processedLine.replace("[BIG]", "").replace("[/BIG]", "") }
            val isBold = processedLine.contains("<b>").also { if (it) processedLine = processedLine.replace("<b>", "").replace("</b>", "") }
            val isMedium = processedLine.contains("<m>").also { if (it) processedLine = processedLine.replace("<m>", "").replace("</m>", "") }

            if (isBig) outputStream.write(EscPosCommands.TEXT_BIG)
            if (isBold) outputStream.write(EscPosCommands.BOLD_ON)
            if (isMedium) outputStream.write(EscPosCommands.TEXT_MEDIUM)

            when {
                line.contains("[LL]") && line.contains("[CC]") && line.contains("[RR]") -> {
                    val parts = processedLine.split("[LL]", "[CC]", "[RR]").filter { it.isNotEmpty() }
                    if (parts.size == 3) {
                        val (left, center, right) = parts
                        val charWidthDots = 12 
                        
                        val posCenter = (34 * charWidthDots) - (center.length * charWidthDots)
                        val posRight = (47 * charWidthDots) - (right.length * charWidthDots)

                        outputStream.write(EscPosCommands.ALIGN_LEFT)
                        outputStream.write(left.toByteArray(thaiCharset))
                        outputStream.write(EscPosCommands.setAbsolutePosition(posCenter))
                        outputStream.write(center.toByteArray(thaiCharset))
                        outputStream.write(EscPosCommands.setAbsolutePosition(posRight))
                        outputStream.write(right.toByteArray(thaiCharset))
                    }
                }
                line.contains("[L]") && line.contains("[R]") -> {
                    val parts = processedLine.split("[L]", "[R]", limit=2).filter { it.isNotEmpty() }
                     if (parts.size == 2) {
                        val (left, right) = parts
                        val charWidthDots = if (isBig || isMedium) 20 else 12
                        val posRight = LINE_WIDTH_DOTS - (right.length * charWidthDots)
                        
                        outputStream.write(EscPosCommands.ALIGN_LEFT)
                        outputStream.write(left.toByteArray(thaiCharset))
                        outputStream.write(EscPosCommands.setAbsolutePosition(posRight))
                        outputStream.write(right.toByteArray(thaiCharset))
                    }
                }
                processedLine.startsWith("[C]") -> {
                    outputStream.write(EscPosCommands.ALIGN_CENTER)
                    outputStream.write(processedLine.substring(3).toByteArray(thaiCharset))
                }
                processedLine.startsWith("[L]") -> {
                    outputStream.write(EscPosCommands.ALIGN_LEFT)
                    outputStream.write(processedLine.substring(3).toByteArray(thaiCharset))
                }
                else -> {
                    outputStream.write(EscPosCommands.ALIGN_LEFT)
                    outputStream.write(processedLine.toByteArray(thaiCharset))
                }
            }

            outputStream.write(EscPosCommands.NEW_LINE)

            if (isBig || isMedium) outputStream.write(EscPosCommands.TEXT_NORMAL)
            if (isBold) outputStream.write(EscPosCommands.BOLD_OFF)
        }
    }
}
private object EscPosBitmap {

    /**
     * แปลง Bitmap เป็น Byte Array สำหรับคำสั่ง ESC/POS (ESC *)
     * ฟังก์ชันนี้จะรับ Bitmap ที่ปรับขนาดมาแล้ว
     */
    fun bitmapToBytes(bitmap: Bitmap): ByteArray {
        val width = bitmap.width
        val height = bitmap.height
        val monochromePixels = convertToMonochrome(bitmap)

        val byteList = mutableListOf<Byte>()

        byteList.addAll(listOf(0x1B, 0x40)) // Initialize
        byteList.addAll(listOf(0x1B, 0x33, 24)) // Set line spacing to 24 dots (สำคัญ)

        var yPos = 0
        while (yPos < height) {
            // Command ESC * m nL nH - Print raster bit image
            // m = 33 (24-dot double-density)
            byteList.addAll(
                listOf(
                    0x1B,
                    0x2A,
                    33,
                    (width and 0xFF).toByte(),
                    (width shr 8).toByte()
                )
            )

            for (x in 0 until width) {
                for (i in 0..2) { // 3 bytes per column (24 bits)
                    var slice: Byte = 0
                    for (bit in 0..7) {
                        val y = yPos + (i * 8) + bit
                        if (y < height) {
                            val pixelIsBlack = monochromePixels[y * width + x]
                            if (pixelIsBlack) {
                                slice = (slice.toInt() or (1 shl (7 - bit))).toByte()
                            }
                        }
                    }
                    byteList.add(slice)
                }
            }
            yPos += 24
            byteList.add(0x0A) // Line feed to print the slice and move to next line
        }

        byteList.addAll(listOf(0x1B, 0x32)) // คืนค่า line spacing เป็นปกติ
        return byteList.toByteArray()
    }


    /**
     * แปลงสีของ Bitmap เป็น ขาว-ดำ (Monochrome)
     */
    private fun convertToMonochrome(bitmap: Bitmap): BooleanArray {
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

        val monochrome = BooleanArray(width * height)
        for (i in 0 until (width * height)) {
            val color = pixels[i]
            val r = (color shr 16) and 0xFF
            val g = (color shr 8) and 0xFF
            val b = color and 0xFF
            val luminance = (0.299 * r + 0.587 * g + 0.114 * b).toInt()
            monochrome[i] = luminance < 128 // true for black, false for white
        }
        return monochrome
    }

    /**
     * ปรับขนาด Bitmap ให้มีความกว้างตามที่กำหนด (newWidth) โดยรักษาสัดส่วนเดิมไว้
     * นี่คือฟังก์ชันพระเอกของเรา
     */
    fun getResizedBitmap(bm: Bitmap, newWidth: Int): Bitmap {
        val width = bm.width
        val height = bm.height

        // ไม่ต้องปรับขนาดถ้าความกว้างเท่ากันพอดี
        if (width == newWidth) {
            return bm
        }

        // คำนวณสัดส่วนเพื่อ "ขยาย" หรือ "ย่อ" ภาพ
        val scale = newWidth.toFloat() / width.toFloat()
        val newHeight = (height * scale).toInt()

        // ใช้ createScaledBitmap เพื่อสร้าง Bitmap ใหม่ตามขนาดที่คำนวณ
        return Bitmap.createScaledBitmap(bm, newWidth, newHeight, true)
    }
}


