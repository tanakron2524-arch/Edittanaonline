package com.tana.edittanaonline.bill

// เพิ่ม import ที่จำเป็นด้านบนของไฟล์
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeParseException

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiaryDetailScreen(
    selectedDate: String?,
    onNavigateUp: () -> Unit,
    diaryViewModel: DiaryViewModel = viewModel(factory = DiaryViewModel.Factory)
) {
    val uiState by diaryViewModel.uiState.collectAsStateWithLifecycle()
    var currentSelectedDate by remember(selectedDate) { mutableStateOf(selectedDate) }

    var summaryToShow by remember { mutableStateOf<DailySummary?>(null) }
    var datesInMonth by remember { mutableStateOf<List<DailySummary>>(emptyList()) }
    var errorState by remember { mutableStateOf<String?>(null) }

    // State สำหรับควบคุมการแสดง DatePickerDialog
    var showDatePicker by remember { mutableStateOf(false) }

    LaunchedEffect(currentSelectedDate, uiState.summariesByMonth) {
        if (currentSelectedDate == null) {
            errorState = "ไม่พบข้อมูลวันที่"
            return@LaunchedEffect
        }

        if (uiState.summariesByMonth.isNotEmpty()) {
            try {
                val date = LocalDate.parse(currentSelectedDate)
                summaryToShow = uiState.summariesByMonth.values
                    .flatMap { it.dailySummaries }
                    .find { it.date == date }

                val month = YearMonth.from(date)
                datesInMonth = uiState.summariesByMonth[month]?.dailySummaries ?: emptyList()

            } catch (e: DateTimeParseException) {
                errorState = "รูปแบบวันที่ไม่ถูกต้อง"
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(summaryToShow?.formattedDate ?: "รายละเอียด") },
                navigationIcon = {
                    IconButton(onClick = onNavigateUp) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "กลับ")
                    }
                },
                actions = {
                    if (summaryToShow != null) {
                        IconButton(onClick = {
                            diaryViewModel.printDailySummary(summaryToShow)
                        }) {
                            Icon(Icons.Default.Print, contentDescription = "พิมพ์รายงาน")
                        }
                    }
                    // ไอคอนปฏิทินสำหรับเปิด DatePicker
                    IconButton(onClick = { showDatePicker = true }) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = "เปลี่ยนวัน")
                    }
                }
            )
        }
    ) { paddingValues ->

        // --- ส่วนแสดง DatePickerDialog ---
        if (showDatePicker) {
            val datePickerState = rememberDatePickerState()
            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    TextButton(
                        onClick = {
                            datePickerState.selectedDateMillis?.let { millis ->
                                // แปลง Millis เป็น LocalDate แล้วเปลี่ยนค่า currentSelectedDate
                                currentSelectedDate = Instant.ofEpochMilli(millis)
                                    .atZone(ZoneId.systemDefault())
                                    .toLocalDate()
                                    .toString()
                            }
                            showDatePicker = false
                        }
                    ) {
                        Text("ตกลง")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDatePicker = false }) {
                        Text("ยกเลิก")
                    }
                }
            ) {
                DatePicker(state = datePickerState)
            }
        }
        Box(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
        ) {
            when {
                uiState.isLoading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                errorState != null -> Text(text = errorState!!, modifier = Modifier.align(Alignment.Center))
                summaryToShow == null -> Text(text = "ไม่พบข้อมูลสำหรับวันที่นี้", modifier = Modifier.align(Alignment.Center))
                else -> summaryToShow?.let { summary -> DailySummaryContent(summary) }
            }
        }
    }

}

private data class CategoryInfo(val title: String, val formattedTotal: String, val color: Color, val items: List<SummarizedItem>)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DailySummaryContent(summary: DailySummary) {

    val categories = remember(summary) {
        listOf(
            CategoryInfo("ขาย", summary.formattedSales, Color(0xFF00897B), summary.salesItems),
            CategoryInfo("ซื้อ", summary.formattedPurchases, Color(0xFFE53935), summary.purchaseItems),
            CategoryInfo("จ่าย", summary.formattedExpenses, Color(0xFFFB8C00), summary.expenseItems),
            CategoryInfo("เงิน", summary.formattedMoney, Color(0xFF039BE5), summary.moneyItems)
        )
        .filter { it.items.isNotEmpty() } // เอาเฉพาะหมวดที่มีรายการ
        .sortedBy { it.items.size } // เรียงจากน้อยไปมาก
    }

    LazyColumn(modifier = Modifier.fillMaxSize()) {
        stickyHeader {
            ItemDetailHeader()
        }

        items(categories) { category ->
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                ExpandableCategoryRow(
                    title = category.title,
                    formattedTotal = category.formattedTotal,
                    color = category.color,
                    items = category.items
                )
                Divider(modifier = Modifier.padding(top = 16.dp))
            }
        }
    }
}


@Composable
private fun ExpandableCategoryRow(
    title: String,
    formattedTotal: String,
    color: Color,
    items: List<SummarizedItem>
) {
    var isExpanded by remember { mutableStateOf(true) }
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = title, color = color, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.weight(1f))
            Text(text = formattedTotal, color = color, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
        }

        AnimatedVisibility(visible = isExpanded) {
            ItemSummaryDetails(items = items)
        }
    }
}

@Composable
private fun ItemSummaryDetails(items: List<SummarizedItem>) {
    val expandedItems = remember { mutableStateMapOf<String, Boolean>() }
    Column(modifier = Modifier.padding(top = 8.dp, start = 16.dp, bottom = 8.dp)) {
        items.forEach { item ->
            val isItemExpanded = expandedItems[item.productId] ?: false
            ExpandableSummaryItemRow(
                item = item,
                isExpanded = isItemExpanded,
                onToggle = { expandedItems[item.productId] = !isItemExpanded }
            )
        }
    }
}

@Composable
private fun ItemDetailHeader() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .padding(start = 24.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = "รายการ", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        Text(text = "จำนวน", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, modifier = Modifier.width(80.dp), textAlign = TextAlign.End)
        Text(text = "ยอดเงิน", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, modifier = Modifier.width(120.dp), textAlign = TextAlign.End)
    }
}


@Composable
private fun ExpandableSummaryItemRow(item: SummarizedItem, isExpanded: Boolean, onToggle: () -> Unit) {
    val rotationAngle by animateFloatAsState(targetValue = if (isExpanded) 180f else 0f, label = "")

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = Icons.Default.KeyboardArrowDown, contentDescription = "Expand Item", modifier = Modifier
                .rotate(rotationAngle)
                .padding(end = 8.dp))
            Text(text = item.productName, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            Text(text = item.formattedTotalQuantity, modifier = Modifier.width(80.dp), textAlign = TextAlign.End, style = MaterialTheme.typography.bodyMedium)
            Text(text = item.formattedTotalValue, modifier = Modifier.width(120.dp), fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End, style = MaterialTheme.typography.bodyMedium)
        }
        AnimatedVisibility(visible = isExpanded) {
            Column(modifier = Modifier.padding(start = 32.dp, top = 4.dp, bottom = 4.dp)) {
                item.transactions.forEach { trx ->
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "เวลา: ${trx.time}", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(text = trx.formattedQuantity, modifier = Modifier.width(80.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End)
                        Text(text = trx.formattedValue, modifier = Modifier.width(90.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End)
                    }
                }
            }
        }
    }
}


/*

@Composable
fun ReceiptReport(
    summary: DailySummary, // 1. รับ "อ็อบเจกต์" ที่ถูกต้อง
    modifier: Modifier = Modifier
) {
    val decimalFormat = DecimalFormat("#,##0.##")

    // 2. สร้างโครงสร้างการแสดงผล
    Column(modifier = modifier) {
        // ***** ส่วนหัวตาราง (Header Column) *****
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp)
        ) {
            // ปรับแก้ Header ให้ตรงกับข้อมูลที่เราจะแสดง
            Text("ประเภท", modifier = Modifier.weight(1f), fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text("รายการ [ราคา]", modifier = Modifier.weight(2.5f), fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text("จำนวน", modifier = Modifier.weight(1f), textAlign = TextAlign.End, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text("ยอดเงิน", modifier = Modifier.weight(1.5f), textAlign = TextAlign.End, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        Divider()

        // ***** ส่วนแสดงรายการ (Item List) *****
        Column(modifier = Modifier.fillMaxWidth()) {
            // 3. เตรียมข้อมูลทั้งหมดพร้อมกับ "ประเภท" ของมัน
            val allItemsWithType = mutableListOf<Pair<String, SummarizedItem>>()
            summary.salesItems.forEach { allItemsWithType.add("ขาย" to it) }
            summary.purchaseItems.forEach { allItemsWithType.add("ซื้อ" to it) }
            summary.expenseItems.forEach { allItemsWithType.add("จ่าย" to it) }
            summary.moneyItems.forEach { allItemsWithType.add("เงิน" to it) }

            // 4. วนลูปและแสดง "ข้อมูล" ที่ถูกต้อง
            allItemsWithType.forEach { (type, item) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp)
                ) {
                    // คอลัมน์ที่ 1: ประเภท
                    Text(
                        text = type,
                        modifier = Modifier.weight(1f),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = when (type) { // (ทางเลือก) ใส่สีให้สวยงาม
                            "ขาย" -> Color(0xFF00897B)
                            "ซื้อ" -> Color(0xFFE53935)
                            "จ่าย" -> Color(0xFFFB8C00)
                            else -> Color(0xFF039BE5)
                        }
                    )
                    // คอลัมน์ที่ 2: รายการ
                    Text(
                        text = "${item.productName} [${decimalFormat.format(item.unitPrice)}]",
                        modifier = Modifier.weight(2.5f),
                        fontSize = 18.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.Bold
                    )
                    // คอลัมน์ที่ 3: จำนวน
                    Text(
                        text = decimalFormat.format(item.quantity),
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.End,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    // คอลัมน์ที่ 4: ยอดเงิน
                    Text(
                        text = decimalFormat.format(item.quantity * item.unitPrice),
                        modifier = Modifier.weight(1.5f),
                        textAlign = TextAlign.End,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

// ***** นี่คือ "กล้อง" ใหม่ที่คุณต้องการ *****
@Composable
fun CaptureReportDialog( // <-- ชื่อใหม่
    showDialog: Boolean,
    triggerCapture: Boolean,
    summary: DailySummary, // <-- รับข้อมูลสรุปรายวันเข้ามา
    onDismissRequest: () -> Unit,
    onConfirmPrint: (Bitmap) -> Unit
) {
    if (showDialog) {
        val captureController = rememberCaptureController()

        // ทำให้มองไม่เห็น เพื่อให้ทำงานเบื้องหลัง
        Box(modifier = Modifier.alpha(0f)) {
            Capturable(
                controller = captureController,
                onCaptured = { bitmap, error ->
                    if (bitmap != null) {
                        onConfirmPrint(bitmap.asAndroidBitmap())
                    }
                    onDismissRequest() // ทำงานเสร็จแล้ว ให้ปิดตัวเอง
                }
            ) {
                // --- เรียกใช้ "แม่พิมพ์" ใหม่ของเรา ---
                // ใส่ Surface สีขาวเพื่อเป็นพื้นหลังของใบเสร็จ
                Surface(color = MaterialTheme.colorScheme.surface) {
                    Column(modifier = Modifier.padding(12.dp)) { // เพิ่ม Padding เพื่อความสวยงามรอบนอก
                        // คุณสามารถเพิ่มหัวข้อที่นี่ได้ ถ้าต้องการ
                        Text(
                            "สรุปประจำวันที่: ${summary.formattedDate}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                        // เรียกใช้ "แม่พิมพ์" ที่มีแต่ "เฮดคอลั่ม" และ "รายการสินค้า"
                        ReceiptReportContent(summary = summary)

                        // คุณสามารถเพิ่มท้ายใบเสร็จที่นี่ได้ ถ้าต้องการ
                        val totalAmount = (summary.salesItems + summary.purchaseItems + summary.expenseItems + summary.moneyItems).sumOf { it.quantity * it.unitPrice }
                        Text(
                            "ยอดรวม: ฿${DecimalFormat("#,##0.##").format(totalAmount)}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.End,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                        )
                    }
                }
            }

            // สั่งให้ถ่ายภาพเมื่อได้รับสัญญาณ
            LaunchedEffect(triggerCapture) {
                if (triggerCapture) {
                    captureController.capture()
                }
            }
        }
    }
}*/