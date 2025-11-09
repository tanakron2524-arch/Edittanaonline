package com.tana.edittanaonline.pos

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search // Import ไอคอน Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tana.edittanaonline.product.Product

/**
 * หน้าจอ POS หลักที่ประกอบร่างทุกอย่างเข้าด้วยกัน
 */
@Composable
fun PosScreen(
    posViewModel: PosViewModel = viewModel(),
    cartViewModel: PosCartViewModel = viewModel(),
    onOpenDrawer: () -> Unit = {} // เพิ่ม onOpenDrawer เข้ามา
) {
    val posState by posViewModel.uiState.collectAsState()
    val cartState by cartViewModel.cartUiState.collectAsState()
    val inputState by cartViewModel.productInputState.collectAsState()

    // --- State สำหรับไดอะล็อก Numpad ของ "เงิน" ---
    var showMoneyDialog by remember { mutableStateOf(false) }

    // *** เพิ่ม Logic ใหม่: เมื่อเมนู "เงิน" ถูกเลือก ให้เปิดไดอะล็อก Numpad ***
    // LaunchedEffect จะทำงานแค่ครั้งเดียวเมื่อ selectedMainMenu เปลี่ยนเป็น "menu_money"
    LaunchedEffect(posState.selectedMainMenu) {
        if (posState.selectedMainMenu?.id == "menu_money") {
            showMoneyDialog = true
        }
    }

    // --- ส่วนแสดงไดอะล็อก ---

    // 1. ไดอะล็อกสำหรับ "เงิน"
    if (showMoneyDialog) {
        MoneyInputDialog(
            onDismiss = {
                showMoneyDialog = false
                // เมื่อปิดไดอะล็อก ให้เลือกกลับไปที่เมนู "ซื้อ" เพื่อไม่ให้ปุ่มเงินค้างอยู่
                posViewModel.onMainMenuSelected(posState.mainMenus.first { it.id == "menu_buy" })
            },
            onConfirm = { amount ->
                // TODO: จัดการ Logic การเพิ่มเงินเข้าลิ้นชัก (อาจจะต้องสร้าง ViewModel ใหม่สำหรับจัดการลิ้นชัก)
                println("เพิ่มเงินเข้าลิ้นชัก: $amount")
                showMoneyDialog = false
                posViewModel.onMainMenuSelected(posState.mainMenus.first { it.id == "menu_buy" })
            }
        )
    }

    // 2. ไดอะล็อกสำหรับ "สินค้า"
    if (inputState.isDialogVisible) {
        ProductInputDialog(
            product = inputState.selectedProduct,
            onDismiss = { cartViewModel.dismissInputDialog() },
            onConfirm = { weight, price -> cartViewModel.confirmAndAddToCart(weight, price) }
        )
    }

    // --- ส่วนแสดง UI หลัก ---
    Box(modifier = Modifier.fillMaxSize()) {
        if (posState.isLoading) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        } else {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(8.dp)
            ) {
                // --- Column 1: Menu ---
                Column(modifier = Modifier.weight(0.15f).fillMaxHeight().padding(horizontal = 4.dp)) {
                    PosColumn(title = "เมนู") {
                        MenuIcons(
                            menus = posState.mainMenus,
                            selectedMenu = posState.selectedMainMenu,
                            onMenuClick = { posViewModel.onMainMenuSelected(it) }
                        )
                    }
                }

                // --- Column 2: Categories ---
                Column(modifier = Modifier.weight(0.4f).fillMaxHeight().padding(horizontal = 8.dp)) {
                    PosColumn(title = "หมวดหมู่") {
                        CategoryList(
                            categories = posState.displayedCategories,
                            selectedCategory = posState.selectedCategory,
                            onCategoryClick = { posViewModel.onCategorySelected(it) }
                        )
                    }
                }

                // --- Column 3: Products ---
                Column(modifier = Modifier.weight(1.0f).fillMaxHeight().padding(horizontal = 8.dp)) {
                    ProductColumnWithSearch(
                        products = posState.displayedProducts,
                        searchQuery = posState.searchQuery,
                        onSearchQueryChanged = { posViewModel.onSearchQueryChanged(it) },
                        onProductClick = { cartViewModel.onProductSelectedForInput(it) }
                    )
                }

                // --- Column 4: Cart & Summary ---
                Column(modifier = Modifier.weight(0.75f).fillMaxHeight().padding(horizontal = 8.dp)) {
                    PosColumn(title = "ตะกร้า") {
                        CartAndSummary(
                            cartState = cartState,
                            onCheckout = { cartViewModel.onCheckout() },
                            onRemoveItem = { cartViewModel.onRemoveFromCart(it) }
                        )
                    }
                }
            }
        }
    }
}


// *** เพิ่ม Composable ใหม่สำหรับไดอะล็อก "เงิน" ***
@Composable
fun MoneyInputDialog(
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    // นี่คือโครงที่คุณสามารถเข้าไปสร้าง Numpad ของคุณเองได้
    // ตอนนี้จะใช้ TextField ไปก่อนเพื่อทดสอบ Flow
    var amount by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("จัดการเงินในลิ้นชัก") },
        text = {
            // ในอนาคต คุณจะเปลี่ยนส่วนนี้เป็น Numpad ที่คุณสร้างเอง
            Column {
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("จำนวนเงิน") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                // Spacer(Modifier.height(16.dp))
                // YourNumpadComposable(onNumberClick = { num -> amount += num })
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(amount.toDoubleOrNull() ?: 0.0) }) {
                Text("ยืนยัน")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("ยกเลิก") }
        }
    )
}

// โค้ดส่วนที่เหลือทั้งหมดสามารถใช้ของเดิมได้เลย ไม่ต้องแก้ไข

@Composable
fun ProductInputDialog(
    product: Product?,
    onDismiss: () -> Unit,
    onConfirm: (weight: Double, pricePerUnit: Double) -> Unit
) {
    if (product == null) return

    var weight by remember { mutableStateOf("1.0") }
    var pricePerUnit by remember { mutableStateOf(product.price.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("เพิ่ม: ${product.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = weight,
                    onValueChange = { weight = it },
                    label = { Text("น้ำหนัก / จำนวน") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(
                    value = pricePerUnit,
                    onValueChange = { pricePerUnit = it },
                    label = { Text("ราคา / หน่วย") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val weightValue = weight.toDoubleOrNull() ?: 0.0
                    val priceValue = pricePerUnit.toDoubleOrNull() ?: 0.0
                    if (weightValue > 0 && priceValue >= 0) {
                        onConfirm(weightValue, priceValue)
                    }
                }
            ) { Text("ยืนยัน") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("ยกเลิก") }
        }
    )
}

@Composable
fun CartAndSummary(
    cartState: CartUiState,
    onCheckout: () -> Unit,
    onRemoveItem: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxHeight()) {
        Box(modifier = Modifier.weight(1f)) {
            CartList(cartItems = cartState.cartItems, onRemoveItem = onRemoveItem)
        }
        PaymentSummary(cartState = cartState, onCheckout = onCheckout)
    }
}

@Composable
fun CartList(cartItems: List<CartItem>, onRemoveItem: (String) -> Unit) {
    if (cartItems.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("ตะกร้าว่าง", style = MaterialTheme.typography.bodyLarge)
        }
    } else {
        LazyColumn {
            items(cartItems, key = { it.id }) { cartItem ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(cartItem.displayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "%.2f x ฿%.2f".format(cartItem.actualWeight, cartItem.actualPricePerUnit),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Text(
                        "฿${"%.2f".format(cartItem.finalPrice)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                    IconButton(onClick = { onRemoveItem(cartItem.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Remove item", tint = MaterialTheme.colorScheme.error)
                    }
                }
                Divider()
            }
        }
    }
}

@Composable
fun ProductColumnWithSearch(
    products: List<Product>,
    searchQuery: String,
    onSearchQueryChanged: (String) -> Unit,
    onProductClick: (Product) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxSize(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "สินค้า",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(0.3f)
                )
                Spacer(modifier = Modifier.width(16.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChanged,
                    modifier = Modifier
                        .weight(0.7f)
                        .height(50.dp),
                    placeholder = { Text("ค้นหา...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search Icon") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    )
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Divider()
            Spacer(modifier = Modifier.height(12.dp))
            ProductGrid(products = products, onProductClick = onProductClick)
        }
    }
}


@Composable
fun PosColumn(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxSize(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))
            Divider()
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
fun MenuIcons(
    menus: List<MainMenu>,
    selectedMenu: MainMenu?,
    onMenuClick: (MainMenu) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        menus.forEach { menu ->
            val tint = if (selectedMenu?.id == menu.id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            IconButton(onClick = { onMenuClick(menu) }) {
                Icon(
                    imageVector = menu.icon,
                    contentDescription = menu.name,
                    modifier = Modifier.size(28.dp),
                    tint = tint
                )
            }
        }
    }
}

@Composable
fun CategoryList(
    categories: List<Category>,
    selectedCategory: Category?,
    onCategoryClick: (Category) -> Unit
) {
    if (categories.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("ไม่มีหมวดหมู่", style = MaterialTheme.typography.bodyLarge)
        }
        return
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(categories) { category ->
            val isSelected = selectedCategory?.id == category.id
            val buttonColors = if (isSelected) {
                ButtonDefaults.buttonColors()
            } else {
                ButtonDefaults.outlinedButtonColors()
            }
            val buttonBorder = if (isSelected) null else ButtonDefaults.outlinedButtonBorder

            Button(
                onClick = { onCategoryClick(category) },
                modifier = Modifier.fillMaxWidth(),
                colors = buttonColors,
                border = buttonBorder
            ) {
                Text(category.name)
            }
        }
    }
}

@Composable
fun ProductGrid(
    products: List<Product>,
    onProductClick: (Product) -> Unit
) {
    if (products.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("ไม่พบสินค้า", style = MaterialTheme.typography.bodyLarge)
        }
    } else {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 120.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(products, key = { it.id }) { product ->
                Card(
                    onClick = { onProductClick(product) },
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = product.name,
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodySmall,
                            minLines = 2,
                            maxLines = 2
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "฿${"%.2f".format(product.price)}",
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}


@Composable
fun PaymentSummary(
    cartState: CartUiState,
    onCheckout: () -> Unit
) {
    Column {
        Divider(modifier = Modifier.padding(vertical = 8.dp))
        SummaryRow("ยอดรวม:", "฿${"%.2f".format(cartState.subtotal)}")
        SummaryRow("ส่วนลด:", "-฿${"%.2f".format(cartState.discount)}")
        SummaryRow("ยอดสุทธิ:", "฿${"%.2f".format(cartState.total)}", isTotal = true)

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onCheckout,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            enabled = cartState.cartItems.isNotEmpty()
        ) {
            Text("ชำระเงิน", fontSize = 18.sp)
        }
    }
}

@Composable
fun SummaryRow(label: String, value: String, isTotal: Boolean = false) {
    val textStyle = if (isTotal) MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold) else MaterialTheme.typography.bodyLarge
    val valueColor = if (isTotal) textStyle.color else MaterialTheme.colorScheme.primary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = textStyle)
        Text(value, style = textStyle.copy(color = valueColor))
    }
}

// Preview อาจจะแสดงผลไม่สมบูรณ์เท่าไหร่ แต่ไม่ทำให้แอปแครช
@Preview(showBackground = true, device = "spec:width=1920dp,height=1080dp,dpi=240")
@Composable
fun PosScreenPreview() {
    MaterialTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Preview works, run on device for full functionality.")
            }
        }
    }
}
