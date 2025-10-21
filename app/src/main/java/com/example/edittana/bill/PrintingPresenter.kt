package com.example.edittana.bill

import android.content.Context
import android.util.Log
import com.example.edittana.MyApplication
import com.example.edittana.data.BillWithItems
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object PrintingPresenter {

    suspend fun printBill(context: Context, billId: Int) {
        withContext(Dispatchers.IO) {
            try {
                val billDao = (context.applicationContext as MyApplication).database.billDao()
                val billWithItems: BillWithItems? = billDao.getBillAndItemsById(billId)

                if (billWithItems == null) {
                    Log.e("PrintingPresenter", "Bill not found for printing: ID $billId")
                    // Optionally, show a toast or update UI from the main thread
                    return@withContext
                }

                val bill = billWithItems.bill
                val items = billWithItems.items

                val billContent = BillGenerator.generateBillContent(
                    context = context,
                    items = items.map {
                        BillGenerator.ItemDetail(
                            itemName = it.name,
                            quantity = it.quantity,
                            unitPrice = it.price,
                            lineTotal = it.lineTotal
                        )
                    },
                    totalAmount = abs(bill.sumTotal).toString(),
                    transactionType = bill.status,
                    relatedParty = "", // Not used here, can be enhanced later
                    paymentMethod = bill.payment,
                    transactionId = bill.id.toString(),
                    displayDate = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(bill.timestamp))
                )

                // PrinterHelper manages its own thread switching for network operations
                PrinterHelper.printReceipt(context, billContent)
                Log.i("PrintingPresenter", "Print command sent for bill ID: $billId")

            } catch (e: Exception) {
                Log.e("PrintingPresenter", "Failed to print bill ID: $billId", e)
                // Optionally, handle the error (e.g., show a toast)
            }
        }
    }
}
