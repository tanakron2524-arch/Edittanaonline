package com.tana.edittanaonline.pos

import androidx.compose.ui.graphics.vector.ImageVector
import com.tana.edittanaonline.product.Product // << สำคัญมาก: import Product ตัวจริงจาก Firebase มาใช้
import java.util.UUID

/**
 * ศูนย์กลางของ Data Class ทั้งหมดที่ใช้ในการจัดการสถานะของหน้าจอ POS
 */

// 1. UI State หลักของหน้าแสดงรายการ (3 คอลัมน์ซ้าย)
data class PosUiState(
    val mainMenus: List<MainMenu> = emptyList(),
    val selectedMainMenu: MainMenu? = null,
    val selectedCategory: Category? = null,
    val displayedCategories: List<Category> = emptyList(),
    val displayedProducts: List<Product> = emptyList(),
    val searchQuery: String = "",
    val isLoading: Boolean = true
)

// 2. UI State หลักของหน้าตะกร้า (คอลัมน์ขวา)
data class CartUiState(
    val cartItems: List<CartItem> = emptyList(),
    val subtotal: Double = 0.0,
    val discount: Double = 0.0,
    val total: Double = 0.0
)

// 3. UI State สำหรับควบคุมไดอะล็อกกรอกข้อมูล
data class ProductInputState(
    val isDialogVisible: Boolean = false,
    val selectedProduct: Product? = null // สินค้าที่ถูกเลือกเพื่อรอกรอกข้อมูล
)


// --- Data Class ที่เป็นส่วนประกอบของ State ---

data class MainMenu(
    val id: String,
    val name: String,
    val icon: ImageVector,
    val categories: List<Category>
)

data class Category(
    val id: String,
    val name: String,
    val products: List<Product>
)

// Data Class สำหรับสินค้าในตะกร้าที่รองรับการขายตามน้ำหนัก
data class CartItem(
    val id: String = UUID.randomUUID().toString(), // ID เฉพาะของรายการในตะกร้า
    val baseProduct: Product,                      // สินค้าตั้งต้นที่ถูกเลือก
    val displayName: String,                       // ชื่อที่แสดงผล
    val actualWeight: Double,                      // น้ำหนักที่กรอกจริง
    val actualPricePerUnit: Double,                // ราคาต่อหน่วยที่กรอก
    val finalPrice: Double                         // ราคาสุดท้ายของรายการนี้
)

