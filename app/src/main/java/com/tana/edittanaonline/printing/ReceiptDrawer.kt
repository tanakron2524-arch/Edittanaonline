package com.tana.edittanaonline.print

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color

import android.graphics.Paint
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.tana.edittanaonline.R

class ReceiptDrawer(private val context: Context) {

    // --- ค่าคงที่และเครื่องมือวาด ---
    private val paperWidth = 576 // สำหรับกระดาษ 80mm
    private val padding = 12f
    private val regularFont: Typeface = ResourcesCompat.getFont(context, R.font.sarabun_regular)!!
    private val boldFont: Typeface = ResourcesCompat.getFont(context, R.font.sarabun_bold)!!

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
    }
    private val linePaint = Paint().apply {
        color = Color.BLACK
        strokeWidth = 3f
    }

    // --- ฟังก์ชันหลัก: รับพิมพ์เขียวมาวาดเป็น Bitmap ---
    fun draw(blueprint: ReceiptBlueprint): Bitmap {
        // ประเมินความสูงคร่าวๆ ก่อน
        val estimatedHeight = calculateHeight(blueprint)
        val bitmap = Bitmap.createBitmap(paperWidth, estimatedHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE) // เติมพื้นหลังสีขาว

        var currentY = padding + 20f // จุดเริ่มต้นการวาด

        // --- วาด Header (แกะมาจาก Text และ Column ด้านบน) ---
        currentY += drawText(canvas, blueprint.shopName, 32f, boldFont,
            Paint.Align.CENTER, currentY)
        currentY += 10f
        currentY += drawText(canvas, "เบอร์ : ${blueprint.shopPhone}", 24f, boldFont,
            Paint.Align.LEFT, currentY)
        currentY += drawText(canvas, "วันที่ : ${blueprint.date}", 24f, boldFont,
            Paint.Align.LEFT, currentY)
        currentY += 20f

        // --- วาดหัวตาราง ---
        currentY += drawLine(canvas, currentY)
        currentY += drawRow(canvas, blueprint.tableHeaderCol1, blueprint.tableHeaderCol2, blueprint.tableHeaderCol3, 24f, boldFont, currentY)
        currentY += drawLine(canvas, currentY)

        // --- วาดรายการ (แกะมาจาก forEach) ---
        blueprint.rows.forEach { rowData ->
            currentY += drawRow(canvas, rowData.column1, rowData.column2, rowData.column3, 24f, boldFont, currentY)
        }
        currentY += drawLine(canvas, currentY)

        // --- วาด Footer (แกะมาจาก Row ยอดรวม) ---
        currentY += drawText(canvas, "${blueprint.summaryTitle} ${blueprint.summaryValue}", 36f, boldFont,
            Paint.Align.CENTER, currentY)
        currentY += 20f
        currentY += drawText(canvas, blueprint.footerMessage, 24f, boldFont,
            Paint.Align.CENTER, currentY)

        // ตัด Bitmap ให้พอดีกับเนื้อหาที่วาดจริง เพื่อประหยัดหน่วยความจำ
        val finalHeight = currentY.toInt() + padding.toInt()
        return Bitmap.createBitmap(bitmap, 0, 0, paperWidth, finalHeight)
    }

    // --- ฟังก์ชันย่อยสำหรับช่วยวาด ---
    private fun drawText(canvas: Canvas, text: String, size: Float, font: Typeface, align: Paint.Align, y: Float): Float {
        textPaint.textSize = size
        textPaint.typeface = font
        textPaint.textAlign = align
        val x = when (align) {
            Paint.Align.CENTER -> paperWidth / 2f
            Paint.Align.LEFT -> padding
            Paint.Align.RIGHT -> paperWidth - padding
        }
        canvas.drawText(text, x, y, textPaint)
        return size + 8f // คืนค่าความสูงของบรรทัด + ระยะห่าง
    }

    private fun drawRow(canvas: Canvas, col1: String, col2: String, col3: String, size: Float, font: Typeface, y: Float): Float {
        textPaint.textSize = size
        textPaint.typeface = font

        // Column 1 ชิดซ้าย
        textPaint.textAlign = Paint.Align.LEFT
        canvas.drawText(col1, padding, y, textPaint)

        // Column 2 และ 3 ชิดขวา
        textPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText(col2, paperWidth * 0.7f, y, textPaint) // 70% ของความกว้าง
        canvas.drawText(col3, paperWidth - padding, y, textPaint)

        return size + 4f
    }

    private fun drawLine(canvas: Canvas, y: Float): Float {
        canvas.drawLine(padding, y, paperWidth - padding, y, linePaint)
        return 10f
    }

    private fun calculateHeight(blueprint: ReceiptBlueprint): Int {
        // คำนวณความสูงคร่าวๆ
        val headerHeight = 200
        val rowHeight = 30
        val footerHeight = 150
        return headerHeight + (blueprint.rows.size * rowHeight) + footerHeight
    }
}
