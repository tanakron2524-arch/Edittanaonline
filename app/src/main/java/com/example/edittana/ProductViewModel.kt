package com.example.edittana

import android.app.Application
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.compose.material3.Text
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.Date
import java.util.UUID
import com.example.edittana.setting.SettingsManager
import com.example.edittana.bill.PrintingPresenter

//import androidx.datastore.core.DataStore
//import androidx.datastore.preferences.core.Preferences
//import androidx.datastore.preferences.core.booleanPreferencesKey
//import androidx.datastore.preferences.core.edit
//import androidx.datastore.preferences.core.emptyPreferences
//import androidx.datastore.preferences.core.stringPreferencesKey
//import androidx.datastore.preferences.preferencesDataStore
import kotlin.math.floor

//val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "app_settings")


// --- Read Preferences ---

data class CartItem(
    val id: String, // ID ของ "รายการในตะกร้า" นี้
    val nickname: String,                         // ID ของ "สินค้า" ที่ถูกหยิบมา
    val name: String,                       // ชื่อของ "สินค้า" (เพื่อแสดงผล)
    val price: Double,                             // ราคาต่อหน่วย ณ "วินาทีที่หยิบใส่ตะกร้า"
    var quantity: Double,
    var total: Double,
)



data class ProductUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val allProducts: List<SerializableProduct> = emptyList(),
    val uniqueGroups: List<String> = emptyList(),
    val selectedGroup: String? = null,
    val selectedGroupBuy: String? = null,
    val selectedGroupSales: String? = null,
    val showAddProductDialog: Boolean = false,
    val showAddPayDialog: Boolean = false,
    val productToEdit: SerializableProduct? = null,
    val showConfirmDeleteDialog: Boolean = false,
    val productToDeleteId: String? = null,
    val cart3Items: List<CartItem> = emptyList(),
    val cart3Total: Double = 0.0,
    val cart1Items: List<CartItem> = emptyList(),
    val cart1Total: Double = 0.0, // <--- ยอดรวมตะกร้า 1
    val cart2Items: List<CartItem> = emptyList(),
    val cart2Total: Double = 0.0, // <--- ยอดรวมตะกร้า 2
    val activeCartItems: List<CartItem> = emptyList(), // รายการสินค้าในตะกร้าที่ Active
    val activeCartTotal: Double = 0.0,             // ยอดรวมของตะกร้าที่ Active
    val activeCartIndex: Int = 0,
    val checkoutComplete: Boolean = false, // เพิ่ม: สถานะการคิดเงินสำเร็จ

    // --- ข้อมูลสำหรับ Tab และการสลับตะกร้า ---
    val selectedTabIndex: Int = 0,                     // Index ของ Tab ที่กำลังถูกเลือก (0 หรือ 1)
    val searchedProducts: List<SerializableProduct> = emptyList()
    //  val allCartTotals: List<Double> = listOf(0.0, 0.0) // ยอดรวมของทุกตะกร้า [totalCart0, totalCart1]
    // (เพื่อให้ Tab แสดงยอดรวมของตัวเองได้)
)




class ProductViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(ProductUiState())
    private val _rawCart1Items = MutableStateFlow<List<CartItem>>(emptyList())
    val rawCart1Items: StateFlow<List<CartItem>> =
        _rawCart1Items.asStateFlow() // ถ้าต้องการ expose เป็น StateFlow ที่ immutable

    private val _rawCart2Items = MutableStateFlow<List<CartItem>>(emptyList())
    val rawCart2Items: StateFlow<List<CartItem>> = _rawCart2Items.asStateFlow() // ถ้าต้องการ expose

    private val _rawCart3Items = MutableStateFlow<List<CartItem>>(emptyList())
    val rawCart3Items: StateFlow<List<CartItem>> = _rawCart3Items.asStateFlow() // ถ้าต้องการ expose
    val uiState: StateFlow<ProductUiState> = _uiState.asStateFlow()

    init {
        loadProducts()
    }

    fun addItemToCart(nickname: String, name: String, price: Double, quantity: Double, targetCartIndex: Int) {
        _uiState.update { currentState ->
            val currentCartItems = when (targetCartIndex) {
                0 -> currentState.cart1Items
                1 -> currentState.cart2Items
                2 -> currentState.cart3Items
                else -> {
                    Log.w("ViewModel_Cart", "Invalid targetCartIndex: $targetCartIndex.")
                    return@update currentState // ออกจากการทำงานถ้า Index ผิด
                }
            }

            // --- แก้ไข 1: กำหนดราคาและสร้าง "ID ของตะกร้า" แบบใหม่ ---
            // --- ปรับโค้ดส่วนนี้ให้ทำงานกับพารามิเตอร์ใหม่ ---
            val cartPrice = if (targetCartIndex == 2) quantity else price
            val cartqty = if (targetCartIndex == 2) 1.0 else quantity
            val cartItemId = "custom_${nickname}_$cartPrice" // สร้าง ID จาก "ชื่อสินค้า_ราคา"


            // --- แก้ไข 2: ค้นหาสินค้าด้วย "ID ของตะกร้า" ที่เราสร้างขึ้น ---
            val existingCartItem = currentCartItems.find { it.id == cartItemId }
            val updatedCartItems: List<CartItem>

            if (existingCartItem != null) {
                // กรณีมีสินค้านี้ในราคาเดิมอยู่แล้ว ให้อัปเดตจำนวน
                updatedCartItems = currentCartItems.map { cartItem ->
                    if (cartItem.id == cartItemId) {
                        val newQuantity = cartItem.quantity + quantity
                        // ใช้ราคาที่ล็อกไว้ในตะกร้า (cartItem.price) มาคำนวณ ไม่ต้องไปยุ่งกับ product.price อีก
                        cartItem.copy(
                            quantity = newQuantity,
                            total = floor(cartItem.price * newQuantity)
                        )
                    } else {
                        cartItem
                    }
                }
                Log.d("ViewModel_Cart", "Updated quantity for CartItemID: $cartItemId")
            } else {
                // กรณีเป็นสินค้าใหม่ หรือสินค้าเดิมแต่ราคาใหม่
                val newCartItem = CartItem(
                    id = cartItemId,              // <--- ใช้ ID ที่เราสร้างขึ้น
                    nickname = nickname,
                    name = name,
                    price = cartPrice,            // <--- "ล็อกราคา" ณ วินาทีนี้
                    quantity = cartqty,
                    total = floor(cartPrice * cartqty)
                )
                updatedCartItems = currentCartItems + newCartItem
                Log.d("ViewModel_Cart", "Added new item with CartItemID: $cartItemId")
            }

            val newTotal = updatedCartItems.sumOf { it.total }

            // อัปเดต State ให้ครอบคลุมทุกตะกร้า
            when (targetCartIndex) {
                0 -> currentState.copy(cart1Items = updatedCartItems, cart1Total = newTotal)
                1 -> currentState.copy(cart2Items = updatedCartItems, cart2Total = newTotal)
                2 -> currentState.copy(cart3Items = updatedCartItems, cart3Total = newTotal)
                else -> currentState
            }
        }
    }


    fun importProductsFromFile(fileUri: Uri) {
        Log.d(
            "ProductViewModel",
            "FUNC_START: importProductsFromFile called with URI: $fileUri"
        ) // <<-- เพิ่ม Log นี้
//     // ^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    errorMessage = null /*importSuccessMessage = null*/
                )
            }
            val context = getApplication<Application>().applicationContext
            val importedProducts = mutableListOf<SerializableProduct>()
            var fileIsEmptyOrUnreadable = true
            var linesProcessed = 0
            var productsAdded = 0

            try {
                // ใช้ contentResolver เพื่อเปิด InputStream จาก Uri
                context.contentResolver.openInputStream(fileUri)?.use { inputStream ->
                    // ใช้ BufferedReader เพื่ออ่านทีละบรรทัด และจัดการ encoding (UTF-8 โดย default)
                    BufferedReader(InputStreamReader(inputStream)).useLines { lines ->
                        fileIsEmptyOrUnreadable = false // สามารถเปิด stream และเริ่มอ่าน lines ได้

                        lines.forEachIndexed { index, line ->
                            linesProcessed++
                            if (line.isBlank()) {
                                Log.d(
                                    "ProductViewModel",
                                    "Skipping blank line at index $index: '$line'"
                                )
                                return@forEachIndexed // ข้ามบรรทัดว่าง
                            }

                            // พยายามข้าม Header (ถ้ามี)
                            // สมมติว่า header มีคำว่า "ID" และ "Name" (ไม่สน case) และเป็นบรรทัดแรก
                            if (index == 0 &&
                                (line.contains("id", ignoreCase = true) || line.contains(
                                    "รหัส",
                                    ignoreCase = true
                                )) &&
                                (line.contains("name", ignoreCase = true) || line.contains(
                                    "ชื่อ",
                                    ignoreCase = true
                                ))
                            ) {
                                Log.d("ProductViewModel", "Skipping CSV header line: $line")
                                return@forEachIndexed
                            }

                            Log.d("ProductViewModel", "Processing line ${index + 1}: $line")
                            val columns =
                                line.split(',') // แยกคอลัมน์ด้วย comma (ปรับถ้าไฟล์คุณใช้ตัวคั่นอื่น)

                            if (columns.size >= 6) { // ต้องการอย่างน้อย ID, Name, Price
                                val id = columns[0].trim()
                                val nickname = columns[1].trim()
                                val name = columns[2].trim()
                                val priceStr = columns[3].trim()
                                // Group เป็น optional, อยู่คอลัมน์ที่ 4 (index 3)
                                val group = if (columns.size > 5) columns[4].trim()
                                    .takeIf { it.isNotBlank() } else null

                                if (id.isBlank() || name.isBlank() || priceStr.isBlank()) {
                                    Log.w(
                                        "ProductViewModel",
                                        "Skipping line ${index + 1} due to blank essential data (ID, Name, or Price): $line"
                                    )
                                    return@forEachIndexed
                                }

                                val price = priceStr.toDoubleOrNull()
                                if (price == null || price < 0) { // ราคาสินค้าไม่ควรติดลบ
                                    Log.w(
                                        "ProductViewModel",
                                        "Skipping line ${index + 1} due to invalid or negative price: '$priceStr'"
                                    )
                                    return@forEachIndexed
                                }

                                val product = SerializableProduct(
                                    id = id.ifBlank {
                                        UUID.randomUUID().toString()
                                    }, // ถ้า ID ว่าง ให้สร้าง UUID ใหม่ (หรือจะ error ก็ได้)
                                    nickname = nickname,
                                    name = name,
                                    price = price,
                                    group = group,
                                    imageUrl = null // สมมติว่าไม่มี imageUrl ในไฟล์ CSV นี้
                                )
                                importedProducts.add(product)
                                productsAdded++
                                Log.d(
                                    "ProductViewModel",
                                    "Parsed and added product: ${product.name}"
                                )

                            } else {
                                Log.w(
                                    "ProductViewModel",
                                    "Skipping line ${index + 1}: Not enough columns (found ${columns.size}, expected at least 3) in line: '$line'"
                                )
                            }
                        }
                    }
                } ?: run {
                    // กรณีที่ openInputStream คืนค่า null (ไม่สามารถเปิดไฟล์ได้)
                    Log.e(
                        "ProductViewModel",
                        "Failed to open InputStream for URI: $fileUri. InputStream was null."
                    )
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "ไม่สามารถเปิดไฟล์ที่เลือกได้"
                        )
                    }
                    return@launch // ออกจาก coroutine
                }

                // หลังจากการ parse ทั้งหมด
                if (productsAdded > 0) {
                    val newGroups =
                        listOf("ทั้งหมด") + importedProducts.mapNotNull { it.group }.distinct()
                            .sorted()
                    _uiState.update { currentState ->
                        currentState.copy(
                            allProducts = importedProducts, // <<--- อัปเดตรายการสินค้าด้วยข้อมูลจากไฟล์
                            uniqueGroups = newGroups,
                            selectedGroup = null, // Reset selected group
                            isLoading = false,
                            errorMessage = null,
                            /*importSuccessMessage = "นำเข้า ${importedProducts.size} รายการจากไฟล์สำเร็จ (ยังไม่ได้บันทึกถาวร)"*/
                        )
                    }
                    Log.i(
                        "ProductViewModel",
                        "Successfully imported ${productsAdded} products from file to UI state. Total lines processed: $linesProcessed."
                    )
                    // ----- จุดนี้คือที่ที่เราจะเพิ่มโค้ด "บันทึกลงที่จัดเก็บถาวร" ในอนาคต -----

                } else {
                    val message =
                        if (fileIsEmptyOrUnreadable && linesProcessed == 0) "ไฟล์ที่เลือกไม่สามารถอ่านได้ หรือไม่มีเนื้อหา"
                        else if (linesProcessed > 0 && productsAdded == 0) "ประมวลผล $linesProcessed บรรทัด แต่ไม่พบข้อมูลสินค้าที่ถูกต้องในไฟล์"
                        else "ไม่พบข้อมูลสินค้าที่ถูกต้องในไฟล์"
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = message /*importSuccessMessage = null*/
                        )
                    }
                    Log.w(
                        "ProductViewModel",
                        "$message. Lines processed: $linesProcessed, Products added: $productsAdded"
                    )
                }

            } catch (e: Exception) {
                Log.e("ProductViewModel", "Error importing products from file URI: $fileUri", e)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "เกิดข้อผิดพลาดในการนำเข้าไฟล์: ${e.message}" /*importSuccessMessage = null*/
                    )
                }
            }
        }
    }
    // ^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^
    // ---- END: ฟังก์ชันใหม่สำหรับการนำเข้าไฟล์สินค้า ----
    // ^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^

    fun removeItemFromCart(itemToRemove: CartItem, cartfocus: Int) {
        // --- แก้ไข 1: เปลี่ยนมาใช้ productName และ id ที่ถูกต้อง ---
        Log.d(
            "ViewModel_Remove",
            "removeItemFromCart CALLED for item: ${itemToRemove.name}, CartItemID: ${itemToRemove.id}"
        )

        _uiState.update { currentState ->
            // ใช้ cartfocus ในการเลือกตะกร้าที่จะแก้ไข
            Log.d("ViewModel_Remove", "Targeting cart (cartfocus): $cartfocus")

            val updatedCartItems: List<CartItem>
            val currentCartItems: List<CartItem>

            when (cartfocus) {
                0 -> {
                    currentCartItems = currentState.cart1Items
                    Log.d(
                        "ViewModel_Remove",
                        "Attempting to remove from Cart 1 (size before: ${currentCartItems.size})"
                    )
                    // --- แก้ไข 2: เปรียบเทียบด้วย "cart ID" โดยตรง (it.id) ---
                    updatedCartItems = currentCartItems.filter { it.id != itemToRemove.id }

                    if (currentCartItems.size > updatedCartItems.size) {
                        val newTotal =
                            calculateTotal(updatedCartItems) // เรียกใช้ฟังก์ชันที่แก้ไขแล้ว
                        Log.d(
                            "ViewModel_Remove",
                            "Item REMOVED from Cart 1. New size: ${updatedCartItems.size}, New total: $newTotal"
                        )
                        return@update currentState.copy(
                            cart1Items = updatedCartItems,
                            cart1Total = newTotal
                        )
                    }
                }

                1 -> { // ตะกร้า 2 คือ cartfocus == 1
                    currentCartItems = currentState.cart2Items
                    Log.d(
                        "ViewModel_Remove",
                        "Attempting to remove from Cart 2 (size before: ${currentCartItems.size})"
                    )
                    updatedCartItems = currentCartItems.filter { it.id != itemToRemove.id }

                    if (currentCartItems.size > updatedCartItems.size) {
                        val newTotal = calculateTotal(updatedCartItems)
                        Log.d(
                            "ViewModel_Remove",
                            "Item REMOVED from Cart 2. New size: ${updatedCartItems.size}, New total: $newTotal"
                        )
                        return@update currentState.copy(
                            cart2Items = updatedCartItems,
                            cart2Total = newTotal
                        )
                    }
                }
                // คุณสามารถเพิ่ม case 2 สำหรับตะกร้า 3 ได้ในอนาคต
                // 2 -> { ... }
            }

            // ถ้าไม่มีอะไรถูกลบ ก็คืนค่า state เดิม
            Log.w(
                "ViewModel_Remove",
                "Item with CartItemID ${itemToRemove.id} NOT found in target cart $cartfocus."
            )
            currentState
        }
    }


    // ฟังก์ชัน calculateTotal และ setActiveCart ยังคงเหมือนเดิม
    private fun calculateTotal(items: List<CartItem>): Double {
        // --- แก้ไข: เปลี่ยนมาใช้ it.total ที่คำนวณไว้ล่วงหน้าแล้ว ---
        return items.sumOf { it.total }
    }


    fun setActiveCart(index: Int) {
        _uiState.update { currentState ->
            if (currentState.activeCartIndex != index) {
                Log.d("ViewModel_ActiveCart", "Setting active cart to: $index")
                currentState.copy(activeCartIndex = index)
            } else {
                currentState
            }
        }
    }

    fun loadProducts() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val products = ProductData.loadProducts(getApplication())
                val groups = listOf("ทั้งหมด") + products.mapNotNull { it.group }.distinct()
                _uiState.update {
                    it.copy(
                        allProducts = products,
                        uniqueGroups = groups,
                        isLoading = false,
                        errorMessage = null
                    )
                }
                Log.d("ProductViewModel", "Loaded ${products.size} products. Groups: $groups")
            } catch (e: Exception) {
                Log.e("ProductViewModel", "Error loading products", e)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Failed to load products: ${e.message}"
                    )
                }
            }
        }
    }

    fun addProduct(
        nickname: String,
        name: String,
        price: Double,
        group: String?,
        imageUrl: String?
    ) {
        viewModelScope.launch {
            if (name.isBlank()) {
                _uiState.update { it.copy(errorMessage = "ชื่อสินค้าห้ามว่าง") }
                return@launch
            }
            if (price <= 0) {
                _uiState.update { it.copy(errorMessage = "ราคาสินค้าต้องมากกว่า 0") }
                return@launch
            }
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val fornick = if (nickname.isBlank()) name else nickname
            val newProduct = SerializableProduct(
                id = UUID.randomUUID().toString(),
                nickname = fornick.trim(),
                name = name.trim(),
                price = price,
                group = group?.trim()?.takeIf { it.isNotBlank() },
                imageUrl = imageUrl?.trim()?.takeIf { it.isNotBlank() }
            )

            try {
                // Get current list, add new product, then save
                val currentProducts = _uiState.value.allProducts.toMutableList()
                currentProducts.add(newProduct)
                ProductData.saveProducts(getApplication(), currentProducts) // Save the updated list

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        showAddProductDialog = false,
                        productToEdit = null,
                        errorMessage = null
                    )
                }
                loadProducts() // Reload products to reflect changes and update unique groups
                Log.i("ProductViewModel", "Added new product: $name")
            } catch (e: Exception) {
                Log.e("ProductViewModel", "Error saving new product", e)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Failed to save product: ${e.message}"
                    )
                }
            }
        }
    }

    fun updateProduct(productToUpdate: SerializableProduct) {
        viewModelScope.launch {
            if (productToUpdate.name.isBlank()) {
                _uiState.update { it.copy(errorMessage = "ชื่อสินค้าห้ามว่าง") }
                return@launch
            }
            if (productToUpdate.price <= 0) {
                _uiState.update { it.copy(errorMessage = "ราคาสินค้าต้องมากกว่า 0") }
                return@launch
            }
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            try {
                val currentProducts = _uiState.value.allProducts.toMutableList()
                val index = currentProducts.indexOfFirst { it.id == productToUpdate.id }

                if (index != -1) {
                    currentProducts[index] = productToUpdate // Update the product in the list
                    ProductData.saveProducts(
                        getApplication(),
                        currentProducts
                    ) // Save the updated list

                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            showAddProductDialog = false,
                            productToEdit = null,
                            errorMessage = null
                        )
                    }
                    loadProducts() // Reload products to reflect changes
                    Log.i("ProductViewModel", "Updated product: ${productToUpdate.name}")
                } else {
                    Log.e("ProductViewModel", "Product to update not found: ${productToUpdate.id}")
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Product not found for update."
                        )
                    }
                }
            } catch (e: Exception) {
                Log.e("ProductViewModel", "Error updating product", e)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Failed to update product: ${e.message}"
                    )
                }
            }
        }
    }

    private fun deleteProductInternal(productId: String) { // Renamed to avoid confusion if you have another deleteProduct
        // This function is now private and called by confirmDeleteProduct
        viewModelScope.launch { // Keep launch here if ProductData.saveProducts is suspend or long running
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val currentProducts = _uiState.value.allProducts.toMutableList()
                val removed = currentProducts.removeAll { it.id == productId }

                if (removed) {
                    ProductData.saveProducts(getApplication(), currentProducts)
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            showConfirmDeleteDialog = false,
                            productToDeleteId = null,
                            errorMessage = null
                        )
                    }
                    loadProducts()
                    Log.i("ProductViewModel", "Deleted product ID: $productId")
                } else {
                    Log.w("ProductViewModel", "Product to delete not found: $productId")
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            showConfirmDeleteDialog = false,
                            productToDeleteId = null,
                            errorMessage = "Product not found for deletion."
                        )
                    }
                }
            } catch (e: Exception) {
                Log.e("ProductViewModel", "Error deleting product", e)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        showConfirmDeleteDialog = false, // Also close dialog on error
                        productToDeleteId = null,
                        errorMessage = "Failed to delete product: ${e.message}"
                    )
                }
            }
        }
    }

    // ... (ส่วนแสดงสินค้า, ตะกร้า ฯลฯ) ...
    fun addNewCategory(categoryName: String) {
        // TODO: Implement logic to actually add the new category later
        Log.d(
            "ProductViewModel",
            "addNewCategory called with: $categoryName. (Not implemented yet)"
        )
        val trimmedName = categoryName.trim()

        if (trimmedName.isNotBlank() && !_uiState.value.uniqueGroups.any {
                it.equals(
                    trimmedName,
                    ignoreCase = true
                )
            }) {
            val currentGroups = _uiState.value.uniqueGroups.toMutableList()
            currentGroups.add(trimmedName) // เพิ่มเข้าไปง่ายๆ ก่อน
            // ควรจะมีการ sort และจัดการ "ทั้งหมด" ให้ถูกต้องถ้ามี
            _uiState.update {
                it.copy(
                    uniqueGroups = currentGroups.distinct().sorted(),
                    selectedGroup = trimmedName
                )
            }
            Log.d("ProductViewModel", "Temporarily updated uniqueGroups with $trimmedName")
        } else if (trimmedName.isNotBlank()) {
            // ถ้ามีอยู่แล้ว ก็แค่ set selectedGroup
            _uiState.update {
                it.copy(selectedGroup = _uiState.value.uniqueGroups.firstOrNull { g ->
                    g.equals(
                        trimmedName,
                        ignoreCase = true
                    )
                } ?: trimmedName)
            }
            Log.d(
                "ProductViewModel",
                "Category $trimmedName already exists or blank, setting as selectedGroup."
            )
        }
    }

    fun selectGroup(group: String?) {
        val groupToSelect = if (group == "ทั้งหมด") null else group
        _uiState.update { it.copy(selectedGroup = groupToSelect) } // <--- อัปเดต selectedGroup
    }

    fun selectGroupBuy(group: String?) {
        val groupToSelect = if (group == "ทั้งหมด") null else group
        _uiState.update { it.copy(selectedGroupBuy = groupToSelect) } // <--- อัปเดต selectedGroup
    }

    fun selectGroupSale(group: String?) {
        val groupToSelect = if (group == "ทั้งหมด") null else group
        _uiState.update { it.copy(selectedGroupSales = groupToSelect) } // <--- อัปเดต selectedGroup
    }

    fun onShowAddProductDialogChange(show: Boolean) {
        _uiState.update {
            it.copy(
                showAddProductDialog = show,
                productToEdit = if (!show && !it.showConfirmDeleteDialog) null else it.productToEdit,
                errorMessage = if (!show) null else it.errorMessage
            )
        }
        Log.d(
            "ProductViewModel",
            "showAddProductDialog changed to: $show, productToEdit cleared if closing: ${_uiState.value.productToEdit == null}"
        )
    }

    fun prepareToAddProduct() {
        _uiState.update {
            it.copy(
                productToEdit = null,
                showAddProductDialog = true,
                errorMessage = null
            )
        }
    }

    fun onEditProductRequest(product: SerializableProduct) {
        _uiState.update {
            it.copy(
                productToEdit = product,
                showAddProductDialog = true,
                errorMessage = null
            )
        }
    }

    fun clearActiveCart(cartIndex: Int) { // cartIndex คือ 0 สำหรับตะกร้า 1, 1 สำหรับตะกร้า 2
        viewModelScope.launch {
            if (cartIndex == 0) {
                _uiState.update { currentState ->
                    currentState.copy(
                        cart1Items = emptyList(), // เคลียร์รายการสินค้า
                        cart1Total = 0.0          // รีเซ็ตยอดรวม
                    )
                }
                Log.i("ProductViewModel", "Cart 1 (index 0) has been cleared.")
            } else if (cartIndex == 1) {
                _uiState.update { currentState ->
                    currentState.copy(
                        cart2Items = emptyList(), // เคลียร์รายการสินค้า
                        cart2Total = 0.0          // รีเซ็ตยอดรวม
                    )
                }
                Log.i("ProductViewModel", "Cart 2 (index 1) has been cleared.")
            } else if (cartIndex == 2) {
                _uiState.update { currentState ->
                    currentState.copy(
                        cart3Items = emptyList(), // เคลียร์รายการสินค้า
                        cart3Total = 0.0          // รีเซ็ตยอดรวม
                    )
                }
                Log.i("ProductViewModel", "Cart 2 (index 1) has been cleared.")
            } else {
                Log.w("ProductViewModel", "Invalid cartIndex for clearing: $cartIndex")
            }
            // คุณอาจจะมี logic อื่นๆ ที่ต้องทำหลังเคลียร์ตะกร้า เช่น อัปเดต Preference
        }
    }

    fun onDeleteProductRequest(productId: String) {
        _uiState.update { currentState ->
            currentState.copy(
                productToDeleteId = productId,
                showConfirmDeleteDialog = true, // <<--- สำคัญ: ตั้งค่าให้แสดง Dialog
                errorMessage = null
            )
        }
    }

    fun confirmDeleteProduct() {
        val productId = _uiState.value.productToDeleteId
        if (productId != null) {
            deleteProductInternal(productId) // Call the internal delete function
        } else {
            _uiState.update {
                it.copy(
                    showConfirmDeleteDialog = false,
                    errorMessage = "Product ID for deletion is missing."
                )
            }
        }
    }

    fun cancelDeleteProduct() {
        _uiState.update {
            it.copy(
                productToDeleteId = null,
                showConfirmDeleteDialog = false,
                errorMessage = null
            )
        }
    }
    //================================================================
    // ---- START: ฟังก์ชันสำหรับการยืนยันและบันทึกตะกร้า (เวอร์ชันใหม่) ----
    //================================================================    /**

  
    //================================================================
    // ---- END: ฟังก์ชันใหม่สำหรับการยืนยันและบันทึกตะกร้า ----
    //================================================================
// ใน ProductViewModel.kt

// ... (โค้ดอื่นๆ ของ ViewModel) ...
    /**
     * ฟังก์ชันสำหรับบันทึกข้อมูลและสั่งพิมพ์ใบเสร็จ
     * (ปรับพารามิเตอร์ให้เหมือน confirmAndSaveCart)
     */
    fun saveAndPrintCart(
        cartIndex: Int,
        type: String, // ชื่อลูกค้า / ผู้ขาย
        paymentMethod: String,
        note: String,
    ) {
        // 1. ดึงข้อมูลตะกร้าจาก State
        val (cartItemsToSave, cartTotal) = when (cartIndex) {
            0 -> _uiState.value.cart1Items to _uiState.value.cart1Total
            1 -> _uiState.value.cart2Items to _uiState.value.cart2Total
            2 -> _uiState.value.cart3Items to _uiState.value.cart3Total
            else -> emptyList<CartItem>() to 0.0
        }

        if (cartItemsToSave.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "ไม่สามารถบันทึกและพิมพ์ตะกร้าที่ว่างเปล่าได้") }
            return
        }

        viewModelScope.launch {
            val context = getApplication<Application>().applicationContext

            // --- STEP 1: บันทึกข้อมูล (Logic เดียวกับ confirmAndSaveCart) ---
            val saveResult = CsvJsonHelper.saveTransactionJsonL(
                context = context,
                transactionType = type,
                relatedParty = type.ifBlank { if (cartIndex == 0) "ผู้ขายทั่วไป" else "ลูกค้าหน้าร้าน" },
                paymentMethod = paymentMethod,
                cartItems = cartItemsToSave,
                cartTotal = cartTotal
            )

            saveResult.onSuccess { transactionId ->
                Log.i("ViewModel_SavePrint", "Save success with ID: $transactionId")

                // --- STEP 2: สร้างและสั่งพิมพ์ (หลังจากบันทึกสำเร็จ) ---
                val billHeaderType = if (cartIndex == 0) "ใบสำคัญรับ (ซื้อ)" else "ใบเสร็จรับเงิน"

                // --- STEP 3: เรียก "เทศบาล" (PrintingPresenter) ให้มาเก็บขยะ (ถ้าเป็นการ "ขาย") ---
                if (type == "ซื้อ") {
                    Log.d("ViewModel_SavePrint", "เป็นการ 'ซื้อ', กำลังส่ง ID: $transactionId ให้เทศบาล (Presenter) เพื่อพิมพ์")
                    PrintingPresenter.printById(context, transactionId)
                } else {
                    Log.d("ViewModel_SavePrint", "เป็นการ 'ขาย', ไม่ต้องพิมพ์บิล")
                }


                // ล้างตะกร้าหลังบันทึกและพิมพ์สำเร็จ
                clearCart(cartIndex)
                _uiState.update { it.copy(errorMessage = null) }

            }.onFailure { exception ->
                _uiState.update { it.copy(errorMessage = "บันทึกข้อมูลล้มเหลว: ${exception.message}") }
                Log.e("ViewModel_SavePrint", "Failed to save cart", exception)
            }
        }
    }

    private fun clearCart(cartIndex: Int) {
        _uiState.update { currentState ->
            when (cartIndex) {
                0 -> currentState.copy(cart1Items = emptyList(), cart1Total = 0.0)
                1 -> currentState.copy(cart2Items = emptyList(), cart2Total = 0.0)
                2 -> currentState.copy(
                    cart3Items = emptyList(),
                    cart3Total = 0.0
                ) //เผื่อตะกร้า 3 ในอนาคต
                else -> currentState
            }
        }
        Log.i("ViewModel_Save", "Cart $cartIndex has been cleared after successful transaction.")
    }

}

