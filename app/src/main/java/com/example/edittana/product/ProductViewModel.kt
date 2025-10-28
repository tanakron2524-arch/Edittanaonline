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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.UUID

data class ProductUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val allProducts: List<Product> = emptyList(), // สินค้าทั้งหมดจาก DB (Source of Truth)
    val uniqueGroups: List<String> = emptyList(),
    val selectedGroupBuy: String? = null,
    val displayedProducts: List<Product> = emptyList(), // สินค้าที่กรองแล้วสำหรับแสดงผล
    val showEditProductDialog: Boolean = false,
    val productToEdit: Product? = null
)

class ProductViewModel(private val repository: ProductRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(ProductUiState())
    val uiState: StateFlow<ProductUiState> = _uiState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")

    init {
        viewModelScope.launch {
            // เริ่ม "ฟัง" การเปลี่ยนแปลงจากฐานข้อมูล (repository.allProducts)        // โค้ดในนี้จะทำงานทุกครั้งที่ข้อมูลในตาราง Product มีการเปลี่ยนแปลง
            repository.allProducts.collect { products ->
                // เมื่อมีข้อมูล (แม้จะเป็น List ว่าง) มาถึง
                // เราจะรู้ทันทีว่าการโหลดเสร็จสิ้นแล้ว

                // สร้างลิสต์ของหมวดหมู่จากข้อมูลล่าสุด
                val groupsFromDb = products
                    .mapNotNull { it.group }
                    .distinct()

                // เตรียมลิสต์หมวดหมู่สำหรับแสดงผล โดยให้มี "ทั้งหมด" เสมอ
                val finalGroups = listOf("ทั้งหมด") + groupsFromDb

                // กรองสินค้าเพื่อแสดงผลครั้งแรก
                // (ใช้ตรรกะเดียวกับ applyFilters แต่ทำกับข้อมูลที่เพิ่งได้รับมา)
                val currentState = _uiState.value
                val query = _searchQuery.value

                val productsByGroup = if (currentState.selectedGroupBuy == null) {
                    products.filter { it.group != "จ่าย" }
                } else {
                    products.filter { it.group == currentState.selectedGroupBuy }
                }

                val finalProducts = if (query.isBlank()) {
                    productsByGroup
                } else {
                    productsByGroup.filter { it.nickname.startsWith(query, ignoreCase = true) }
                }

                // อัปเดต UI State ด้วยข้อมูลใหม่ทั้งหมดในครั้งเดียว
                _uiState.update {
                    it.copy(
                        isLoading = false, // หยุดโหลดทันทีที่ข้อมูลชุดแรกมาถึง
                        allProducts = products, // อัปเดต Source of Truth
                        uniqueGroups = finalGroups.distinct(),
                        displayedProducts = finalProducts // อัปเดตลิสต์ที่แสดงผล
                    )
                }
            }
        }

        // สร้าง Coroutine แยกเพื่อ "ฟัง" การเปลี่ยนแปลงของ search query
        viewModelScope.launch {
            _searchQuery.collect {
                // เมื่อ search query เปลี่ยน ให้กรองข้อมูลใหม่เสมอ
                applyFilters()
            }
        }
    }

    // 1. สร้างฟังก์ชันกรองและค้นหาที่เป็น Private ใช้ภายใน ViewModel
    private fun applyFilters() {
        val currentState = _uiState.value
        val query = _searchQuery.value

        // กรองตามหมวดหมู่ก่อน
        val productsByGroup = if (currentState.selectedGroupBuy == null) {
            // ถ้าไม่ได้เลือกกลุ่ม (null) = "ทั้งหมด" -> แสดงสินค้าทั้งหมดที่ไม่ใช่ "จ่าย"
            currentState.allProducts.filter { it.group != "จ่าย" }
        } else {
            // ถ้าเลือกกลุ่ม -> แสดงสินค้าในกลุ่มนั้น
            currentState.allProducts.filter { it.group == currentState.selectedGroupBuy }
        }

        // กรองตามคำค้นหา (ทำงานกับผลลัพธ์ของขั้นตอนที่แล้ว)
        val finalProducts = if (query.isBlank()) {
            productsByGroup
        } else {
            productsByGroup.filter { it.nickname.startsWith(query, ignoreCase = true) }
        }

        _uiState.update { it.copy(displayedProducts = finalProducts) }
    }

    // 2. ฟังก์ชันที่ UI เรียก จะทำการอัปเดต State แล้วเรียก `applyFilters()`
    fun selectGroupBuy(group: String?) {
        val groupToSelect = if (group == "ขาย" || group == "ทั้งหมด") null else group
        _uiState.update { it.copy(selectedGroupBuy = groupToSelect) }
        applyFilters() // เรียกใช้การกรองใหม่
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
        applyFilters() // เรียกใช้การกรองใหม่
    }

    // -- ฟังก์ชันอื่นๆ ยังคงทำงานเหมือนเดิม แต่จะปลอดภัยขึ้น --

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

    // ฟังก์ชันที่แก้ไขข้อมูลใน DB จะต้องโหลดข้อมูลใหม่หลังทำงานเสร็จ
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
            reloadDataAndApplyFilters() // โหลดข้อมูลใหม่หลังบันทึก
        }
    }

    fun deleteProduct(product: Product) {
        viewModelScope.launch {
            repository.delete(product)
            reloadDataAndApplyFilters() // โหลดข้อมูลใหม่หลังลบ
        }
    }

    // ฟังก์ชันสำหรับโหลดข้อมูลจาก DB ใหม่ทั้งหมด แล้วกรองใหม่
    private suspend fun reloadDataAndApplyFilters() {
        val latestProducts = repository.allProducts.first()
        val latestGroups = (latestProducts.mapNotNull { it.group }.distinct())
        _uiState.update {
            it.copy(
                allProducts = latestProducts,
                uniqueGroups = latestGroups
            )
        }
        applyFilters() // กรองข้อมูลล่าสุดอีกครั้ง
    }

    // ... (importProductsFromCsv และ Factory เหมือนเดิม) ...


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
                        // 1. ลบข้อมูลเก่าทั้งหมด (ถูกต้องแล้ว)
                        repository.deleteAll()
                        // 2. เพิ่มข้อมูลใหม่ทั้งหมด (ถูกต้องแล้ว)
                        repository.insertAll(products)
                    }
                }
                // 3. (ที่หายไป) เรียกโหลดข้อมูลใหม่และกรองเพื่ออัปเดต UI
                reloadDataAndApplyFilters() // <--- เพิ่มบรรทัดนี้เข้ามา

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
