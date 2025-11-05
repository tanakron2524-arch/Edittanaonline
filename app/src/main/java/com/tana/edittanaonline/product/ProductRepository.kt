package com.tana.edittanaonline.product

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ktx.snapshots
import com.google.firebase.firestore.ktx.toObjects
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Repository that provides insert, update, delete, and retrieve of [Product] from a given data source.
 */
interface ProductRepository {
    /**
     * Retrieve all the products from the the given data source.
     */
    val allProducts: Flow<List<Product>>

    /**
     * Insert product in the data source
     */
    suspend fun insert(product: Product)

    /**
     * Insert a list of products in the data source
     */
    suspend fun insertAll(products: List<Product>)

    /**
     * Delete product from the data source
     */
    suspend fun delete(product: Product)

    /**
     * Update product in the data source
     */
    suspend fun update(product: Product)
    suspend fun deleteAll()

}

/**
 * Firebase-based implementation of the [ProductRepository].
 */
class FirebaseProductRepository(private val firestore: FirebaseFirestore) : ProductRepository {
    override val allProducts: Flow<List<Product>> =
        firestore.collection("products").snapshots().map { snapshot ->
            snapshot.toObjects<Product>()
        }

    override suspend fun insert(product: Product) {
        val document = if (product.id.isBlank()) {
            firestore.collection("products").document()
        } else {
            firestore.collection("products").document(product.id)
        }
        document.set(product.copy(id = document.id)).await()
    }

    override suspend fun insertAll(products: List<Product>) {
        val batch = firestore.batch()
        products.forEach {
            val document = if (it.id.isBlank()) {
                firestore.collection("products").document()
            } else {
                firestore.collection("products").document(it.id)
            }
            batch.set(document, it.copy(id = document.id))
        }
        batch.commit().await()
    }

    override suspend fun delete(product: Product) {
        firestore.collection("products").document(product.id).delete().await()
    }

    override suspend fun update(product: Product) {
        firestore.collection("products").document(product.id).set(product).await()
    }
    override suspend fun deleteAll() {
        val querySnapshot = firestore.collection("products").get().await()
        val batch = firestore.batch()
        querySnapshot.documents.forEach {
            batch.delete(it.reference)
        }
        batch.commit().await()
    }
}
