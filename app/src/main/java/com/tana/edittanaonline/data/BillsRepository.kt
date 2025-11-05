package com.tana.edittanaonline.data

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ktx.snapshots
import com.google.firebase.firestore.ktx.toObject
import com.google.firebase.firestore.ktx.toObjects
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

data class BillWithItems(
    val bill: Bill,
    val items: List<BillItem>
)

interface BillsRepository {
    fun getBillsStream(): Flow<List<BillWithItems>>
    suspend fun getBill(billId: String): BillWithItems?
    suspend fun insertBill(bill: Bill, items: List<BillItem>): String // Return the new bill's ID
    suspend fun deleteBill(billId: String)
    suspend fun updatePaymentMethod(billId: String, newMethod: String)
    suspend fun getMaxNoteForToday(startOfDay: Long, endOfDay: Long): Int?
}

class FirebaseBillsRepository(private val firestore: FirebaseFirestore) : BillsRepository {

    override fun getBillsStream(): Flow<List<BillWithItems>> =
        firestore.collection("bills").orderBy("timestamp", Query.Direction.DESCENDING)
            .snapshots()
            .map { it.toObjects<Bill>() }
            .flatMapLatest { bills ->
                if (bills.isEmpty()) {
                    return@flatMapLatest flowOf(emptyList())
                }
                val flows = bills.map { bill ->
                    firestore.collection("bills").document(bill.id)
                        .collection("items")
                        .snapshots()
                        .map { itemsSnapshot ->
                            BillWithItems(bill, itemsSnapshot.toObjects())
                        }
                }
                combine(flows) { it.toList() }
            }

    override suspend fun getBill(billId: String): BillWithItems? {
        val billDoc = firestore.collection("bills").document(billId).get().await()
        val bill = billDoc.toObject<Bill>()
        return if (bill != null) {
            val itemsSnapshot = firestore.collection("bills").document(billId)
                .collection("items").get().await()
            val items = itemsSnapshot.toObjects<BillItem>()
            BillWithItems(bill, items)
        } else {
            null
        }
    }

    override suspend fun insertBill(bill: Bill, items: List<BillItem>): String {
        val billCollection = firestore.collection("bills")
        val billDoc = if (bill.id.isBlank()) billCollection.document() else billCollection.document(bill.id)

        firestore.runBatch { batch ->
            batch.set(billDoc, bill.copy(id = billDoc.id))
            items.forEach { item ->
                val itemDoc = billDoc.collection("items").document()
                batch.set(itemDoc, item.copy(itemId = itemDoc.id))
            }
        }.await()
        return billDoc.id // Return the actual ID
    }

    override suspend fun deleteBill(billId: String) {
        val billRef = firestore.collection("bills").document(billId)
        val itemsSnapshot = billRef.collection("items").get().await()

        firestore.runBatch { batch ->
            itemsSnapshot.documents.forEach {
                batch.delete(it.reference)
            }
            batch.delete(billRef)
        }.await()
    }

    override suspend fun updatePaymentMethod(billId: String, newMethod: String) {
        firestore.collection("bills").document(billId)
            .update("payment", newMethod).await()
    }

    override suspend fun getMaxNoteForToday(startOfDay: Long, endOfDay: Long): Int? {
        val querySnapshot = firestore.collection("bills")
            .whereGreaterThanOrEqualTo("timestamp", startOfDay)
            .whereLessThan("timestamp", endOfDay)
            .get()
            .await()
        return querySnapshot.documents
            .mapNotNull { it.getString("note")?.toIntOrNull() }
            .maxOrNull()
    }
}
