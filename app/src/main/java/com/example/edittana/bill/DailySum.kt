package com.example.edittana.bill_redesign

import android.app.Application
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.edittana.bill.ParsedPurchaseItemDetail
import com.example.edittana.data.PurchaseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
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
// 1. DATA STRUCTURES (โครงสร้างข้อมูลที่แก้ไขใหม่)
// =================================================================================

/** ข้อมูลดิบของบิลแต่ละรายการ - เพิ่ม quantity */
data class BillItem(
    val id: String,
    val type: String,
    val description: String,
    val quantity: Double, // ยอดจำนวน (เช่น กิโล, ชิ้น)
    val amount: Double,   // ยอดเงิน (บาท)
    val createdAt: ZonedDateTime,
)

/** ข้อมูลสรุปยอดรวม 4 ประเภทของแต่ละวัน */
data class DailyOverallSummary(
    val salesTotal: Double = 0.0,
    val purchaseTotal: Double = 0.0,
    val expenseTotal: Double = 0.0,
    val cashInTotal: Double = 0.0,
)

// VVVV --- (ใหม่) โครงสร้างสำหรับ "สรุปตามสินค้า" --- VVVV
/** ข้อมูลสรุปของสินค้าแต่ละชนิด (เช่น กล่อง, กาแฟ) ภายในหนึ่งวัน */
data class ProductSummary(
    val description: String,
    val totalQuantity: Double, // ยอดรวมจำนวน
    val totalAmount: Double,     // ยอดรวมเงิน
    val individualBills: List<BillItem>, // บิลย่อยๆ ของสินค้านี้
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
class DailySummaryViewModelFactory(private val application: Application) :
    ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(DailySummaryViewModel::class.java)) {
            // 1. สร้าง Repository ที่นี่
            val repository = PurchaseRepository(application)
            // 2. "ส่ง" Repository เข้าไปใน ViewModel ตอนที่สร้าง
            @Suppress("UNCHECKED_CAST")
            return DailySummaryViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
// =================================================================================
// 2. VIEWMODEL (อัปเดต Logic การประมวลผลทั้งหมด)
// =================================================================================
class DailySummaryViewModel(private val purchaseRepository: PurchaseRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(DailyReportUiState())
    val uiState = _uiState.asStateFlow()

    private val monthYearFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale("th", "TH"))
    private val headerDateFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale("th", "TH"))
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    init {
        loadData()
    }

    fun toggleMonthExpansion(month: YearMonth) {
        _uiState.update { currentState ->
            val newExpandedSet = currentState.expandedMonths.toMutableSet()
            if (newExpandedSet.contains(month)) newExpandedSet.remove(month) else newExpandedSet.add(month)
            currentState.copy(expandedMonths = newExpandedSet)
        }
    }

    fun loadData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                // <<< 3. เปลี่ยนแหล่งข้อมูลมาใช้ Repository
                val allItems: List<ParsedPurchaseItemDetail> = purchaseRepository.getEnrichedPurchaseItems()

                if (allItems.isEmpty()) {
                    _uiState.update { it.copy(isLoading = false, reportsByMonth = emptyMap()) }
                    return@launch
                }

                // VVVV --- (อัปเดต) Logic การประมวลผลให้ทำงานกับ ParsedPurchaseItemDetail --- VVVV
                val reportsByMonth = allItems
                    // 1. จัดกลุ่มตามวัน (จาก timestamp)
                    .groupBy { item -> Instant.ofEpochMilli(item.timestamp).atZone(ZoneId.systemDefault()).toLocalDate() }
                    .map { (date, itemsOnDate) ->
                        // 2. สำหรับแต่ละวัน, จัดกลุ่มย่อยตามประเภท ("ขาย", "ซื้อ")
                        val productSummaries = itemsOnDate
                            .groupBy { it.transactionType }
                            .mapValues { (_, itemsInType) ->
                                // 3. สำหรับแต่ละประเภท, จัดกลุ่มย่อยอีกครั้งตามชื่อสินค้า (productName)
                                itemsInType
                                    .groupBy { it.productName }
                                    .map { (productName, individualItems) ->
                                        // 4. คำนวณยอดรวม Quantity และ Amount สำหรับสินค้านั้น
                                        ProductSummary(
                                            description = productName,
                                            totalQuantity = individualItems.sumOf { it.quantity },
                                            totalAmount = individualItems.sumOf { it.lineTotal },
                                            // แปลง ParsedPurchaseItemDetail -> BillItem สำหรับ UI
                                            individualBills = individualItems.map { detail ->
                                                BillItem(
                                                    id = detail.productName, // หรืออาจจะเป็น ID ของรายการสินค้าย่อยๆ ถ้ามี
                                                    type = detail.transactionType,
                                                    description = detail.productName,
                                                    quantity = detail.quantity,
                                                    amount = detail.lineTotal,
                                                    createdAt = Instant.ofEpochMilli(detail.timestamp).atZone(ZoneId.systemDefault())
                                                )
                                            }.sortedBy { it.createdAt }
                                        )
                                    }.sortedByDescending { it.totalAmount }
                            }

                        // สร้าง object รายงานสำหรับวันนั้น
                        DailyReport(
                            date = date,
                            productSummariesByType = productSummaries,
                            overallSummary = DailyOverallSummary(
                                salesTotal = itemsOnDate.filter { it.transactionType == "ขาย" }.sumOf { it.lineTotal },
                                purchaseTotal = itemsOnDate.filter { it.transactionType == "ซื้อ" }.sumOf { it.lineTotal },
                                expenseTotal = itemsOnDate.filter { it.transactionType == "จ่าย" }.sumOf { it.lineTotal },
                                cashInTotal = itemsOnDate.filter { it.transactionType == "เงิน" }.sumOf { it.lineTotal }
                            )
                        )
                    }
                    .sortedByDescending { it.date } // 5. เรียงวันล่าสุดขึ้นก่อน
                    .groupBy { YearMonth.from(it.date) } // 6. จัดกลุ่มตามเดือน
                    .toSortedMap(compareByDescending { it }) // 7. เรียงเดือนล่าสุดขึ้นก่อน

                val initialExpanded = reportsByMonth.keys.firstOrNull()?.let { setOf(it) } ?: emptySet()
                _uiState.update {
                    it.copy(isLoading = false, reportsByMonth = reportsByMonth, expandedMonths = initialExpanded)
                }

            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, errorMessage = "เกิดข้อผิดพลาด: ${e.message}") }
            }
        }
    }

    // --- ฟังก์ชันจัดรูปแบบ (ไม่เปลี่ยนแปลง) ---
    fun formatMonthHeader(month: YearMonth): String = month.format(monthYearFormatter)
    fun formatDateHeader(date: LocalDate): String {
        val dayOfWeek = date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale("th", "TH"))
        return "$dayOfWeek ${date.format(headerDateFormatter)}"
    }
    fun formatTime(dateTime: ZonedDateTime): String = dateTime.format(timeFormatter)
    fun formatCurrency(value: Double, showFraction: Boolean = true): String {
        val format = NumberFormat.getNumberInstance(Locale("th", "TH")).apply { // เปลี่ยนเป็น Locale ไทยเพื่อการแสดงผลที่ถูกต้อง
            maximumFractionDigits = if (showFraction) 2 else 0
            minimumFractionDigits = if (showFraction) 0 else 0 // ถ้าเป็น 0 ไม่ต้องแสดง .00
        }
        // พิเศษ: สำหรับจำนวน (quantity) ถ้าไม่มีทศนิยมให้แสดงเป็นเลขจำนวนเต็ม
        if (!showFraction && value == value.toLong().toDouble()) {
            return value.toLong().toString()
        }
        return format.format(value)
    }
}
// =================================================================================
// 3. UI COMPOSABLES (ส่วนแสดงผลหน้าจอ)
// =================================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailySummaryScreen(
    // <<< ลบ viewModel ออกจากพารามิเตอร์
    onNavigateUp: () -> Unit,
    onBillClick: (BillItem) -> Unit,
) {
    // VVVV --- (ส่วนที่แก้ไข) สร้างและส่ง Repository ผ่าน Factory --- VVVV
    val context = LocalContext.current
    val factory = DailySummaryViewModelFactory(context.applicationContext as Application)
    val viewModel: DailySummaryViewModel = viewModel(factory = factory)
    // ^^^^ --- (ส่วนที่แก้ไข) --- ^^^^

    val uiState by viewModel.uiState.collectAsState()
    Scaffold(
        topBar = { TopAppBar(title = { Text("สรุปยอดรายวัน") }, navigationIcon = { IconButton(onClick = onNavigateUp) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "ย้อนกลับ") } }, colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primaryContainer, titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer)) },
    ) { paddingValues ->
        Box(modifier = Modifier
            .padding(paddingValues)
            .fillMaxSize()) {
            when {
                uiState.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                uiState.errorMessage != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(uiState.errorMessage!!, color = MaterialTheme.colorScheme.error) }
                uiState.reportsByMonth.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("ยังไม่มีข้อมูล") }
                else -> DailyReportList(uiState = uiState, viewModel = viewModel, onBillClick = onBillClick)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DailyReportList(uiState: DailyReportUiState, viewModel: DailySummaryViewModel, onBillClick: (BillItem) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
        uiState.reportsByMonth.forEach { (month, reportsInMonth) ->
            stickyHeader(key = month) {
                MonthHeader(title = viewModel.formatMonthHeader(month), isExpanded = uiState.expandedMonths.contains(month), onClick = { viewModel.toggleMonthExpansion(month) })
            }
            item(key = "anim_${month}") {
                AnimatedVisibility(visible = uiState.expandedMonths.contains(month), enter = expandVertically(tween(300)), exit = shrinkVertically(tween(300))) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(top = 8.dp, bottom = 16.dp)) {
                        reportsInMonth.forEach { report -> DailyReportCard(report = report, viewModel = viewModel, onBillClick = onBillClick) }
                    }
                }
            }
        }
    }
}
@Composable
private fun MonthHeader(title: String, isExpanded: Boolean, onClick: () -> Unit) {
    // animateFloatAsState ใช้ทำ Animation การหมุนของลูกศร
    val rotationAngle by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 300),
        label = "MonthHeaderRotation"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Icon(
                imageVector = Icons.Default.ArrowDropDown, // ใช้ไอคอนลูกศรชี้ลง
                contentDescription = if (isExpanded) "ย่อ" else "ขยาย",
                modifier = Modifier.rotate(rotationAngle), // ใส่การหมุนให้กับไอคอน
                tint = LocalContentColor.current.copy(alpha = 0.7f)
            )
        }
    }
}
@Composable
private fun DailyReportCard(report: DailyReport, viewModel: DailySummaryViewModel, onBillClick: (BillItem) -> Unit) {
    var expandedCategory by remember { mutableStateOf<String?>(null) }
    Card(elevation = CardDefaults.cardElevation(2.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(vertical = 12.dp)) {
            Text(viewModel.formatDateHeader(report.date), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
            Spacer(Modifier.height(8.dp))
            // VVVV --- (อัปเดต) เรียกใช้ `productSummariesByType` --- VVVV
            CategorySummaryGroup("ขาย", report.overallSummary.salesTotal, Color(0xFF2E7D32), report.productSummariesByType["ขาย"] ?: emptyList(), expandedCategory == "ขาย", { expandedCategory = if (expandedCategory == "ขาย") null else "ขาย" }, viewModel, onBillClick)
            CategorySummaryGroup("ซื้อ", report.overallSummary.purchaseTotal, Color(0xFFC62828), report.productSummariesByType["ซื้อ"] ?: emptyList(), expandedCategory == "ซื้อ", { expandedCategory = if (expandedCategory == "ซื้อ") null else "ซื้อ" }, viewModel, onBillClick)
            CategorySummaryGroup("เงิน", report.overallSummary.cashInTotal, Color(0xFF0277BD), report.productSummariesByType["เงิน"] ?: emptyList(), expandedCategory == "เงิน", { expandedCategory = if (expandedCategory == "เงิน") null else "เงิน" }, viewModel, onBillClick)
            CategorySummaryGroup("จ่าย", report.overallSummary.expenseTotal, Color(0xFFD66D00), report.productSummariesByType["จ่าย"] ?: emptyList(), expandedCategory == "จ่าย", { expandedCategory = if (expandedCategory == "จ่าย") null else "จ่าย" }, viewModel, onBillClick)
        }
    }
}

// VVVV --- (อัปเดต) เปลี่ยนชื่อเป็น CategorySummaryGroup และรับ List<ProductSummary> --- VVVV
@Composable
private fun CategorySummaryGroup(label: String, value: Double, color: Color, productSummaries: List<ProductSummary>, isExpanded: Boolean, onExpandToggle: () -> Unit, viewModel: DailySummaryViewModel, onBillClick: (BillItem) -> Unit) {
    if (value == 0.0 && productSummaries.isEmpty()) return
    Column {
        Row(modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onExpandToggle)
            .padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
            Text(viewModel.formatCurrency(value), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = color)
        }
        AnimatedVisibility(visible = isExpanded, enter = expandVertically(tween(300)), exit = shrinkVertically(tween(300))) {
            Column(modifier = Modifier.padding(start = 16.dp, bottom = 8.dp)) {
                // VVVV --- (ใหม่) แสดงหัวคอลัมน์ --- VVVV
                Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                    Text("รายการ", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = LocalContentColor.current.copy(alpha = 0.6f))
                    Text("จำนวน", modifier = Modifier.width(70.dp), style = MaterialTheme.typography.bodySmall, color = LocalContentColor.current.copy(alpha = 0.6f), textAlign = androidx.compose.ui.text.style.TextAlign.End)
                    Text("ยอดเงิน", modifier = Modifier.width(80.dp), style = MaterialTheme.typography.bodySmall, color = LocalContentColor.current.copy(alpha = 0.6f), textAlign = androidx.compose.ui.text.style.TextAlign.End)
                }
                // วนลูปแสดงกลุ่มของสินค้าย่อย
                productSummaries.forEach { summary ->
                    ProductSummaryRow(summary = summary, viewModel = viewModel, onBillClick = onBillClick)
                }
            }
        }
    }
}

// VVVV --- (ใหม่) Composable สำหรับแสดงแถวสรุปของสินค้าแต่ละชนิด --- VVVV
@Composable
private fun ProductSummaryRow(summary: ProductSummary, viewModel: DailySummaryViewModel, onBillClick: (BillItem) -> Unit) {
    var isExpanded by remember { mutableStateOf(false) }
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { isExpanded = !isExpanded }
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(summary.description.ifEmpty { "(ไม่มีรายละเอียด)" }, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(viewModel.formatCurrency(summary.totalQuantity, false), modifier = Modifier.width(70.dp), style = MaterialTheme.typography.bodyMedium, textAlign = androidx.compose.ui.text.style.TextAlign.End)
            Text(viewModel.formatCurrency(summary.totalAmount), modifier = Modifier.width(80.dp), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, textAlign = androidx.compose.ui.text.style.TextAlign.End)
        }
        AnimatedVisibility(visible = isExpanded, enter = expandVertically(), exit = shrinkVertically()) {
            Column(modifier = Modifier.padding(start = 16.dp)) {
                summary.individualBills.forEach { bill ->
                    BillDetailRow(bill = bill, viewModel = viewModel, onClick = { onBillClick(bill) })
                }
            }
        }
    }
}

// VVVV --- (อัปเดต) เปลี่ยนชื่อเป็น BillDetailRow --- VVVV
@Composable
private fun BillDetailRow(bill: BillItem, viewModel: DailySummaryViewModel, onClick: () -> Unit) {
    Row(modifier = Modifier
        .fillMaxWidth()
        .clickable(onClick = onClick)
        .padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(viewModel.formatTime(bill.createdAt), style = MaterialTheme.typography.bodySmall, color = LocalContentColor.current.copy(alpha = 0.6f))
        Spacer(Modifier.width(8.dp))
        Text(bill.description.ifEmpty { bill.type }, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(viewModel.formatCurrency(bill.quantity, false), modifier = Modifier.width(70.dp), style = MaterialTheme.typography.bodySmall, textAlign = androidx.compose.ui.text.style.TextAlign.End)
        Text(viewModel.formatCurrency(bill.amount), modifier = Modifier.width(80.dp), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, textAlign = androidx.compose.ui.text.style.TextAlign.End)
    }
}

// =================================================================================
// 4. FAKE DATA (อัปเดตข้อมูลจำลองให้มี quantity)
// =================================================================================

