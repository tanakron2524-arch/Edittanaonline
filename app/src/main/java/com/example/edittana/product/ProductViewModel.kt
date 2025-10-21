package com.example.edittana.product

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.UUID

data class ProductUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val allProducts: List<Product> = emptyList(),
    val uniqueGroups: List<String> = emptyList(),
    val selectedGroupBuy: String? = null,
    val displayedProducts: List<Product> = emptyList(),
    val showEditProductDialog: Boolean = false,
    val productToEdit: Product? = null
)

class ProductViewModel(private val repository: ProductRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(ProductUiState())
    val uiState: StateFlow<ProductUiState> = _uiState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")

    init {
        viewModelScope.launch {
            combine(
                repository.allProducts,
                _uiState,
                _searchQuery

            ) { products, state, query ->
                val dbGroups = products.mapNotNull { it.group }.distinct()
                val allKnownGroups = (dbGroups + state.uniqueGroups).distinct()
                val groups = listOf("ทั้งหมด") + allKnownGroups

                val productsInGroup = if (state.selectedGroupBuy == null) {
                    products.filter { it.group != "จ่าย" }
                } else {
                    products.filter { it.group == state.selectedGroupBuy }
                }
                val displayed = if (query.isBlank()) {
                    productsInGroup
                } else {
                    productsInGroup.filter { it.nickname.startsWith(query, ignoreCase = true) }
                }

                state.copy(
                    allProducts = products,
                    uniqueGroups = allKnownGroups,
                    displayedProducts = displayed,
                    isLoading = false
                )
            }.collect { newState ->
                _uiState.value = newState
            }
        }
    }

    fun selectGroupBuy(group: String?) {
        val groupToSelect = if (group == "ขาย") null else group
        _uiState.update { it.copy(selectedGroupBuy = groupToSelect) }
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun onEditProductRequest(product: Product?) {
        _uiState.update {
            it.copy(
                productToEdit = product,
                showEditProductDialog = true
            )
        }
    }

    fun onDismissEditProductDialog() {
        _uiState.update {
            it.copy(
                productToEdit = null,
                showEditProductDialog = false
            )
        }
    }

    fun addNewCategory(categoryName: String) {
        val trimmedName = categoryName.trim()
        if (trimmedName.isNotBlank() && !_uiState.value.uniqueGroups.any { it.equals(trimmedName, ignoreCase = true) }) {
            val updatedGroups = (_uiState.value.uniqueGroups + trimmedName).distinct()
            _uiState.update { it.copy(uniqueGroups = updatedGroups) }
        }
    }

    fun upsertProduct(
        id: String?,
        nickname: String,
        name: String,
        price: Double,
        group: String?,
        imageUrl: String?,
        type: String?,
        onComplete: (Product) -> Unit = {} // <--- เพิ่ม = {} ตรงนี้
    ) {
        viewModelScope.launch {
            val product = Product(
                id = id ?: UUID.randomUUID().toString().substring(0, 6),
                nickname = nickname.ifBlank { name },
                name = name,
                price = price,
                group = group,
                imageUrl = imageUrl,
                type = type
            )
            if (id == null) {
                repository.insert(product)
                onComplete(product)
            } else {
                repository.update(product)
            }

            onDismissEditProductDialog()
        }
    }

    fun deleteProduct(product: Product) {
        viewModelScope.launch {
            repository.delete(product)
        }
    }

    fun importProductsFromCsv(context: Context, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                context.contentResolver.openInputStream(uri)?.use { inputStream ->
                    BufferedReader(InputStreamReader(inputStream)).use { reader ->
                        val products = reader.readLines().drop(1).mapNotNull { 
                            val parts = it.split(",")
                            if (parts.size >= 4) {
                                Product(
                                    id = parts[0].trim(),
                                    nickname = parts[1].trim(),
                                    name = parts[2].trim(),
                                    price = parts[3].trim().toDoubleOrNull() ?: 0.0,
                                    group = parts.getOrNull(4)?.trim(),
                                    imageUrl = parts.getOrNull(5)?.trim(),
                                    type = parts.getOrNull(6)?.trim()
                                )
                            } else {
                                null
                            }
                        }
                        repository.deleteAll()
                        repository.insertAll(products)
                    }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = "Failed to import products: ${e.message}") }
            }
        }
    }
}

class ProductViewModelFactory(private val repository: ProductRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ProductViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ProductViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
