package com.example.edittana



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
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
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
    onOpenDrawer: () -> Unit,
) {
    val currentUiState by productViewModel.uiState.collectAsState()
    LocalContext.current
    val scope = rememberCoroutineScope() // ประกาศ scope ที่นี่ เพื่อใช้กับทั้ง Screen
    var lastBillTotal by rememberSaveable { mutableDoubleStateOf(0.0) }
    // ^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^
    // States for UI control
    var selectedCartTabIndex by rememberSaveable { mutableIntStateOf(0) }
    var showNumpadDialog by rememberSaveable { mutableStateOf(false) }
    var selectedProductForNumpad by remember { mutableStateOf<SerializableProduct?>(null) }
    var showSellerPaymentInfoDialog by remember { mutableStateOf(false) }
    var showRemoveConfirmDialog by remember { mutableStateOf(false) }
    var itemToRemoveState by remember { mutableStateOf<CartItem?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    // States for SellerPaymentInfoDialog
    val paymentMethods = remember { listOf("เงินสด", "โอน") }
    var sellerNameInput by rememberSaveable { mutableStateOf("") }
    var selectedPaymentMethodState by rememberSaveable { mutableStateOf(paymentMethods.first()) }

    Scaffold(


    ) { paddingValues ->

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
                // --- ส่วนซ้าย: Grid แสดงสินค้า ---
                Column(
                    modifier = Modifier
                        .weight(0.20f)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp))
                ) {
                    CategoryFilterBuy(
                        categories = currentUiState.uniqueGroups,
                        selectedCategoryBuy = currentUiState.selectedGroupBuy,
                        onCategorySelected = { category ->
                            productViewModel.selectGroupBuy(category)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp, horizontal = 8.dp)
                    )
                }
                //ใหม่
                Column(
                    modifier = Modifier
                        .weight(0.65f)
                        .fillMaxHeight()
                        .padding(horizontal = 4.dp)
                ) {
                    // --- ส่วนบน: ช่องค้นหาและคีย์บอร์ด ---
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { /* ควบคุมโดยคีย์บอร์ด */ },
                        label = { Text("ค้นหา...") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        readOnly = true
                    )
                    ThaiKeyboard(
                        text = searchQuery,
                        onTextChanged = { searchQuery = it },
                        onConfirm = { /* ไม่ต้องทำอะไร */ }
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // --- ตรรกะการกรองสินค้า: เพิ่มการกรองด้วย searchQuery ---
                    val productsToDisplay = remember(currentUiState.allProducts, currentUiState.selectedGroupBuy, searchQuery) {
                        val categoryFiltered = if (currentUiState.selectedGroupBuy == null) {
                            currentUiState.allProducts
                        } else {
                            currentUiState.allProducts.filter { it.group == currentUiState.selectedGroupBuy }
                        }

                        if (searchQuery.isBlank()) {
                            categoryFiltered
                        } else {
                            // 1. หา "ตัวแรก" ที่ชื่อย่อ "ขึ้นต้นด้วย" คำค้นหา
                            val foundProduct = categoryFiltered.firstOrNull {
                                it.nickname.startsWith(searchQuery, ignoreCase = true)
                            }

                            // 2. ถ้าเจอ ให้แสดงแค่ตัวนั้นตัวเดียวในลิสต์
                            if (foundProduct != null) {
                                listOf(foundProduct)
                            } else {
                                // 3. ถ้าไม่เจอเลย ก็แสดงเป็นลิสต์ว่าง
                                emptyList()
                            }
                        }
                    }

                    // --- ส่วนล่าง: Grid แสดงสินค้า ---
                    MyUiProductGrid(
                        products = productsToDisplay,
                        onProductClick = { productClicked ->
                            selectedProductForNumpad = productClicked
                            showNumpadDialog = true
                        },
                        onProductLongPress = { productToEdit ->
                            productViewModel.onEditProductRequest(productToEdit)
                        }
                    )
                }

                // --- ส่วนขวา: ตะกร้าสินค้า ---
                // --- ส่วนขวา: ตะกร้าสินค้า ---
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

                    // เลือกข้อมูลตะกร้าที่กำลังใช้งานอยู่
                    val activeCartItems =
                        if (selectedCartTabIndex == 0) currentUiState.cart1Items else currentUiState.cart2Items
                    val activeCartTotal =
                        if (selectedCartTabIndex == 0) currentUiState.cart1Total else currentUiState.cart2Total

                    // VVVV --- (ส่วนที่แก้ไข) ย้าย Box นี้เข้ามาอยู่ข้างใน Column และอยู่ "ก่อน" ปุ่มคิดเงิน --- VVVV
                    // ใช้ weight(1f) เพื่อให้รายการสินค้าขยายเต็มพื้นที่ที่เหลือ
                    Box(modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()) {
                        if (activeCartItems.isEmpty()) {
                            Text(
                                text = "ยอด: ฿${"%,.0f".format(lastBillTotal)}",                                modifier = Modifier.align(Alignment.Center),
                                style = MaterialTheme.typography.bodyLarge,
                                textAlign = TextAlign.Center
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(vertical = 4.dp)
                            ) {
                                items(items = activeCartItems, key = { it.id }) { cartItem ->
                                    // สมมติว่าคุณมี CartItemRow Composable อยู่แล้ว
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
                    // ^^^^ --- สิ้นสุดส่วนแสดงรายการสินค้า --- ^^^^


                    //ปุ่มยืนยันและยอดรวม
                    Column(modifier = Modifier.padding(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("รวม:", fontWeight = FontWeight.Bold)
                            Text(
                                "฿${"%,.0f".format(activeCartTotal)}",
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { showSellerPaymentInfoDialog = true},

                            modifier = Modifier.fillMaxWidth(),
                            enabled = activeCartItems.isNotEmpty()
                        ) {
                            Text("คิดเงิน")
                        }
                    }
                } // <-- ปิด Column ของส่วนขวา (ตะกร้า)
            }
        }
    }

                // --- DIALOGS SECTION ---
    // (Dialogs ทั้งหมดจะถูกประกาศที่ระดับบนสุดของ Composable เพื่อให้เรียกใช้ง่าย)
    val context = LocalContext.current
    if (showNumpadDialog) {
        selectedProductForNumpad?.let { product ->
            QuantityPriceNumpadDialog(
                product = product,
                onDismiss = { showNumpadDialog = false },
                onConfirm = { quantity, price ->
                    // --- VVVVVV (แก้ไข) เรียกใช้ฟังก์ชันที่ถูกต้องใน ViewModel ---
                    productViewModel.addItemToCart(
                        nickname = product.nickname,
                        name = product.name,
                        price = price,          //  <-- ใช้ราคาใหม่จากไดอะล็อก
                        quantity = quantity,    // <-- ใช้จำนวนใหม่จากไดอะล็อก
                        targetCartIndex = selectedCartTabIndex
                    )
                    showNumpadDialog = false // ปิดไดอะล็อกหลังจากยืนยัน
                    searchQuery = ""
                }
            )
        }
    }

    if(showSellerPaymentInfoDialog) {
        // เลือกข้อมูลตะกร้าที่กำลังใช้งานอยู่เพื่อส่งให้ Dialog ในอนาคต
        val activeCartItems = if (selectedCartTabIndex == 0) currentUiState.cart1Items else currentUiState.cart2Items
        val activeCartTotal = if (selectedCartTabIndex == 0) currentUiState.cart1Total else currentUiState.cart2Total

        ViewDialog(

            showDialog = true,
            itemsInCart = activeCartItems,      // <<-- ใช้ตะกร้าขาย (cart2)
            currentTotal = activeCartTotal,    // <<-- ใช้ยอดรวมตะกร้าขาย
            paymentMethods = listOf("เงินสด", "โอน"), // หรือดึงมาจาก ViewModel ถ้ามี
            selectedPayment = selectedPaymentMethodState, // State ที่เราสร้างไว้ข้างบน
            status = "ซื้อ", // ระบุสถานะ (เผื่อใช้ในอนาคต)
            onPaymentSelected = {
                selectedPaymentMethodState = it
            }, // อัปเดต State เมื่อผู้ใช้เลือก
            onDismissRequest = {
                showSellerPaymentInfoDialog = false
            },   // ปิด Dialog เมื่อกดข้างนอก
            onConfirm = { noteFromDialog, paymentFromDialog -> // <<-- รอคอนเฟิร์ม
                lastBillTotal = activeCartTotal
                showSellerPaymentInfoDialog = false // ปิด Dialog
                // ค่อยบันทึก: เรียก ViewModel ด้วยข้อมูลที่ได้จาก Dialog
                productViewModel.saveAndPrintCart(

                    type = "ซื้อ",
                    note = noteFromDialog, // <<-- ใช้ "note" ที่ผู้ใช้กรอก
                    paymentMethod = paymentFromDialog,
                    cartIndex = selectedCartTabIndex


                )
            },

            // --- ส่วนปรับแต่งข้อความสำหรับ "หน้าขาย" ---
            // dialogTitle = "สรุปรายการขาย",
            // totalLabel = "ยอดรวมที่ต้องรับ:",
            // confirmButtonText = "ยืนยันการขาย",
            // customerOrSellerLabel = "โน้ต (ถ้ามี)" // <<-- เปลี่ยน Label ของช่องกรอกข้อความ
        )
    }

    if (showRemoveConfirmDialog && itemToRemoveState != null) {
        RemoveConfirmationDialog(
            itemName = itemToRemoveState!!.name,
            onConfirm = {
                productViewModel.removeItemFromCart(itemToRemoveState!!, selectedCartTabIndex)
                showRemoveConfirmDialog = false
                itemToRemoveState = null
            },
            onDismiss = {
                showRemoveConfirmDialog = false
                itemToRemoveState = null
            }
        )
    }
    if (currentUiState.showAddProductDialog && currentUiState.productToEdit != null) {
        ProductFormDialog(
            productToEdit = currentUiState.productToEdit,
            availableCategories = currentUiState.uniqueGroups, // หรือ state หมวดหมู่ที่ถูกต้อง
            onDismissRequest = { productViewModel.onShowAddProductDialogChange(false) }, // หรือฟังก์ชันปิด Dialog ที่เหมาะสม
            onConfirmClick = { id,nickname, name, price, group, imageUrl ->
                productViewModel.updateProduct(
                    SerializableProduct(
                        id = currentUiState.productToEdit!!.id,
                        nickname = nickname,
                        name = name,
                        price = price.toDoubleOrNull() ?: 0.0,
                        group = group.ifBlank { null },
                        imageUrl = imageUrl.ifBlank { null }
                    )
                )
            },
            onAddNewCategory = { newCategoryName ->
                productViewModel.addNewCategory(newCategoryName)
            }
        )
    }

} // <<--- ปีกกาปิดของ Composable fun BuyScreen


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