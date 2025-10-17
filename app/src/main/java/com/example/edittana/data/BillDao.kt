package com.example.edittana.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

data class BillWithItems(
    @androidx.room.Embedded val bill: Bill,
    @androidx.room.Relation(
        parentColumn = "id",
        entityColumn = "billOwnerId"
    )
    val items: List<BillItem>
)

@Dao
interface BillDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBill(bill: Bill): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBillItems(items: List<BillItem>)

    @Transaction
    @Query("SELECT * FROM bill ORDER BY timestamp DESC")
    fun getBillsWithItems(): Flow<List<BillWithItems>>

    @Query("DELETE FROM bill WHERE id = :billId")
    suspend fun deleteBillById(billId: Int)

    @Query("DELETE FROM bill_item WHERE billOwnerId = :billId")
    suspend fun deleteBillItemsByBillId(billId: Int)

    @Transaction
    @Query("SELECT * FROM bill WHERE id = :billId")
    suspend fun getBillAndItemsById(billId: Int): BillWithItems?

    @Query("UPDATE bill SET payment = :newMethod WHERE id = :billId")
    suspend fun updatePaymentMethod(billId: Int, newMethod: String)

    // New function to get the max note value for a given day
    @Query("SELECT MAX(CAST(note AS INTEGER)) FROM bill WHERE timestamp >= :startOfDay AND timestamp < :endOfDay")
    suspend fun getMaxNoteForToday(startOfDay: Long, endOfDay: Long): Int?
}