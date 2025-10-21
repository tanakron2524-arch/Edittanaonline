package com.example.edittana.data

import kotlinx.coroutines.flow.Flow

interface CategoryRepository {
    val allCategories: Flow<List<Category>>
    suspend fun insert(category: Category)
}

class OfflineCategoryRepository(private val categoryDao: CategoryDao) : CategoryRepository {
    override val allCategories: Flow<List<Category>> = categoryDao.getAllCategories()
    override suspend fun insert(category: Category) = categoryDao.insert(category)
}
