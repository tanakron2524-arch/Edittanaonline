package com.tana.edittanaonline

//import CartItemRow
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.tana.edittanaonline.bill.CaptureBuyDialog
import com.tana.edittanaonline.forms.ProductFormDialog
import com.tana.edittanaonline.forms.QuantityPriceNumpadDialog
import com.tana.edittanaonline.forms.ThaiKeyboard
import com.tana.edittanaonline.product.Product
import com.tana.edittanaonline.product.ProductViewModel
import com.tana.edittanaonline.setting.SettingViewModel
import java.io.File
import java.text.DecimalFormat
import java.text.Format

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuyScreen(
    onOpenDrawer: () -> Unit,
    settingViewModel: SettingViewModel = viewModel(factory = SettingViewModel.Factory) // Added
) {
    val productViewModel: ProductViewModel = viewModel(factory = ProductViewModel.Factory)
    val cartViewModel: CartViewModel = viewModel(factory = CartViewModel.Factory)
    val settingsUiState by settingViewModel.uiState.collectAsState() // Added
    val productUiState by productViewModel.uiState.collectAsState()
    val cartUiState by cartViewModel.uiState.collectAsState()

    var triggerCapture by remember { mutableStateOf(false) } // <--- สร้าง State "ไกปืน"
    var lastBillTotal by rememberSaveable { mutableDoubleStateOf(0.0) }
    var selectedCartTabIndex by rememberSaveable { mutableIntStateOf(0) }
    var showNumpadDialog by rememberSaveable { mutableStateOf(false) }
    var selectedProductForNumpad by remember { mutableStateOf<Product?>(null) }
    var showSellerPaymentInfoDialog by remember { mutableStateOf(false) }
    var showRemoveConfirmDialog by remember { mutableStateOf(false) }
    var itemToRemoveState by remember { mutableStateOf<CartItem?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedPaymentMethodState by rememberSaveable { mutableStateOf("สด") }
    var isKeyboardVisible by rememberSaveable { mutableStateOf(false) }
    var showCaptureDialog by remember { mutableStateOf(false) }
    Scaffold { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {

                Column(
                    modifier = Modifier
                        .weight(0.15f)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp))
                ) {
                    CategoryFilterBuy(
                        categories = productUiState.uniqueGroups,
                        selectedCategoryBuy = productUiState.selectedGroupBuy,
                        onCategorySelected = { category ->
                            productViewModel.selectGroupBuy(category)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp, horizontal = 8.dp)
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(0.63f)
                        .fillMaxHeight()
                        .padding(horizontal = 4.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { /* Controlled by keyboard */ },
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
                                productViewModel.onSearchQueryChange(newText)
                            },
                            onConfirm = { /* No action needed */ }
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))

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

                        FloatingActionButton(
                            onClick = {
                                productViewModel.onEditProductRequest(null)
                            },
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(16.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "เพิ่มสินค้าใหม่")
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(0.22f)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp))
                ) {

                    TabRow(selectedTabIndex = selectedCartTabIndex) {
                        Tab(
                            selected = selectedCartTabIndex == 0,
                            onClick = { selectedCartTabIndex = 0 },
                            text = { Text("หลัก") })
                        Tab(
                            selected = selectedCartTabIndex == 1,
                            onClick = { selectedCartTabIndex = 1 },
                            text = { Text("ด่วน") })
                    }

                    val activeCartItems = if (selectedCartTabIndex == 0) cartUiState.cart1Items else cartUiState.cart2Items
                    val activeCartTotal = if (selectedCartTabIndex == 0) cartUiState.cart1Total else cartUiState.cart2Total

                    Box(modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()) {
                        if (activeCartItems.isEmpty()) {
                            Text(
                                text = "ตะกร้าว่างเปล่า...",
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
                            onClick = {
                                showSellerPaymentInfoDialog = true // 1. แสดงไดอะล็อกยืนยัน
                                showCaptureDialog = true           // 2. เริ่มแคปเจอร์ในเบื้องหลัง
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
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
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "฿${"%,.0f".format(activeCartTotal)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNumpadDialog) {
        selectedProductForNumpad?.let { product ->
            QuantityPriceNumpadDialog(
                product = product,
                onDismiss = { showNumpadDialog = false },
                onConfirm = { quantity, price ->
                    cartViewModel.addItemToCart(product, quantity, price, selectedCartTabIndex)
                    showNumpadDialog = false
                    searchQuery = ""
                    productViewModel.onSearchQueryChange("")
                }
            )
        }
    }

    if (showSellerPaymentInfoDialog) {
        val activeCartItems = if (selectedCartTabIndex == 0) cartUiState.cart1Items else cartUiState.cart2Items
        val activeCartTotal = if (selectedCartTabIndex == 0) cartUiState.cart1Total else cartUiState.cart2Total

        ViewDialogBuy(
            showDialog = true,
            currentTotal = activeCartTotal,
            paymentMethods = listOf("สด", "โอน"),
            selectedPayment = selectedPaymentMethodState,
            status = "ซื้อ",
            onPaymentSelected = { selectedPaymentMethodState = it },
            onDismissRequest = {
                showSellerPaymentInfoDialog = false // 1. ปิดไดอะล็อกที่มองเห็น
                showCaptureDialog = false           // 2. หยุด/ยกเลิกการทำงานในเบื้องหลัง
            },
            onConfirm = { seller, paymentMethod ->
                showSellerPaymentInfoDialog = false
                lastBillTotal = activeCartTotal
                triggerCapture = true
            },
            itemsInCart = activeCartItems
        )
    }
    if (showCaptureDialog) {
        val activeCartItems = if (selectedCartTabIndex == 0) cartUiState.cart1Items else cartUiState.cart2Items
        val activeCartTotal = if (selectedCartTabIndex == 0) cartUiState.cart1Total else cartUiState.cart2Total


        cartViewModel
        CaptureBuyDialog(
            showDialog = showCaptureDialog,
            triggerCapture = triggerCapture, // <--- ส่งสถานะไกปืนเข้าไป
            shopName  = settingsUiState.receiptShopName,
            shopPhone = settingsUiState.receiptPhone,
            receiptCuion = settingsUiState.receiptCuion,
            cartItems = activeCartItems,
            cartTotal = activeCartTotal,
            status = "ซื้อ",
            onDismissRequest = {
                showCaptureDialog = false
                triggerCapture = false // รีเซ็ตไกปืน
            },
            onConfirmPrint = { capturedBitmap ->
                cartViewModel.printAndSaveBill(
                    type = "ซื้อ",
                    note = "",
                    paymentMethod = selectedPaymentMethodState,
                    cartIndex = selectedCartTabIndex,
                    receiptBitmap = capturedBitmap
                )
                showCaptureDialog = false
                triggerCapture = false // รีเซ็ตไกปืน
            }
        )
    }

    if (showRemoveConfirmDialog && itemToRemoveState != null) {
        RemoveConfirmationDialog(
            itemName = itemToRemoveState!!.name,
            onConfirm = {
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

    if (productUiState.showEditProductDialog) {
        ProductFormDialog(
            productToEdit = productUiState.productToEdit,
            availableCategories = productUiState.uniqueGroups,
            onDismissRequest = { productViewModel.onDismissEditProductDialog() },
            onConfirmClick = { id, nickname, name, price, group, imageUrl ->
                val priceDouble = price.toDoubleOrNull() ?: 0.0
                productViewModel.upsertProduct(
                    id = productUiState.productToEdit?.id,
                    nickname = nickname,
                    name = name,
                    price = priceDouble,
                    group = group.ifBlank { null },
                    imageUrl = imageUrl.ifBlank { null },
                    type = null
                )
            },
            onAddNewCategory = { productViewModel.addNewCategory(it) }
        )
    }
}

@Composable
fun CategoryFilterBuy(
    categories: List<String>,
    selectedCategoryBuy: String?,
    onCategorySelected: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {

    if (categories.isEmpty()) {
        Text("กำลังโหลดหมวดหมู่...", modifier = modifier.padding(horizontal = 16.dp))

    }
    LazyColumn(
        modifier = modifier
            .fillMaxHeight(),
        contentPadding = PaddingValues(all = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val allCategories = listOf("ทั้งหมด") + categories.filter { it != "ทั้งหมด" && it != "จ่าย" }
        items(items = allCategories, key = { it }) { category ->
            val actualCategoryToSelect = if (category == "ทั้งหมด") null else category
            val isSelected = selectedCategoryBuy == actualCategoryToSelect

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onCategorySelected(actualCategoryToSelect) },
                shape = RoundedCornerShape(8.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 4.dp else 1.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Text(
                    text = category,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    textAlign = TextAlign.Center,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}

@Composable
fun MyUiProductGrid(
    products: List<Product>,
    onProductClick: (Product) -> Unit,
    onProductLongPress: (Product) -> Unit,
) {
    val configuration = LocalConfiguration.current
    val gridColumns = if (configuration.orientation == ORIENTATION_LANDSCAPE) 3 else 2

    if (products.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("กำลังโหลดสินค้า...", textAlign = TextAlign.Center)
        }
        return
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(180.dp),
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        items(products, key = { it.id }) { product ->
            MyUiBuyItem(
                product = product,
                onItemClick = { onProductClick(product) },
                onItemLongPress = { onProductLongPress(product) }
            )
        }
    }
}

@Composable
fun MyUiBuyItem(
    product: Product,
    onItemClick: () -> Unit,
    onItemLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onItemClick,
                onLongClick = onItemLongPress
            ),
        shape = RoundedCornerShape(8.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(1.dp, color = MaterialTheme.colorScheme.outline)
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
            var imageError by remember { mutableStateOf(false) }

            if (product.imageUrl != null && product.imageUrl.isNotBlank() && !imageError) {
                AsyncImage(
                    model = try {
                        File(product.imageUrl)
                    } catch (e: Exception) {
                        R.drawable.placeholder_image
                    },
                    contentDescription = "รูปภาพสินค้า ${product.name}",
                    contentScale = ContentScale.Crop,
                    modifier = imageModifier,
                    onError = { imageError = true } // เมื่อโหลดรูปไม่ได้ ให้เปลี่ยนสถานะเป็น error
                )
            } else {
                // แสดง UI นี้เมื่อไม่มี URL, URL ว่างเปล่า, หรือเมื่อเกิดข้อผิดพลาดในการโหลดรูป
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

            val priceText = if (product.price % 1 == 0.0) {
                " %,.0f ".format(product.price)
            } else {
                " %,.1f ".format(product.price)
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = product.nickname,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = priceText,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ViewDialogBuy(
    showDialog: Boolean,
    currentTotal: Double,
    paymentMethods: List<String>,
    selectedPayment: String,
    status: String,
    onPaymentSelected: (String) -> Unit,
    onDismissRequest: () -> Unit,
    onConfirm: (seller: String, payment: String) -> Unit,
    itemsInCart: List<CartItem>,
) {
    // ไม่จำเป็นต้องคำนวณ total ใหม่ เพราะ currentTotal ถูกส่งมาแล้ว
    // val actualTotal = itemsInCart.sumOf { (it.product.price ?: it.product.price) * it.quantity }

    if (showDialog) {
        // ใช้ Dialog เป็น Container หลัก
        Dialog(onDismissRequest = onDismissRequest) {
            // ใช้ Card เพื่อสร้างพื้นหลังและขอบโค้งมนสวยงาม
            Card(
                modifier = Modifier
                    .width(500.dp) // ทำให้ Dialog กว้างเกือบเต็มจอ
                    .wrapContentHeight(),
                shape = RoundedCornerShape(16.dp), // ขอบโค้งมนมากขึ้น
            ) {
                Column(
                    modifier = Modifier.padding(24.dp) // เพิ่ม Padding รอบๆ ให้ดูโปร่ง
                ) {
                    val decimalFormat = DecimalFormat("#,##0.##")
                    // --- 1. Title ---
                    Text(
                        text = "ข้อมูลการ${status}",
                        style = MaterialTheme.typography.headlineSmall, // ใช้ Style ที่ใหญ่และชัดเจน
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    // --- 2. Item List ---
                    Text(
                        "รายการสินค้า:",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    // --- 2.1 Table Header ---
                    Row(modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp)) {
                        Text("สินค้า [ราคา]", modifier = Modifier.weight(3f), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("จำนวน", modifier = Modifier.weight(1f), textAlign = TextAlign.End, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("รวม", modifier = Modifier.weight(1.5f), textAlign = TextAlign.End, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                    HorizontalDivider(modifier = Modifier.padding(bottom = 8.dp))

                    // --- 2.2 Table Body (ใช้ LazyColumn เพื่อรองรับรายการเยอะๆ) ---
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 300.dp) // **This is the key change**
                    ) {
                        items(itemsInCart) { cartItem ->
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                                Text(
                                    text = "${cartItem.name} [${decimalFormat.format(cartItem.price)}]",
                                    modifier = Modifier.weight(3f),
                                    fontSize = 18.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = decimalFormat.format(cartItem.quantity),
                                    modifier = Modifier.weight(1f),
                                    textAlign = TextAlign.End,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = decimalFormat.format(cartItem.total),
                                    modifier = Modifier.weight(1.5f),
                                    textAlign = TextAlign.End,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(top = 8.dp, bottom = 16.dp))

                    // --- 3. Total Amount ---
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(
                            "ยอดรวม: ",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "฿${"%,.0f".format(currentTotal)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))

                    // --- 4. Payment Method ---
                    Row(modifier = Modifier.fillMaxWidth()) {
                        paymentMethods.forEach { method ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .selectable(
                                        selected = (method == selectedPayment),
                                        onClick = { onPaymentSelected(method) }
                                    )
                                    .padding(end = 16.dp) // เพิ่มระยะห่างระหว่างตัวเลือก
                            ) {
                                RadioButton(
                                    selected = (method == selectedPayment),
                                    onClick = { onPaymentSelected(method) }
                                )
                                Text(text = method, style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                        TextButton(onClick = onDismissRequest) {
                            Text("ยกเลิก")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { onConfirm(status, selectedPayment) }
                        ) {
                            Text("บันทึก")
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))

                // --- 5. Action Buttons ---
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {

                } // End Column
            } // End Card
        } // End Dialog
    }
}
