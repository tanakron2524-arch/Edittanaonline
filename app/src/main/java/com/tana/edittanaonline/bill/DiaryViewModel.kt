package com.tana.edittanaonline.bill

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.tana.edittanaonline.data.BillItem
import com.tana.edittanaonline.data.BillWithItems
import com.tana.edittanaonline.data.BillsRepository
import com.tana.edittanaonline.data.FirebaseBillsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.text.DecimalFormat
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.chrono.ThaiBuddhistChronology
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
    val yearMonth: YearMonth,
    val totalSales: Double,
    val formattedSales: String,
    val totalPurchases: Double,
    val formattedPurchases: String,
    val totalExpenses: Double,
    val formattedExpenses: String,
    val monthlyNetFlow: Double,
    val formattedMonthlyNetFlow: String
)

data class DiaryUiState(
    val isLoading: Boolean = true,
    val selectedDateForDetail: LocalDate? = null,
    val summariesByMonth: Map<YearMonth, MonthlySummary> = emptyMap(),
    val dailyBillsReport: List<DailySummary> = emptyList()
)

class DiaryViewModel(private val billsRepository: BillsRepository, private val application: Application) : ViewModel() {




    private val dayFormatter =
        DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy", Locale.forLanguageTag("th"))

    private val monthFormatter =
        DateTimeFormatter.ofPattern("MMMM yyyy", Locale.forLanguageTag("th"))

    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm",Locale.forLanguageTag("th"))
    private val currencyFormatter = NumberFormat.getNumberInstance(Locale.forLanguageTag("th")).apply {
        maximumFractionDigits = 0
    }
    private val selectedDateFlow = MutableStateFlow<LocalDate?>(null)
    private val quantityFormatter = DecimalFormat("#,###.#")

    val uiState: StateFlow<DiaryUiState> =
        billsRepository.getBillsStream().combine(selectedDateFlow) { bills, selectedDate ->
            val filteredBills = if (selectedDate == null) {
                bills
            } else {
                bills.filter {
                    Instant.ofEpochMilli(it.bill.timestamp).atZone(ZoneId.systemDefault()).toLocalDate() == selectedDate
                }
            }
            processBillsForDiary(filteredBills)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = DiaryUiState(isLoading = true)
        )

    fun filterByDate(date: LocalDate?) {
        selectedDateFlow.value = date
    }

    private fun processBillsForDiary(bills: List<BillWithItems>): DiaryUiState {
        if (bills.isEmpty()) {
            return DiaryUiState(isLoading = false)
        }

        val billsByMonth = bills.groupBy { YearMonth.from(Instant.ofEpochMilli(it.bill.timestamp).atZone(ZoneId.systemDefault()).toLocalDate()) }

        val summariesByMonth = billsByMonth.mapValues { (month, billsInMonth) ->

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

            val totalMonthlySales = dailySummaries.sumOf { it.totalSales }
            val totalMonthlyPurchases = dailySummaries.sumOf { it.totalPurchases }
            val totalMonthlyExpenses = dailySummaries.sumOf { it.totalExpenses }
            val totalMonthlyNetFlow = dailySummaries.sumOf { it.dayCashFlow }

            MonthlySummary(
                yearMonth = month,
                dailySummaries = dailySummaries.sortedByDescending { it.date },
                totalSales = totalMonthlySales,
                formattedSales = currencyFormatter.format(totalMonthlySales),
                totalPurchases = totalMonthlyPurchases,
                formattedPurchases = currencyFormatter.format(abs(totalMonthlyPurchases)),
                totalExpenses = totalMonthlyExpenses,
                formattedExpenses = currencyFormatter.format(abs(totalMonthlyExpenses)),
                monthlyNetFlow = totalMonthlyNetFlow,
                formattedMonthlyNetFlow = currencyFormatter.format(totalMonthlyNetFlow)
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

    fun getLatestDailySummary(): DailySummary? {
        val allSummaries = uiState.value.summariesByMonth
        return allSummaries.values.firstOrNull()?.dailySummaries?.firstOrNull()
    }

    fun printDailySummary(summary: DailySummary?) {    if (summary == null) {
        // อาจจะแสดงข้อความว่าไม่มีข้อมูลให้พิมพ์
        return
    }

        // TODO: สร้างตรรกะสำหรับการพิมพ์ที่นี่
        // 1. จัดรูปแบบข้อมูล `summary` ให้เป็นข้อความสำหรับเครื่องพิมพ์
        // 2. เรียกใช้ Service หรือ Class ที่จัดการเกี่ยวกับการพิมพ์ของคุณ
        //    (เช่น PrinterService.print(formattedText))

        println("กำลังเริ่มพิมพ์รายงานสำหรับวันที่: ${summary.formattedDate}")
        // โค้ดสำหรับพิมพ์จริงจะอยู่ที่นี่
    }
    @Suppress("DEPRECATION")
    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val firestore = FirebaseFirestore.getInstance().apply {
                    firestoreSettings = FirebaseFirestoreSettings.Builder()
                        .setPersistenceEnabled(true)
                        .build()
                }
                DiaryViewModel(
                    billsRepository = FirebaseBillsRepository(firestore),
                    application = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as Application
                )
            }
        }
    }
}