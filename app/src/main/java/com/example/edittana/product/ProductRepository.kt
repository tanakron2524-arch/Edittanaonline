package com.example.edittana.product

import kotlinx.coroutines.flow.Flow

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
 * Room-based implementation of the [ProductRepository].
 */
class OfflineProductRepository(private val productDao: ProductDao) : ProductRepository {
    override val allProducts: Flow<List<Product>> = productDao.getAllProducts()

    override suspend fun insert(product: Product) = productDao.insert(product)

    override suspend fun insertAll(products: List<Product>) = productDao.insertAll(products)

    override suspend fun delete(product: Product) = productDao.delete(product)

    override suspend fun update(product: Product) = productDao.update(product)
    override suspend fun deleteAll() = productDao.deleteAll()
}
