package com.tana.edittanaonline

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.tana.edittanaonline.bill.PrinterHelper
import com.tana.edittanaonline.data.Bill
import com.tana.edittanaonline.data.BillItem
import com.tana.edittanaonline.data.BillsRepository
import com.tana.edittanaonline.data.FirebaseBillsRepository
import com.tana.edittanaonline.product.Product
import com.tana.edittanaonline.setting.SettingsManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.chrono.ThaiBuddhistChronology
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Locale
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
    val isLoading: Boolean = false,
    val cart1Items: List<CartItem> = emptyList(),
    val cart1Total: Double = 0.0,
    val cart2Items: List<CartItem> = emptyList(),
    val cart2Total: Double = 0.0,
    val errorMessage: String? = null

)


class CartViewModel(private val billsRepository: BillsRepository, private val application: Application) : ViewModel() {

    private val _uiState = MutableStateFlow(CartUiState())
    val uiState: StateFlow<CartUiState> = _uiState.asStateFlow()

    private val settingsManager = SettingsManager(application)

    private val thaiDateDisplay =
        DateTimeFormatter.ofPattern("dd MM yy", Locale.forLanguageTag("th"))
            .withChronology(ThaiBuddhistChronology.INSTANCE) // <--- เพิ่มบรรทัดนี้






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

    fun addAndSaveToCart2(product: Product, quantity: Double, type: String, note: String, paymentMethod: String) {
        if (quantity <= 0) {
            _uiState.update { it.copy(errorMessage = "จำนวนไม่ถูกต้อง") }
            return
        }

        val priceForBill =if( type=="จ่าย" ||  type=="ซื้อ") -quantity  else quantity
        val quantityForBill = 1.0

        val tempCartItem = CartItem(
            id = product.id,
            productId = product.id,
            name = product.name,
            price = priceForBill,
            quantity = quantityForBill,
            total =  priceForBill
        )

        saveAndPrintCart(
            type = type,
            note = note,
            paymentMethod = paymentMethod,
            itemsToSave = listOf(tempCartItem), // Save just this one item
            totalToSave = tempCartItem.total,
            cartIndexToClear = null // Don't clear a main cart
        )
        val message = "บันทึก '$type' - ${product.name} ยอด ${tempCartItem.total} บาท สำเร็จ"
        Toast.makeText(application, message, Toast.LENGTH_LONG).show()
    }


    fun saveAndPrintCart(type: String, note: String, paymentMethod: String, cartIndex: Int) {
        val (items, total) = if (cartIndex == 0) {
            _uiState.value.cart1Items to _uiState.value.cart1Total
        } else {
            _uiState.value.cart2Items to _uiState.value.cart2Total
        }
        saveAndPrintCart(type, note, paymentMethod, items, total, cartIndex)
    }
    fun printBill(receiptBitmap: Bitmap) {
        viewModelScope.launch(Dispatchers.IO) {
            val shouldAutoPrint = settingsManager.getAutoPrint()
            if (shouldAutoPrint) {
                try {
                    // เรียกใช้ helper `printBitmap` เพื่อส่งคำสั่งพิมพ์
                    PrinterHelper.printBitmap(application, receiptBitmap)
                    Log.i("CartViewModel", "ส่งคำสั่งพิมพ์ใบเสร็จสำเร็จ")
                } catch (printError: Exception) {
                    Log.e("CartViewModel", "การพิมพ์ใบเสร็จล้มเหลว", printError)
                    _uiState.update { it.copy(errorMessage = "พิมพ์ใบเสร็จล้มเหลว: ${printError.message}") }
                }
            } else {
                Log.i("CartViewModel", "การพิมพ์อัตโนมัติถูกปิดไว้")
            }
        }
    }
    fun printAndSaveBill(
        type: String,
        note: String,
        paymentMethod: String,
        cartIndex: Int,
        receiptBitmap: Bitmap
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            // --- 1. Save Bill Data to Database (Always) ---
            saveAndPrintCart(type, note, paymentMethod, cartIndex)

            // --- 2. Attempt to Print (if enabled) ---
            val shouldAutoPrint =
                settingsManager.getAutoPrint() // สมมติว่าเป็น suspend function หรือ blocking get
            if (shouldAutoPrint) {
                try {
                    // ใช้ helper หรือ presenter ที่คุณสร้างไว้
                    PrinterHelper.printBitmap(application, receiptBitmap)
                    Log.i("CartViewModel", "ส่งคำสั่งพิมพ์ใบเสร็จสำเร็จ")
                } catch (printError: Exception) {
                    Log.e("CartViewModel", "การพิมพ์ใบเสร็จล้มเหลว", printError)
                    _uiState.update { it.copy(errorMessage = "พิมพ์ใบเสร็จล้มเหลว: ${printError.message}") }
                }
            }
        }
    }
    private fun saveAndPrintCart(
        type: String, 
        note: String, 
        paymentMethod: String, 
        itemsToSave: List<CartItem>, 
        totalToSave: Double,
        cartIndexToClear: Int?
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            if (itemsToSave.isEmpty()) {
                _uiState.update { it.copy(errorMessage = "ตะกร้าว่างเปล่า") }
                return@launch
            }

            try {
                val currentTime = System.currentTimeMillis()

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

                val maxNote = billsRepository.getMaxNoteForToday(startOfDay, endOfDay) ?: 0
                val newNote = (maxNote + 1).toString()

                val newBill = Bill(
                    timestamp = currentTime,
                    sumTotal = if (type == "จ่าย" || type == "ซื้อ") -totalToSave else totalToSave,
                    payment = paymentMethod,
                    status = type,
                    note = note.ifBlank { newNote }
                )

                val billItems = itemsToSave.map { cartItem ->
                    BillItem(
                        productId = cartItem.productId,
                        name = cartItem.name,
                        price = cartItem.price,
                        quantity = cartItem.quantity,
                        timestamp = currentTime,
                        lineTotal = if (type == "จ่าย" || type == "ซื้อ") -cartItem.total else cartItem.total
                    )
                }
                
                val savedBillId = billsRepository.insertBill(newBill, billItems)
                
                val shouldAutoPrint = settingsManager.getAutoPrint()
                if (shouldAutoPrint && type.equals("ซื้อ", ignoreCase = true)) {
                     if (savedBillId.isNotBlank()) {
                      //  PrintingPresenter.printBill(application, savedBillId)
                    }
                }

                if (cartIndexToClear != null) {
                    clearCart(cartIndexToClear)
                }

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

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as Application)
                val firestore = FirebaseFirestore.getInstance().apply {
                    firestoreSettings = FirebaseFirestoreSettings.Builder()
                        .setPersistenceEnabled(true)
                        .build()
                }
                val billsRepository = FirebaseBillsRepository(firestore)
                CartViewModel(billsRepository, application)
            }
        }
    }
}
