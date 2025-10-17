package com.example.edittana.product

import android.annotation.SuppressLint
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.edittana.MyApplication
import com.example.edittana.forms.ProductFormDialog
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@Composable
fun ManageProductsScreen(
    onNavigateUp: () -> Unit,
) {
    val context = LocalContext.current
    val application = context.applicationContext as MyApplication
    val productViewModel: ProductViewModel = viewModel(
        factory = ProductViewModelFactory(application.productRepository)
    )
    val uiState by productViewModel.uiState.collectAsState()

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { productViewModel.importProductsFromCsv(context, it) }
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
                    IconButton(onClick = { filePickerLauncher.launch("text/csv") }) {
                        Icon(Icons.Filled.UploadFile, contentDescription = "นำเข้าไฟล์สินค้า")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = {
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
            Box(modifier = Modifier.weight(1f)) {
                if (uiState.isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else {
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
                                onDeleteClick = { productViewModel.deleteProduct(it) }
                            )
                        }
                    }
                }
            }

            if (uiState.showEditProductDialog) {
                ProductFormDialog(
                    productToEdit = uiState.productToEdit,
                    availableCategories = uiState.uniqueGroups.filter { it.lowercase() != "ทั้งหมด" },
                    onDismissRequest = { productViewModel.onDismissEditProductDialog() },
                    onConfirmClick = { id, nickname, name, price, group, imageUrl ->
                        val priceDouble = price.toDoubleOrNull() ?: 0.0
                        productViewModel.upsertProduct(
                            id = uiState.productToEdit?.id,
                            nickname = nickname,
                            name = name,
                            price = priceDouble,
                            group = group.ifBlank { null },
                            imageUrl = imageUrl.ifBlank { null },
                            type = null // Pass null for type
                        )
                    },
                    onAddNewCategory = { productViewModel.addNewCategory(it) }
                )
            }
        }
    }
}

@Composable
fun ProductListItem(
    product: Product,
    onEditClick: (Product) -> Unit,
    onDeleteClick: (Product) -> Unit,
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