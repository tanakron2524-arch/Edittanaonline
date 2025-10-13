package com.example.edittana

//import ProductFormDialog
// --- เพิ่ม Imports ที่จำเป็น ---
import android.annotation.SuppressLint
import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.edittana.forms.ConfirmDeleteDialog
import com.example.edittana.forms.ProductFormDialog
import java.io.File


@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter") // Will be handled
@Composable
fun ManageProductsScreen(
    productViewModel: ProductViewModel = viewModel(), // Obtain ViewModel instance
    onNavigateUp: () -> Unit,

) {

    var showImportFileDialog by remember { mutableStateOf(false) }
    val uiState by productViewModel.uiState.collectAsState()
    //var showTestDeleteDialog by remember { mutableStateOf(false) } // <<--- เพิ่มบรรทัดนี้
    // ------------------------------
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("จัดการสินค้า") },
                navigationIcon = {
                    IconButton(onClick = onNavigateUp) { // <<< เรียก onNavigateUp
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack, // <<< ใช้ไอคอนลูกศรกลับ
                            contentDescription = "ย้อนกลับ"
                        )
                    }
                },
                actions = { // <<--- เพิ่ม actions ที่นี่
                    IconButton(onClick = {
                        showImportFileDialog = true // <<--- สั่งให้ Dialog แสดง
                    }) {
                        Icon(
                            imageVector = Icons.Filled.UploadFile, // <<--- เปลี่ยนไอคอนตามต้องการ
                            contentDescription = "นำเข้าไฟล์สินค้า"
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                productViewModel.onShowAddProductDialogChange(true)
            }) {
                Icon(Icons.Filled.Add, "เพิ่มสินค้าใหม่")
            }
        }
    ) { paddingValues -> // paddingValues from Scaffold
        Column( // This is the MAIN Column for the Scaffold's content
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues) // Apply paddingValues from Scaffold HERE ONCE
        ) {
            // Section 1: Category Filter
            CategoryFilterRow(
                categories = uiState.uniqueGroups,
                selectedCategory = uiState.selectedGroup,
                onCategorySelected = { category ->
                    productViewModel.selectGroup(category)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp) // Padding for the CategoryFilterRow itself
            )

            Divider()

            // Section 2: Product List Area - This Box will take the remaining space
            Box(modifier = Modifier.weight(1f)) {
                if (uiState.isLoading) {
                    Log.d("ManageScreenDebug", "BRANCH: isLoading is TRUE")
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else if (uiState.errorMessage != null) {
                    Log.d(
                        "ManageScreenDebug",
                        "BRANCH: errorMessage is NOT NULL - '${uiState.errorMessage}'"
                    )
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            "เกิดข้อผิดพลาด: ${uiState.errorMessage}",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                } else { // This else block is for displaying the product list or empty/error state for products
                    Log.d(
                        "ManageScreenDebug",
                        "BRANCH: ELSE - Attempting to display ProductList/Grid"
                    )
                    val filteredProducts = uiState.allProducts.filter { product ->
                        uiState.selectedGroup == null || product.group == uiState.selectedGroup
                    }
                    Log.d("ManageScreenDebug", "  allProducts count: ${uiState.allProducts.size}")
                    Log.d("ManageScreenDebug", "  filteredProducts count: ${filteredProducts.size}")
                    if (uiState.showConfirmDeleteDialog && uiState.productToDeleteId != null) {
                        val productToDelete =
                            uiState.allProducts.find { it.id == uiState.productToDeleteId }
                        if (productToDelete != null) {
                            ConfirmDeleteDialog( // <<--- เรียกใช้ ConfirmDeleteDialog ที่นิยามไว้
                                productName = productToDelete.name,
                                onConfirm = { productViewModel.confirmDeleteProduct() },
                                onDismiss = { productViewModel.cancelDeleteProduct() }
                            )
                        } else {
                            // Handle case where product is not found, dismiss dialog
                            LaunchedEffect(uiState.productToDeleteId) {
                                Log.w(
                                    "ManageScreen",
                                    "Product with ID ${uiState.productToDeleteId} not found for delete dialog. Dismissing."
                                )
                                productViewModel.cancelDeleteProduct()
                            }
                        }
                    }
                    if (filteredProducts.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                if (uiState.allProducts.isEmpty()) "ยังไม่มีสินค้าในระบบเลย"
                                else "ไม่พบสินค้าในหมวดหมู่นี้"
                            )
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            modifier = Modifier
                                .fillMaxSize() // Fills the parent Box which has weight(1f)
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(
                                items = filteredProducts, // Explicitly name the parameter for clarity
                                key = { product -> product.id }
                            ) { product ->
                                ProductListItem(
                                    product = product,
                                    onEditClick = { productItemClicked -> // productItemClicked คือ 'product' ที่ ProductListItem ส่งกลับมา
                                        Log.d(
                                            "ManageScreen",
                                            "Edit clicked for: ${productItemClicked.name}"
                                        )
                                        productViewModel.onEditProductRequest(productItemClicked) // <<--- เรียก ViewModel
                                    },
                                    onDeleteClick = { productItemClicked -> // productItemClicked คือ 'product' ที่ ProductListItem ส่งกลับมา
                                        Log.d(
                                            "ManageScreen",
                                            "Delete clicked for: ${productItemClicked.name}"
                                        )

                                        productViewModel.onDeleteProductRequest(productItemClicked.id) // <<--- เรียก ViewModel ส่ง ID
                                    }
                                )
                            }
                        }
                    }
                }
            } // End of Box for Product List Area

            // Add Product Dialog (still within the MAIN Column, after the Product List Area Box)
            // ใน ManageProductsScreen.kt

// ... (ส่วนอื่นๆ ของ ManageProductsScreen) ...

            // Add Product Dialog (still within the MAIN Column, after the Product List Area Box)
            if (uiState.showAddProductDialog) {
                ProductFormDialog(
                    productToEdit = uiState.productToEdit,
                    // --- 👇 ส่งค่าสำหรับพารามิเตอร์ที่ขาดไป ---
                    availableCategories = uiState.uniqueGroups.filter { it.lowercase() != "ทั้งหมด" }, // หรือ uiState.allCategories ถ้ามี
                    onAddNewCategory = { newCategoryName ->
                        // productViewModel.addNewCategory(newCategoryName) // <<--- สมมติว่ามี function นี้ใน ViewModel
                    },
                    // --- 👆 สิ้นสุดการเพิ่มพารามิเตอร์ ---
                    onDismissRequest = {
                        Log.d("ManageProductsScreen", "Dialog Dismiss Requested")
                        productViewModel.onShowAddProductDialogChange(false)
                        // productViewModel.clearProductToEdit() // เคลียร์ productToEdit เมื่อปิด Dialog
                    },
                    onConfirmClick = { id,nickname, name, price, group, imageUrl ->
                        val priceDouble = price.toDoubleOrNull()
                        if (priceDouble == null) {
                            Log.e("ManageProductsScreen", "Invalid price format.")
                            // TODO: Show error to user
                            return@ProductFormDialog
                        }

                        val productBeingEdited = uiState.productToEdit

                        if (id != null && productBeingEdited != null) { // Edit mode
                            productViewModel.updateProduct(
                                productBeingEdited.copy(
                                    nickname = nickname,
                                    name = name,
                                    price = priceDouble,
                                    group = group.takeIf { it.isNotBlank() },
                                    imageUrl = imageUrl.takeIf { it.isNotBlank() }
                                )
                            )
                        } else { // Add mode
                            productViewModel.addProduct(nickname,name, priceDouble, group, imageUrl)
                        }
                        // ปิด Dialog อัตโนมัติหลังจากการยืนยัน
                        // productViewModel.onShowAddProductDialogChange(false) // ViewModel ควรจัดการเอง
                    }
                )
            }
        }

    }

    if (showImportFileDialog) {
        ImportProductFileDialog(
            onDismissRequest = { showImportFileDialog = false },
            onConfirmImport = { selectedFileUri: Uri -> // <<--- รับ Uri
                showImportFileDialog = false // ปิด Dialog หลังจากเลือกไฟล์แล้ว

                Log.d("ManageScreenDebug", "onConfirmImport called in ManageScreen. URI: $selectedFileUri") // <<-- เพิ่ม Log นี้
             productViewModel.importProductsFromFile(selectedFileUri)
//             //
            }
        )
    }
}
@Composable
private fun ImportProductFileDialog(
    // เปลี่ยนเป็น private ถ้าใช้เฉพาะในไฟล์นี้
    onDismissRequest: () -> Unit,
    onConfirmImport: (Uri) -> Unit, // หรือ Uri
) {
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri: Uri? ->
            uri?.let { selectedFileUri ->
                Log.d("ImportDialogDebug", "File Picker returned URI: $selectedFileUri") // <<-- เพิ่ม Log นี้
             onConfirmImport(selectedFileUri) // (B) จุดนี้คือการเรียก callback กลับไปที่ ManageProductsScreen
//             // ^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^
         } ?: run {
             Log.w("ImportDialogDebug", "File Picker returned null URI.") // <<-- เพิ่ม Log นี้
         }
        }
    )


    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text("นำเข้าไฟล์ข้อมูลสินค้า") },
        text = {
            Column {
                Text("เลือกไฟล์ข้อมูลสินค้า (เช่น .csv, .json) เพื่อนำเข้าระบบ")
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = {
                    try {
                        // ระบุ MIME types ที่ต้องการให้ผู้ใช้เลือกได้
                        filePickerLauncher.launch(arrayOf("text/csv", "application/json", "application/vnd.ms-excel", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                        // ตัวอย่าง MIME Types:
                        // "text/csv" -> .csv
                        // "application/json" -> .json
                        // "application/vnd.ms-excel" -> .xls (เก่า)
                        // "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" -> .xlsx (ใหม่)
                        // "*/*" -> ไฟล์ทุกประเภท (ไม่แนะนำถ้าเป็นไปได้ ให้ระบุเฉพาะเจาะจง)
                    } catch (e: Exception) {
                        // จัดการกรณีที่อาจจะไม่มี Activity ที่รองรับ Intent นี้ (โอกาสน้อยมากสำหรับ File Picker)
                        Log.e("ImportDialog", "Error launching file picker", e)
                        // TODO: แสดงข้อความข้อผิดพลาดให้ผู้ใช้
                    }
                }) {
                    Text("เลือกไฟล์...")
                }
            }
        },
        confirmButton = {
            // ปุ่ม "นำเข้า" อาจจะไม่จำเป็นแล้ว ถ้าการเลือกไฟล์จาก Picker ถือเป็นการยืนยันเลย
            // หรือจะเก็บไว้ แล้วให้ onConfirmImport แค่เก็บ Uri ไว้ก่อน
            // แล้วให้ผู้ใช้กดยืนยันอีกทีก็ได้ แต่จะซับซ้อนขึ้นเล็กน้อย
            // สำหรับตอนนี้ ผมจะ comment ออกไปก่อน เพราะ onConfirmImport ถูกเรียกจาก onResult ของ Launcher แล้ว
            /*
            Button(
                onClick = {
                    // หาก onConfirmImport ไม่ได้ถูกเรียกจาก launcher โดยตรง
                    // คุณจะต้องมี state เก็บ Uri ที่เลือกไว้ แล้วส่งจากที่นี่
                    // onConfirmImport(uriที่เก็บไว้)
                    Log.d("ImportDialog", "Confirm button (manual) clicked")
                }
            ) {
                Text("นำเข้า")
            }
            */
        },
        dismissButton = {
            Button(onClick = onDismissRequest) {
                Text("ยกเลิก")
            }
        }
    )
}



@Composable
fun CategoryFilterRow(
    categories: List<String>,
    selectedCategory: String?, // null means "All"
    onCategorySelected: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (categories.isEmpty()) {
        Text("กำลังโหลดหมวดหมู่...", modifier = modifier.padding(horizontal = 16.dp)) // Apply modifier here too
        return
    }
    LazyRow(
        modifier = modifier, // The modifier passed from ManageProductsScreen is applied here
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(items = categories) { category -> // Explicitly name the parameter
            val actualCategoryToSelect = if (category == "ทั้งหมด") null else category
            FilterChip(
                selected = selectedCategory == actualCategoryToSelect || (selectedCategory == null && category == "ทั้งหมด"),
                onClick = { onCategorySelected(actualCategoryToSelect) },
                label = { Text(category) }
            )
        }
    }
}

@Composable
fun ProductListItem(
    product: SerializableProduct,
    onEditClick: (SerializableProduct) -> Unit,
    onDeleteClick: (SerializableProduct) -> Unit,
    modifier: Modifier = Modifier,
) {
    // ใช้ Box เพื่อให้เราสามารถวาง Card และ IconButton ซ้อนทับกันได้
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onEditClick(product) }, // ทำให้ Card ทั้งใบกดเพื่อ "แก้ไข" ได้
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp) // ความโค้งมนของ Card
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // --- ส่วนรูปภาพ (เหมือนเดิมที่คุณชอบ) ---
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

            Spacer(modifier = Modifier.width(16.dp))

            // --- ส่วนข้อความ (เหมือนเดิมที่คุณชอบ และกินพื้นที่ที่เหลือ) ---
            Column(
                modifier = Modifier
                    .weight(1f) // <<< สำคัญ: ให้ Column นี้กินพื้นที่ว่างทั้งหมดเพื่อดันปุ่มไปทางขวา
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                val priceText = if (product.price % 1 == 0.0) {
                    "%,.0f บาท".format(product.price)
                } else {
                    "%,.1f บาท".format(product.price)
                }
                Text(text = priceText, style = MaterialTheme.typography.bodyMedium)
            }

            // VVVV ย้ายปุ่มลบกลับมาไว้ท้ายสุดของ Row เหมือนเดิม VVVV
            IconButton(
                onClick = {
                    // onClick ของ IconButton จะทำงานก่อน clickable ของ Card
                    // ทำให้เมื่อกดปุ่มนี้ จะเป็นการ "ลบ" เท่านั้น ไม่ใช่ "แก้ไข"
                    onDeleteClick(product)
                },
                modifier = Modifier.padding(horizontal = 8.dp) // เพิ่ม padding ให้ปุ่มไม่ชิดขอบ
            ) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "ลบสินค้า",
                    tint = MaterialTheme.colorScheme.error // <<< ใช้สีแดงมาตรฐาน เห็นชัดแน่นอน
                )
            }
            // ^^^^^^ สิ้นสุดส่วนปุ่มลบ ^^^^^^
        }
    }
}