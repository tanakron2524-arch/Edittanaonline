package com.example.edittana

//==================================================
// 1. สร้าง State สำหรับ CartViewModel
//==================================================

/**
 * Data class สำหรับเก็บสถานะของตะกร้าทั้งหมด
 */
data class CartUiState(
    // ตะกร้าที่ 1: ตะกร้าซื้อ (Purchase)
    val cart1Items: List<CartItem> = emptyList(),
    val cart1Total: Double = 0.0,

    // ตะกร้าที่ 2: ตะกร้าขาย (Sale)
    val cart2Items: List<CartItem> = emptyList(),
    val cart2Total: Double = 0.0,

    // ตะกร้าที่ 3: ตะกร้าพิเศษ (ราคา 1 บาท)
    val cart3Items: List<CartItem> = emptyList(),
    val cart3Total: Double = 0.0,

    // Index ของตะกร้าที่กำลังใช้งาน (0, 1, หรือ 2)
    val activeCartIndex: Int = 0,
    val errorMessage: String? = null
)


//==================================================
// 2. สร้าง CartViewModel
//==================================================
/*
class CartViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(CartUiState())
    val uiState = _uiState.asStateFlow()

    /**
     * ตั้งค่าตะกร้าที่กำลังใช้งาน (Active Cart)
     */
    fun setActiveCart(index: Int) {
        if (index in 0..2) {
            _uiState.update { it.copy(activeCartIndex = index) }
            Log.d("CartViewModel", "Active cart changed to index $index.")
        }
    }

    /**
     * เพิ่มสินค้าลงในตะกร้าเป้าหมาย
     * - ตะกร้า 0, 1: เช็คของซ้ำแล้วอัปเดตจำนวน
     * - ตะกร้า 2: เพิ่มเป็นรายการใหม่เสมอและราคา 1 บาท
     */
   fun addItemToCart(product: SerializableProduct, quantity: Double, targetCartIndex: Int) {
        _uiState.update { currentState ->

            val (currentCart, cartUpdater) = when (targetCartIndex) {
                0 -> currentState.cart1Items to { state: CartUiState, items: List<CartItem>, total: Double ->
                    state.copy(cart1Items = items, cart1Total = total)
                }
                1 -> currentState.cart2Items to { state: CartUiState, items: List<CartItem>, total: Double ->
                    state.copy(cart2Items = items, cart2Total = total)
                }
                2 -> currentState.cart3Items to { state: CartUiState, items: List<CartItem>, total: Double ->
                    state.copy(cart3Items = items, cart3Total = total)
                }
                else -> {
                    Log.e("CartViewModel", "Invalid targetCartIndex: $targetCartIndex")
                    return@update currentState
                }
            }

            val cartPrice = if (targetCartIndex == 2) 1.0 else product.price

            val existingCartItem = if (targetCartIndex != 2) {
                currentCart.find { it.productId == product.id }
            } else {
                null // สำหรับตะกร้า 3, ให้เป็น null เสมอเพื่อ "เพิ่มใหม่"
            }

            val updatedCart: List<CartItem>

            if (existingCartItem != null) {
                // กรณีอัปเดตของเดิม (สำหรับตะกร้า 0, 1)
                updatedCart = currentCart.map {
                    if (it.productId == existingCartItem.productId) {
                        val newQuantity = it.quantity + quantity
                        it.copy(
                            quantity = newQuantity,
                            total = (it.price * newQuantity)
                        )
                    } else {
                        it
                    }
                }
            } else {
                // กรณีเพิ่มของใหม่ (สำหรับตะกร้า 0, 1 ที่ไม่มีของ หรือตะกร้า 3 เสมอ)
                val newCartItem = CartItem(
                    id = UUID.randomUUID().toString(),
                    productId = product.id,
                    productName = product.name,
                    price = cartPrice,
                    quantity = quantity,
                    total = (cartPrice * quantity)
                )
                updatedCart = currentCart + newCartItem
            }

            val newTotal = updatedCart.sumOf { it.total }
            cartUpdater(currentState, updatedCart, newTotal)
        }
        Log.i("CartViewModel", "Added ${product.name} (qty: $quantity) to cart index $targetCartIndex")
    }

    /**
     * ล้างข้อมูลในตะกร้าที่กำหนด
     */
    fun clearCart(cartIndex: Int) {
        viewModelScope.launch {
            _uiState.update { currentState ->
                when (cartIndex) {
                    0 -> {
                        Log.i("CartViewModel", "Cart 1 (index 0) has been cleared.")
                        currentState.copy(cart1Items = emptyList(), cart1Total = 0.0)
                    }
                    1 -> {
                        Log.i("CartViewModel", "Cart 2 (index 1) has been cleared.")
                        currentState.copy(cart2Items = emptyList(), cart2Total = 0.0)
                    }
                    2 -> {
                        Log.i("CartViewModel", "Cart 3 (index 2) has been cleared.")
                        currentState.copy(cart3Items = emptyList(), cart3Total = 0.0)
                    }
                    else -> {
                        Log.w("CartViewModel", "Invalid cartIndex for clearing: $cartIndex")
                        currentState
                    }
                }
            }
        }
    }
}*/
