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

    val NEW_LINE: ByteArray = "\n".toByteArray(Charset.forName("CP874"))

    // Command: ESC $ nL nH - Set absolute print position
    fun setAbsolutePosition(dots: Int): ByteArray {
        val nL = dots % 256
        val nH = dots / 256
        return byteArrayOf(0x1B, 0x24, nL.toByte(), nH.toByte())
    }
}

private object EscPosCommandProcessor {
    private val thaiCharset = Charset.forName("CP874")
    // 80mm paper is typically 576 dots wide. (72 chars * 8 dots/char)
    // 58mm paper is typically 384 dots wide. (48 chars * 8 dots/char)
    private const val LINE_WIDTH_DOTS = 576

    fun processAndWrite(outputStream: OutputStream, text: String) {
        text.lines().forEach { line ->
            var processedLine = line

            // --- Style & Size Modifiers ---
            val isBig = processedLine.contains("[BIG]").also { if (it) processedLine = processedLine.replace("[BIG]", "") }
            val isBold = processedLine.contains("<b>").also { if (it) processedLine = processedLine.replace("<b>", "").replace("</b>", "") }

            val charDotWidth = if (isBig) 16 else 8

            if (isBig) outputStream.write(EscPosCommands.TEXT_BIG)
            if (isBold) outputStream.write(EscPosCommands.BOLD_ON)

            outputStream.write(EscPosCommands.ALIGN_LEFT)

            when {
                processedLine.startsWith("[C]") -> {
                    outputStream.write(EscPosCommands.ALIGN_CENTER)
                    outputStream.write(processedLine.substring(3).toByteArray(thaiCharset))
                }

                line.contains("[CC]") && line.contains("[RR]") -> {
                    // 3-Column layout with TRUE RIGHT-ALIGNMENT for numeric columns
                    val parts = processedLine.split("[CC]", "[RR]").map { it.trim() }
                    if (parts.size < 3) {
                        outputStream.write(processedLine.toByteArray(thaiCharset))
                    } else {
                        val (left, center, right) = parts

                        val centerWidthInDots = center.length * charDotWidth
                        val rightWidthInDots = right.length * charDotWidth

                        val marginDots = 1 * charDotWidth // 2-character margin from the right edge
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

                line.contains("[RR]") -> {
                     val parts = processedLine.split("[RR]", limit=2).map { it.trim() }
                     if (parts.size < 2) {
                         outputStream.write(processedLine.toByteArray(thaiCharset))
                     } else {
                         val (left, right) = parts
                        
                        val rightWidthInDots = right.length * charDotWidth
                        val marginDots = 7 * charDotWidth // 2-character margin from the right edge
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

            // --- Finalize Line ---
            outputStream.write(EscPosCommands.NEW_LINE)

            // Reset styles
            if (isBig) outputStream.write(EscPosCommands.TEXT_NORMAL)
            if (isBold) outputStream.write(EscPosCommands.BOLD_OFF)
        }
    }
}
