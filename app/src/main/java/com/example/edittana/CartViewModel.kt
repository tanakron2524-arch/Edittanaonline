package com.example.edittana

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.edittana.bill.PrintingPresenter
import com.example.edittana.data.Bill
import com.example.edittana.data.BillDao
import com.example.edittana.data.BillItem
import com.example.edittana.product.Product
import com.example.edittana.setting.SettingsManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.floor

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


class CartViewModel(application: Application, private val billDao: BillDao) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(CartUiState())
    val uiState: StateFlow<CartUiState> = _uiState.asStateFlow()

    private val settingsManager = SettingsManager(application)

    fun addItemToCart(product: Product, quantity: Double, price: Double, targetCartIndex: Int) {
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
     * Adds a single item to cart 2's state and immediately saves it as a bill.
     */
    fun addAndSaveToCart2(product: Product, quantity: Double, type: String, note: String, paymentMethod: String) {
        if (quantity <= 0) {
            _uiState.update { it.copy(errorMessage = "จำนวนไม่ถูกต้อง") }
            return
        }

        val newItem = CartItem(
            id = "${product.id}_${product.price}", // Create a temporary unique ID
            productId = product.id,
            name = product.name,
            price = quantity,
            quantity = 1.0,
            total = quantity
        )

        // Update the state to momentarily show the item in cart 2
        _uiState.update {
            it.copy(cart2Items = listOf(newItem), cart2Total = newItem.total)
        }

        // Immediately call save and print for cart 2
        saveAndPrintCart(type, note, paymentMethod, 2)
    }

    fun saveAndPrintCart(type: String, note: String, paymentMethod: String, cartIndex: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val (itemsToSave, totalToSave) = if (cartIndex == 0) {
                _uiState.value.cart1Items to _uiState.value.cart1Total
            } else {
                _uiState.value.cart2Items to _uiState.value.cart2Total
            }

            if (itemsToSave.isEmpty()) {
                _uiState.update { it.copy(errorMessage = "ตะกร้าว่างเปล่า") }
                return@launch
            }

            try {
                val currentTime = System.currentTimeMillis()

                // --- Get Daily Transaction Index ---
                val calendar = Calendar.getInstance().apply {
                    timeInMillis = currentTime
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val startOfDay = calendar.timeInMillis
                calendar.add(Calendar.DAY_OF_YEAR, 1)
                val endOfDay = calendar.timeInMillis

                val maxNote = billDao.getMaxNoteForToday(startOfDay, endOfDay) ?: 0
                val newNote = (maxNote + 1).toString()
                // --- End of Get Daily Transaction Index ---

                val newBill = Bill(
                    timestamp = currentTime,
                    sumTotal = if (type == "จ่าย" || type == "ซื้อ") -totalToSave else totalToSave,
                    payment = paymentMethod,
                    status = type,
                    note = newNote
                )

                val newBillId = billDao.insertBill(newBill).toInt()

                val billItems = itemsToSave.map { cartItem ->
                    BillItem(
                        billOwnerId = newBillId,
                        productId = cartItem.productId,
                        name = cartItem.name,
                        price = cartItem.price,
                        quantity = cartItem.quantity,
                        timestamp = currentTime,
                        lineTotal = cartItem.total
                    )
                }

                billDao.insertBillItems(billItems)

                Log.i("CartViewModel", "บันทึกข้อมูลสำเร็จ ID: $newBillId, ลำดับของวัน: $newNote")

                val shouldAutoPrint = settingsManager.getAutoPrint()
                if (shouldAutoPrint && type.equals("ซื้อ", ignoreCase = true)) {
                    PrintingPresenter.printBill(getApplication(), newBillId)
                }

                clearCart(cartIndex)

            } catch (e: Exception) {
                Log.e("CartViewModel", "บันทึกข้อมูลล้มเหลว", e)
                _uiState.update { it.copy(errorMessage = "บันทึกข้อมูลล้มเหลว: ${e.message}") }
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

class CartViewModelFactory(private val application: Application, private val billDao: BillDao) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CartViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return CartViewModel(application, billDao) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
