package com.example.edittana.bill

import android.content.Context
import android.widget.Toast
import com.example.edittana.setting.SettingsManager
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
}

private object EscPosCommands {
    val INITIALIZE_PRINTER = byteArrayOf(0x1B, 0x40) // ESC @
    val SET_THAI_CHARACTER_PAGE = byteArrayOf(0x1B, 0x74, 21) // ESC t n=21 for Thai
    val CUT_PAPER = byteArrayOf(0x1D, 0x56, 66, 0) // GS V

    val ALIGN_LEFT = byteArrayOf(0x1B, 0x61, 0)   // ESC a 0
    val ALIGN_CENTER = byteArrayOf(0x1B, 0x61, 1) // ESC a 1
    val ALIGN_RIGHT = byteArrayOf(0x1B, 0x61, 2)  // ESC a 2

    val BOLD_ON = byteArrayOf(0x1B, 0x45, 1)  // ESC E 1
    val BOLD_OFF = byteArrayOf(0x1B, 0x45, 0) // ESC E 0

    val TEXT_NORMAL = byteArrayOf(0x1D, 0x21, 0x00)

    val TEXT_BIG = byteArrayOf(0x1D, 0x21, 0x11) // Double Height + Double Width
    val TEXT_MEDIUM = byteArrayOf(0x1D, 0x21, 0x10) // Normal Height + Normal Width

    val NEW_LINE: ByteArray = "\n".toByteArray(Charset.forName("TIS-620"))

    fun setAbsolutePosition(dots: Int): ByteArray {
        val nL = dots % 256
        val nH = dots / 256
        return byteArrayOf(0x1B, 0x24, nL.toByte(), nH.toByte())
    }
}

private object EscPosCommandProcessor {
    private val thaiCharset = Charset.forName("TIS-620")
    private const val LINE_WIDTH_DOTS = 576

    fun processAndWrite(outputStream: OutputStream, text: String) {
        text.lines().forEach { line ->
            var processedLine = line

            val isBig = processedLine.contains("[BIG]").also { if (it) processedLine = processedLine.replace("[BIG]", "") }
            val isBold = processedLine.contains("<b>").also { if (it) processedLine = processedLine.replace("<b>", "").replace("</b>", "") }
            val isMeDium=processedLine.contains("<m>").also { if (it) processedLine = processedLine.replace("<m>", "").replace("</m>", "") }

            val charDotWidth = if (isBig) 16 else 8

            if (isBig) outputStream.write(EscPosCommands.TEXT_BIG)
            if (isBold) outputStream.write(EscPosCommands.BOLD_ON)
            if(isMeDium)outputStream.write(EscPosCommands.TEXT_MEDIUM)
            outputStream.write(EscPosCommands.ALIGN_RIGHT) // <<< ไม่แตะต้องส่วนนี้ >>>

            when {
                processedLine.startsWith("[C]") -> {
                    outputStream.write(EscPosCommands.ALIGN_CENTER)
                    outputStream.write(processedLine.substring(3).toByteArray(thaiCharset))
                }
                processedLine.startsWith("[L]") -> {
                    outputStream.write(EscPosCommands.ALIGN_LEFT)
                    outputStream.write(processedLine.substring(3).toByteArray(thaiCharset))
                }
                // <<< เพิ่ม case สำหรับ [LL][CC][RR] ที่นี่ >>>
                line.contains("[LL]") && line.contains("[CC]") && line.contains("[RR]") -> {
                    val parts = processedLine.split("[LL]", "[CC]", "[RR]").filter { it.isNotEmpty() }
                    if (parts.size == 3) {
                        val (left, center, right) = parts

                        // Column End Positions (in characters, based on 48 char width)
                        val col2EndChars = 34 // 22 + 12
                        val col3EndChars = 47 // 34 + 14

                        // Convert character positions to dot positions (assuming 12 dots/char for 576/48)
                        val charWidthDots = 12
                        val posCenter = (col2EndChars * charWidthDots) - (center.length * charWidthDots)
                        val posRight = (col3EndChars * charWidthDots) - (right.length * charWidthDots)

                        outputStream.write(EscPosCommands.ALIGN_LEFT)
                        outputStream.write(left.toByteArray(thaiCharset))
                        outputStream.write(EscPosCommands.setAbsolutePosition(posCenter))
                        outputStream.write(center.toByteArray(thaiCharset))
                        outputStream.write(EscPosCommands.setAbsolutePosition(posRight))
                        outputStream.write(right.toByteArray(thaiCharset))
                    }
                }
                // <<< ไม่แตะต้อง case เดิม >>>
                line.contains("[CC]") && line.contains("[R]") -> {
                    val parts = processedLine.split("[CC]", "[R]").map { it.trim() }
                    if (parts.size < 3) {
                        outputStream.write(processedLine.toByteArray(thaiCharset))
                    } else {
                        val (left, center, right) = parts
                        val centerWidthInDots = center.length * charDotWidth
                        val rightWidthInDots = right.length * charDotWidth
                        val marginDots = 7 * charDotWidth
                        val endPosRight = LINE_WIDTH_DOTS - marginDots
                        val endPosCenter = LINE_WIDTH_DOTS - (24 * charDotWidth)
                        val posCenter = endPosCenter - centerWidthInDots
                        val posRight = endPosRight - rightWidthInDots
                        outputStream.write(left.toByteArray(thaiCharset))
                        outputStream.write(EscPosCommands.setAbsolutePosition(posCenter))
                        outputStream.write(center.toByteArray(thaiCharset))
                        outputStream.write(EscPosCommands.setAbsolutePosition(posRight))
                        outputStream.write(right.toByteArray(thaiCharset))
                    }
                }
                line.contains("[R]") -> {
                    val parts = processedLine.split("[R]", limit=2).map { it.trim() }
                    if (parts.size < 2) {
                        outputStream.write(processedLine.toByteArray(thaiCharset))
                    } else {
                        val (left, right) = parts
                        val rightWidthInDots = right.length * charDotWidth
                        val marginDots = 2 * charDotWidth
                        val posRight = LINE_WIDTH_DOTS - rightWidthInDots - marginDots
                        outputStream.write(left.toByteArray(thaiCharset))
                        outputStream.write(EscPosCommands.setAbsolutePosition(posRight))
                        outputStream.write(right.toByteArray(thaiCharset))
                    }
                }
                else -> {
                    outputStream.write(processedLine.toByteArray(thaiCharset))
                }
            }

            outputStream.write(EscPosCommands.NEW_LINE)

            if (isBig) outputStream.write(EscPosCommands.TEXT_NORMAL)
            if (isBold) outputStream.write(EscPosCommands.BOLD_OFF)
        }
    }
}
