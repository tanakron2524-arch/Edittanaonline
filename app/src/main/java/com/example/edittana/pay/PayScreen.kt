package com.example.edittana.pay

// VVVV --- ตรวจสอบว่ามีบรรทัดนี้ --- VVVV
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.edittana.CashTransactionHelper
import com.example.edittana.ProductViewModel
import com.example.edittana.SerializableProduct
import com.example.edittana.forms.AddPayDialog
import com.example.edittana.forms.DataEntryScreen


// VVVVVV --- ลบบรรทัดนี้ทิ้ง --- VVVVVV



private const val FILTER_ALL = "ทั้งหมด"
private const val FILTER_FINANCE = "การเงิน"
private const val FILTER_SELL = "ขาย"
private const val FILTER_PAY = "จ่าย"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PayScreen(
    onNavigateUp: () -> Unit,
    productViewModel: ProductViewModel = viewModel(),
) {
    val uiState by productViewModel.uiState.collectAsState()
    val paymentMethods = listOf("เงินสด", "โอน") // ตัวอย่าง
    var selectedPaymentMethodState by rememberSaveable { mutableStateOf(paymentMethods.first()) }
    var leftColumnCount by remember { mutableIntStateOf(4) }
    var rightColumnCount by remember { mutableIntStateOf(2) }
    var showMenu by remember { mutableStateOf(false) }
    var activeFilter by remember { mutableStateOf(FILTER_SELL) }
//    var showConfirmationDialog by remember { mutableStateOf(false) }
    // --- 1. เพิ่ม State สำหรับการค้นหา ---
    var isSearchActive by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    var showFinanceDialog by remember { mutableStateOf(false) }
    var showFabDialog by remember { mutableStateOf(false) }
    var showProductDialog by remember { mutableStateOf(false) }
    var productForSave by remember { mutableStateOf<SerializableProduct?>(null) }
    var showSuccessDialog by remember { mutableStateOf(false) }
    // ^^^^ ------------------------ ^^^^

    // --- 2. แก้ไข Logic การกรองให้รวมการค้นหาด้วย ---
    val productsToShow = remember(activeFilter, searchQuery, uiState.allProducts) {
        // ขั้นตอนที่ 1: กรองตามหมวดหมู่ก่อน
        val filteredByCategory = when (activeFilter) {
            FILTER_PAY -> uiState.allProducts.filter { it.group == "จ่าย" }
            FILTER_SELL -> uiState.allProducts.filter { it.group != "จ่าย" }
            else -> uiState.allProducts
        }


        // ขั้นตอนที่ 2: กรองจากผลลัพธ์นั้นด้วย searchQuery อีกที
        if (searchQuery.isBlank()) {
            filteredByCategory
        } else {
            filteredByCategory.filter {
                it.name.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    Scaffold(
        topBar = {
            // --- 3. เพิ่มเงื่อนไขเพื่อสลับ AppBar ---
            if (isSearchActive) {
                SearchAppBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    onClose = {
                        isSearchActive = false
                        searchQuery = ""
                    }
                )
            } else {
                DefaultAppBar(
                    onNavigateUp = onNavigateUp,
                    onSearchClick = { isSearchActive = true }, // ส่ง lambda เพื่อเปิดโหมดค้นหา
                    activeFilter = activeFilter,
                    onFilterChange = { newFilter ->
                        if (newFilter == FILTER_FINANCE) {
                            showFinanceDialog = true
                        } else {
                            // ล้างค่าค้นหาทุกครั้งที่กด Filter
                            searchQuery = ""
                            activeFilter = if (activeFilter == newFilter) FILTER_ALL else newFilter
                        }
                    },
                    showMenu = showMenu,
                    onShowMenuChange = { showMenu = it },
                    leftColumns = leftColumnCount,
                    rightColumns = rightColumnCount,
                    onLeftColumnChange = { leftColumnCount = it },
                    onRightColumnChange = { rightColumnCount = it }
                )
            }
        },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                productViewModel.onShowAddProductDialogChange(true)
            }) {
                Icon(Icons.Filled.Add, "เพิ่มสินค้าใหม่")
            }
        }
    ) { paddingValues ->
        // เนื้อหา LazyVerticalGrid เหมือนเดิม
        LazyVerticalGrid(
            columns = GridCells.Fixed(leftColumnCount),
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(productsToShow) { product ->
                Card(
                    onClick = {  // 'product' คือสินค้าที่ถูกคลิก
                        // 1. เก็บ "เฉพาะชื่อ" ของสินค้าที่คลิก
                        productForSave = product

                        // 2. สั่งให้แสดงไดอะล็อก
                        showProductDialog = true
                    }
                ) {
                    Text(
                        text = product.name,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 16.dp),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }

    // Dialogs ทั้งหมดเหมือนเดิม
    if (showFinanceDialog) {
        val context = LocalContext.current

        Dialog(
            onDismissRequest = { showFinanceDialog = false },
            properties = DialogProperties(
                usePlatformDefaultWidth = false, // สำคัญ: ทำให้พื้นหลังไม่ทึบและขนาดพอดีกับเนื้อหา
                dismissOnBackPress = true,
                dismissOnClickOutside = true
            )
        ) {
            // นี่คือ "มินิสกรีน" ของคุณ
            DataEntryScreen(
                caption = "เพิ่ม การเงิน",
                selected = 1.0,
                onCloseClick = {
                    showFinanceDialog = false // ปิดมินิสกรีน
                },
                onConfirmWithValue = { enteredValue ->
                    val amount = enteredValue.toDoubleOrNull()
                    if (amount != null) {
                        // VVVV --- เปลี่ยนมาเรียกใช้ Helper แทน --- VVVV
                        CashTransactionHelper.saveCashTransaction(
                            context = context, // context ที่เรามีอยู่แล้ว
                            amount = kotlin.math.abs(amount),
                            description = if (amount >= 0) "การเงิน" else "จ่ายเงิน (หน้ารายงาน)",
                            transactionType = if (amount >= 0) "เงิน" else "จ่ายเงิน",
                            paymentMethod = "เงินสด",
                            relatedParty = "ระบบ",


                            )
                        // ^^^^ ----------------------------------- ^^^^
                    }
                    showFinanceDialog = false
                }
            )
        }
    }
    if (uiState.showAddProductDialog) {
        AddPayDialog(
            onDismissRequest = {
                Log.d("PayScreen_SimplifiedDialog", "Dialog Dismiss Requested")
                productViewModel.onShowAddProductDialogChange(false)
                // เมื่อใช้สำหรับ "เพิ่ม" เท่านั้น การเคลียร์ productToEdit อาจจะไม่จำเป็นที่นี่
                // เพราะ ViewModel ควรจัดการให้ productToEdit เป็น null ก่อนจะแสดง Dialog นี้
            },
            onConfirmAddProduct = { nameFromDialog, priceFromDialog ->
                // Dialog นี้ใช้สำหรับ "เพิ่ม" สินค้าเท่านั้น

                // 1. กำหนดค่าสำหรับ nickname:
                //    สำหรับ "การเพิ่ม" คุณอาจจะใช้ชื่อสินค้าเป็น nickname,
                //    หรือค่าว่าง, หรือค่า default ที่กำหนดไว้
                val nicknameValue = nameFromDialog // หรือ "" หรือ "default_nickname_for_add"

                // 2. กำหนดค่าสำหรับ group:
                //    สำหรับ "การเพิ่ม" อาจจะเป็น null, หรือหมวดหมู่ default,
                //    หรือดึงมาจาก context ปัจจุบันของ PayScreen (เช่น activeFilter)
                val groupValue: String? ="จ่าย"
                // ตัวอย่าง: ถ้า activeFilter คือ "อาหาร" groupValue จะเป็น "อาหาร"
                // ถ้า activeFilter คือ "ทั้งหมด" (FILTER_ALL) หรือไม่มีการกรอง, groupValue จะเป็น "สินค้าทั่วไป"
                // ปรับ "สินค้าทั่วไป" ให้เป็นค่า default ที่เหมาะสมกับระบบของคุณ
                val price:Double = priceFromDialog
                // 3. กำหนดค่าสำหรับ imageUrl:
                val imageUrlValue: String? = null // โดยทั่วไปเป็น null สำหรับการเพิ่มแบบง่าย

                // เรียก addProduct เพื่อเพิ่มสินค้าใหม่
                productViewModel.addProduct(
                    nickname = nicknameValue,
                    name = nameFromDialog,
                    price = priceFromDialog,
                    group = groupValue,
                    imageUrl = imageUrlValue
                )

                Log.i("PayScreen_AddPayDialog", "Product Added: Name='$nameFromDialog', Price=$priceFromDialog, Nickname='$nicknameValue', Group='$groupValue'")

                // ปิด Dialog หลังจากการเพิ่มสินค้าสำเร็จ
                productViewModel.onShowAddProductDialogChange(false)
            }
        )
    }
    var showConfirmationDialog by remember { mutableStateOf(false) }
    Log.d(
        "PayScreen",
        "Recomposition: showProductDialog=$showProductDialog, showConfirmationDialog=$showConfirmationDialog"
    )

    if (showProductDialog) {
        // selectedPaymentMethodState ควรจะถูก reset ที่ไหนสักแห่งก่อน Dialog นี้เปิด
        // หรือเมื่อ Dialog นี้ปิด ถ้าต้องการให้ค่าเริ่มต้นเป็น "เงินสด" ทุกครั้ง

        Dialog(
            onDismissRequest = {
                showProductDialog = false
                // พิจารณา reset selectedPaymentMethodState ที่นี่ ถ้าจำเป็น
            },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnBackPress = true,
                dismissOnClickOutside = true
            )
        ) {
            Column(
                modifier = Modifier
                    .background(
                        MaterialTheme.colorScheme.surface,
                        RoundedCornerShape(16.dp)
                    )
                    .padding(16.dp)
                    .widthIn(max = 460.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // --- 1. Numpad (DataEntryScreen) ---
                DataEntryScreen(
                    caption = "${activeFilter}${productForSave!!.name}",
                    selected = 1.0,
                    onCloseClick = {
                        showProductDialog = false // ปิด Dialog
                    },
                    onConfirmWithValue = { enteredValue -> // <<--- จุดสำคัญอยู่ที่นี่
                        val quantity = enteredValue.toDoubleOrNull()
                        val productToAdd = productForSave

                        if (productToAdd != null && quantity != null && quantity > 0) {
                            // มีทั้งจำนวนและวิธีการชำระเงินแล้ว!
                            productViewModel.addItemToCart(

                                productToAdd.nickname,
                                productToAdd.name,
                                productToAdd.price,
                                quantity,
                                2
                            ) // หรืออาจจะไม่จำเป็นถ้า confirmAndSaveCart จัดการได้
                            val type=activeFilter
                            productViewModel.saveAndPrintCart(
                                cartIndex = 2,
                                type = type,
                                paymentMethod = selectedPaymentMethodState, // <--- ใช้ payment method ที่เลือก
                                note = ""
                            )
                            showProductDialog = false // ปิด Dialog หลังทำรายการเสร็จ
                        } else {
                            // แจ้งเตือนถ้าจำนวนไม่ถูกต้อง
                            // Toast.makeText(context, "กรุณากรอกจำนวนให้ถูกต้อง", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface, // สีพื้นหลังหลักของ Dialog
                    modifier = Modifier
                        .widthIn(max = 400.dp)
                        // พิจารณาเรื่องความสูงของ Dialog โดยรวมอีกครั้ง
                        // ถ้าส่วน Payment Options มี Surface ของตัวเองแล้ว
                        // ความสูงของ Dialog หลัก อาจจะปรับตามเนื้อหาที่เหลือ + ส่วน Payment Options
                        .wrapContentHeight() // ให้ Dialog สูงตามเนื้อหาภายใน Column
                    // หรือ .heightIn(max = ...) ถ้ายังต้องการจำกัดความสูงโดยรวมและให้ Column scroll
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly, // จัดให้อยู่กลางๆ หรือใช้ SpaceAround
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val paymentMethods =
                            listOf("เงินสด", "โอน") // หรืออาจจะมี "บัตร" ฯลฯ ในอนาคต

                        paymentMethods.forEach { method ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .selectable(
                                        selected = (method == selectedPaymentMethodState),
                                        onClick = { selectedPaymentMethodState = method },
                                        role = Role.RadioButton // เพื่อ Accessibility
                                    )
                                    .padding(
                                        horizontal = 8.dp,
                                        vertical = 4.dp
                                    ) // เพิ่ม padding ให้กดง่าย
                            ) {
                                RadioButton(
                                    selected = (method == selectedPaymentMethodState),
                                    onClick = { selectedPaymentMethodState = method }
                                    // colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary) // ปรับสีถ้าต้องการ
                                )
                                Spacer(modifier = Modifier.width(4.dp)) // ระยะห่างระหว่าง RadioButton กับ Text
                                Text(
                                    text = method,
                                    style = MaterialTheme.typography.bodyMedium
                                    // color = MaterialTheme.colorScheme.onSurface // สีข้อความตามธีม (ปกติ Text จะใช้สีนี้อยู่แล้ว)
                                )
                            }
                        }
                    }
                    // *** ไม่มีปุ่มยืนยันแยกต่างหากอีกแล้ว ***
                    // การยืนยันจะเกิดขึ้นใน onConfirmWithValue ของ DataEntryScreen
                }
            }
        }
    }
}



// --- 4. แก้ไข DefaultAppBar ให้มีปุ่มค้นหา ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DefaultAppBar(
    onNavigateUp: () -> Unit,
    onSearchClick: () -> Unit, // รับ lambda สำหรับกดปุ่มค้นหา
    activeFilter: String,
    onFilterChange: (String) -> Unit,
    showMenu: Boolean,
    onShowMenuChange: (Boolean) -> Unit,
    leftColumns: Int,
    rightColumns: Int,
    onLeftColumnChange: (Int) -> Unit,
    onRightColumnChange: (Int) -> Unit,
) {
    TopAppBar(
        title = { /* เว้นว่าง */ },
        navigationIcon = {
            IconButton(onClick = onNavigateUp) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ย้อนกลับ")
            }
        },
        actions = {
            // เพิ่มปุ่มค้นหา
            IconButton(onClick = onSearchClick) {
                Icon(Icons.Default.Search, contentDescription = "ค้นหา")
            }
            FilterButton(
                text = "การเงิน",
                icon = Icons.Default.AttachMoney,
                isSelected = false,
                onClick = { onFilterChange(FILTER_FINANCE) }
            )
            FilterButton(
                text = "ขาย",
                icon = Icons.Default.Add,
                isSelected = activeFilter == FILTER_SELL,
                onClick = { onFilterChange(FILTER_SELL) }
            )
            FilterButton(
                text = "จ่าย",
                icon = Icons.Default.Remove,
                isSelected = activeFilter == FILTER_PAY,
                onClick = { onFilterChange(FILTER_PAY) }
            )
            IconButton(onClick = { onShowMenuChange(true) }) {
                Icon(Icons.Default.MoreVert, contentDescription = "เมนูเพิ่มเติม")
            }
            ColumnChoiceMenu(
                expanded = showMenu,
                onDismissRequest = { onShowMenuChange(false) },
                leftColumns = leftColumns,
                rightColumns = rightColumns,
                onLeftColumnChange = onLeftColumnChange,
                onRightColumnChange = onRightColumnChange
            )
        }
    )
}

// --- 5. เพิ่ม SearchAppBar Composable ---
@Composable
private fun SearchAppBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        TextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester),
            placeholder = { Text("ค้นหา...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                IconButton(onClick = {
                    if (query.isNotEmpty()) {
                        onQueryChange("")
                    } else {
                        onClose()
                    }
                }) {
                    Icon(Icons.Default.Close, contentDescription = "ล้าง หรือ ปิด")
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                disabledContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
            )
        )
    }
}


// FilterButton และ ColumnChoiceMenu เหมือนเดิม
@Composable
private fun FilterButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    TextButton(
        onClick = onClick,
        colors = if (isSelected) ButtonDefaults.textButtonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ) else ButtonDefaults.textButtonColors()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null)
            Spacer(modifier = Modifier.width(4.dp))
            Text(text)
        }
    }
}

@Composable
fun ColumnChoiceMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    leftColumns: Int,
    rightColumns: Int,
    onLeftColumnChange: (Int) -> Unit,
    onRightColumnChange: (Int) -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest
    ) {
        Text("คอลัมน์ฝั่งซ้าย", modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp), style = MaterialTheme.typography.labelLarge)
        (1..4).forEach { count ->
            DropdownMenuItem(
                text = { Text("$count คอลัมน์") },
                onClick = {
                    onLeftColumnChange(count)
                    onDismissRequest()
                },
                leadingIcon = {
                    Icon(
                        Icons.Default.ViewColumn,
                        contentDescription = null,
                        tint = if (leftColumns == count) MaterialTheme.colorScheme.primary else LocalContentColor.current
                    )
                }
            )
        }
        Divider()
        Text("คอลัมน์ฝั่งขวา", modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp), style = MaterialTheme.typography.labelLarge)
        (1..4).forEach { count ->
            DropdownMenuItem(
                text = { Text("$count คอลัมน์") },
                onClick = {
                    onRightColumnChange(count)
                    onDismissRequest()
                },
                leadingIcon = {
                    Icon(
                        Icons.Default.ViewColumn,
                        contentDescription = null,
                        tint = if (rightColumns == count) MaterialTheme.colorScheme.primary else LocalContentColor.current
                    )
                }
            )
        }
    }
}
