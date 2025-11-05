package com.tana.edittanaonline.bill

import androidx.compose.foundation.clickable // เพิ่ม import นี้
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
// import androidx.compose.material.icons.filled.DateRange // ไม่ได้ใช้แล้ว
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.text.DecimalFormat
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiaryScreen(
    onNavigateUp: () -> Unit,
    onDateSelected: (LocalDate) -> Unit,
    diaryViewModel: DiaryViewModel = viewModel(factory = DiaryViewModel.Factory)
) {
    val uiState by diaryViewModel.uiState.collectAsStateWithLifecycle()

    var showDatePicker by remember { mutableStateOf(false) }
    var selectedMonthForPicker by remember { mutableStateOf<YearMonth?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("วัน/เดือน") },
                navigationIcon = {
                    IconButton(onClick = onNavigateUp) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "กลับ")
                    }
                },
            )
        }
    ) { paddingValues ->
        if (showDatePicker && selectedMonthForPicker != null) {
            val month = selectedMonthForPicker!!
            val datePickerState = rememberDatePickerState(
                initialDisplayedMonthMillis = month.atDay(1)
                    .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
            )

            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showDatePicker = false
                            datePickerState.selectedDateMillis?.let { millis ->
                                val selectedDate = Instant.ofEpochMilli(millis)
                                    .atZone(ZoneId.systemDefault())
                                    .toLocalDate()
                                onDateSelected(selectedDate)
                            }
                        }
                    ) { Text("ตกลง") }
                },
                dismissButton = {
                    TextButton(onClick = { showDatePicker = false }) { Text("ยกเลิก") }
                }
            ) {
                DatePicker(
                    state = datePickerState
                    // **เอา dateValidator ออกเพื่อให้เลือกวันอื่นได้อย่างอิสระ**
                )
            }
        }

        Box(modifier = Modifier.padding(paddingValues)) {
            if (uiState.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                MonthList(
                    summariesByMonth = uiState.summariesByMonth,
                    formatMonthHeader = { yearMonth ->
                        diaryViewModel.formatMonthForHeader(yearMonth)
                    },
                    onCardClick = { month ->
                        selectedMonthForPicker = month
                        showDatePicker = true
                    }
                )
            }
        }
    }
}


@Composable
private fun MonthList(
    summariesByMonth: Map<YearMonth, MonthlySummary>,
    formatMonthHeader: (YearMonth) -> String,
    onCardClick: (YearMonth) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        summariesByMonth.forEach { (month, monthlySummary) ->
            item(key = month) {
                MonthlySummaryCard(
                    formattedMonthText = formatMonthHeader(month),
                    summary = monthlySummary,
                    onClick = { onCardClick(month) } // ส่ง `month` ไปยัง lambda
                )
            }
        }
    }
}

@Composable
private fun MonthlySummaryCard(
    formattedMonthText: String,
    summary: MonthlySummary,
    onClick: () -> Unit // รับ lambda `onClick`
) {
    val profitPercentage = if (abs(summary.totalPurchases) > 0) {
        val profit = summary.totalSales - abs(summary.totalPurchases)
        (profit / abs(summary.totalPurchases)) * 100
    } else {
        if (summary.totalSales > 0) 100.0 else 0.0
    }
    val format = DecimalFormat("#,##0.##")
    val ratioText = "[${DecimalFormat("#,##0.00").format(profitPercentage)}%]"
    val ans = format.format(summary.totalSales - abs(summary.totalPurchases))

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick), // ทำให้ Card คลิกได้
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formattedMonthText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = "[ซื้อ: ${summary.formattedPurchases}]",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(start = 8.dp)
            )
            Text(
                text = "[ขาย: ${summary.formattedSales}]",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF00897B),
                modifier = Modifier.padding(start = 8.dp)
            )
            Text(
                text = "[จ่าย: ${summary.formattedExpenses}]",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFFB8C00),
                modifier = Modifier.padding(start = 8.dp)
            )
            Text(
                text = "[ทั้งหมด: $ans]",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF113275),
                modifier = Modifier.padding(start = 8.dp)
            )
            Text(
                text = ratioText,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = if (profitPercentage >= 0) Color(0xFF00897B) else MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
    }
}
