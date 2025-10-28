package com.example.edittana.bill

import android.content.Context
import android.util.Log
import com.example.edittana.MyApplication
import com.example.edittana.data.BillWithItems
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object PrintingPresenter {

    suspend fun printBill(context: Context, billId: Int) {
        withContext(Dispatchers.IO) {
            try {
                val billDao = (context.applicationContext as MyApplication).database.billDao()
                val billWithItems: BillWithItems? = billDao.getBillAndItemsById(billId)

                if (billWithItems == null) {
                    Log.e("PrintingPresenter", "Bill not found for printing: ID $billId")
                    return@withContext
                }

                // <<< ทำให้การเรียก BillGenerator สะอาดขึ้น >>>
                val billContent = BillGenerator.generateBillContent(
                    context = context,
                    billWithItems = billWithItems // ส่งข้อมูลไปทั้งก้อน
                )

                PrinterHelper.printReceipt(context, billContent)
                Log.i("PrintingPresenter", "Print command sent for bill ID: $billId")

            } catch (e: Exception) {
                Log.e("PrintingPresenter", "Failed to print bill ID: $billId", e)
            }
        }
    }
}
