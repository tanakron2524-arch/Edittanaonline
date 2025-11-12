package com.tana.edittanaonline.bill

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.tana.edittanaonline.data.BillWithItems
import com.tana.edittanaonline.data.BillsRepository
import com.tana.edittanaonline.data.FirebaseBillsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.DecimalFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.chrono.ThaiBuddhistChronology
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

class BillViewModel(private val billsRepository: BillsRepository, private val application: Application) : ViewModel() {

    private val thaiDateHeaderFormatter =
        DateTimeFormatter.ofPattern("E ,dd MMM yy", Locale.forLanguageTag("th"))
            .withChronology(ThaiBuddhistChronology.INSTANCE) // <--- เพิ่มบรรทัดนี้

    private val receiptDateTimeFormatter =
        DateTimeFormatter.ofPattern("dd/MM/yy HH:mm", Locale.forLanguageTag("th"))
            .withChronology(ThaiBuddhistChronology.INSTANCE) // <--- เพิ่มบรรทัดนี้

    private val timeFormatter=
        DateTimeFormatter.ofPattern("HH:mm", Locale.forLanguageTag("th"))
            .withZone(ZoneId.systemDefault())


    private val currencyFormatter = DecimalFormat("#,##0.#")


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
            val dailyBills = entry.value
            val dailyTotal = dailyBills.sumOf { it.amount }
            val totalBuy = dailyBills.filter { it.status == "ซื้อ" }.sumOf { it.amount }
            val totalSell = dailyBills.filter { it.status == "ขาย" }.sumOf { it.amount }
            val totalSpend = dailyBills.filter { it.status == "จ่าย" }.sumOf { it.amount }
            val totalCash = dailyBills.filter { it.payment == "สด" }.sumOf { it.amount }


            DailyBillSummary(
                items = dailyBills,
                dailyTotalAmount = dailyTotal,
                formattedDailyTotal = currencyFormatter.format(dailyTotal),
                totalBuy = totalBuy,
                totalSell = totalSell,
                totalSpend = totalSpend,
                totalCash = totalCash,
                formattedTotalBuy = currencyFormatter.format(totalBuy),
                formattedTotalSell = currencyFormatter.format(totalSell),
                formattedTotalSpend = currencyFormatter.format(totalSpend),
                formattedTotalCash = currencyFormatter.format(totalCash)
            )
        }

        return BillRedesignUiState(isLoading = false, billsByDate = billsByDateWithSummary)
    }

    private fun mapToBillDisplayItem(billWithItems: BillWithItems): BillDisplayItem {

        val bill = billWithItems.bill
        val instant = Instant.ofEpochMilli(bill.timestamp)
        val zonedDateTime = instant.atZone(ZoneId.systemDefault())
        val localDate = Instant.ofEpochMilli(bill.timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
        val dailyIndexTitle = if (bill.note!!.toIntOrNull() != null) "ลำดับที่ ${bill.note}" else ""

        return BillDisplayItem(
            id = bill.id,
            dailyIndexTitle = dailyIndexTitle,
            amount = bill.sumTotal,
            status = bill.status,
            payment = bill.payment,
            date = localDate,
            formattedAmount = currencyFormatter.format(abs(bill.sumTotal)),
            formattedFullDate = localDate.format(thaiDateHeaderFormatter),
            receiptFormattedDateTime = zonedDateTime.format(receiptDateTimeFormatter),
            itemsInBill = billWithItems.items.map {
                val itemInstant = Instant.ofEpochMilli(it.timestamp)
                BillItemDetail(
                    productId = it.itemId,
                    productName = it.name,
                    quantity = it.quantity,
                    unitPrice = it.price,
                    unilineTotal = it.lineTotal,
                    formattedTime = timeFormatter.format(itemInstant)
                    // --- เพิ่ม 3 บรรทัดนี้เข้าไป เพื่อส่งค่าให้ครบ ---
                              )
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


    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as Application)
                val firestore = FirebaseFirestore.getInstance().apply {
                    firestoreSettings = FirebaseFirestoreSettings.Builder()
                        .setPersistenceEnabled(true)
                        .build()
                }
                val billsRepository = FirebaseBillsRepository(firestore)
                BillViewModel(billsRepository, application)
            }
        }
    }
}

// --- UI State Data Classes ---

// --- UI State Data Classes ---

data class BillItemDetail(
    val productId: String, // <--- 1. เพิ่ม property นี้เข้าไป
    val productName: String,
    val quantity: Double,
    val unitPrice: Double,
    val unilineTotal: Double,
    val formattedTime: String

)




data class BillDisplayItem(
    val id: String,
    val dailyIndexTitle: String,//label
    val amount: Double,          //total
    val status: String,          //status
    val payment: String,          //สด/โอน
    val date: LocalDate,
    val formattedAmount: String,
    val formattedFullDate: String,
    val receiptFormattedDateTime: String,
    val itemsInBill: List<BillItemDetail>
)

data class DailyBillSummary(
    val items: List<BillDisplayItem>,
    val dailyTotalAmount: Double,
    val formattedDailyTotal: String,
    val totalBuy: Double,
    val totalSell: Double,
    val totalSpend: Double,
    val totalCash: Double,
    val formattedTotalBuy: String,
    val formattedTotalSell: String,
    val formattedTotalSpend: String,
    val formattedTotalCash: String
)


data class BillRedesignUiState(
    val isLoading: Boolean = true,
    val billsByDate: Map<LocalDate, DailyBillSummary> = emptyMap(), // <--- เพิ่ม comma ตรงนี้ครับ
    val billForPrinting: BillDisplayItem? = null,
    val triggerPrintSignal: Boolean = false
)
