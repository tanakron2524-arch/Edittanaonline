package com.example.edittana



import CartItemRow
import android.content.res.Configuration.ORIENTATION_LANDSCAPE
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.edittana.forms.ProductFormDialog
import com.example.edittana.forms.QuantityPriceNumpadDialog
import com.example.edittana.forms.ThaiKeyboard
import java.io.File

/*
enum class EntryMode {
    SALE
    EXPENSE,
    FINANCIAL,

    //BUY
}*/

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuyScreen(
    productViewModel: ProductViewModel = viewModel(),
    cartViewModel: CartViewModel = viewModel(),
    onOpenDrawer: () -> Unit,
) {    // --- รับ State จาก ViewModel ทั้ง 2 ตัว ---
    val productUiState by productViewModel.uiState.collectAsState()
    val cartUiState by cartViewModel.uiState.collectAsState()

    // --- State ที่ใช้ควบคุม UI ภายในหน้านี้ ---
    var lastBillTotal by rememberSaveable { mutableDoubleStateOf(0.0) }
    var selectedCartTabIndex by rememberSaveable { mutableIntStateOf(0) }
    var showNumpadDialog by rememberSaveable { mutableStateOf(false) }
    var selectedProductForNumpad by remember { mutableStateOf<SerializableProduct?>(null) }
    var showSellerPaymentInfoDialog by remember { mutableStateOf(false) }
    var showRemoveConfirmDialog by remember { mutableStateOf(false) }
    var itemToRemoveState by remember { mutableStateOf<CartItem?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedPaymentMethodState by rememberSaveable { mutableStateOf("เงินสด") }
    var isKeyboardVisible by rememberSaveable { mutableStateOf(false) } // State สำหรับซ่อน/แสดงคีย์บอร์ด
    // --- Effect สำคัญ: สั่งให้กรองข้อมูลใหม่ทุกครั้งที่ "หมวดหมู่" เปลี่ยน ---
    LaunchedEffect(productUiState.selectedGroupBuy) {
        productViewModel.filterAndSearchProducts(searchQuery)
    }

    Scaffold { paddingValues ->
        Column(modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)) {
            Row(modifier = Modifier
                .fillMaxWidth()
                .weight(1f)) {

                // --- ส่วนซ้าย: หมวดหมู่ (ใช้ ProductViewModel) ---
                Column(
                    modifier = Modifier
                        .weight(0.20f)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp))
                ) {
                    CategoryFilterBuy(
                        categories = productUiState.uniqueGroups,
                        selectedCategoryBuy = productUiState.selectedGroupBuy,
                        onCategorySelected = { category ->
                            // เมื่อเลือกหมวดหมู่, แค่บอก ViewModel
                            // LaunchedEffect ข้างบนจะจัดการสั่งให้กรองข้อมูลเอง
                            productViewModel.selectGroupBuy(category)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp, horizontal = 8.dp)
                    )
                }

                // --- ส่วนกลาง: ค้นหาและแสดงสินค้า (แก้ไขปัญหาความหน่วงแล้ว) ---
                Column(
                    modifier = Modifier
                        .weight(0.65f)
                        .fillMaxHeight()
                        .padding(horizontal = 4.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { /* ควบคุมโดยคีย์บอร์ด */ },
                        label = { Text("ค้นหา...") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        readOnly = true,
                        trailingIcon = {
                            IconButton(onClick = { isKeyboardVisible = !isKeyboardVisible }) {
                                Icon(
                                    imageVector = Icons.Default.Keyboard,
                                    contentDescription = "ซ่อน/แสดงคีย์บอร์ด"
                                )
                            }
                        }
                    )

                    if (isKeyboardVisible) {
                        ThaiKeyboard(
                            text = searchQuery,
                            onTextChanged = { newText ->
                                searchQuery = newText
                                // เรียกใช้ฟังก์ชันที่ทำงานเร็วใน ViewModel
                                productViewModel.filterAndSearchProducts(newText)
                            },
                            onConfirm = { /* ไม่ต้องทำอะไร */ }
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    // โค้ดค้นหาที่ช้าๆ หายไปแล้ว, เราอ่านข้อมูลจาก State ของ ViewModel โดยตรง
                    Box(modifier = Modifier.weight(1f)) {
                        MyUiProductGrid(
                            products = productUiState.displayedProducts,
                            onProductClick = { productClicked ->
                                selectedProductForNumpad = productClicked
                                showNumpadDialog = true
                            },
                            onProductLongPress = { productToEdit ->
                                productViewModel.onEditProductRequest(productToEdit)
                            }
                        )

                        // --- ปุ่มบวก (+) สำหรับเพิ่มสินค้าใหม่ ---
                        FloatingActionButton(
                            onClick = {
                                // เรียก ViewModel เพื่อเปิดโหมด "เพิ่มสินค้าใหม่" (ส่ง null ไป)
                                productViewModel.onEditProductRequest(null)
                            },
                            modifier = Modifier
                                .align(Alignment.BottomEnd) // จัดให้อยู่มุมขวาล่าง
                                .padding(16.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "เพิ่มสินค้าใหม่")
                        }

                    }
                }

                // --- ส่วนขวา: ตะกร้า (ใช้ CartViewModel) ---
                Column(
                    modifier = Modifier
                        .weight(0.30f)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp))
                ) {
                    TabRow(selectedTabIndex = selectedCartTabIndex) {
                        Tab(
                            selected = selectedCartTabIndex == 0,
                            onClick = { selectedCartTabIndex = 0 },
                            text = { Text("ตะกร้า 1") })
                        Tab(
                            selected = selectedCartTabIndex == 1,
                            onClick = { selectedCartTabIndex = 1 },
                            text = { Text("ตะกร้า 2") })
                    }

                    // ข้อมูลมาจาก cartUiState
                    val activeCartItems =
                        if (selectedCartTabIndex == 0) cartUiState.cart1Items else cartUiState.cart2Items
                    val activeCartTotal =
                        if (selectedCartTabIndex == 0) cartUiState.cart1Total else cartUiState.cart2Total

                    Box(modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()) {
                        if (activeCartItems.isEmpty()) {
                            Text(
                                text = "ยอด: ฿${"%,.0f".format(lastBillTotal)}",
                                modifier = Modifier.align(Alignment.Center),
                                style = MaterialTheme.typography.bodyLarge,
                                textAlign = TextAlign.Center
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(vertical = 4.dp)
                            ) {
                                items(items = activeCartItems, key = { it.id }) { cartItem ->
                                    CartItemRow(
                                        cartItem = cartItem,
                                        onItemClicked = { clickedItem ->
                                            itemToRemoveState = clickedItem
                                            showRemoveConfirmDialog = true
                                        }
                                    )
                                }
                            }
                        }
                    }
                    Column(modifier = Modifier.padding(8.dp)) {
                        Button(
                            onClick = { showSellerPaymentInfoDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp), // เพิ่มความสูงให้ปุ่มดูดีขึ้น
                            enabled = activeCartItems.isNotEmpty(),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "คิดเงิน",
                                    style = MaterialTheme.typography.titleMedium // ขยายขนาดตัวอักษร
                                )
                                Text(
                                    text = "฿${"%,.0f".format(activeCartTotal)}",
                                    style = MaterialTheme.typography.titleMedium, // ขยายขนาดตัวอักษร
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    }
            }
        }
    }

    // --- ส่วนของ DIALOGS ---

    if (showNumpadDialog) {
        selectedProductForNumpad?.let { product ->
            QuantityPriceNumpadDialog(
                product = product,
                onDismiss = { showNumpadDialog = false },
                onConfirm = { quantity, price ->
                    // เรียก CartViewModel
                    cartViewModel.addItemToCart(product, quantity, price, selectedCartTabIndex)
                    showNumpadDialog = false
                    // เคลียร์ช่องค้นหาและบอก ProductViewModel ให้รีเฟรชลิสต์
                    searchQuery = ""
                    productViewModel.filterAndSearchProducts("")
                }
            )
        }
    }

    if (showSellerPaymentInfoDialog) {
        val activeCartItems =
            if (selectedCartTabIndex == 0) cartUiState.cart1Items else cartUiState.cart2Items
        val activeCartTotal =
            if (selectedCartTabIndex == 0) cartUiState.cart1Total else cartUiState.cart2Total

        ViewDialog(
            showDialog = true,
            itemsInCart = activeCartItems,
            currentTotal = activeCartTotal,
            paymentMethods = listOf("เงินสด", "โอน"),
            selectedPayment = selectedPaymentMethodState,
            status = "ซื้อ",
            onPaymentSelected = { selectedPaymentMethodState = it },
            onDismissRequest = { showSellerPaymentInfoDialog = false },
            onConfirm = { noteFromDialog, paymentFromDialog ->
                lastBillTotal = activeCartTotal
                showSellerPaymentInfoDialog = false
                // เรียก CartViewModel
                cartViewModel.saveAndPrintCart(
                    type = "ซื้อ",
                    note = noteFromDialog,
                    paymentMethod = paymentFromDialog,
                    cartIndex = selectedCartTabIndex
                )
            },
        )
    }

    if (showRemoveConfirmDialog && itemToRemoveState != null) {
        RemoveConfirmationDialog(
            itemName = itemToRemoveState!!.name,
            onConfirm = {
                // เรียก CartViewModel
                cartViewModel.removeItemFromCart(itemToRemoveState!!, selectedCartTabIndex)
                showRemoveConfirmDialog = false
                itemToRemoveState = null
            },
            onDismiss = {
                showRemoveConfirmDialog = false
                itemToRemoveState = null
            }
        )
    }

    // ไดอะล็อกแก้ไขสินค้า (ใช้ ProductViewModel)
    if (productUiState.showEditProductDialog) {
        ProductFormDialog(
            productToEdit = productUiState.productToEdit,
            availableCategories = productUiState.uniqueGroups,
            onDismissRequest = { productViewModel.onDismissEditProductDialog() },
            onConfirmClick = { id, nickname, name, price, group, imageUrl ->
                // --- VVVVVV เติมโค้ดส่วนนี้เข้าไปครับ VVVVVV ---
                val priceDouble = price.toDoubleOrNull() ?: 0.0
                if (productUiState.productToEdit != null) {
                    // โหมดแก้ไข (จากการกดค้าง)
                    productViewModel.updateProduct(
                        SerializableProduct(
                            id = productUiState.productToEdit!!.id,
                            nickname = nickname,
                            name = name,
                            price = priceDouble,
                            group = group.ifBlank { null },
                            imageUrl = imageUrl.ifBlank { null }
                        )
                    )
                }
                // --- ^^^^^^ สิ้นสุดการเติมโค้ด ^^^^^^ ---
            },
            onAddNewCategory = { newCategoryName ->
                productViewModel.addNewCategory(newCategoryName)
            }
        )
    }
}
@Composable
fun CategoryFilterBuy(
    categories: List<String>,
    selectedCategoryBuy: String?, // null means "All"
    onCategorySelected: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (categories.isEmpty()) {
        Text("กำลังโหลดหมวดหมู่...", modifier = modifier.padding(horizontal = 16.dp)) // Apply modifier here too
        return
    }
    LazyColumn(
        modifier = modifier.fillMaxHeight(), // ทำให้เลื่อนได้เต็มความสูงของพื้นที่ที่ได้รับ
        contentPadding = PaddingValues(all = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp) // เพิ่มระยะห่างระหว่างปุ่ม
    ) {
        // เพิ่ม "ทั้งหมด" เข้าไปในรายการเสมอ
        val allCategories = listOf("ทั้งหมด") + categories.filter { it != "ทั้งหมด" }

        items(items = allCategories, key = { it }) { category ->
            val actualCategoryToSelect = if (category == "ทั้งหมด") null else category
            val isSelected = selectedCategoryBuy == actualCategoryToSelect

            // --- นี่คือส่วนที่เปลี่ยนจาก FilterChip เป็น Card ---
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onCategorySelected(actualCategoryToSelect) },
                shape = RoundedCornerShape(8.dp), // ทำให้ขอบมน
                elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 4.dp else 1.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant

                ) ,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Text(
                    text = category,
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    textAlign = TextAlign.Center,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    style = MaterialTheme.typography.titleLarge,

                )
            }
        }
    }
}

@Composable
private fun MyUiProductGrid(
    products: List<SerializableProduct>, // <--- เปลี่ยนตรงนี้
    onProductClick: (SerializableProduct) -> Unit, // <--- และตรงนี้
    onProductLongPress: (SerializableProduct) -> Unit,  // <<< *** 1. เพิ่มพารามิเตอร์นี้เข้าไปในนิยามของ MyUiProductGrid ***
) {
    val configuration = LocalConfiguration.current

    // 2. ตรวจสอบ Orientation ของหน้าจอ
    val gridColumns = if (configuration.orientation == ORIENTATION_LANDSCAPE) {
        // ถ้าเป็นแนวนอน (Landscape)
        3
    } else {
        // ถ้าเป็นแนวตั้ง (Portrait)
        2
    }
    if (products.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("ไม่พบสินค้าในหมวดหมู่นี้", textAlign = TextAlign.Center)
        }
        return
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(gridColumns),
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp),
        //contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 16.dp), // เพิ่ม bottom padding เผื่อ FAB
        verticalArrangement = Arrangement.spacedBy(5.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        items(products, key = { it.id }) { product ->
            MyUiProductItem(
               product = product,
                onItemClick = { onProductClick(product) },
                onItemLongPress = { onProductLongPress(product) } // <<<--- ส่ง product ให้ lambda นี้
            )
        }
    }
}

@Composable
private fun MyUiProductItem(
    product: SerializableProduct,
    onItemClick: () -> Unit,
    onItemLongPress: () -> Unit, // <<--- (1) Lambda ใหม่สำหรับการกดค้าง
    modifier: Modifier = Modifier, // เพิ่ม modifier parameter
) {
    Card(
        modifier = modifier
            .fillMaxWidth()

            .combinedClickable(
                onClick = onItemClick,
                onLongClick = onItemLongPress // <<<--- (A2) ตรวจสอบว่าใช้ onItemLongPress ที่นี่ และชื่อถูกต้อง
            ),
        shape = RoundedCornerShape(8.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline) // <<< ผมเพิ่มแค่บรรทัดนี้ครับ
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(all = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val imageModifier = Modifier
                .size(80.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
            if (product.imageUrl != null && product.imageUrl.isNotBlank()) {
                AsyncImage(
                    model = try { File(product.imageUrl) } catch (e: Exception) { R.drawable.placeholder_image },
                    contentDescription = "รูปภาพสินค้า ${product.name}",
                    contentScale = ContentScale.Crop,
                    modifier = imageModifier
                )
            } else {
                Box(
                    modifier = imageModifier,
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.AddPhotoAlternate,
                        contentDescription = "ไม่มีรูปภาพสินค้า",
                        modifier = Modifier.size(32.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))

            // --- 4. ปรับการแสดงผลราคา ---
            val priceText = if (product.price % 1 == 0.0) { // ตรวจสอบว่าเป็นจำนวนเต็มหรือไม่
                " %,.0f ".format(product.price) // แสดงเป็นจำนวนเต็ม
            } else {
                " %,.1f ".format(product.price) // แสดงทศนิยม 2 ตำแหน่ง (หรือตามจริงถ้าต้องการ format อื่น)
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp) // <<-- เพิ่มบรรทัดนี้
            ) {
                Text(
                    text = product.nickname,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text =priceText,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,

                )
            }
        }
    }
}