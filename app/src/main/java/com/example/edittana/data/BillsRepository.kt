package com.example.edittana.data

import android.util.Log
import kotlinx.coroutines.flow.Flow

interface BillsRepository {
    fun getBillsStream(): Flow<List<BillWithItems>>
    suspend fun deleteBill(billId: String)
    suspend fun updatePaymentMethod(billId: String, newMethod: String)
}

class OfflineBillsRepository(private val billDao: BillDao) : BillsRepository {
    override fun getBillsStream(): Flow<List<BillWithItems>> = billDao.getBillsWithItems()

    override suspend fun deleteBill(billId: String) {
        try {
            val id = billId.toInt()
            billDao.deleteBillItemsByBillId(id)
            billDao.deleteBillById(id)
        } catch (e: NumberFormatException) {
            Log.e("OfflineBillsRepository", "Could not delete bill, invalid ID: $billId")
        }
    }

    override suspend fun updatePaymentMethod(billId: String, newMethod: String) {
        try {
            val id = billId.toInt()
            billDao.updatePaymentMethod(id, newMethod)
        } catch (e: NumberFormatException) {
            Log.e("OfflineBillsRepository", "Could not update payment method, invalid ID: $billId")
        }
    }
}
