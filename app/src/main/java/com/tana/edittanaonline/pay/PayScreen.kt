package com.tana.edittanaonline.pay

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Color.Companion.Red
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tana.edittanaonline.CartViewModel
import com.tana.edittanaonline.forms.AddPayDialog
import com.tana.edittanaonline.forms.DataEntryScreen
import com.tana.edittanaonline.product.Product
import com.tana.edittanaonline.product.ProductViewModel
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
    val productViewModel: ProductViewModel = viewModel(factory = ProductViewModel.Factory)
    val cartViewModel: CartViewModel = viewModel(factory = CartViewModel.Factory)

    val uiState by productViewModel.uiState.collectAsState()

    val paymentMethods = listOf("สด", "โอน")
    var selectedPaymentMethodState by rememberSaveable { mutableStateOf(paymentMethods.first()) }
    var leftColumnCount by remember { mutableIntStateOf(4) }
    var showMenu by remember { mutableStateOf(false) }
    var activeFilter by remember { mutableStateOf(FILTER_PAY) } // Default to PAY
    var isSearchActive by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showFinanceDialog by remember { mutableStateOf(false) }
    var showProductDialog by remember { mutableStateOf(false) }
    var productForSave by remember { mutableStateOf<Product?>(null) }

    LaunchedEffect(activeFilter) {
        val group = when (activeFilter) {
            FILTER_PAY -> "จ่าย"
            FILTER_SELL -> "ขาย"
            else -> null // For FILTER_ALL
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
                    onLeftColumnChange = { leftColumnCount = it }
                )
            }
        },
        floatingActionButton = {
            if (activeFilter == FILTER_PAY) {
                FloatingActionButton(onClick = {
                    productViewModel.onEditProductRequest(null) // This will trigger the AddPayDialog
                }) {
                    Icon(Icons.Filled.Add, "เพิ่มรายจ่ายใหม่")
                }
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
                        productForSave = product
                        showProductDialog = true
                    },
                    onItemLongPress = {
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
                            quantity = amount, 
                            type = "เงิน",
                            note = "",
                            paymentMethod = "สด"
                        )
                    }
                    showFinanceDialog = false
                }
            )
        }
    }

    if (uiState.showEditProductDialog) {
        AddPayDialog(
            productToEdit = uiState.productToEdit,
            onDismissRequest = { productViewModel.onDismissEditProductDialog() },
            onConfirmAddProduct = { nameFromDialog, priceFromDialog ->
                productViewModel.upsertProduct(
                    id = uiState.productToEdit?.id,
                    nickname = nameFromDialog,
                    name = nameFromDialog,
                    price = 1.0, // Price for pay items is usually 1, the real value is in quantity
                    group = "จ่าย",
                    imageUrl = null,
                    type = "จ่าย",
                    onComplete = { newProductWithRealId ->
                        cartViewModel.addAndSaveToCart2(
                            product = newProductWithRealId,
                            quantity = priceFromDialog, // The entered 'price' is the actual expense value
                            type = "จ่าย",
                            note = "",
                            paymentMethod = selectedPaymentMethodState
                        )
                        productViewModel.onDismissEditProductDialog()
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
                        caption = "${activeFilter} ${product.name}",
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
    onLeftColumnChange: (Int) -> Unit
) {
    TopAppBar(
        title = { Text("ซื้อ / จ่าย") },
        navigationIcon = {
            IconButton(onClick = onNavigateUp) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
        },
        actions = {
            AppBarFilterChip(label = FILTER_PAY, isSelected = activeFilter == FILTER_PAY, onClick = { onFilterChange(FILTER_PAY) })
            AppBarFilterChip(label = FILTER_SELL, isSelected = activeFilter == FILTER_SELL, onClick = { onFilterChange(FILTER_SELL) })
            AppBarFilterChip(label = FILTER_FINANCE, isSelected = activeFilter == FILTER_FINANCE, onClick = { onFilterChange(FILTER_FINANCE) })

            IconButton(onClick = onSearchClick) {
                Icon(Icons.Default.Search, contentDescription = "Search")
            }
            Box {
                IconButton(onClick = { onShowMenuChange(true) }) {
                    Icon(Icons.Default.MoreVert, contentDescription = "More options")
                }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { onShowMenuChange(false) }
                ) {
                    DropdownMenuItem(text = { Text("คอลัมน์: $leftColumns") }, onClick = { })
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onLeftColumnChange(maxOf(1, leftColumns - 1)) }) {
                            Icon(Icons.Default.Remove, contentDescription = "Decrease columns")
                        }
                        Icon(Icons.Default.ViewColumn, contentDescription = "Columns icon")
                        IconButton(onClick = { onLeftColumnChange(minOf(8, leftColumns + 1)) }) {
                            Icon(Icons.Default.Add, contentDescription = "Increase columns")
                        }
                    }
                }
            }
        }
    )
}

@Composable
fun AppBarFilterChip(label: String, isSelected: Boolean, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.textButtonColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
            contentColor = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer else LocalContentColor.current
        ),
        modifier = Modifier.padding(horizontal = 4.dp)
    ) {
        Text(text = label, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchAppBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    TopAppBar(
        title = {
            TextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                placeholder = { Text("ค้นหา...") },
                singleLine = true
            )
        },
        navigationIcon = {
            IconButton(onClick = {
                onClose()
                focusManager.clearFocus()
            }) {
                Icon(Icons.Filled.Close, contentDescription = "Close search")
            }
        }
    )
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
            .height(IntrinsicSize.Min)
            .combinedClickable(onClick = onItemClick, onLongClick = onItemLongPress),
        shape = RoundedCornerShape(8.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, Red)
    ) {
        Column(
            modifier = Modifier
                .padding(8.dp)
                .defaultMinSize(minHeight = 64.dp)
            .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = product.name,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
