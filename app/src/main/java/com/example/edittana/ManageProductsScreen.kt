package com.example.edittana

//import com.example.edittana.forms.ConfirmDeleteDialog
import android.annotation.SuppressLint
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.edittana.forms.ProductFormDialog
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@Composable
fun ManageProductsScreen(
    productViewModel: ProductViewModel = viewModel(),
    onNavigateUp: () -> Unit,
) {
    val uiState by productViewModel.uiState.collectAsState()

    // ฟังก์ชันนี้จะถูกเรียกใช้เมื่อโหลดหน้าจอครั้งแรก หรือเมื่อ ViewModel ถูกสร้าง
    LaunchedEffect(Unit) {
        productViewModel.loadProducts()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("จัดการสินค้า") },
                navigationIcon = {
                    IconButton(onClick = onNavigateUp) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ย้อนกลับ")
                    }
                },
                actions = {
                    IconButton(onClick = { /* TODO: Implement import */ }) {
                        Icon(Icons.Filled.UploadFile, contentDescription = "นำเข้าไฟล์สินค้า")
                    }

                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                // เรียกฟังก์ชันสำหรับ "เพิ่ม" สินค้าใหม่ (productToEdit จะเป็น null)
                productViewModel.onEditProductRequest(null)
            }) {
                Icon(Icons.Filled.Add, "เพิ่มสินค้าใหม่")
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // โค้ดส่วน CategoryFilterRow และ Divider ยังเหมือนเดิม

            Box(modifier = Modifier.weight(1f)) {
                if (uiState.isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else {
                    // ใช้ displayedProducts จาก ViewModel โดยตรง
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(
                            items = uiState.displayedProducts,
                            key = { product -> product.id }
                        ) { product ->
                            ProductListItem(
                                product = product,
                                onEditClick = { productViewModel.onEditProductRequest(it) },
                                onDeleteClick = { /* TODO: Implement delete confirmation */ }
                            )
                        }
                    }
                }
            }

            // --- ไดอะล็อกสำหรับ เพิ่ม/แก้ไข สินค้า ---
            if (uiState.showEditProductDialog) {
                ProductFormDialog(
                    productToEdit = uiState.productToEdit,
                    availableCategories = uiState.uniqueGroups.filter { it.lowercase() != "ทั้งหมด" },
                    onDismissRequest = { productViewModel.onDismissEditProductDialog() },
                    onConfirmClick = { id, nickname, name, price, group, imageUrl ->
                        val priceDouble = price.toDoubleOrNull() ?: 0.0

                        if (uiState.productToEdit != null) {
                            // --- โหมดแก้ไข ---
                            productViewModel.updateProduct(
                                SerializableProduct(
                                    id = uiState.productToEdit!!.id,
                                    nickname = nickname,
                                    name = name,
                                    price = priceDouble,
                                    group = group.ifBlank { null },
                                    imageUrl = imageUrl.ifBlank { null }
                                )
                            )
                        } else {
                            // --- โหมดเพิ่มใหม่ ---
                            productViewModel.addProduct(
                                nickname = nickname,
                                name = name,
                                price = priceDouble,
                                group = group.ifBlank { null },
                                imageUrl = imageUrl.ifBlank { null }
                            )
                        }
                    },
                    onAddNewCategory = { /* TODO: Implement add category */ }
                )
            }
        }
    }
}

// Composable ProductListItem และอื่นๆ ควรจะยังอยู่เหมือนเดิม
@Composable
fun ProductListItem(
    product: SerializableProduct,
    onEditClick: (SerializableProduct) -> Unit,
    onDeleteClick: (SerializableProduct) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .height(120.dp)
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.secondaryContainer)
            ) {
                if (product.imageUrl?.isNotBlank() == true) {
                    AsyncImage(
                        model = File(product.imageUrl),
                        contentDescription = product.name,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.AddPhotoAlternate,
                        contentDescription = "No Image",
                        modifier = Modifier
                            .size(48.dp)
                            .align(Alignment.Center),
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                IconButton(
                    onClick = { onDeleteClick(product) },
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = Color.White)
                }
            }
            Column(modifier = Modifier.padding(8.dp)) {
                Text(product.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("ราคา: ${"%,.0f".format(product.price)}", style = MaterialTheme.typography.bodyMedium)
                Button(
                    onClick = { onEditClick(product) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    Text("แก้ไข")
                }
            }
        }
    }
}