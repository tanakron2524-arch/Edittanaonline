package com.example.edittana

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class ProductUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val allProducts: List<SerializableProduct> = emptyList(),
    val uniqueGroups: List<String> = emptyList(),
    val selectedGroupBuy: String? = null,
    val displayedProducts: List<SerializableProduct> = emptyList(),
    val showEditProductDialog: Boolean = false,
    val productToEdit: SerializableProduct? = null
)

class ProductViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(ProductUiState())
    val uiState: StateFlow<ProductUiState> = _uiState.asStateFlow()

    init {
        loadProducts()
    }

    fun loadProducts() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val products = ProductData.loadProducts(getApplication())
                // --- (แก้ไข) เอา .sorted() ออกจากตรงนี้ ---
                val groups = listOf("ทั้งหมด") + products.mapNotNull { it.group }.distinct()
                _uiState.update {
                    it.copy(
                        allProducts = products,
                        uniqueGroups = groups,
                        isLoading = false,
                        displayedProducts = products,
                        selectedGroupBuy = null
                    )
                }
                Log.d("ProductViewModel", "Loaded ${products.size} products.")
            } catch (e: Exception) {
                Log.e("ProductViewModel", "Error loading products", e)
                _uiState.update { it.copy(isLoading = false, errorMessage = "Failed to load products: ${e.message}") }
            }
        }
    }

    fun selectGroupBuy(group: String?) {
        val groupToSelect = if (group == "ทั้งหมด") null else group
        _uiState.update { it.copy(selectedGroupBuy = groupToSelect) }
    }

    fun filterAndSearchProducts(query: String) {
        viewModelScope.launch(Dispatchers.Default) {
            val currentState = _uiState.value
            val productsInGroup = if (currentState.selectedGroupBuy == null) {
                currentState.allProducts
            } else {
                currentState.allProducts.filter { it.group == currentState.selectedGroupBuy }
            }

            if (query.isBlank()) {
                _uiState.update { it.copy(displayedProducts = productsInGroup) }
                return@launch
            }

            val foundProduct = productsInGroup.firstOrNull {
                it.nickname.startsWith(query, ignoreCase = true)
            }

            val resultList = if (foundProduct != null) {
                listOf(foundProduct)
            } else {
                emptyList()
            }
            _uiState.update { it.copy(displayedProducts = resultList) }
        }
    }

    fun onEditProductRequest(product: SerializableProduct?) {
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

    fun updateProduct(productToUpdate: SerializableProduct) {
        viewModelScope.launch {
            try {
                val currentProducts = _uiState.value.allProducts.toMutableList()
                val index = currentProducts.indexOfFirst { it.id == productToUpdate.id }
                if (index != -1) {
                    currentProducts[index] = productToUpdate
                    ProductData.saveProducts(getApplication(), currentProducts)
                    onDismissEditProductDialog()
                    loadProducts()
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = "Update failed: ${e.message}") }
            }
        }
    }

    fun addProduct(nickname: String, name: String, price: Double, group: String?, imageUrl: String?) {
        viewModelScope.launch {
            try {
                val newProduct = SerializableProduct(
                    id = UUID.randomUUID().toString(),
                    nickname = nickname.ifBlank { name },
                    name = name,
                    price = price,
                    group = group,
                    imageUrl = imageUrl
                )
                val currentProducts = _uiState.value.allProducts.toMutableList()
                currentProducts.add(newProduct)
                ProductData.saveProducts(getApplication(), currentProducts)
                onDismissEditProductDialog()
                loadProducts()
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = "Add failed: ${e.message}") }
            }
        }
    }

    fun addNewCategory(categoryName: String) {
        val trimmedName = categoryName.trim()
        if (trimmedName.isNotBlank() && !_uiState.value.uniqueGroups.any { it.equals(trimmedName, ignoreCase = true) }) {
            // --- (แก้ไข) เอา .sorted() ออกจากตรงนี้ด้วย ---
            val updatedGroups = (_uiState.value.uniqueGroups + trimmedName).distinct()
            _uiState.update { it.copy(uniqueGroups = updatedGroups) }
        }
    }
}