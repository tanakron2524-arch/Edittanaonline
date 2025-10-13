package com.example.edittana.summary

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailySummaryScreen(
    // ViewModel สำหรับจัดการข้อมูล
    viewModel: DailySummaryViewModel = viewModel(),
    // Action สำหรับการนำทาง เช่น กดปุ่มย้อนกลับ
    onNavigateUp: () -> Unit,
    // Action เมื่อผู้ใช้กดที่การ์ดของวันใดวันหนึ่ง
    onDateClick: (LocalDate) -> Unit
) {
    // ดึง State ปัจจุบันจาก ViewModel
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("สรุปยอดรายวัน") },
                navigationIcon = {
                    IconButton(onClick = onNavigateUp) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "ย้อนกลับ"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
        ) {
            when {
                // 1. สถานะกำลังโหลด
                uiState.isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                // 2. สถานะมีข้อผิดพลาด
                uiState.errorMessage != null -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = uiState.errorMessage!!,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                // 3. สถานะข้อมูลว่างเปล่า
                uiState.summaries.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("ยังไม่มีข้อมูลบันทึก")
                    }
                }
                // 4. สถานะแสดงข้อมูลปกติ
                else -> {
                    DailySummaryList(
                        summaries = uiState.summaries,
                        viewModel = viewModel,
                        onDateClick = onDateClick
                    )
                }
            }
        }
    }
}

@Composable
private fun DailySummaryList(
    summaries: List<DailySummary>,
    viewModel: DailySummaryViewModel,
    onDateClick: (LocalDate) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(
            items = summaries,
            key = { it.date } // ใช้ 'date' เป็น key ที่ไม่ซ้ำกันสำหรับแต่ละ item
        ) { summary ->
            DailySummaryCard(
                formattedDate = viewModel.formatDateForHeader(summary.date),
                summaryValues = summary.summaryValues,

                formatCurrency = viewModel::formatCurrency,
                onClick = { onDateClick(summary.date) }
            )
        }
    }
}

@Composable
private fun DailySummaryCard(
    formattedDate: String,
    summaryValues: DailySummaryValues,

    formatCurrency: (Double) -> String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // --- ส่วนหัว: วันที่ และ จำนวนบิล ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )

            }

            Spacer(modifier = Modifier.padding(vertical = 8.dp))

            // --- ส่วนเนื้อหา: 4 รายการ ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryItem(
                    label = "ขาย",
                    value = summaryValues.salesTotal,
                    color = Color(0xFF2E7D32),
                    formatCurrency = formatCurrency,
                    modifier = Modifier.weight(1f)
                )
                SummaryItem(
                    label = "ซื้อ",
                    value = summaryValues.purchaseTotal,
                    color = Color(0xFFC62828),
                    formatCurrency = formatCurrency,
                    modifier = Modifier.weight(1f)
                )
                SummaryItem(
                    label = "เงิน",
                    value = summaryValues.cashInTotal,
                    color = Color(0xFF0277BD),
                    formatCurrency = formatCurrency,
                    modifier = Modifier.weight(1f)
                )
                SummaryItem(
                    label = "จ่าย",
                    value = summaryValues.expenseTotal,
                    color = Color(0xFFD66D00),
                    formatCurrency = formatCurrency,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SummaryItem(
    label: String,
    value: Double,
    color: Color,
    formatCurrency: (Double) -> String,
    modifier: Modifier = Modifier
) {
    // ไม่แสดงผลถ้าค่าเป็น 0 เพื่อความสะอาดตา
    if (value == 0.0) {
        Spacer(modifier = modifier) // ใช้ Spacer เพื่อรักษา layout แต่ไม่แสดงเนื้อหา
        return
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = LocalContentColor.current.copy(alpha = 0.8f)
        )
        Text(
            text = formatCurrency(value),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
