package com.example.edittana.summary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.edittana.bill.ParsedPurchaseItemDetail
import com.example.edittana.data.PurchaseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

// --- โครงสร้างข้อมูลสำหรับ State (คงไว้เหมือนเดิม) ---

data class DailySummaryValues(
    val salesTotal: Double = 0.0,
    val purchaseTotal: Double = 0.0,
    val expenseTotal: Double = 0.0,
    val cashInTotal: Double = 0.0,
)

data class DailySummary(
    val date: LocalDate,
    val summaryValues: DailySummaryValues,

)

data class DailySummaryUiState(
    val isLoading: Boolean = true,
    val summaries: List<DailySummary> = emptyList(),
    val errorMessage: String? = null
)

// --- ViewModel (เวอร์ชันแก้ไข Error "Cannot infer type") ---

class DailySummaryViewModel(private val purchaseRepository: PurchaseRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(DailySummaryUiState())
    val uiState = _uiState.asStateFlow()

    private val headerDateFormatter = DateTimeFormatter.ofPattern("d MMMM hhhh", Locale("th", "TH"))

    init {
        loadDailySummary()
    }

    private fun loadDailySummary() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val allItems: List<ParsedPurchaseItemDetail> = purchaseRepository.getEnrichedPurchaseItems()

                if (allItems.isEmpty()) {
                    _uiState.update { it.copy(isLoading = false, summaries = emptyList()) }
                    return@launch
                }

                val summariesByDate = allItems
                    // ระบุ Type ของ `it` ใน groupBy ให้ชัดเจน
                    .groupBy { item: ParsedPurchaseItemDetail ->
                        Instant.ofEpochMilli(item.timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
                    }
                    .map { (date, itemsOnDate) ->
                        // *** การแก้ไขที่สำคัญ: ระบุ Type ของ lambda parameter ***
                        val salesTotal = itemsOnDate.filter { item: ParsedPurchaseItemDetail -> item.transactionType == "ขาย" }.sumOf { it.lineTotal }
                        val purchaseTotal = itemsOnDate.filter { item: ParsedPurchaseItemDetail -> item.transactionType == "ซื้อ" }.sumOf { it.lineTotal }
                        val expenseTotal = itemsOnDate.filter { item: ParsedPurchaseItemDetail -> item.transactionType == "จ่าย" }.sumOf { it.lineTotal }
                        val cashInTotal = itemsOnDate.filter { item: ParsedPurchaseItemDetail -> item.transactionType == "เงิน" }.sumOf { it.lineTotal }

                        DailySummary(
                            date = date,
                            summaryValues = DailySummaryValues(salesTotal, purchaseTotal, expenseTotal, cashInTotal)
                        )
                    }
                    .sortedByDescending { it.date }

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        summaries = summariesByDate
                    )
                }

            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, errorMessage = e.message) }
            }
        }
    }
    /**
     * จัดรูปแบบวันที่สำหรับแสดงในส่วนหัวของการ์ด
     */
    fun formatDateForHeader(localDate: LocalDate): String {
        val dayOfWeek = localDate.dayOfWeek.getDisplayName(TextStyle.FULL, Locale("th", "TH"))
        val formattedDate = localDate.format(headerDateFormatter)
        return "$dayOfWeek $formattedDate"
    }

    /**
     * จัดรูปแบบตัวเลขเป็นสกุลเงิน (เช่น 1,250.50)
     */
    fun formatCurrency(value: Double): String {
        return try {
            val format = NumberFormat.getNumberInstance(Locale("th", "TH")).apply {
                maximumFractionDigits = 2
                minimumFractionDigits = 1
            }
            format.format(value)
        } catch (e: Exception) {
            value.toString()
        }
    }
}
