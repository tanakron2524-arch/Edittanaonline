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
import androidx.compose.ui.graphics.Color.Companion.Red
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
import com.example.edittana.product.Product
import com.example.edittana.product.ProductViewModel
import com.example.edittana.product.ProductViewModelFactory
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuyScreen(
    onOpenDrawer: () -> Unit,
) {
    val application = LocalContext.current.applicationContext as MyApplication
    val productViewModel: ProductViewModel = viewModel(
        factory = ProductViewModelFactory(application.productRepository)
    )
    val cartViewModel: CartViewModel = viewModel(
        factory = CartViewModelFactory(application, application.billDao)
    )

    val productUiState by productViewModel.uiState.collectAsState()
    val cartUiState by cartViewModel.uiState.collectAsState()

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
                        .weight(0.20f)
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
                        .weight(0.65f)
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

                    val activeCartItems = if (selectedCartTabIndex == 0) cartUiState.cart1Items else cartUiState.cart2Items
                    val activeCartTotal = if (selectedCartTabIndex == 0) cartUiState.cart1Total else cartUiState.cart2Total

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

        ViewDialog(
            showDialog = true,
            itemsInCart = activeCartItems,
            currentTotal = activeCartTotal,
            paymentMethods = listOf("สด", "โอน"),
            selectedPayment = selectedPaymentMethodState,
            status = "ซื้อ",
            onPaymentSelected = { selectedPaymentMethodState = it },
            onDismissRequest = { showSellerPaymentInfoDialog = false },
            onConfirm = { noteFromDialog, paymentFromDialog ->
                lastBillTotal = activeCartTotal
                showSellerPaymentInfoDialog = false
                cartViewModel.saveAndPrintCart(
                    type = "ซื้อ",
                    note = "",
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
        return
    }
    LazyColumn(
        modifier = modifier.fillMaxHeight(),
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
                    style = MaterialTheme.typography.titleLarge,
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
        border = BorderStroke(1.dp, Red)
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