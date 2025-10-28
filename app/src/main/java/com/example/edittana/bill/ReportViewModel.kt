package com.example.edittana.bill

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.edittana.MyApplication
import com.example.edittana.data.BillWithItems
import com.example.edittana.data.BillsRepository
import com.example.edittana.data.OfflineBillsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

class BillRedesignViewModel(private val billsRepository: BillsRepository, private val application: Application) : ViewModel() {

    private val thaiDateHeaderFormatter =
        DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy", Locale("th", "TH"))
    private val currencyFormatter = NumberFormat.getCurrencyInstance(Locale("th", "TH")).apply {
        maximumFractionDigits = 0
    }

    val uiState: StateFlow<BillRedesignUiState> =
        billsRepository.getBillsStream()
            .map { billsFromDb -> processBillsFromDatabase(billsFromDb) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = BillRedesignUiState(isLoading = true)
            )

    private fun processBillsFromDatabase(billsFromDb: List<BillWithItems>): BillRedesignUiState {
        if (billsFromDb.isEmpty()) {
            return BillRedesignUiState(isLoading = false)
        }

        val displayItems = billsFromDb.map { mapToBillDisplayItem(it) }

        val groupedByLocalDate = displayItems.groupBy { it.date }.toSortedMap(compareByDescending { it })

        val billsByDateWithSummary = groupedByLocalDate.mapValues { entry ->
            val dailyTotal = entry.value.sumOf { it.amount }
            DailyBillSummary(
                items = entry.value, // No need to re-sort or re-map, it's done in mapToBillDisplayItem
                dailyTotalAmount = dailyTotal,
                formattedDailyTotal = currencyFormatter.format(dailyTotal)
            )
        }

        return BillRedesignUiState(isLoading = false, billsByDate = billsByDateWithSummary)
    }

    private fun mapToBillDisplayItem(billWithItems: BillWithItems): BillDisplayItem {
        val bill = billWithItems.bill
        val localDate = Instant.ofEpochMilli(bill.timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
        val dailyIndexTitle = if (bill.note!!.toIntOrNull() != null) "ลำดับที่ ${bill.note}" else ""

        return BillDisplayItem(
            id = bill.id.toString(),
            dailyIndexTitle = dailyIndexTitle,
            amount = bill.sumTotal,
            formattedAmount = currencyFormatter.format(abs(bill.sumTotal)),
            status = bill.status,
            financialAccount = bill.payment,
            date = localDate,
            formattedFullDate = localDate.format(thaiDateHeaderFormatter),
            itemsInBill = billWithItems.items.map { 
                BillItemDetail(productName = it.name, quantity = it.quantity, unitPrice = it.price)
            }
        )
    }



    fun formatDateForHeader(localDate: LocalDate): String {
        return localDate.format(thaiDateHeaderFormatter)
    }

    fun deleteBillById(billId: String) {
        viewModelScope.launch {
            billsRepository.deleteBill(billId)
        }
    }

    fun updatePaymentMethod(billId: String, newMethod: String) {
        viewModelScope.launch {
            billsRepository.updatePaymentMethod(billId, newMethod)
        }
    }

    fun printReceipt(bill: BillDisplayItem) {
        viewModelScope.launch {
            bill.id.toIntOrNull()?.let {
                PrintingPresenter.printBill(application, it)
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MyApplication)
                val billsRepository = OfflineBillsRepository(application.database.billDao())
                BillRedesignViewModel(billsRepository, application)
            }
        }
    }
}

// --- UI State Data Classes ---

data class BillItemDetail(
    val productName: String,
    val quantity: Double,
    val unitPrice: Double
)


data class BillDisplayItem(
    val id: String,
    val dailyIndexTitle: String,
    val amount: Double,
    val formattedAmount: String,
    val status: String,
    val financialAccount: String,
    val date: LocalDate,
    val formattedFullDate: String,
    val itemsInBill: List<BillItemDetail>
)

data class DailyBillSummary(
    val items: List<BillDisplayItem>,
    val dailyTotalAmount: Double,
    val formattedDailyTotal: String
)

data class BillRedesignUiState(
    val isLoading: Boolean = true,
    val billsByDate: Map<LocalDate, DailyBillSummary> = emptyMap()
)
