package com.example.edittana

import android.app.Application
import com.example.edittana.product.AppDatabase
import com.example.edittana.product.OfflineProductRepository
import com.example.edittana.product.ProductRepository

class MyApplication : Application() {
    val database by lazy { AppDatabase.getDatabase(this) }
    val productRepository: ProductRepository by lazy { OfflineProductRepository(database.productDao()) }
    val billDao by lazy { database.billDao() }
}
