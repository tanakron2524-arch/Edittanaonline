package com.example.edittana

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

@Composable
fun RemoveConfirmationDialog(
    itemName: String,   // รับแค่ "ชื่อ" ของไอเทมที่จะลบมาแสดง
    onConfirm: () -> Unit, // Callback เมื่อกดยืนยัน
    onDismiss: () -> Unit,  // Callback เมื่อกดปิดหรือยกเลิก
) {
    AlertDialog(
        onDismissRequest = onDismiss, // เมื่อกดพื้นที่นอก Dialog ให้เรียก onDismiss
        title = { Text("ยืนยันการลบ") },
        text = { Text("คุณต้องการลบ '$itemName' ออกจากตะกร้าหรือไม่?") },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm() // เรียก onConfirm กลับไปให้ ViewModel จัดการต่อ
                }
            ) {
                Text("ยืนยัน")
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    onDismiss() // เรียก onDismiss กลับไป
                }
            ) {
                Text("ยกเลิก")
            }
        }
    )
}

// ในไฟล์ FuncTion.kt
// ในไฟล์ FuncTion.kt
// *** คัดลอกไปวางทับ fun viewDialog ตัวเก่าทั้งหมด ***
// ในไฟล์ FuncTion.kt
// *** คัดลอกไปวางทับ fun viewDialog ตัวเก่าทั้งหมด ***
// ในไฟล์ FuncTion.kt
// *** คัดลอกไปวางทับ fun viewDialog ตัวเก่าทั้งหมด ***

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ViewDialog(


    showDialog: Boolean,
    currentTotal: Double,
    paymentMethods: List<String>,
    selectedPayment: String,
    status: String,
    onPaymentSelected: (String) -> Unit,
    onDismissRequest: () -> Unit,
    onConfirm: (seller: String, payment: String) -> Unit,
    itemsInCart: List<CartItem>,
) {
    // ไม่จำเป็นต้องคำนวณ total ใหม่ เพราะ currentTotal ถูกส่งมาแล้ว
    // val actualTotal = itemsInCart.sumOf { (it.product.price ?: it.product.price) * it.quantity }

    if (showDialog) {
        // ใช้ Dialog เป็น Container หลัก
        Dialog(onDismissRequest = onDismissRequest) {
            // ใช้ Card เพื่อสร้างพื้นหลังและขอบโค้งมนสวยงาม
            Card(
                modifier = Modifier
                    .fillMaxWidth(0.95f) // ทำให้ Dialog กว้างเกือบเต็มจอ
                    .wrapContentHeight(),
                shape = RoundedCornerShape(16.dp), // ขอบโค้งมนมากขึ้น
            ) {
                Column(
                    modifier = Modifier.padding(24.dp) // เพิ่ม Padding รอบๆ ให้ดูโปร่ง
                ) {
                    // --- 1. Title ---
                    Text(
                        text = "ข้อมูลการ${status}",
                        style = MaterialTheme.typography.headlineSmall, // ใช้ Style ที่ใหญ่และชัดเจน
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    // --- 2. Item List ---
                    Text(
                        "รายการสินค้า:",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    // --- 2.1 Table Header ---
                    Row(modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp)) {
                        Text("สินค้า", modifier = Modifier.weight(2f), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("จำนวน", modifier = Modifier.weight(1f), textAlign = TextAlign.End, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("ราคา/หน่วย", modifier = Modifier.weight(1.5f), textAlign = TextAlign.End, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("รวม", modifier = Modifier.weight(1.5f), textAlign = TextAlign.End, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                    HorizontalDivider(modifier = Modifier.padding(bottom = 8.dp))

                    // --- 2.2 Table Body (ใช้ LazyColumn เพื่อรองรับรายการเยอะๆ) ---
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp) // จำกัดความสูงของลิสต์ ป้องกัน Dialog สูงเกินไป
                    ) {
                        items(itemsInCart) { cartItem ->
                            Row(modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)) {
                                Text(
                                    text = cartItem.name,
                                    modifier = Modifier.weight(2f),
                                    fontSize = 14.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "%,.0f".format(cartItem.quantity),
                                    modifier = Modifier.weight(1f),
                                    textAlign = TextAlign.End,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = "%,.0f".format(cartItem.price),
                                    modifier = Modifier.weight(1.5f),
                                    textAlign = TextAlign.End,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = "%,.0f".format(cartItem.total),
                                    modifier = Modifier.weight(1.5f),
                                    textAlign = TextAlign.End,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(top = 8.dp, bottom = 16.dp))

                    // --- 3. Total Amount ---
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(
                            "ยอดรวม: ",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "฿${"%,.0f".format(currentTotal)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))

                    // --- 4. Payment Method ---
                    Row(modifier = Modifier.fillMaxWidth()) {
                        paymentMethods.forEach { method ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .selectable(
                                        selected = (method == selectedPayment),
                                        onClick = { onPaymentSelected(method) }
                                    )
                                    .padding(end = 16.dp) // เพิ่มระยะห่างระหว่างตัวเลือก
                            ) {
                                RadioButton(
                                    selected = (method == selectedPayment),
                                    onClick = { onPaymentSelected(method) }
                                )
                                Text(text = method, style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))

                    // --- 5. Action Buttons ---
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onDismissRequest) {
                            Text("ยกเลิก")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { onConfirm(status, selectedPayment) }
                        ) {
                            Text("บันทึกใบรับซื้อ")
                        }
                    }
                } // End Column
            } // End Card
        } // End Dialog
    }
}
/*
package com.example.edittana.bill_redesign // <--- ใช้ package เดิมของคุณ

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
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
import java.io.File
import java.io.FileReader
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

// =================================================================================
// 1. DATA STRUCTURES (นำโครงสร้างจาก DailySum.kt มารวม)
// =================================================================================

// --- โครงสร้างข้อมูลดิบจากไฟล์ JSONL (คงเดิม) ---
data class ParsedPurchaseRecord(
    val transactionId: String,
    val timestamp: Long,
    val itemDescription: String,
    val transactionType: String,
    val quantity: Double,
    val totalAmount: Double,
    val paymentMethod: String,
    val relatedParty: String,
    // items ไม่ได้ใช้ในหน้านี้โดยตรง แต่เก็บไว้เผื่ออนาคต
    val items: List<ParsedPurchaseItemDetail>
)

data class ParsedPurchaseItemDetail(
    val productId: String,
    val productName: String,
    val quantity: Double,
    val unitPrice: Double,
    val lineTotal: Double
)

// --- VVVV --- (อัปเดต) โครงสร้างข้อมูลสำหรับ UI ที่แสดงผลแบบใหม่ --- VVVV

/** ข้อมูลสรุปยอดรวม 4 ประเภทของแต่ละวัน */
data class DailyOverallSummary(
    val salesTotal: Double = 0.0,
    val purchaseTotal: Double = 0.0,
    val expenseTotal: Double = 0.0,
    val cashInTotal: Double = 0.0,
)

/** ข้อมูลสรุปของสินค้าแต่ละชนิด (เช่น กล่อง, กาแฟ) ภายในหนึ่งวัน */
data class ProductSummary(
    val description: String,
    val totalQuantity: Double, // ยอดรวมจำนวน
    val totalAmount: Double,     // ยอดรวมเงิน
    val individualRecords: List<ParsedPurchaseRecord>, // เก็บ Record ดิบของสินค้านี้
)

/** ข้อมูลสรุปทั้งหมดของ 1 วัน */
data class DailyReport(
    val date: LocalDate,
    val overallSummary: DailyOverallSummary,
    // Key คือประเภท "ขาย", "ซื้อ" ฯลฯ, Value คือรายการสรุปของสินค้าในประเภทนั้น
    val productSummariesByType: Map<String, List<ProductSummary>>,
)

/** State สำหรับหน้า UI ทั้งหมด */
data class DailyReportUiState(
    val isLoading: Boolean = true,
    // เปลี่ยนไปใช้ DailyReport
    val reportsByMonth: Map<YearMonth, List<DailyReport>> = emptyMap(),
    val expandedMonths: Set<YearMonth> = emptySet(),
    val errorMessage: String? = null,
)

// =================================================================================
// 2. VIEWMODEL (ปรับปรุง Logic การประมวลผล)
// =================================================================================

@Suppress("DEPRECATION")
class BillRedesignViewModel(application: Application) : AndroidViewModel(application) {

    // VVVV --- (อัปเดต) เปลี่ยน State ไปใช้ UiState แบบใหม่ --- VVVV
    private val _uiState = MutableStateFlow(DailyReportUiState())
    val uiState: StateFlow<DailyReportUiState> = _uiState.asStateFlow()

    private val transactionLogFileName = "transactions_log.jsonl"

    // --- Formatters (เพิ่ม/ปรับปรุงเล็กน้อย) ---
    private val monthYearFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale("th", "TH"))
    private val headerDateFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale("th", "TH"))
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")


    init {
        loadBillDataFromJsonLines()
    }

    // --- VVVV --- (อัปเดต) เพิ่มฟังก์ชันย่อ/ขยายเดือน --- VVVV
    fun toggleMonthExpansion(month: YearMonth) {
        _uiState.update { currentState ->
            val newExpandedSet = currentState.expandedMonths.toMutableSet()
            if (newExpandedSet.contains(month)) newExpandedSet.remove(month) else newExpandedSet.add(month)
            currentState.copy(expandedMonths = newExpandedSet)
        }
    }


    // --- VVVV --- (อัปเดต) รื้อ Logic การประมวลผลในนี้ใหม่ทั้งหมด --- VVVV
    fun loadBillDataFromJsonLines() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                // 1. โหลดข้อมูลดิบจากไฟล์ JSONL (เหมือนเดิม ไม่ต้องเปลี่ยน)
                val rawRecords = loadPurchasesFromJsonLines(getApplication<Application>().applicationContext)

                if (rawRecords.isEmpty()) {
                    _uiState.update { it.copy(isLoading = false, reportsByMonth = emptyMap()) }
                    return@launch
                }

                // 2. เริ่มการประมวลผลใหม่ทั้งหมด เพื่อ "รวมยอดตามสินค้า"
                val reportsByMonth = rawRecords
                    .groupBy {
                        Instant.ofEpochMilli(it.timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
                    } // 2.1 จัดกลุ่มตามวัน
                    .map { (date, recordsOnDate) ->
                        // 2.2 สำหรับแต่ละวัน, จัดกลุ่มย่อยตามประเภท ("ขาย", "ซื้อ")
                        val productSummaries = recordsOnDate
                            .groupBy { it.transactionType }
                            .mapValues { (_, recordsInType) ->
                                // 2.3 สำหรับแต่ละประเภท, จัดกลุ่มย่อยอีกครั้งตามชื่อสินค้า (itemDescription)
                                recordsInType
                                    .groupBy { it.itemDescription }
                                    .map { (description, individualRecords) ->
                                        // 2.4 คำนวณยอดรวม Quantity และ Amount สำหรับสินค้านั้น
                                        ProductSummary(
                                            description = description,
                                            totalQuantity = individualRecords.sumOf { it.quantity },
                                            totalAmount = individualRecords.sumOf { it.totalAmount },
                                            individualRecords = individualRecords.sortedBy { it.timestamp }
                                        )
                                    }.sortedByDescending { it.totalAmount }
                            }

                        // 2.5 สร้าง object รายงานสำหรับวันนั้น
                        DailyReport(
                            date = date,
                            productSummariesByType = productSummaries,
                            overallSummary = DailyOverallSummary(
                                salesTotal = recordsOnDate.filter { it.transactionType == "ขาย" }.sumOf { it.totalAmount },
                                purchaseTotal = recordsOnDate.filter { it.transactionType == "ซื้อ" }.sumOf { it.totalAmount },
                                // ปรับชื่อ field ให้ตรงกับข้อมูลของคุณ
                                expenseTotal = recordsOnDate.filter { it.transactionType == "จ่ายเงิน" }.sumOf { it.totalAmount },
                                cashInTotal = recordsOnDate.filter { it.transactionType == "เงิน" }.sumOf { it.totalAmount }
                            )
                        )
                    }
                    .sortedByDescending { it.date } // 2.6 เรียงวันล่าสุดขึ้นก่อน
                    .groupBy { YearMonth.from(it.date) } // 2.7 จัดกลุ่มตามเดือน
                    .toSortedMap(compareByDescending { it }) // 2.8 เรียงเดือนล่าสุดขึ้นก่อน

                // 3. กำหนดให้เดือนล่าสุดขยายไว้เสมอ
                val initialExpanded = reportsByMonth.keys.firstOrNull()?.let { setOf(it) } ?: emptySet()

                // 4. อัปเดต State ด้วยข้อมูลชุดใหม่
                _uiState.update {
                    it.copy(isLoading = false, reportsByMonth = reportsByMonth, expandedMonths = initialExpanded)
                }

            } catch (e: Exception) {
                Log.e("BillRedesignViewModel", "Error processing data", e)
                _uiState.update { it.copy(isLoading = false, errorMessage = "เกิดข้อผิดพลาด: ${e.message}") }
            }
        }
    }

    // --- ฟังก์ชัน Helper สำหรับจัดรูปแบบการแสดงผล (นำมาจาก DailySum.kt) ---
    fun formatMonthHeader(month: YearMonth): String = month.format(monthYearFormatter)

    fun formatDateHeader(date: LocalDate): String {
        val dayOfWeek = date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale("th", "TH"))
        return "$dayOfWeek ${date.format(headerDateFormatter)}"
    }

    fun formatTime(timestamp: Long): String {
        val zonedDateTime = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault())
        return zonedDateTime.format(timeFormatter)
    }

    fun formatCurrency(value: Double, showFraction: Boolean = true): String {
        val format = NumberFormat.getNumberInstance(Locale.US).apply {
            maximumFractionDigits = if (showFraction) 2 else 0
            minimumFractionDigits = if (showFraction) 2 else 0
        }
        if (!showFraction && value == value.toLong().toDouble()) {
            return value.toLong().toString()
        }
        return format.format(value)
    }

    // --- ส่วนของการอ่านไฟล์และลบข้อมูล (คงเดิม ไม่ต้องแก้ไข) ---
    suspend fun loadPurchasesFromJsonLines(context: Context): List<ParsedPurchaseRecord> {
        // ... โค้ดส่วนนี้ของคุณสมบูรณ์ดีอยู่แล้ว ไม่ต้องแก้ไข ...
        return withContext(Dispatchers.IO) {
            val purchases = mutableListOf<ParsedPurchaseRecord>()
            val file = File(context.filesDir, transactionLogFileName)
            if (!file.exists()) return@withContext emptyList()
            // ... (Logic การอ่านไฟล์ทีละบรรทัดและ Parse JSON)
            purchases
        }
    }

    fun deleteBillById(billIdToDelete: String) {
        // ... โค้ดส่วนนี้ของคุณทำงานได้ดีอยู่แล้ว ไม่ต้องแก้ไข ...
        // แต่หลังจากลบเสร็จ มันจะเรียก loadBillDataFromJsonLines() ซึ่งจะทำการประมวลผลใหม่ทั้งหมดโดยอัตโนมัติ
    }

    private suspend fun deleteTransactionFromFile(context: Context, transactionIdToDelete: String): Boolean {
        // ... โค้ดส่วนนี้ของคุณทำงานได้ดีอยู่แล้ว ไม่ต้องแก้ไข ...
        return true // or false
    }
}
*/