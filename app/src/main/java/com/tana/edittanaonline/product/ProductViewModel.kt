package com.tana.edittanaonline.product

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.InputStreamReader
import java.text.DecimalFormat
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
    private val currencyFormatter = DecimalFormat("#,##0.#")
    private val _searchQuery = MutableStateFlow("")
    private val _selectedGroup = MutableStateFlow<String?>(null)


    init {
        viewModelScope.launch {
            combine(
                repository.allProducts,
                _searchQuery,
                _selectedGroup
            ) { products, query, group ->

                val groupsFromDb = products
                    .mapNotNull { it.group }
                    .distinct()
                val finalGroups = listOf("ทั้งหมด") + groupsFromDb

                val finalProducts = if (query.isNotBlank()) {
                    // If searching, ignore category and search all products by nickname prefix
                    products.filter { it.nickname.startsWith(query, ignoreCase = true) }
                } else {
                    // If not searching, filter by the selected group
                    if (group == null || group == "ทั้งหมด") {
                        products.filter { it.group != "จ่าย" }
                    } else {
                        products.filter { it.group == group }
                    }
                }

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        allProducts = products,
                        uniqueGroups = finalGroups.distinct(),
                        displayedProducts = finalProducts,
                        selectedGroupBuy = group
                    )
                }
            }.collect {}
        }
    }

    fun selectGroupBuy(group: String?) {
        val groupToSelect = if (group == "ขาย" || group == "ทั้งหมด") null else group
        _selectedGroup.value = groupToSelect
        _searchQuery.value = "" // Clear search when a new category is selected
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
        if (trimmedName.isNotBlank() && !_uiState.value.uniqueGroups.any {
                it.equals(
                    trimmedName,
                    ignoreCase = true
                )
            }) {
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
        onComplete: (Product) -> Unit = {}
    ) {
        viewModelScope.launch {
            val product = Product(
                id = id ?: UUID.randomUUID().toString().substring(0, 5),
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
                    BufferedReader(InputStreamReader(inputStream, "UTF-8")).use { reader ->
                        val products = reader.readLines().drop(1).mapNotNull {
                            val parts = it.split(",")
                            if (parts.size >= 4) {
                                Product(
                                    id = parts[0].trim(),
                                    nickname = parts[1].trim().ifBlank { parts[2].trim() },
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

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val firestore = FirebaseFirestore.getInstance().apply {
                    firestoreSettings = FirebaseFirestoreSettings.Builder()
                        .setPersistenceEnabled(true)
                        .build()
                }
                val productRepository = FirebaseProductRepository(firestore)
                ProductViewModel(productRepository)
            }
        }
    }
}



