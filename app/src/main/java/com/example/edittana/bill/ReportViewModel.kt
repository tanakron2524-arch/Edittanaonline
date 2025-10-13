package com.example.edittana.bill

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.edittana.setting.SettingsManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.File
import java.io.FileReader
import java.io.FileWriter
import java.io.IOException
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Currency
import java.util.Locale
import kotlin.math.abs

// Data classes (ParsedPurchaseRecord, ParsedPurchaseItemDetail, BillDisplayItem, DailyBillSummary, BillRedesignUiState)
// จะยังคงเหมือนเดิม เพราะโครงสร้างข้อมูลที่ต้องการแสดงผลไม่ได้เปลี่ยน
// แต่การสร้าง ParsedPurchaseRecord จะเปลี่ยนจากการอ่าน CSV มาเป็นอ่าน JSON

data class ParsedPurchaseRecord(
    val transactionId: String,
    val timestamp: Long,
    val itemDescription : String,
    val transactionType: String,
    val quantity: Double,
    val unitPrice : Double,
    val totalAmount: Double,
    val paymentMethod : String,
    val relatedParty : String,
    val items: List<ParsedPurchaseItemDetail>
)

data class ParsedPurchaseItemDetail(
    val transactionId: String,
    val productId: String,
    val productName: String,
    val quantity: Double,
    val unitPrice: Double,
    val lineTotal: Double,
    val timestamp: Long,
    val transactionType: String,
    val paymentMethod: String
)

data class BillDisplayItem(
    val id: String,
    val name: String,
    val formattedAmount: String,
    val status: String,
    val financialAccount: String,
    val displayTime: String,
    val itemsInBill: List<ParsedPurchaseItemDetail>,
    val displayDate: String
)

data class DailyBillSummary(
    val items: List<BillDisplayItem>,
    val dailyTotalAmount: Double,
    val formattedDailyTotal: String
)

data class BillRedesignUiState(
    val isLoading: Boolean = true,
    val isDeleting: Boolean = false,
    val billsByDate: Map<LocalDate, DailyBillSummary> = emptyMap(),
    val errorMessage: String? = null,
    val totalSummary: String? = null,
    val selectedBillId: String? = null
)


@Suppress("DEPRECATION")
class BillRedesignViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(BillRedesignUiState())
    // แก้เป็นแบบนี้:
    private val settingsManager = SettingsManager(application)


    val uiState: StateFlow<BillRedesignUiState> = _uiState.asStateFlow()
    private val transactionLogFileName = "transactions_log.jsonl"

    //
    fun formatTimestampToBuddhistDate(timestamp: Long): String {
        // 1. สร้าง formatter ที่ใช้ปฏิทินพุทธ และ Locale ไทย
        val formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
            .withZone(ZoneId.systemDefault()) // ใช้โซนเวลาของเครื่อง
            .withChronology(java.time.chrono.ThaiBuddhistChronology.INSTANCE) // *** หัวใจสำคัญ ***
            .withLocale(Locale("th", "TH"))

        // 2. แปลง timestamp (Long) ให้เป็น Instant object
        val instant = Instant.ofEpochMilli(timestamp)

        // 3. จัดรูปแบบตาม formatter ที่สร้างไว้
        return formatter.format(instant)
    }

    private val thaiDateHeaderFormatter =
        DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy", Locale("th", "TH"))
    private val thaiMonthFormatter =
        DateTimeFormatter.ofPattern("MMMM", Locale("th", "TH"))
    private val itemTimeFormatter =
        DateTimeFormatter.ofPattern("HH:mm", Locale("th", "TH"))
    private val currencyFormatter = NumberFormat.getCurrencyInstance(Locale("th", "TH")).apply {
        currency = Currency.getInstance("THB")
        maximumFractionDigits = 0
    }

    init {
        loadBillDataFromJsonLines() // <<--- เปลี่ยนชื่อ function ที่เรียก
    }

    // <<--- เปลี่ยนชื่อ function ---
    fun loadBillDataFromJsonLines() { // <<--- เปลี่ยนชื่อ function
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            try {
                // <<--- เรียก function โหลดข้อมูลจาก JSON Lines ---
                val purchaseData =
                    loadPurchasesFromJsonLines(getApplication<Application>().applicationContext) // <<--- เปลี่ยนชื่อ function

                if (purchaseData.isEmpty()) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            billsByDate = emptyMap(),
                            totalSummary = "ไม่มีข้อมูลบิล"
                        )
                    }
                    return@launch
                }

                // การประมวลผลหลังจากได้ purchaseData มาแล้วจะยังคงเหมือนเดิม
                // 1. Group ParsedPurchaseRecord by LocalDate
                val groupedByLocalDate = purchaseData
                    .groupBy {
                        Instant.ofEpochMilli(it.timestamp)
                            .atZone(ZoneId.systemDefault())
                            .toLocalDate()
                    }
                    .toSortedMap(compareByDescending { it })

                // 2. Process each group to create DailyBillSummary
                val processedBillsWithDailyTotal = groupedByLocalDate.mapValues { entry ->
                    val recordsOnDate = entry.value

                    val displayItemsOnDate = recordsOnDate
                        .sortedByDescending { it.timestamp }
                        .map { record ->
                            Log.d(
                                "ViewModelMap",
                                "Mapping bill ID: ${record.transactionId}, Item count from record.items: ${record.items.size}"
                            )
                            BillDisplayItem(
                                id = record.transactionId,
                                name = record.itemDescription, // หรือ relatedParty หรือ itemDescription ขึ้นอยู่กับว่าต้องการแสดงอะไร
                                formattedAmount = currencyFormatter.format(abs(record.totalAmount)),
                                status = record.transactionType,
                                financialAccount = record.paymentMethod,
                                displayTime = Instant.ofEpochMilli(record.timestamp)
                                    .atZone(ZoneId.systemDefault())
                                    .format(itemTimeFormatter),
                                itemsInBill = record.items,
                                displayDate = Instant.ofEpochMilli(record.timestamp)
                                    .atZone(ZoneId.systemDefault())
                                    .format(thaiDateHeaderFormatter)
                            )
                        }

                    val dailyTotal = recordsOnDate.sumOf { it.totalAmount }

                    DailyBillSummary(
                        items = displayItemsOnDate,
                        dailyTotalAmount = dailyTotal,
                        formattedDailyTotal = currencyFormatter.format(dailyTotal)
                    )
                }
                val currentYearMonth = YearMonth.now()
                val purchasesInCurrentMonth = purchaseData.filter { record ->
                    // แปลง timestamp ของ record เป็น LocalDate ก่อน
                    val recordLocalDate = Instant.ofEpochMilli(record.timestamp)
                        .atZone(ZoneId.systemDefault()) // ใช้วันที่ตามโซนเวลาของเครื่อง
                        .toLocalDate()
                    // สร้าง YearMonth จาก recordLocalDate เพื่อเปรียบเทียบเฉพาะปีและเดือน
                    YearMonth.from(recordLocalDate) == currentYearMonth
                }
                val monthThai = thaiMonthFormatter.format(currentYearMonth)


                val overallTotal = purchasesInCurrentMonth.sumOf { it.totalAmount }
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        billsByDate = processedBillsWithDailyTotal,
                        totalSummary = " ${monthThai}: ${currencyFormatter.format(overallTotal)}"
                    )
                }

            } catch (e: Exception) {
                Log.e(
                    "BillRedesignViewModel",
                    "Error loading/processing JSONL data",
                    e
                ) // <<--- Log error
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "เกิดข้อผิดพลาดในการโหลดข้อมูล: ${e.message}"
                    )
                }
            }
        }
    }

    fun formatDateForHeader(localDate: LocalDate): String {
        return localDate.format(thaiDateHeaderFormatter)
    }

    // <<--- Function นี้จะถูกปรับปรุงเพื่ออ่าน JSON Lines ---
    suspend fun loadPurchasesFromJsonLines(context: Context): List<ParsedPurchaseRecord> { // <<--- เปลี่ยนชื่อ function
        return withContext(Dispatchers.IO) {
            val purchases = mutableListOf<ParsedPurchaseRecord>()
            val fileName = "transactions_log.jsonl" // <<--- เปลี่ยนชื่อไฟล์และนามสกุล
            val file = File(context.filesDir, fileName)

            if (!file.exists()) {
                Log.w("BillRedesignViewModel", "$fileName not found.")
                return@withContext emptyList()
            }

            try {
                BufferedReader(FileReader(file)).useLines { lines -> // อ่านทีละบรรทัด
                    lines.forEach { line ->
                        if (line.isNotBlank()) { // ตรวจสอบว่าบรรทัดไม่ว่าง
                            try {
                                val jsonObject =
                                    JSONObject(line) // Parse แต่ละบรรทัดเป็น JSON Object

                                val transactionId = jsonObject.getString("transactionId")
                                val timestamp = jsonObject.getLong("timestamp")
                                val itemDescription = jsonObject.optString(
                                    "itemDescription",
                                    "N/A"
                                ) // field ใหม่จาก JSON
                                val transactionType = jsonObject.getString("transactionType")

                                val quantity =
                                    jsonObject.optDouble("quantity", 0.0) // field ใหม่จาก JSON
                                val unitPrice =
                                    jsonObject.optDouble("unitPrice", 0.0) // field ใหม่จาก JSON
                                val totalAmount = jsonObject.getDouble("totalAmount")
                                val paymentMethod = jsonObject.getString("paymentMethod")
                                val relatedParty = jsonObject.getString("relatedParty")
                                val itemsJsonString =
                                    jsonObject.getString("itemListJson") // นี่คือ String ของ JSON Array

                                val itemsList = mutableListOf<ParsedPurchaseItemDetail>()
                                try {
                                    // itemsJsonString คือ string ที่หน้าตาเหมือน "[{\"key\":\"value\"},...]"
                                    // ไม่จำเป็นต้อง replace "" อีก ถ้าตอนบันทึกทำถูกต้องแล้ว
                                    val jsonArray = JSONArray(itemsJsonString)
                                    for (i in 0 until jsonArray.length()) {
                                        val itemObj = jsonArray.getJSONObject(i)
                                        itemsList.add(
                                            ParsedPurchaseItemDetail(
                                                transactionId = itemObj.optString(
                                                    "transactionId",
                                                    itemObj.optString("itemId")
                                                ),
                                                productId = itemObj.optString(
                                                    "itemId",
                                                    itemObj.optString("productId")
                                                ), // productId จากตัวอย่างเดิม หรือ itemId จาก BuyScreen
                                                productName = itemObj.optString(
                                                    "itemName",
                                                    itemObj.optString("productName")
                                                ), // productName จากตัวอย่างเดิม หรือ itemName จาก BuyScreen
                                                quantity = itemObj.optDouble("quantity", 0.0),
                                                unitPrice = itemObj.optDouble("unitPrice", 0.0),
                                                lineTotal = itemObj.optDouble(
                                                    "lineTotal",
                                                    itemObj.optDouble("price", 0.0)
                                                ),
                                                timestamp = timestamp,
                                                transactionType = transactionType,
                                                paymentMethod = paymentMethod // lineTotal หรือ price จาก BuyScreen
                                            )
                                        )
                                    }
                                } catch (e: org.json.JSONException) {
                                    Log.e(
                                        "BillRedesignViewModel",
                                        "Error parsing items JSON for $transactionId from JSONL: ${e.message}"
                                    )
                                    // อาจจะปล่อยให้ itemsList ว่าง หรือโยน Exception ต่อถ้า critical
                                }

                                purchases.add(
                                    ParsedPurchaseRecord(
                                        transactionId = transactionId,
                                        timestamp = timestamp,
                                        itemDescription = itemDescription,
                                        transactionType = transactionType,
                                        quantity = quantity,
                                        unitPrice = unitPrice,
                                        totalAmount = totalAmount,
                                        paymentMethod = paymentMethod,
                                        relatedParty = relatedParty,
                                        items = itemsList
                                    )
                                )
                            } catch (e: org.json.JSONException) {
                                Log.e("BillRedesignViewModel", "Error parsing JSON line: $line", e)
                                // ข้ามบรรทัดที่มีปัญหา หรือจัดการตามความเหมาะสม
                            }
                        }
                    }
                }
            } catch (e: IOException) {
                Log.e("BillRedesignViewModel", "Error reading $fileName", e)
                _uiState.update { it.copy(errorMessage = "เกิดข้อผิดพลาดในการอ่านไฟล์: ${e.message}") } // อัปเดต UI ถ้ามีปัญหาการอ่านไฟล์
                return@withContext emptyList() // คืนค่า list ว่างถ้าอ่านไฟล์ไม่ได้
            }
            purchases
        }
    }

    fun deleteBillById(billIdToDelete: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) } // แสดง loading ขณะลบ
            Log.d(
                "ViewModel_Delete",
                "Attempting to delete bill/transaction with ID: $billIdToDelete"
            )
            _uiState.update {
                it.copy(
                    isDeleting = true,
                    isLoading = true,
                    errorMessage = null
                )
            } // isLoading = true ไปด้วยเลยก็ได้เผื่อโหลดข้อมูลใหม่

            try {
                val context = getApplication<Application>().applicationContext
                val success = deleteTransactionFromFile(context, billIdToDelete)

                if (success) {
                    Log.i(
                        "ViewModel_Delete",
                        "Successfully processed deletion for ID: $billIdToDelete. Reloading data..."
                    )
                    // โหลดข้อมูลใหม่ทั้งหมดเพื่อให้ UI อัปเดตถูกต้อง
                    // loadBillDataFromJsonLines() จะเรียก loadPurchasesFromJsonLines() ภายใน
                    // และอัปเดต _uiState เอง
                    loadBillDataFromJsonLines()
                } else {
                    Log.w(
                        "ViewModel_Delete",
                        "Bill/Transaction with ID: $billIdToDelete not found or failed to delete. UI State not refreshed by delete."
                    )
                    // ถ้าไม่พบ ID ที่จะลบ หรือเกิดข้อผิดพลาดในการเขียนไฟล์ (ที่จัดการใน deleteTransactionFromFile)
                    // เราอาจจะไม่ต้องทำอะไรกับ UI มากนัก หรืออาจจะโหลดข้อมูลใหม่เพื่อความแน่ใจ
                    // หรือแสดง error message ที่เจาะจงกว่านี้
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "ไม่พบบิลที่ต้องการลบ หรือเกิดข้อผิดพลาดในการบันทึก"
                        )
                    }
                }
            } catch (e: Exception) {
                Log.e(
                    "ViewModel_Delete",
                    "Error during delete operation for bill ID: $billIdToDelete",
                    e
                )
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "เกิดข้อผิดพลาดร้ายแรงขณะลบบิล: ${e.message}"
                    )
                }
            }
        }
    }

    private suspend fun deleteTransactionFromFile(
        context: Context,
        transactionIdToDelete: String
    ): Boolean {
        return withContext(Dispatchers.IO) {
            val inputFile = File(context.filesDir, transactionLogFileName)
            if (!inputFile.exists()) {
                Log.w(
                    "ViewModel_DeleteFile",
                    "$transactionLogFileName not found. Nothing to delete."
                )
                return@withContext false
            }

            val tempFile = File(context.filesDir, "temp_$transactionLogFileName")
            var idFoundAndDeleted = false

            try {
                BufferedReader(FileReader(inputFile)).use { reader ->
                    BufferedWriter(FileWriter(tempFile)).use { writer ->
                        var line: String?
                        while (reader.readLine().also { line = it } != null) {
                            if (line!!.isNotBlank()) {
                                try {
                                    val jsonObject = JSONObject(line)
                                    val currentTransactionId = jsonObject.optString("transactionId")

                                    if (currentTransactionId == transactionIdToDelete) {
                                        idFoundAndDeleted = true
                                        Log.d(
                                            "ViewModel_DeleteFile",
                                            "Skipping line (deleting): $line"
                                        )
                                        // ไม่ต้องเขียนบรรทัดนี้ลง tempFile
                                    } else {
                                        writer.write(line)
                                        writer.newLine()
                                    }
                                } catch (e: org.json.JSONException) {
                                    Log.e(
                                        "ViewModel_DeleteFile",
                                        "Error parsing JSON line while deleting, keeping line: $line",
                                        e
                                    )
                                    // เขียนบรรทัดที่มีปัญหาการ parse ลงไฟล์ใหม่ไปก่อน เพื่อไม่ให้ข้อมูลหาย
                                    writer.write(line)
                                    writer.newLine()
                                }
                            }
                        }
                    }
                }

                // หลังจากเขียนลง tempFile เสร็จ
                if (idFoundAndDeleted) {
                    // เปลี่ยนชื่อ tempFile ให้เป็นชื่อไฟล์เดิม (เป็นการเขียนทับ)
                    if (tempFile.renameTo(inputFile)) {
                        Log.i(
                            "ViewModel_DeleteFile",
                            "Successfully deleted transaction ID: $transactionIdToDelete and updated $transactionLogFileName."
                        )
                        true
                    } else {
                        Log.e(
                            "ViewModel_DeleteFile",
                            "Error renaming temp file to $transactionLogFileName."
                        )
                        // พยายามลบ temp file ถ้า rename ไม่สำเร็จ
                        tempFile.delete()
                        false
                    }
                } else {
                    Log.w(
                        "ViewModel_DeleteFile",
                        "Transaction ID: $transactionIdToDelete not found in $transactionLogFileName. File not changed."
                    )
                    tempFile.delete() // ลบ temp file ที่ไม่ได้ใช้งาน
                    false // คืน false ถ้าไม่พบ ID เพราะไม่ได้มีการเปลี่ยนแปลงไฟล์จริง
                }

            } catch (e: IOException) {
                Log.e(
                    "ViewModel_DeleteFile",
                    "IOException during delete operation for $transactionLogFileName",
                    e
                )
                tempFile.delete() // พยายามลบ temp file ถ้าเกิด error
                false
            }
        }
    }
    /**
     * รับข้อมูลบิล (BillDisplayItem) และส่งต่อไปยัง PrinterService เพื่อทำการพิมพ์
     */
    fun printReceipt(bill: BillDisplayItem) {
        // ดึง context มาเตรียมไว้
        val context = getApplication<Application>().applicationContext

        // บอก "เทศบาล" ให้มาเก็บขยะที่บ้านหลังนี้ (พิมพ์บิลตาม ID นี้)
        // ด้วยคำสั่งเพียงบรรทัดเดียว!
        PrintingPresenter.printById(context, bill.id)
    }
            // ไม่จำเป็นต้องล้างตะกร้า เพราะนี่คือการพิมพ์ซ้ำ ไม่ใช่การสร้างบิลใหม่


}

