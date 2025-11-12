package com.tana.edittanaonline.bill

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Color.Companion.Red
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tana.edittanaonline.CartItem
import com.tana.edittanaonline.CartViewModel
import com.tana.edittanaonline.setting.SettingViewModel
import com.tana.edittanaonline.ui.theme.fabColorBlue
import com.tana.edittanaonline.ui.theme.fabColorGreen
import com.tana.edittanaonline.ui.theme.fabColorOrange
import java.text.DecimalFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillScreen(
    onNavigateUp: () -> Unit,
    billViewModel: BillViewModel = viewModel(factory = BillViewModel.Factory),
    settingViewModel: SettingViewModel = viewModel(factory = SettingViewModel.Factory),
    cartViewModel: CartViewModel = viewModel(factory = CartViewModel.Factory)
) {
    val uiState by billViewModel.uiState.collectAsStateWithLifecycle()
    val settingsUiState by settingViewModel.uiState.collectAsState()
    var billToPrint by remember { mutableStateOf<BillDisplayItem?>(null) } // State สำหรับ CaptureBuyDialog
    var triggerCapture by remember { mutableStateOf(false) } // <--- สร้าง State "ไกปืน"
    var billForAction by remember { mutableStateOf<BillDisplayItem?>(null) }
    var billToDelete by remember { mutableStateOf<BillDisplayItem?>(null) }
    var selectedBillId by remember { mutableStateOf<String?>(null) }

    var summaryForDialog by remember { mutableStateOf<DailyBillSummary?>(null) }

    // --- New States for Monthly Summary and Picker ---
    var selectedMonth by remember { mutableStateOf(YearMonth.now()) }
    var showMonthPicker by remember { mutableStateOf(false) }
    val monthYearFormatter = remember { DateTimeFormatter.ofPattern("MMM yy", Locale.forLanguageTag("th")) }
    val currencyFormatter = remember { DecimalFormat("#,##0") }
    val percentFormatter = remember { DecimalFormat("##0.00").apply { positiveSuffix = "%" } }

    summaryForDialog?.let {
        DailyDetailDialog(
            summary = it,
            onDismiss = { summaryForDialog = null }
        )
    }

    if (showMonthPicker) {
        MonthPickerDialog(
            currentMonth = selectedMonth,
            onMonthSelected = { 
                selectedMonth = it
                showMonthPicker = false
             },
            onDismiss = { showMonthPicker = false }
        )
    }

    // --- Calculations for the current selected month ---
    val filteredBills = remember(uiState.billsByDate, selectedMonth) {
        uiState.billsByDate.filterKeys { YearMonth.from(it) == selectedMonth }
    }

    val monthlyTotals = remember(filteredBills) {
        val totalSell = filteredBills.values.sumOf { it.totalSell }
        val totalBuy = filteredBills.values.sumOf { it.totalBuy }
        val totalSpend = filteredBills.values.sumOf { it.totalSpend }
        val absoluteTotalBuy = abs(totalBuy)
        val profitPercent = when {
            absoluteTotalBuy > 0.0 -> ((totalSell - absoluteTotalBuy) / absoluteTotalBuy) * 100
            totalSell > 0.0 -> 999.99 // กรณีไม่มีทุนแต่มีขาย
            else -> 0.0
        }
        object {
            val sell = currencyFormatter.format(totalSell)
            val buy = currencyFormatter.format(totalBuy)
            val spend = currencyFormatter.format(totalSpend)
            val profit = "${percentFormatter.format(profitPercent)}"
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("บิลและรายงาน") },
                navigationIcon = {
                    IconButton(onClick = onNavigateUp) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "กลับ"
                        )
                    }
                },
                actions = {
                    Column(modifier = Modifier.padding(end = 16.dp), horizontalAlignment = Alignment.End) {
                        // --- Monthly Summary Row ---
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("ซื้อ: ${monthlyTotals.buy}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.primary)
                            Text("ขาย: ${monthlyTotals.sell}", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF00897B), fontWeight = FontWeight.SemiBold)
                            Text("จ่าย: ${monthlyTotals.spend}", style = MaterialTheme.typography.bodyMedium, color = Color(0xFFFB8C00), fontWeight = FontWeight.SemiBold)
                            Text("%: ${monthlyTotals.profit}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(Modifier.height(4.dp))
                        // --- Month Picker Row ---
                        Row(
                            modifier = Modifier.clickable { showMonthPicker = true },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = selectedMonth.format(monthYearFormatter),
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Icon(
                                imageVector = Icons.Default.CalendarToday,
                                contentDescription = "เลือกเดือน"
                            )
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
        ) {
            when {
                uiState.isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                filteredBills.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("ไม่มีข้อมูลบิลในเดือนนี้")
                    }
                }

                else -> {
                    BillListUi(
                        billsByDate = filteredBills, // Use the filtered list
                        formatDateHeader = { localDate ->
                            billViewModel.formatDateForHeader(
                                localDate
                            )
                        },
                        onDeleteRequest = { bill -> billToDelete = bill },
                        onCardClick = { bill ->
                            selectedBillId = bill.id
                            billToPrint = bill
                        },
                        onDateHeaderLongClick = { date ->
                            summaryForDialog = uiState.billsByDate[date]
                        }
                    )
                }
            }
        }
    }

    billToDelete?.let { bill ->
        DeleteConfirmationDialog(
            bill = bill,
            onConfirm = {
                billViewModel.deleteBillById(bill.id)
                billToDelete = null
            },
            onDismiss = { billToDelete = null }
        )
    }

    selectedBillId?.let { billId ->
        val billToShow = uiState.billsByDate.values
            .flatMap { it.items }
            .find { it.id == billId }

        billToShow?.let { currentBillDetails ->
            BillDetailDialog(
                bill = currentBillDetails,
                onDismiss = { selectedBillId = null },
                onPrint = {
                    selectedBillId = null
                    billToPrint = currentBillDetails
                    triggerCapture = true
                },
                onUpdatePaymentMethod = { newMethod ->
                    billViewModel.updatePaymentMethod(currentBillDetails.id, newMethod)
                }
            )
        }
    }

    billToPrint?.let { bill ->
        val itemsForReceipt = bill.itemsInBill.map {
            CartItem(
                it.productId,
                it.productId,
                it.productName,
                it.unitPrice,
                it.quantity,
                it.unilineTotal
            )
        }
        CaptureBillConfirmationDialog(
            showDialog = true,
            triggerCapture = triggerCapture,
            shopName = settingsUiState.receiptShopName,
            shopPhone = settingsUiState.receiptPhone,
            receiptCuion = settingsUiState.receiptCuion,
            bill = bill,
            onDismissRequest = {
                billToPrint = null
                triggerCapture = false
                selectedBillId = null
            },
            onConfirmPrint = { capturedBitmap ->
                cartViewModel.printBill(capturedBitmap)
                billToPrint = null
                triggerCapture = false
                selectedBillId = null
            }
        )
    }
}

@Composable
fun MonthPickerDialog(
    currentMonth: YearMonth,
    onMonthSelected: (YearMonth) -> Unit,
    onDismiss: () -> Unit
) {
    val months = remember {
        (0..24).map { YearMonth.now().minusMonths(it.toLong()) }
    }
    val monthYearFormatter = remember { DateTimeFormatter.ofPattern("MMMM yyyy", Locale.forLanguageTag("th")) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("เลือกเดือน") },
        text = {
            LazyColumn {
                items(months) {
                    month ->
                    TextButton(
                        onClick = { onMonthSelected(month) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(month.format(monthYearFormatter))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("ยกเลิก")
            }
        }
    )
}


@Composable
private fun BillDetailDialog(
    bill: BillDisplayItem,
    onDismiss: () -> Unit,
    onPrint: () -> Unit,
    onUpdatePaymentMethod: (String) -> Unit
) {
    val qtyFormatter = remember { DecimalFormat("#,##0.#") }
    val totalFormatter = remember { DecimalFormat("#,##0") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = " #${bill.dailyIndexTitle}", modifier = Modifier.weight(1f))
                IconButton(onClick = onPrint) {
                    Icon(imageVector = Icons.Default.Print, contentDescription = "พิมพ์ใบเสร็จ")
                }
            }
        },
        text = {
            Column {
                Text("วันที่: ${bill.formattedFullDate}", style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "รายการ[ราคา]",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "จำนวน",
                        modifier = Modifier.width(60.dp),
                        textAlign = TextAlign.End,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "รวม",
                        modifier = Modifier.width(70.dp),
                        textAlign = TextAlign.End,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Divider(modifier = Modifier.padding(vertical = 4.dp))

                LazyColumn(modifier = Modifier.height(150.dp)) {
                    items(bill.itemsInBill) { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            val doubleFormat = DecimalFormat("#,##0.#")
                            Text(
                                text = "${item.productName} [${doubleFormat.format(item.unitPrice)}]",
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = doubleFormat.format(item.quantity),
                                modifier = Modifier.width(60.dp),
                                textAlign = TextAlign.End,
                                style = MaterialTheme.typography.bodyMedium,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = totalFormatter.format(abs(item.unilineTotal)),
                                modifier = Modifier.width(70.dp),
                                textAlign = TextAlign.End,
                                style = MaterialTheme.typography.bodyMedium,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                }
                Divider(modifier = Modifier.padding(top = 4.dp))

                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("การชำระเงิน:", fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.width(8.dp))
                    PaymentMethodSelector(bill.payment, onUpdatePaymentMethod)
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = bill.formattedAmount,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.End
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("ปิด")
            }
        }
    )
}

@Composable
private fun PaymentMethodSelector(currentMethod: String, onUpdate: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (currentMethod == "สด") {
            Button(onClick = { /* Already selected */ }) { Text("สด") }
        } else {
            OutlinedButton(onClick = { onUpdate("สด") }) { Text("สด") }
        }
        if (currentMethod == "โอน") {
            Button(onClick = { /* Already selected */ }) { Text("โอน") }
        } else {
            OutlinedButton(onClick = { onUpdate("โอน") }) { Text("โอน") }
        }
    }
}

@Composable
private fun DeleteConfirmationDialog(bill: BillDisplayItem, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ยืนยันการลบ") },
        text = { Text("คุณต้องการลบบิล ID: ${bill.id} ใช่หรือไม่?") },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text("ยืนยัน") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("ยกเลิก") }
        }
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BillListUi(
    billsByDate: Map<LocalDate, DailyBillSummary>,
    formatDateHeader: (LocalDate) -> String,
    onDeleteRequest: (BillDisplayItem) -> Unit,
    onCardClick: (BillDisplayItem) -> Unit,
    onDateHeaderLongClick: (LocalDate) -> Unit
) {
    val expandedState = remember { mutableStateMapOf<LocalDate, Boolean>().apply {
        billsByDate.keys.forEach { this[it] = false }
    } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
    ) {
        billsByDate.forEach { (date, dailySummary) ->
            val isExpanded = expandedState[date] ?: true
            stickyHeader {
                DateHeaderUi(
                    formattedDateText = formatDateHeader(date),
                    formattedDailyTotalText = dailySummary.formattedDailyTotal,
                    formattedTotalBuy = dailySummary.formattedTotalBuy,
                    formattedTotalSell = dailySummary.formattedTotalSell,
                    formattedTotalSpend = dailySummary.formattedTotalSpend,
                    formattedTotalCash = dailySummary.formattedTotalCash,
                    isExpanded = isExpanded,
                    onToggle = { expandedState[date] = !isExpanded },
                    onCardClick = { onCardClick(dailySummary.items.first()) },
                    onLongClick = { onDateHeaderLongClick(date) }
                )
            }
            if (isExpanded) {
                items(dailySummary.items, key = { bill -> bill.id }) { billItem ->
                    BillCardItemUi(
                        billItem = billItem,
                        onDeleteClick = { onDeleteRequest(billItem) },
                        onCardClick = { onCardClick(billItem) }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DateHeaderUi(
    formattedDateText: String,
    formattedDailyTotalText: String,
    formattedTotalBuy: String,
    formattedTotalSell: String,
    formattedTotalSpend: String,
    formattedTotalCash: String,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    onCardClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val rotationAngle by animateFloatAsState(targetValue = if (isExpanded) 180f else 0f, label = "arrowRotation")

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .combinedClickable(
                onClick = onToggle,
                onLongClick = onLongClick
            ),
        color = MaterialTheme.colorScheme.surfaceVariant,
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = if (isExpanded) "ยุบ" else "ขยาย",
                    modifier = Modifier.rotate(rotationAngle)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = formattedDateText, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = "[ซื้อ : ${formattedTotalBuy}]", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = "[ขาย : ${formattedTotalSell}]", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = fabColorGreen)
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = "[จ่าย : ${formattedTotalSpend}]", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = Color(0xFFFB8C00))

            Spacer(modifier = Modifier.width(8.dp))
            Text(text = "[คงเหลือ : ${formattedTotalCash}]", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = fabColorBlue)
        }
    }
}


@Composable
private fun BillCardItemUi(
    billItem: BillDisplayItem,
    onDeleteClick: () -> Unit,
    onCardClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCardClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(modifier = Modifier.padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier
                .weight(1f)
                .padding(vertical = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = billItem.dailyIndexTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.width(100.dp)
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(text = billItem.formattedAmount, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(end = 8.dp))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    InfoRow(label = "สถานะ:", value = billItem.status, valueColor = statusColor(billItem.status))
                    Spacer(modifier = Modifier.weight(1f))
                    InfoRow(label = "การเงิน:", value = billItem.payment, valueColor = financialAccountColor(billItem.payment))
                }
            }
            IconButton(onClick = onDeleteClick) {
                Icon(Icons.Default.Delete, contentDescription = "ลบบิล", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String, valueColor: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = LocalContentColor.current.copy(alpha = 0.7f))
        Spacer(modifier = Modifier.padding(horizontal = 4.dp))
        Text(text = value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = valueColor)
    }
}

@Composable
private fun statusColor(status: String): Color {
    return when (status) {
        "ขาย" -> Color(0xFF00897B)
        "ซื้อ" -> Color(0xFFE53935)
        "จ่าย" -> Color(0xFFF57C00)
        "เงิน" -> Color(0xFF4CAF50)

        else -> MaterialTheme.colorScheme.onSurface
    }
}

@Composable
private fun financialAccountColor(account: String): Color {
    return when (account) {
        "สด" -> Color(0xFF4CAF50)
        "โอน" -> Color(0xFF2196F3)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
}
