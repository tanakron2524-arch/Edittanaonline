package com.example.edittana.bill

import android.util.Log
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.LocalDate
import java.util.Locale


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillScreenRedesigned(
    onNavigateUp: () -> Unit, // Default สำหรับ Preview
    billViewModel: BillRedesignViewModel = viewModel(),

    ) {
    val uiState by billViewModel.uiState.collectAsStateWithLifecycle()
// ใน ReportScreen.kt
    var showPurchaseDetailDialog by remember { mutableStateOf(false) }
    var selectedBillForDialog by remember { mutableStateOf<BillDisplayItem?>(null) }
    var showCashNumpadDialog by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    // ^^^ --- ***********************************
    LaunchedEffect(Unit) { // "Unit" ทำให้ effect นี้ทำงานครั้งแรกที่ Composable ปรากฏ
        // และถ้า Composable ถูก dispose แล้วสร้างใหม่ ก็จะทำงานอีก
        Log.d("BillScreen", "BillScreenRedesigned is now active. Loading data...")
        billViewModel.loadBillDataFromJsonLines()
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("ใบเสร็จ  ${uiState.totalSummary}") },
                navigationIcon = {
                    IconButton(onClick = onNavigateUp) { // <<< เรียก onNavigateUp
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack, // <<< ใช้ไอคอนลูกศรกลับ
                            contentDescription = "ย้อนกลับ"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showCashNumpadDialog = true }) {
                        Icon(
                            imageVector = Icons.Filled.Calculate,
                            contentDescription = "เครื่องคิดเลข"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
        ) {
            when {
                uiState.isLoading -> { // <--- เพิ่ม isLoading state check (ถ้ายังไม่มี)
                    LoadingStateUi()
                }

                uiState.errorMessage != null -> { // <--- เพิ่ม errorMessage state check (ถ้ายังไม่มี)
                    EmptyStateUi(message = uiState.errorMessage!!)
                }

                uiState.billsByDate.isEmpty() && !uiState.isLoading -> { // <--- เพิ่ม isEmpty state check (ถ้ายังไม่มี)
                    EmptyStateUi(message = "ยังไม่มีข้อมูลบิล")
                }

                else -> {
                    BillListUi(
                        billsByDate = uiState.billsByDate,
                        formatDateHeader = { localDate ->
                            billViewModel.formatDateForHeader(
                                localDate
                            )
                        },

                        onBillItemClick = { billClicked -> // <<--- จัดการการคลิกที่นี่
                            if (billClicked.itemsInBill.isNotEmpty()) {
                                selectedBillForDialog = billClicked
                                showPurchaseDetailDialog = true
                                Log.d(
                                    "BillScreen",
                                    "Bill clicked: ${billClicked.id}, Items: ${billClicked.itemsInBill.size}"
                                )
                                Log.d(
                                    "BillScreen",
                                    "Bill clicked: ${billClicked.id}, Items: ${billClicked.itemsInBill.size}"
                                )
                                Log.d(
                                    "BillScreen",
                                    "Showing Dialog. Selected Bill ID: ${selectedBillForDialog?.id}, Items in selectedBillForDialog: ${selectedBillForDialog?.itemsInBill?.size}"
                                )
                            }
                        }
                    )
                }
            }
        }
    }
    Log.d(
        "BillScreen",
        "Showing Dialog. Selected Bill ID: ${selectedBillForDialog?.id}, Items in selectedBillForDialog: ${selectedBillForDialog?.itemsInBill?.size}"
    )

    if (showPurchaseDetailDialog && selectedBillForDialog != null) {


        PurchaseDetailDialog(
            billDisplayItem = selectedBillForDialog!!,
            onDismissRequest = {
                showPurchaseDetailDialog = false
                selectedBillForDialog = null // เคลียร์ค่าเมื่อปิด Dialog

            },
            onDeleteRequest = { // <<-- ส่ง Lambda สำหรับ onDeleteRequest
                selectedBillForDialog?.let { billToDelete ->
                    Log.d("BillScreen", "Delete requested for Bill ID: ${billToDelete.id}")
                    // --- เรียก ViewModel ให้ลบบิล ---
                    billViewModel.deleteBillById(billToDelete.id)

                    showPurchaseDetailDialog = false
                    selectedBillForDialog = null
                }
            },
            // --- เพิ่มส่วนนี้เข้าไป ---
            onPrintRequest = {
                selectedBillForDialog?.let { billToPrint ->
                    Log.d("BillScreen", "Print requested for Bill ID: ${billToPrint.id}")
                    // --- เรียก ViewModel ให้พิมพ์ใบเสร็จ ---
                    billViewModel.printReceipt(billToPrint) // สมมติคุณมีฟังก์ชันนี้ใน ViewModel
                }
                // ไม่ต้องปิด dialog ที่นี่ เพราะในโค้ดของ Dialog ที่แนะนำไปก่อนหน้า
                // จะมีการเรียก onDismissRequest() หลังจาก onPrintRequest() อยู่แล้ว
            }
        )
    }
}


@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BillListUi(
    billsByDate: Map<LocalDate, DailyBillSummary>, // <--- ปรับปรุงตรงนี้
    formatDateHeader: (LocalDate) -> String,
    summaryText: String? = null,
    onBillItemClick: (BillDisplayItem) -> Unit, // <<--- เพิ่ม parameter สำหรับ callback
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
    ) {
        summaryText?.let {
            item {
                Text(
                    text = it,
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 16.dp),
                    textAlign = TextAlign.Center
                )
            }
        }

        billsByDate.forEach { (date, dailySummary) -> // <--- ปรับปรุงตรงนี้
            stickyHeader {
                DateHeaderUi(
                    formattedDateText = formatDateHeader(date),
                    formattedDailyTotalText = dailySummary.formattedDailyTotal // <--- ส่งยอดรวมรายวัน
                )
            }
            items(dailySummary.items, key = { bill -> bill.id }) { billItem -> // <--- ใช้ dailySummary.items
                BillCardItemUi(billItem = billItem,
                    onItemClick = onBillItemClick)
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
fun DateHeaderUi(
    formattedDateText: String,
    formattedDailyTotalText: String, // <--- รับยอดรวมรายวัน

) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween, // จัดให้อยู่คนละฝั่ง
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formattedDateText,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )

            Text(
                text = formattedDailyTotalText, // <--- แสดงยอดรวมรายวัน
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary // หรือสีที่ต้องการ
            )
        }
    }
}
@Composable
fun BillCardItemUi(
    billItem: BillDisplayItem,
    onItemClick: (BillDisplayItem) -> Unit, // <<--- เพิ่ม Callback
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { // <<-- เอา enabled ออก และ onClick เรียก onItemClick โดยตรง
                onItemClick(billItem)
            },
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = billItem.id,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f) // ให้ชื่อบิลขยายได้
                )

                Text(
                    text = billItem.formattedAmount,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )

            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween, // จัดให้อยู่คนละฝั่ง
                verticalAlignment = Alignment.CenterVertically // จัดให้อยู่กึ่งกลางแนวตั้ง (ถ้า InfoRow มีหลายบรรทัด)

            ) {
                // InfoRow สำหรับ "สถานะ" จะอยู่ทางซ้ายโดยปริยาย
                InfoRow(
                    label = "สถานะ:",
                    value = billItem.status,
                    valueColor = statusColor(billItem.status),
                    // ให้ "สถานะ" ขยายได้ถ้าจำเป็น หรือเอาออกถ้าต้องการให้ขนาดพอดีกับเนื้อหา
                )

                Spacer(modifier = Modifier.weight(1f)) // ระยะห่างระหว่าง "สถานะ" และ "การเงิน" (ถ้าต้องการ)

                // InfoRow สำหรับ "การเงิน"
                // เนื่องจาก Arrangement.SpaceBetween จะพยายามดัน item ที่สองไปทางขวา
                InfoRow(
                    label = "การเงิน:",
                    value = billItem.financialAccount,
                    valueColor = financialAccountColor(billItem.financialAccount),
                    // ไม่จำเป็นต้องใส่ weight ที่นี่ ถ้าต้องการให้มันชิดขวา
                    // หรือถ้าต้องการให้ทั้งสองฝั่งแบ่งพื้นที่เท่าๆ กัน ก็ใส่ .weight(1f) ทั้งคู่
                )
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String, valueColor: Color = LocalContentColor.current) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(60.dp) // กำหนดความกว้างของ label
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = valueColor
        )
    }
    Spacer(modifier = Modifier.height(4.dp))
}

@Composable
private fun statusColor(status: String): Color {
    return when (status.lowercase()) {
        "ซื้อ" -> Color(0xFFFFA000) // Green
        "ขาย" -> Color(0xFF4CAF50) // Orange
        "จ่าย" -> Color.Red//(0xFF03A9F4) // Blue"
        "เงิน" -> Color(0xFF4CAF50) // Green"
        "ยกเลิก" -> MaterialTheme.colorScheme.error
        else -> LocalContentColor.current
    }
}


@Composable
private fun financialAccountColor(status: String): Color {
    return when (status.lowercase()) {
        "เงินสด" -> Color(0xFF4CAF50) // Green
        "โอน" -> Color(0xFFFFA000) // Orange

        "ยกเลิก" -> MaterialTheme.colorScheme.error
        else -> LocalContentColor.current
    }
}
@Composable
fun LoadingStateUi() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(modifier = Modifier.size(48.dp))
        Text("กำลังโหลดข้อมูล...", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 70.dp))
    }
}

@Composable
fun EmptyStateUi(message: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(message, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun ErrorStateUi(message: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "เกิดข้อผิดพลาด",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.error
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
        }
    }
}
// ใน ReportScreen.kt หรือไฟล์ ui/dialogs ใหม่

// ใน ReportScreen.kt หรือไฟล์ ui/dialogs ใหม่
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class) // <--- เพิ่ม ExperimentalFoundationApi
@Composable
fun PurchaseDetailDialog(
    billDisplayItem: BillDisplayItem,
    onDismissRequest: () -> Unit,
    onDeleteRequest: () -> Unit,
    onPrintRequest: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 32.dp) // ปรับ padding ให้เหมาะสม
            .fillMaxHeight(0.8f), // จำกัดความสูงของ Dialog ไม่ให้ล้นจอ

        icon = { Icon(Icons.Default.ReceiptLong, contentDescription = "Receipt Icon") },
        title = { Text("รายละเอียดบิล #${billDisplayItem.id}") },

        text = {
            // ใช้ LazyColumn เพื่อให้เลื่อนดูรายการสินค้าได้
            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                // 1. ส่วนแสดงข้อมูลสรุปของบิล (เหมือนเดิม)
                item {
                    Column(modifier = Modifier.padding(bottom = 12.dp)) {
                       // InfoRow(label = "วันที่:", value = billDisplayItem.formattedTime) // เอา comment ออก
                        InfoRow(label = "ยอดรวม:", value = billDisplayItem.formattedAmount, valueColor = MaterialTheme.colorScheme.primary)
                        InfoRow(label = "สถานะ:", value = billDisplayItem.status, valueColor = statusColor(billDisplayItem.status))
                        InfoRow(label = "การเงิน:", value = billDisplayItem.financialAccount, valueColor = financialAccountColor(billDisplayItem.financialAccount))
                    }
                }

                // 2. ส่วนแสดงหัวตารางรายการสินค้า (3 คอลัมน์)
                stickyHeader { // ทำให้หัวตารางลอยอยู่ด้านบนเมื่อเลื่อน
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.95f)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("รายการ", modifier = Modifier.weight(0.6f), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            Text("จำนวน", modifier = Modifier.weight(0.2f), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
                            Text("รวม", modifier = Modifier.weight(0.2f), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
                        }
                    }
                }

                // 3. ส่วนแสดงรายการสินค้าแต่ละรายการ
                if (billDisplayItem.itemsInBill.isEmpty()) {
                    item {
                        Box(modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                            Text("(ไม่พบรายการสินค้าในบิลนี้)", fontStyle = FontStyle.Italic)
                        }
                    }
                } else {
                    items(billDisplayItem.itemsInBill, key = { it.productId ?: it.productName }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // แสดงชื่อสินค้าและราคาต่อหน่วย
                            Column(modifier = Modifier.weight(0.6f)) {
                                Text(
                                    item.productName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "%,.1f".format(item.unitPrice),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            // แสดงจำนวน
                            Text(
                                item.quantity.formatQuantity(),
                                modifier = Modifier.weight(0.2f),
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.End
                            )
                            // แสดงราคารวมของรายการนั้นๆ
                            Text(
                                "%,.1f".format(item.lineTotal),
                                modifier = Modifier.weight(0.2f),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                textAlign = TextAlign.End
                            )
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        },

        // --- ส่วนของปุ่มต่างๆ ยังคงทำงานเหมือนเดิม ---
        dismissButton = {
            TextButton(onClick = onDeleteRequest) {
                Text("ลบบิล", color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            Row {
                TextButton(onClick = onDismissRequest) {
                    Text("ปิด")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        onPrintRequest()
                        onDismissRequest()
                    }
                ) {
                    Icon(
                        Icons.Default.Print,
                        contentDescription = "Print Icon",
                        modifier = Modifier.size(ButtonDefaults.IconSize)
                    )
                    Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                    Text("พิมพ์")
                }
            }
        }
    )
}




// Utility function สำหรับ Format Quantity (เหมือนเดิม)
private fun Double.formatQuantity(): String {
    return if (this % 1 == 0.0) {
        this.toInt().toString()
    } else {
        String.format(Locale.US, "%.2f", this) // ใช้ Locale.US เพื่อให้แน่ใจว่าใช้ . เป็นทศนิยม
    }
}

// --- Preview ---
