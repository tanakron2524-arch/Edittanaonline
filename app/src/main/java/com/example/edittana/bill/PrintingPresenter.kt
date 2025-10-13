package com.example.edittana.bill

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

// 1. สร้าง Data Class ใหม่ "เฉพาะกิจ" สำหรับเทศบาล และเปลี่ยนชื่อเป็น ParsedBillData
private data class ParsedBillData(
    val id: String,
    val name: String,
    val formattedAmount: String,
    val status: String,
    val financialAccount: String,
    val displayTime: String,
    val itemsInBill: List<ParsedItemDetail>, // 3. ใช้ data class ลูกของตัวเอง
    val displayDate: String
) {
    // 2. สร้าง Data Class ลูก "เฉพาะกิจ" ของตัวเองด้วย
    data class ParsedItemDetail(
        val productName: String,
        val quantity: Double,
        val unitPrice: Double
    )
}

/** เทศบาล: คลาสศูนย์กลางสำหรับจัดการการพิมพ์ทั้งหมด
 * เป็นอิสระ ไม่อยู่ในอานัติของ ViewModel ใดๆ
 * รับแค่ "ถุงดำ" (transactionId) แล้วจัดการต่อเองทั้งหมด
 */
object PrintingPresenter {

    // ยก Formatter มาจาก ReportViewModel (เครื่องมือของเทศบาล)
    private val thaiDateFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale("th", "TH"))
    private val thaiTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss", Locale.getDefault())

    /**
     * ประตูทางเข้าหลักของเทศบาล
     * รับแค่ Context กับ ID แล้วไปจัดการต่อเอง
     */
    fun printById(context: Context, transactionIdToFind: String) {
        // สร้าง Coroutine Scope เพื่อทำงานเบื้องหลัง (IO)
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // 1. ค้นหาและ Parse ข้อมูล (ยังทำงานใน IO thread)
                val billData: ParsedBillData? = findAndParseBill(context, transactionIdToFind)

                if (billData == null) {
                    Log.e("PrintingPresenter", "ไม่พบบิล ID: $transactionIdToFind ในไฟล์ log")
                    return@launch // ออกจาก launch block
                }

                // 2. สร้าง Bill Content
                val generatorItems = billData.itemsInBill.map { parsedItem ->
                    BillGenerator.ItemDetail(
                        itemName = parsedItem.productName,
                        quantity = parsedItem.quantity,
                        unitPrice = parsedItem.unitPrice
                    )
                }

                val billContent = BillGenerator.generateBillContent(
                    context = context,
                    items = generatorItems,
                    totalAmount = billData.formattedAmount,
                    transactionType = billData.status,
                    relatedParty = billData.name,
                    paymentMethod = billData.financialAccount,
                    transactionId = billData.id,
                    displayDate = "${billData.displayDate} ${billData.displayTime}"
                )

                // 3. เรียกใช้ suspend fun ของ PrinterHelper
                // มันจะทำงานใน IO thread นี้ต่อได้เลย
                PrinterHelper.printReceipt(context, billContent)

                Log.d("PrintingPresenter", "ส่งคำสั่งพิมพ์สำหรับ ID: $transactionIdToFind สำเร็จ")

            } catch (e: Exception) {
                Log.e("PrintingPresenter", "เกิดข้อผิดพลาดระหว่างการพิมพ์ ID: $transactionIdToFind", e)
            }
        }
    }

    /**
     * กระบวนการภายในของเทศบาล: ค้นหาและเปิด "ถุงดำ"
     */
    private fun findAndParseBill(context: Context, transactionIdToFind: String): ParsedBillData? {
        val file = File(context.filesDir, "transactions_log.jsonl")
        if (!file.exists()) return null

        // วิธีที่อ่านง่ายและดีที่สุด: ให้มันวนหาและคืนค่าแรกที่ไม่ใช่ null ให้เราเอง
        return file.useLines { lines ->
            lines.firstNotNullOfOrNull { line ->
                if (line.isNotBlank() && line.contains(transactionIdToFind)) {
                    val bill = parseJsonLineToBillItem(line)
                    // ถ้า ID ตรงกัน ให้คืนค่า bill, ถ้าไม่ตรง ให้คืน null เพื่อให้มันหาบรรทัดต่อไป
                    if (bill?.id == transactionIdToFind) bill else null
                } else {
                    null // ถ้าบรรทัดไม่ตรงเงื่อนไข ก็ให้หาต่อไป
                }
            }
        }
    }


    /**
     * กระบวนการภายในของเทศบาล: แปลงขยะในถุงให้เป็นข้อมูลที่เข้าใจได้
     * (ยกตรรกะการ parse JSON มาจาก ReportViewModel)
     */
    private fun parseJsonLineToBillItem(jsonLine: String): ParsedBillData? {
        return try {
            val jsonObject = JSONObject(jsonLine)
            val transactionId = jsonObject.getString("transactionId")
            val timestamp = jsonObject.getLong("timestamp")
            val transactionType = jsonObject.getString("transactionType")
            val totalAmount = jsonObject.getDouble("totalAmount")
            val paymentMethod = jsonObject.getString("paymentMethod")
            val relatedParty = jsonObject.getString("relatedParty")
            val itemsJsonString = jsonObject.getString("itemListJson")

            val localDateTime = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault())

            // 4. สร้างลิสต์ของ ParsedItemDetail ซึ่งเป็นของตัวเอง
            val itemsList = mutableListOf<ParsedBillData.ParsedItemDetail>()
            val jsonArray = JSONArray(itemsJsonString)
            for (i in 0 until jsonArray.length()) {
                val itemObj = jsonArray.getJSONObject(i)
                itemsList.add(
                    ParsedBillData.ParsedItemDetail(
                        productName = itemObj.optString("itemName", itemObj.optString("productName")),
                        quantity = itemObj.optDouble("quantity", 0.0),
                        unitPrice = itemObj.optDouble("unitPrice", 0.0)
                    )
                )
            }

            ParsedBillData(
                id = transactionId,
                displayDate = localDateTime.format(thaiDateFormatter),
                displayTime = localDateTime.format(thaiTimeFormatter),
                name = relatedParty,
                formattedAmount = abs(totalAmount).toString(),
                status = transactionType,
                financialAccount = paymentMethod,
                itemsInBill = itemsList
            )
        } catch (e: Exception) {
            Log.e("PrintingPresenter", "Parse JSON line ล้มเหลว: $jsonLine", e)
            null
        }
    }
}
