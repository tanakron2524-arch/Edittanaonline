package com.example.edittana.bill

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.edittana.MyApplication
import com.example.edittana.data.BillItem
import com.example.edittana.data.BillsRepository
import com.example.edittana.data.OfflineBillsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.text.DecimalFormat
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

// --- UI State Data Classes for Diary Screen ---

data class TransactionDetail(
    val time: String,
    val quantity: Double,
    val formattedQuantity: String,
    val value: Double,
    val formattedValue: String
)

data class SummarizedItem(
    val productId: String,
    val productName: String,
    val totalQuantity: Double,
    val formattedTotalQuantity: String,
    val totalValue: Double,
    val formattedTotalValue: String,
    val transactions: List<TransactionDetail>
)

data class DailySummary(
    val date: LocalDate,
    val formattedDate: String,
    val totalSales: Double,
    val formattedSales: String,
    val totalPurchases: Double,
    val formattedPurchases: String,
    val totalExpenses: Double,
    val formattedExpenses: String,
    val totalMoney: Double, // Added for "เงิน"
    val formattedMoney: String,
    val netCashFlow: Double,
    val formattedNetCashFlow: String,
    val dayCashFlow: Double,
    val formattedDayCashFlow: String,
    val salesItems: List<SummarizedItem>,
    val purchaseItems: List<SummarizedItem>,
    val expenseItems: List<SummarizedItem>,
    val moneyItems: List<SummarizedItem> // Added for "เงิน" details
)

data class MonthlySummary(
    val dailySummaries: List<DailySummary>,
    val monthlyNetFlow: Double, 
    val formattedMonthlyNetFlow: String
)

data class DiaryUiState(
    val isLoading: Boolean = true,
    val summariesByMonth: Map<YearMonth, MonthlySummary> = emptyMap()
)

class DiaryViewModel(private val billsRepository: BillsRepository) : ViewModel() {

    private val dayFormatter = DateTimeFormatter.ofPattern("EEEE, dd", Locale("th", "TH"))
    private val monthFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale("th", "TH"))
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale("th", "TH"))
    private val currencyFormatter = NumberFormat.getCurrencyInstance(Locale("th", "TH")).apply {
        maximumFractionDigits = 0
    }
    private val quantityFormatter = DecimalFormat("#,##0.##")

    val uiState: StateFlow<DiaryUiState> =
        billsRepository.getBillsStream()
            .map { bills -> processBillsForDiary(bills) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = DiaryUiState(isLoading = true)
            )

    private fun processBillsForDiary(bills: List<com.example.edittana.data.BillWithItems>): DiaryUiState {
        if (bills.isEmpty()) {
            return DiaryUiState(isLoading = false)
        }

        val billsByMonth = bills.groupBy { YearMonth.from(Instant.ofEpochMilli(it.bill.timestamp).atZone(ZoneId.systemDefault()).toLocalDate()) }

        val summariesByMonth = billsByMonth.mapValues { (_, billsInMonth) ->
            val monthlyOperationalNet = billsInMonth
                .filter { it.bill.status != "เงิน" }
                .sumOf { it.bill.sumTotal }

            val dailySummaries = billsInMonth
                .groupBy { Instant.ofEpochMilli(it.bill.timestamp).atZone(ZoneId.systemDefault()).toLocalDate() }
                .map { (date, billsOnDate) ->
                    val sales = billsOnDate.filter { it.bill.status == "ขาย" }
                    val purchases = billsOnDate.filter { it.bill.status == "ซื้อ" }
                    val expenses = billsOnDate.filter { it.bill.status == "จ่าย" }
                    val money = billsOnDate.filter { it.bill.status == "เงิน" }

                    val totalSales = sales.sumOf { it.bill.sumTotal }
                    val totalPurchases = purchases.sumOf { it.bill.sumTotal }
                    val totalExpenses = expenses.sumOf { it.bill.sumTotal }
                    val totalMoney = money.sumOf { it.bill.sumTotal }
                    val netCashFlow = totalSales + totalPurchases + totalExpenses + totalMoney
                    
                    val dayCashFlow = billsOnDate.filter { it.bill.payment == "สด" }.sumOf { it.bill.sumTotal }

                    DailySummary(
                        date = date,
                        formattedDate = date.format(dayFormatter),
                        totalSales = totalSales,
                        formattedSales = currencyFormatter.format(totalSales),
                        totalPurchases = totalPurchases,
                        formattedPurchases = currencyFormatter.format(abs(totalPurchases)),
                        totalExpenses = totalExpenses,
                        formattedExpenses = currencyFormatter.format(abs(totalExpenses)),
                        totalMoney = totalMoney,
                        formattedMoney = currencyFormatter.format(totalMoney),
                        netCashFlow = netCashFlow,
                        formattedNetCashFlow = currencyFormatter.format(netCashFlow),
                        dayCashFlow = dayCashFlow,
                        formattedDayCashFlow = currencyFormatter.format(dayCashFlow),
                        salesItems = summarizeItems(sales.flatMap { it.items }),
                        purchaseItems = summarizeItems(purchases.flatMap { it.items }),
                        expenseItems = summarizeItems(expenses.flatMap { it.items }),
                        moneyItems = summarizeItems(money.flatMap { it.items })
                    )
                }

            MonthlySummary(
                dailySummaries = dailySummaries.sortedByDescending { it.date },
                monthlyNetFlow = monthlyOperationalNet,
                formattedMonthlyNetFlow = currencyFormatter.format(monthlyOperationalNet)
            )
        }.toSortedMap(compareByDescending { it })

        return DiaryUiState(isLoading = false, summariesByMonth = summariesByMonth)
    }

    private fun summarizeItems(items: List<BillItem>): List<SummarizedItem> {
        if (items.isEmpty()) return emptyList()

        class MutableSummary(
            val productId: String,
            val productName: String,
            var totalQuantity: Double = 0.0,
            var totalValue: Double = 0.0,
            val transactions: MutableList<TransactionDetail> = mutableListOf()
        )

        val summaryMap = mutableMapOf<String, MutableSummary>()

        for (item in items) {
            item.productId?.let { productId ->
                val summary = summaryMap.getOrPut(productId) {
                    MutableSummary(productId = productId, productName = item.name)
                }
                summary.totalQuantity += item.quantity
                summary.totalValue += abs(item.lineTotal)
                summary.transactions.add(
                    TransactionDetail(
                        time = Instant.ofEpochMilli(item.timestamp).atZone(ZoneId.systemDefault()).format(timeFormatter),
                        quantity = item.quantity,
                        formattedQuantity = quantityFormatter.format(item.quantity),
                        value = abs(item.lineTotal),
                        formattedValue = currencyFormatter.format(abs(item.lineTotal))
                    )
                )
            }
        }

        return summaryMap.values.map {
            SummarizedItem(
                productId = it.productId,
                productName = it.productName,
                totalQuantity = it.totalQuantity,
                formattedTotalQuantity = quantityFormatter.format(it.totalQuantity),
                totalValue = it.totalValue,
                formattedTotalValue = currencyFormatter.format(it.totalValue),
                transactions = it.transactions.sortedBy { tx -> tx.time } 
            )
        }.sortedByDescending { it.totalValue }
    }

    fun formatMonthForHeader(yearMonth: YearMonth): String {
        return yearMonth.format(monthFormatter)
    }
    fun generateDailyReport(dailySummary: DailySummary): String {
        val reportBuilder = StringBuilder()

        // --- ส่วนหัวของรายงาน ---
        reportBuilder.appendLine("รายงานสรุป ประจำวันที่ ${dailySummary.formattedDate}")
        reportBuilder.appendLine("--------------------------------------------------")

        // --- สรุปภาพรวมทางการเงิน เหมือนใน Card ---
        reportBuilder.appendLine("ยอดขาย: ${dailySummary.formattedSales}")
        reportBuilder.appendLine("ยอดซื้อ: ${dailySummary.formattedPurchases}")
        reportBuilder.appendLine("ยอดจ่าย: ${dailySummary.formattedExpenses}")
        reportBuilder.appendLine("เงิน (เข้า/ออก): ${dailySummary.formattedMoney}")
        reportBuilder.appendLine("กระแสเงินสด (เงินสด): ${dailySummary.formattedDayCashFlow}")
        reportBuilder.appendLine("--------------------------------------------------\n")

        // ฟังก์ชันช่วยในการสร้างส่วนของรายละเอียดแต่ละประเภท
        fun appendCategorySection(title: String, items: List<SummarizedItem>, showQuantity: Boolean) {
            if (items.isNotEmpty()) {
                reportBuilder.appendLine("--- $title ---")
                items.forEach { item ->
                    // ประกอบร่างข้อความแสดงรายการ
                    val itemText = if (showQuantity) {
                        "${item.productName} (${item.formattedTotalQuantity} หน่วย)"
                    } else {
                        item.productName
                    }
                    // จัดคอลัมน์ให้ 'ชื่อรายการ' ชิดซ้าย และ 'ยอดเงิน' ชิดขวา
                    reportBuilder.appendLine(
                        String.format("%-35s %15s", itemText, item.formattedTotalValue)
                    )
                }
                reportBuilder.appendLine() // เพิ่มบรรทัดว่างหลังจบแต่ละประเภท
            }
        }

        // --- แสดงรายละเอียดทั้งหมด เรียงตามประเภท ---
        appendCategorySection("ขาย", dailySummary.salesItems, showQuantity = true)
        appendCategorySection("ซื้อ", dailySummary.purchaseItems, showQuantity = true)
        appendCategorySection("จ่าย", dailySummary.expenseItems, showQuantity = false)
        appendCategorySection("เงิน", dailySummary.moneyItems, showQuantity = false)


        // --- ส่วนท้าย ---
        reportBuilder.appendLine("--------------------------------------------------")
        reportBuilder.appendLine("สิ้นสุดรายงาน")

        return reportBuilder.toString()
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MyApplication)
                val billsRepository = OfflineBillsRepository(application.database.billDao())
                DiaryViewModel(billsRepository)
            }
        }
    }
}
