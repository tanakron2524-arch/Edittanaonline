package com.example.edittana.bill

import android.annotation.SuppressLint
import android.content.Context
import android.util.Log
import com.example.edittana.MyApplication
import com.example.edittana.data.BillWithItems
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar
import kotlin.math.abs

object PrintingPresenter {
    @SuppressLint("NewApi")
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
                val calendar = Calendar.getInstance().apply {
                    timeInMillis = bill.timestamp
                }

                // 2. ดึงข้อมูล วัน, เดือน, ปี (ค.ศ.), ชั่วโมง, นาที
                val day = calendar.get(Calendar.DAY_OF_MONTH)
                val month = calendar.get(Calendar.MONTH) + 1 // เดือนจะเริ่มนับจาก 0 ดังนั้นต้องบวก 1
                val christianYear = calendar.get(Calendar.YEAR)
                val hour = calendar.get(Calendar.HOUR_OF_DAY)
                val minute = calendar.get(Calendar.MINUTE)

                // 3. แปลงปี ค.ศ. เป็น พ.ศ. (หัวใจสำคัญ)
                val buddhistYear = christianYear + 543

                // 4. ประกอบร่างข้อความวันที่ขึ้นมาใหม่ด้วยตัวเอง
                //    ใช้ String.format เพื่อให้เลขมี 0 นำหน้าเสมอ (เช่น 07, 09)
                val displayDateInBuddhistEra = String.format(
                    "%02d/%02d/%d %02d:%02d",
                    day, month, buddhistYear, hour, minute
                )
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
                    relatedParty = bill.note.toString(), // Not used here, can be enhanced later
                    paymentMethod = bill.payment,
                    transactionId = bill.id.toString(),
                    displayDate = displayDateInBuddhistEra

                    //SimpleDateFormat("dd/MM/YYYY HH:mm", Locale.getDefault()).format(Date(bill.timestamp))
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
