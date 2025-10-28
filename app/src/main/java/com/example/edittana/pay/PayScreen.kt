package com.example.edittana.pay

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.CardDefaults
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.edittana.CartViewModel
import com.example.edittana.CartViewModelFactory
import com.example.edittana.MyApplication
import com.example.edittana.forms.AddPayDialog
import com.example.edittana.forms.DataEntryScreen
import com.example.edittana.product.Product
import com.example.edittana.product.ProductViewModel
import com.example.edittana.product.ProductViewModelFactory
import kotlin.math.abs

private const val FILTER_ALL = "ทั้งหมด"
private const val FILTER_FINANCE = "การเงิน"
private const val FILTER_SELL = "ขาย"
private const val FILTER_PAY = "จ่าย"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PayScreen(
    onNavigateUp: () -> Unit
) {
    val application = LocalContext.current.applicationContext as MyApplication
    val productViewModel: ProductViewModel = viewModel(factory = ProductViewModelFactory(application.productRepository))
    val cartViewModel: CartViewModel = viewModel(factory = CartViewModelFactory(application, application.billDao))

    val uiState by productViewModel.uiState.collectAsState()

    val paymentMethods = listOf("สด", "โอน")
    var selectedPaymentMethodState by rememberSaveable { mutableStateOf(paymentMethods.first()) }
    var leftColumnCount by remember { mutableIntStateOf(4) }
    var rightColumnCount by remember { mutableIntStateOf(2) }
    var showMenu by remember { mutableStateOf(false) }
    var activeFilter by remember { mutableStateOf(FILTER_SELL) }
    var isSearchActive by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showFinanceDialog by remember { mutableStateOf(false) }
    var showProductDialog by remember { mutableStateOf(false) }
    var productForSave by remember { mutableStateOf<Product?>(null) }

    LaunchedEffect(activeFilter) {
        val group = when (activeFilter) {
            FILTER_PAY -> "จ่าย"
            FILTER_SELL -> "ขาย"
            else -> null
        }
        productViewModel.selectGroupBuy(group)
    }

    Scaffold(
        topBar = {
            if (isSearchActive) {
                SearchAppBar(
                    query = searchQuery,
                    onQueryChange = {
                        searchQuery = it
                        productViewModel.onSearchQueryChange(it)
                    },
                    onClose = {
                        isSearchActive = false
                        searchQuery = ""
                        productViewModel.onSearchQueryChange("")
                    }
                )
            } else {
                DefaultAppBar(
                    onNavigateUp = onNavigateUp,
                    onSearchClick = { isSearchActive = true },
                    activeFilter = activeFilter,
                    onFilterChange = { newFilter ->
                        if (newFilter == FILTER_FINANCE) {
                            showFinanceDialog = true
                        } else {
                            searchQuery = ""
                            productViewModel.onSearchQueryChange("")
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
                productViewModel.onEditProductRequest(null)
            }) {
                Icon(Icons.Filled.Add, "เพิ่มรายจ่ายใหม่")
            }
        }
    ) { paddingValues ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(leftColumnCount),
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(uiState.displayedProducts) { product ->

                MyUiPayItem(
                    product = product,
                    onItemClick = {
                        // Logic เดิมของคุณ ไม่ต้องเปลี่ยน
                        productForSave = product
                        showProductDialog = true
                    },
                    onItemLongPress = {
                        // เพิ่มฟังก์ชันกดค้างเข้าไปได้เลย (ถ้าต้องการ)
                        productViewModel.onEditProductRequest(product)
                    }
                )
            }
        }
    }

    if (showFinanceDialog) {
        Dialog(
            onDismissRequest = { showFinanceDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = true, dismissOnClickOutside = true)
        ) {
            DataEntryScreen(
                caption = "เพิ่ม การเงิน",
                selected = 1.0,
                onCloseClick = { showFinanceDialog = false },
                onConfirmWithValue = { enteredValue ->
                    val amount = enteredValue.toDoubleOrNull()
                    if (amount != null && amount != 0.0) {
                        val isIncome = amount > 0
                        val tempProduct = Product(
                            id = "MN01",
                            name = if (isIncome) "เงินเข้า" else "เงินออก",
                            nickname = if (isIncome) "เงินเข้า" else "เงินออก",
                            price = abs(amount),
                            group = "การเงิน",
                            imageUrl = null,
                            type = "เงิน"
                        )
                        cartViewModel.addAndSaveToCart2(
                            product = tempProduct,
                            quantity = amount, // Quantity is always 1 for finance items
                            type = "เงิน",
                            note = "",
                            paymentMethod = "สด" // Finance items are always cash
                        )
                    }
                    showFinanceDialog = false
                }
            )
        }
    }

    if (uiState.showEditProductDialog) {
        AddPayDialog(
            onDismissRequest = { productViewModel.onDismissEditProductDialog() },
            onConfirmAddProduct = { nameFromDialog, priceFromDialog ->

                productViewModel.upsertProduct(
                    id = null,
                    nickname = nameFromDialog,
                    name = nameFromDialog,
                    price = 1.0,
                    group = "จ่าย",
                    imageUrl = null,
                    type = "จ่าย",
                    onComplete = { newProductWithRealId ->
                        // 1. บันทึกรายการจ่ายลงตะกร้า (Cart)
                        cartViewModel.addAndSaveToCart2(
                            product = newProductWithRealId,
                            quantity = priceFromDialog,
                            type = "จ่าย",
                            note = "",
                            paymentMethod = selectedPaymentMethodState
                        )

                        // 2. ปิด Dialog หลังจากทุกอย่างเสร็จสิ้น
                        productViewModel.onDismissEditProductDialog() // <--- ย้ายมาไว้ตรงนี้
                    }
                )
            }
        )
    }
    if (showProductDialog) {
        productForSave?.let { product ->
            Dialog(
                onDismissRequest = { showProductDialog = false },
                properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = true, dismissOnClickOutside = false)
            ) {
                Column(
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
                        .padding(16.dp)
                        .widthIn(max = 460.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    DataEntryScreen(
                        caption = "${activeFilter}${product.name}",
                        selected = 1.0,
                        onCloseClick = { showProductDialog = false },
                        onConfirmWithValue = { enteredValue ->
                            val quantity = enteredValue.toDoubleOrNull()
                            if (quantity != null && quantity > 0) {
                                cartViewModel.addAndSaveToCart2(
                                    product = product,
                                    quantity = quantity,
                                    type = activeFilter,
                                    note = "",
                                    paymentMethod = selectedPaymentMethodState
                                )
                                showProductDialog = false
                            }
                        }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        paymentMethods.forEach { method ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .selectable(
                                        selected = (method == selectedPaymentMethodState),
                                        onClick = { selectedPaymentMethodState = method },
                                        role = Role.RadioButton
                                    )
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                RadioButton(
                                    selected = (method == selectedPaymentMethodState),
                                    onClick = { selectedPaymentMethodState = method }
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(text = method, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DefaultAppBar(
    onNavigateUp: () -> Unit,
    onSearchClick: () -> Unit,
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
        title = { /* Empty */ },
        navigationIcon = {
            IconButton(onClick = onNavigateUp) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ย้อนกลับ")
            }
        },
        actions = {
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
        )
    }
}


@Composable
fun FilterButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val colors = if (isSelected) {
        ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        )
    } else {
        ButtonDefaults.textButtonColors(
            contentColor = LocalContentColor.current
        )
    }
    TextButton(onClick = onClick, colors = colors) {
        Icon(icon, contentDescription = text)
        Spacer(modifier = Modifier.width(4.dp))
        Text(text)
    }
}

@Composable
fun ColumnChoiceMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    leftColumns: Int,
    rightColumns: Int,
    onLeftColumnChange: (Int) -> Unit,
    onRightColumnChange: (Int) -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest
    ) {
        DropdownMenuItem(
            text = { Text("คอลัมน์ซ้าย: $leftColumns") },
            onClick = { onLeftColumnChange(if (leftColumns < 5) leftColumns + 1 else 1) },
            leadingIcon = { Icon(Icons.Default.ViewColumn, contentDescription = null) }
        )
        Divider()
        DropdownMenuItem(
            text = { Text("คอลัมน์ขวา: $rightColumns") },
            onClick = { onRightColumnChange(if (rightColumns < 3) rightColumns + 1 else 1) },
            leadingIcon = { Icon(Icons.Default.ViewColumn, contentDescription = null) }
        )
    }
}
@Composable
fun MyUiPayItem(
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
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .height(80.dp)
                .padding(horizontal = 16.dp), // เพิ่ม padding ด้านข้าง
            contentAlignment = Alignment.CenterStart // จัดข้อความให้อยู่กลางแนวตั้งและชิดซ้าย
        ) {
            Text(
                text = product.name, // แสดงแค่ชื่อ (nickname)
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}