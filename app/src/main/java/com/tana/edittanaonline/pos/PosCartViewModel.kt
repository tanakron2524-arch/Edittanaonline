package com.tana.edittanaonline.pos

import androidx.lifecycle.ViewModel

import com.tana.edittanaonline.product.Product
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

// ViewModel นี้จะจัดการแค่ตะกร้าและไดอะล็อกกรอกข้อมูล

class PosCartViewModel : ViewModel() {

    // ใช้ CartUiState ที่ import มาจาก PosState.kt
    private val _cartUiState = MutableStateFlow(CartUiState())
    val cartUiState: StateFlow<CartUiState> = _cartUiState.asStateFlow()

    // ใช้ ProductInputState ที่ import มาจาก PosState.kt
    private val _productInputState = MutableStateFlow(ProductInputState())
    val productInputState: StateFlow<ProductInputState> = _productInputState.asStateFlow()


    /**
     * Action 1: เมื่อผู้ใช้คลิกสินค้าจาก Grid -> เปิดไดอะล็อก
     */
    fun onProductSelectedForInput(product: Product) {
        _productInputState.value = ProductInputState(
            isDialogVisible = true,
            selectedProduct = product
        )
    }

    /**
     * Action 2: เมื่อผู้ใช้กดยืนยันจากไดอะล็อก Numpad -> เพิ่มสินค้าเข้าตะกร้าจริง
     */
    fun confirmAndAddToCart(weight: Double, pricePerUnit: Double) {
        val product = _productInputState.value.selectedProduct ?: return // ออกถ้าไม่มีสินค้าถูกเลือก

        val newCartItem = CartItem(
            baseProduct = product,
            displayName = product.name,
            actualWeight = weight,
            actualPricePerUnit = pricePerUnit,
            finalPrice = weight * pricePerUnit // คำนวณราคาสุดท้าย
        )

        _cartUiState.update { currentState ->
            val newCartItems = currentState.cartItems + newCartItem
            calculateTotals(newCartItems)
        }
        dismissInputDialog() // ปิดไดอะล็อกหลังเพิ่มสินค้าเสร็จ
    }

    /**
     * Action 3: เมื่อผู้ใช้กดยกเลิกจากไดอะล็อก
     */
    fun dismissInputDialog() {
        _productInputState.value = ProductInputState(isDialogVisible = false, selectedProduct = null)
    }

    /**
     * Action 4: เมื่อต้องการลบสินค้าออกจากตะกร้า
     */
    fun onRemoveFromCart(cartItemId: String) {
        _cartUiState.update { currentState ->
            val newCartItems = currentState.cartItems.filterNot { it.id == cartItemId }
            calculateTotals(newCartItems)
        }
    }

    fun onCheckout() {
        // TODO: Implement checkout logic
        println("Checkout button clicked! Total: ${_cartUiState.value.total}")
        _cartUiState.value = CartUiState() // ล้างตะกร้า
    }

    private fun calculateTotals(cartItems: List<CartItem>): CartUiState {
        val subtotal = cartItems.sumOf { it.finalPrice } // ใช้ finalPrice ที่คำนวณไว้แล้ว
        val discount = subtotal * 0.1 // ตัวอย่างส่วนลด 10%
        val total = subtotal - discount
        return CartUiState(
            cartItems = cartItems,
            subtotal = subtotal,
            discount = discount,
            total = total
        )
    }
}
