package com.example.edittana.bill

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.LocalDate
import java.time.YearMonth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiaryScreen(
    onNavigateUp: () -> Unit,
    diaryViewModel: DiaryViewModel = viewModel(factory = DiaryViewModel.Factory)
) {
    val uiState by diaryViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current // ดึง Context มาใช้งาน

    // ฟังก์ชันสำหรับจัดการการพิมพ์/แชร์
    val handlePrint = { summary: DailySummary ->
        val reportContent = diaryViewModel.generateDailyReport(summary)
        val reportSubject = "รายงานสรุป-${summary.formattedDate.replace(", ", "-")}"
        val sendIntent: Intent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_SUBJECT, reportSubject)
            putExtra(Intent.EXTRA_TEXT, reportContent)
            type = "text/plain"
        }
        val shareIntent = Intent.createChooser(sendIntent, "พิมพ์หรือแชร์รายงาน")
        context.startActivity(shareIntent)
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("สรุปไดอารี่") },
                navigationIcon = {
                    IconButton(onClick = onNavigateUp) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "กลับ")
                    }
                }
            )
        }
    ) { paddingValues ->
        Box(modifier = Modifier
            .padding(paddingValues)
            .fillMaxSize()) {
            when {
                uiState.isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                uiState.summariesByMonth.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("ไม่มีข้อมูลสรุป")
                    }
                }

                else -> {
                    DiaryList(
                        summariesByMonth = uiState.summariesByMonth,
                        formatMonthHeader = { yearMonth ->
                            diaryViewModel.formatMonthForHeader(
                                yearMonth
                            )
                        },
                        onPrintClick = { date -> // เพิ่มพารามิเตอร์ onPrintClick
                            // ค้นหา summary ที่ตรงกับ date ที่ถูกคลิก
                            val summaryToPrint = uiState.summariesByMonth.values
                                .flatMap { it.dailySummaries }
                                .find { it.date.toString() == date }
                            summaryToPrint?.let { handlePrint(it) }
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DiaryList(
    summariesByMonth: Map<YearMonth, MonthlySummary>,
    formatMonthHeader: (YearMonth) -> String,
    onPrintClick: (String) -> Unit // เพิ่มพารามิเตอร์นี้
) {
    val expandedMonths = remember { mutableStateMapOf<YearMonth, Boolean>().apply {
        summariesByMonth.keys.forEach { this[it] = true }
    } }
    val expandedDays = remember { mutableStateMapOf<LocalDate, Boolean>() } // Default to collapsed

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        summariesByMonth.forEach { (month, monthlySummary) ->
            val isMonthExpanded = expandedMonths[month] ?: true
            stickyHeader {
                MonthHeader(
                    formattedMonthText = formatMonthHeader(month),
                    formattedMonthTotalText = monthlySummary.formattedMonthlyNetFlow, // Corrected property name
                    isExpanded = isMonthExpanded,
                    onToggle = { expandedMonths[month] = !isMonthExpanded }
                )
            }
            if (isMonthExpanded) {
                items(monthlySummary.dailySummaries, key = { it.date }) { summary ->
                    val isDayExpanded = expandedDays[summary.date] ?: false
                    DailySummaryCard(
                        summary = summary,
                        isExpanded = isDayExpanded,
                        onToggle = { expandedDays[summary.date] = !isDayExpanded },
                        onPrintClick = { onPrintClick(summary.date.toString()) } // ส่ง lambda พร้อม date
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthHeader(
    formattedMonthText: String,
    formattedMonthTotalText: String,
    isExpanded: Boolean,
    onToggle: () -> Unit
) {
    val rotationAngle by animateFloatAsState(targetValue = if (isExpanded) 180f else 0f, label = "")
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle),
        color = MaterialTheme.colorScheme.primaryContainer,
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = formattedMonthText, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.weight(1f))
            Text(text = formattedMonthTotalText, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Icon(imageVector = Icons.Default.KeyboardArrowDown, contentDescription = "Expand", modifier = Modifier
                .rotate(rotationAngle)
                .padding(start = 8.dp))
        }
    }
}

@Composable
private fun DailySummaryCard(summary: DailySummary, isExpanded: Boolean, onToggle: () -> Unit,onPrintClick: () -> Unit ) {
    var expandedCategory by remember { mutableStateOf<String?>(null) }

    if (!isExpanded) {
        expandedCategory = null
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {

                Text(text = summary.formattedDate, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(onClick = onPrintClick) {
                    Icon(
                        imageVector = Icons.Default.Print,
                        contentDescription = "พิมพ์รายงาน",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text ="เงินสด: ${summary.formattedDayCashFlow}", // Changed to show daily cash flow
                    style = MaterialTheme.typography.bodyMedium, // Corrected font size
                    fontWeight = FontWeight.Bold, 
                    color = if(summary.dayCashFlow >= 0) Color.Blue else Color.Magenta
                )

            }

            AnimatedVisibility(visible = isExpanded) {
                Column(modifier = Modifier.padding(top = 8.dp)) {
                    if (summary.salesItems.isNotEmpty()) {
                        ExpandableCategoryRow(
                            title = "ขาย",
                            formattedTotal = summary.formattedSales,
                            color = Color(0xFF00897B),
                            isExpanded = expandedCategory == "ขาย",
                            onToggle = { expandedCategory = if (expandedCategory == "ขาย") null else "ขาย" },
                            items = summary.salesItems
                        )
                    }
                    if (summary.purchaseItems.isNotEmpty()) {
                        ExpandableCategoryRow(
                            title = "ซื้อ",
                            formattedTotal = summary.formattedPurchases,
                            color = Color(0xFFE53935),
                            isExpanded = expandedCategory == "ซื้อ",
                            onToggle = { expandedCategory = if (expandedCategory == "ซื้อ") null else "ซื้อ" },
                            items = summary.purchaseItems
                        )
                    }
                    if (summary.expenseItems.isNotEmpty()) {
                        ExpandableCategoryRow(
                            title = "จ่าย",
                            formattedTotal = summary.formattedExpenses,
                            color = Color(0xFFFB8C00),
                            isExpanded = expandedCategory == "จ่าย",
                            onToggle = { expandedCategory = if (expandedCategory == "จ่าย") null else "จ่าย" },
                            items = summary.expenseItems
                        )
                    }
                    if (summary.moneyItems.isNotEmpty()) {
                        ExpandableCategoryRow(
                            title = "เงิน",
                            formattedTotal = summary.formattedMoney,
                            color = Color.Blue,
                            isExpanded = expandedCategory == "เงิน",
                            onToggle = { expandedCategory = if (expandedCategory == "เงิน") null else "เงิน" },
                            items = summary.moneyItems

                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpandableCategoryRow(
    title: String,
    formattedTotal: String,
    color: Color,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    items: List<SummarizedItem>
) {
    val rotationAngle by animateFloatAsState(targetValue = if (isExpanded) 180f else 0f, label = "")
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = Icons.Default.KeyboardArrowDown, contentDescription = "Expand Category", modifier = Modifier.rotate(rotationAngle), tint = color)
            Text(text = title, modifier = Modifier.padding(start = 8.dp), color = color, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium) // Adjusted font size
            Spacer(modifier = Modifier.weight(1f))
            Text(text = formattedTotal, color = color, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium) // Adjusted font size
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
        ItemDetailHeader()
        Divider(modifier = Modifier.padding(vertical = 4.dp))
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
            .padding(start = 24.dp), // Match padding of item rows
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "รายการ",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "จำนวน",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(80.dp),
            textAlign = TextAlign.End
        )
        
        Text(
            text = "ยอดเงิน",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(90.dp),
            textAlign = TextAlign.End
        )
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
            Text(
                text = item.formattedTotalQuantity,
                modifier = Modifier.width(80.dp),
                textAlign = TextAlign.End,
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = item.formattedTotalValue,
                modifier = Modifier.width(90.dp),
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.End,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        AnimatedVisibility(visible = isExpanded) {
            Column(modifier = Modifier.padding(start = 32.dp, top = 4.dp, bottom = 4.dp)) {
                item.transactions.forEach { trx ->
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "เวลา: ${trx.time}", 
                            modifier = Modifier.weight(1f), 
                            style = MaterialTheme.typography.bodySmall, 
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = trx.formattedQuantity,
                            modifier = Modifier.width(80.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.End
                        )
                        Text(
                            text = trx.formattedValue,
                            modifier = Modifier.width(90.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.End
                        )
                    }
                }
            }
        }
    }
}
