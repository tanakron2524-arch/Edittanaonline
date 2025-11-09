package com.tana.edittanaonline.pos

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.FirebaseFirestore
import com.tana.edittanaonline.product.FirebaseProductRepository
import com.tana.edittanaonline.product.Product
import com.tana.edittanaonline.product.ProductRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// import ที่จำเป็น (ตรวจสอบว่ามีครบ)
import com.tana.edittanaonline.pos.Category
import com.tana.edittanaonline.pos.MainMenu
import com.tana.edittanaonline.pos.PosUiState

class PosViewModel(
    private val productRepository: ProductRepository = FirebaseProductRepository(FirebaseFirestore.getInstance())
) : ViewModel() {

    private val _uiState = MutableStateFlow(PosUiState())
    val uiState: StateFlow<PosUiState> = _uiState.asStateFlow()

    init {
        observeProducts()
    }

    private fun observeProducts() {
        viewModelScope.launch {
            productRepository.allProducts.collectLatest { productsFromFirebase ->
                val structuredMenus = structureData(productsFromFirebase)
                val currentSelectedMenuId = _uiState.value.selectedMainMenu?.id ?: "menu_buy"
                val currentSelectedCategoryId = _uiState.value.selectedCategory?.id

                val newSelectedMenu = structuredMenus.find { it.id == currentSelectedMenuId } ?: structuredMenus.first()
                val newSelectedCategory = newSelectedMenu.categories.find { it.id == currentSelectedCategoryId } ?: newSelectedMenu.categories.firstOrNull()

                _uiState.update { currentState ->
                    currentState.copy(
                        isLoading = false,
                        mainMenus = structuredMenus,
                        selectedMainMenu = newSelectedMenu,
                        displayedCategories = newSelectedMenu.categories,
                        selectedCategory = newSelectedCategory,
                        displayedProducts = newSelectedCategory?.products?.filter {
                            it.name.contains(currentState.searchQuery, ignoreCase = true)
                        } ?: emptyList()
                    )
                }
            }
        }
    }

    // ====================================================================
    // *** แก้ไขฟังก์ชันนี้ให้ถูกต้อง 100% ***
    // ====================================================================
    private fun structureData(products: List<Product>): List<MainMenu> {
        // --- 1. เตรียมข้อมูลสำหรับแต่ละโหมด ---

        // ข้อมูลสำหรับ "จ่าย" (Service) - คือสินค้าที่ group เท่ากับ "จ่าย"
        val serviceProducts = products.filter { it.group == "จ่าย" }
        val serviceCategory = if (serviceProducts.isNotEmpty()) {
            listOf(Category(id = "จ่าย", name = "จ่าย", products = serviceProducts))
        } else {
            emptyList()
        }

        // ข้อมูลสำหรับ "ซื้อ" และ "ขาย" (Goods) - คือสินค้าทั้งหมดที่ group ไม่ใช่ "จ่าย"
        val goodsProducts = products.filter { it.group != "จ่าย" }

        // --- 2. สร้างหมวดหมู่ย่อยสำหรับ "สินค้า" (Goods) ---
        // 2.1 สินค้าที่ไม่มีกลุ่ม (group เป็นค่าว่างหรือ null)
        val noGroupProducts = goodsProducts.filter { it.group.isNullOrBlank() }

        // 2.2 สินค้าที่มีกลุ่มอื่นๆ (ที่ไม่ใช่ "จ่าย" และไม่ใช่ค่าว่าง)
        val allOtherGroups = goodsProducts.groupBy { it.group }
            .filterKeys { !it.isNullOrBlank() && it != "จ่าย" } // *** เพิ่มเงื่อนไขป้องกัน "จ่าย" หลุดเข้ามา ***
            .map { (groupName, productList) ->
                Category(id = groupName!!, name = groupName, products = productList)
            }

        // 2.3 ประกอบร่าง Categories ของฝั่งสินค้า
        val goodsCategories = mutableListOf<Category>()
        // เพิ่ม "สินค้าทั้งหมด" เป็นอันดับแรก
        goodsCategories.add(Category(id = "ทั้งหมด", name = "สินค้าทั้งหมด", products = goodsProducts))
        // เพิ่ม "ไม่มีกลุ่ม"
        if (noGroupProducts.isNotEmpty()) {
            goodsCategories.add(Category(id = "ไม่มีกลุ่ม", name = "ไม่มีกลุ่ม", products = noGroupProducts))
        }
        // เพิ่มกลุ่มอื่นๆ ที่เหลือ
        goodsCategories.addAll(allOtherGroups)


        // --- 3. สร้าง MainMenu ทั้ง 4 โหมด ---
        val buyMenu = MainMenu(id = "menu_buy", name = "ซื้อ", icon = Icons.Default.ShoppingCart, categories = goodsCategories)
        val sellMenu = MainMenu(id = "menu_sell", name = "ขาย", icon = Icons.Default.PointOfSale, categories = goodsCategories)
        val serviceMenu = MainMenu(id = "menu_service", name = "จ่าย", icon = Icons.Default.ReceiptLong, categories = serviceCategory)
        val moneyMenu = MainMenu(id = "menu_money", name = "เงิน", icon = Icons.Default.Paid, categories = emptyList())

        return listOf(buyMenu, sellMenu, serviceMenu, moneyMenu)
    }

    // --- ฟังก์ชันจัดการ Action (ที่เหลือไม่ต้องแก้ไข) ---
    fun onMainMenuSelected(menu: MainMenu) {
        if (menu.id == "menu_money") {
            _uiState.update { it.copy(selectedMainMenu = menu) }
            return
        }
        _uiState.update { currentState ->
            val firstCategory = menu.categories.firstOrNull()
            currentState.copy(
                selectedMainMenu = menu,
                displayedCategories = menu.categories,
                selectedCategory = firstCategory,
                displayedProducts = firstCategory?.products?.filter {
                    it.name.contains(currentState.searchQuery, ignoreCase = true)
                } ?: emptyList()
            )
        }
    }

    fun onCategorySelected(category: Category) {
        _uiState.update { currentState ->
            currentState.copy(
                selectedCategory = category,
                displayedProducts = category.products.filter {
                    it.name.contains(currentState.searchQuery, ignoreCase = true)
                }
            )
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { currentState ->
            val filteredProducts = currentState.selectedCategory?.products?.filter {
                it.name.contains(query, ignoreCase = true)
            } ?: emptyList()
            currentState.copy(
                searchQuery = query,
                displayedProducts = filteredProducts
            )
        }
    }
}
