package com.example.edittana

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.edittana.setting.SettingsManager // <<< เพิ่ม import
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.floor

// ... (Data class CartItem และ CartUiState ยังเหมือนเดิม) ...
data class CartItem(
    val id: String,
    val productId: String,
    val name: String,
    val price: Double,
    var quantity: Double,
    var total: Double
)

data class CartUiState(
    val cart1Items: List<CartItem> = emptyList(),
    val cart1Total: Double = 0.0,
    val cart2Items: List<CartItem> = emptyList(),
    val cart2Total: Double = 0.0,
    val errorMessage: String? = null
)


class CartViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(CartUiState())
    val uiState: StateFlow<CartUiState> = _uiState.asStateFlow()

    // --- 1. ให้ CartViewModel รู้จัก SettingsManager ---
    private val settingsManager = SettingsManager(application)

    // ... (ฟังก์ชัน addItemToCart และ removeItemFromCart ยังเหมือนเดิม) ...
    fun addItemToCart(product: SerializableProduct, quantity: Double, price: Double, targetCartIndex: Int) {
        _uiState.update { currentState ->
            val currentCartItems = if (targetCartIndex == 0) currentState.cart1Items else currentState.cart2Items
            val cartItemId = "${product.id}_${price}"
            val existingItem = currentCartItems.find { it.id == cartItemId }

            val updatedCartItems = if (existingItem != null) {
                currentCartItems.map {
                    if (it.id == cartItemId) {
                        val newQuantity = it.quantity + quantity
                        it.copy(
                            quantity = newQuantity,
                            total = floor(it.price * newQuantity)
                        )
                    } else {
                        it
                    }
                }
            } else {
                val newItem = CartItem(
                    id = cartItemId,
                    productId = product.id,
                    name = product.name,
                    price = price,
                    quantity = quantity,
                    total = floor(price * quantity)
                )
                currentCartItems + newItem
            }

            val newTotal = updatedCartItems.sumOf { it.total }

            if (targetCartIndex == 0) {
                currentState.copy(cart1Items = updatedCartItems, cart1Total = newTotal)
            } else {
                currentState.copy(cart2Items = updatedCartItems, cart2Total = newTotal)
            }
        }
    }

    fun removeItemFromCart(itemToRemove: CartItem, targetCartIndex: Int) {
        _uiState.update { currentState ->
            val currentCartItems = if (targetCartIndex == 0) currentState.cart1Items else currentState.cart2Items
            val updatedCartItems = currentCartItems.filter { it.id != itemToRemove.id }
            val newTotal = updatedCartItems.sumOf { it.total }

            if (targetCartIndex == 0) {
                currentState.copy(cart1Items = updatedCartItems, cart1Total = newTotal)
            } else {
                currentState.copy(cart2Items = updatedCartItems, cart2Total = newTotal)
            }
        }
    }


    /**
     * ฟังก์ชันบันทึกและพิมพ์ (เวอร์ชันที่เช็ค autoPrint แล้ว)
     */
    fun saveAndPrintCart(type: String, note: String, paymentMethod: String, cartIndex: Int) {
        viewModelScope.launch {
            val (itemsToSave, totalToSave) = if (cartIndex == 0) {
                _uiState.value.cart1Items to _uiState.value.cart1Total
            } else {
                _uiState.value.cart2Items to _uiState.value.cart2Total
            }

            if (itemsToSave.isEmpty()) {
                _uiState.update { it.copy(errorMessage = "ตะกร้าว่างเปล่า") }
                return@launch
            }

            val context = getApplication<Application>().applicationContext

            val saveResult = CsvJsonHelper.saveTransactionJsonL(
                context = context,
                transactionType = type,
                relatedParty = note,
                paymentMethod = paymentMethod,
                cartItems = itemsToSave,
                cartTotal = totalToSave
            )

            saveResult.onSuccess { transactionId ->
                Log.i("CartViewModel", "บันทึกข้อมูลสำเร็จ ID: $transactionId")

                // --- 2. อ่านค่าและเพิ่มเงื่อนไขการพิมพ์ ---
                val shouldAutoPrint = settingsManager.getAutoPrint()
                if (type.equals("ซื้อ", ignoreCase = true) && shouldAutoPrint) {
                    Log.d("CartViewModel", "Auto-print is ON. กำลังสั่งพิมพ์สำหรับ ID: $transactionId")
                    // PrintingPresenter.printById(context, transactionId) // <-- ถ้าจะใช้งานจริง ให้เอาคอมเมนต์นี้ออก
                } else {
                    Log.d("CartViewModel", "ข้ามการพิมพ์: Type=$type, AutoPrint=$shouldAutoPrint")
                }

                clearCart(cartIndex)

            }.onFailure { exception ->
                Log.e("CartViewModel", "บันทึกข้อมูลล้มเหลว", exception)
                _uiState.update { it.copy(errorMessage = "บันทึกข้อมูลล้มเหลว: ${exception.message}") }
            }
        }
    }

    private fun clearCart(cartIndex: Int) {
        _uiState.update { currentState ->
            if (cartIndex == 0) {
                currentState.copy(cart1Items = emptyList(), cart1Total = 0.0)
            } else {
                currentState.copy(cart2Items = emptyList(), cart2Total = 0.0)
            }
        }
    }
}