package com.example.edittana.forms

// ใน FormDialog.kt

import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.rememberAsyncImagePainter
import com.example.edittana.R
import com.example.edittana.SerializableProduct
import com.example.utils.ImageStorageManager
import java.io.File

// ... (imports อื่นๆ ของคุณ)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductFormDialog(
    productToEdit: SerializableProduct?,
    availableCategories: List<String>,
    onDismissRequest: () -> Unit,
    onConfirmClick: (id: String?, nickname: String, name: String, price: String, group: String, imageUrl: String) -> Unit,
    onAddNewCategory: (newCategoryName: String) -> Unit,
) {
    var name by remember(productToEdit) { mutableStateOf(productToEdit?.name ?: "") }
    var nickname by remember(productToEdit) { mutableStateOf(productToEdit?.nickname ?: "") }
    var price by remember(productToEdit) { mutableStateOf(productToEdit?.price?.toString() ?: "") }
    var selectedGroup by remember(productToEdit, availableCategories) {
        mutableStateOf(productToEdit?.group ?: "")
    }
    var isGroupDropdownExpanded by remember { mutableStateOf(false) }
    var imageUrlForDisplay by remember(productToEdit) { mutableStateOf(productToEdit?.imageUrl ?: "") }
    val context = LocalContext.current
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
        onResult = { uri: Uri? ->
            uri?.let { sourceUri ->
                val newImagePath = ImageStorageManager.saveImageToInternalStorage(context, sourceUri)
                if (newImagePath != null) {
                    val oldImagePath = imageUrlForDisplay
                    if (oldImagePath.isNotBlank() && oldImagePath.startsWith(context.filesDir.absolutePath)) {
                        ImageStorageManager.deleteImageFromInternalStorage(oldImagePath)
                    }
                    imageUrlForDisplay = newImagePath
                } else {
                    Log.e("ProductFormDialog", "Failed to save image. Uri: $sourceUri")
                }
            }
        }
    )
    var showAddCategoryDialog by remember { mutableStateOf(false) }

    LaunchedEffect(availableCategories, productToEdit) {
        val currentProductGroup = productToEdit?.group
        if (selectedGroup.isBlank() && currentProductGroup != null && availableCategories.contains(currentProductGroup)) {
            selectedGroup = currentProductGroup
        } else if (selectedGroup.isNotBlank() && !availableCategories.contains(selectedGroup)) {            // Handle case where category might have been deleted
        }
    }

    val isEditMode = productToEdit != null
    val dialogTitle = if (isEditMode) "แก้ไขสินค้า" else "เพิ่มสินค้าใหม่"
    val confirmButtonText = if (isEditMode) "บันทึก" else "เพิ่ม"

    Dialog(onDismissRequest = onDismissRequest) {
        Card(
            modifier = Modifier.widthIn(max = 350.dp).wrapContentHeight(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(dialogTitle, style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(value = nickname, onValueChange = { nickname = it }, label = { Text("ชื่อย่อ") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("ชื่อสินค้า") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text("ราคา") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                Spacer(modifier = Modifier.height(8.dp))

                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    ExposedDropdownMenuBox(expanded = isGroupDropdownExpanded, onExpandedChange = { isGroupDropdownExpanded = !isGroupDropdownExpanded }, modifier = Modifier.weight(1f)) {
                        OutlinedTextField(
                            value = if (selectedGroup.isNotBlank()) selectedGroup else "เลือกหมวดหมู่",
                            onValueChange = {},
                            label = { Text("หมวดหมู่") },
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isGroupDropdownExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = isGroupDropdownExpanded, onDismissRequest = { isGroupDropdownExpanded = false }) {
                            DropdownMenuItem(text = { Text("(ไม่ระบุ)") }, onClick = { selectedGroup = ""; isGroupDropdownExpanded = false })
                            val distinctSortedCategories = remember(availableCategories) { availableCategories.distinct().filter { it.isNotBlank() }.sorted() }
                            distinctSortedCategories.forEach { categoryOption ->
                                DropdownMenuItem(text = { Text(categoryOption) }, onClick = { selectedGroup = categoryOption; isGroupDropdownExpanded = false })
                            }
                        }
                    }
                    IconButton(onClick = { showAddCategoryDialog = true; isGroupDropdownExpanded = false }, modifier = Modifier.padding(start = 8.dp)) {
                        Icon(imageVector = Icons.Filled.Add, contentDescription = "เพิ่มหมวดหมู่ใหม่")
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    val painterToShow = rememberAsyncImagePainter(model = if (imageUrlForDisplay.isNotBlank()) File(imageUrlForDisplay) else R.drawable.placeholder_image, placeholder = painterResource(id = R.drawable.placeholder_image), error = painterResource(id = R.drawable.placeholder_image))
                    Box(modifier = Modifier.size(80.dp).clip(MaterialTheme.shapes.medium).background(MaterialTheme.colorScheme.surfaceVariant).clickable { imagePickerLauncher.launch("image/*") }, contentAlignment = Alignment.Center) {
                        if (imageUrlForDisplay.isNotBlank()) {
                            Image(painter = painterToShow, contentDescription = "พรีวิวรูปภาพสินค้า", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        } else {
                            Icon(imageVector = Icons.Filled.AddPhotoAlternate, contentDescription = "เพิ่มรูปภาพ", modifier = Modifier.size(40.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = onDismissRequest) { Text("ยกเลิก") }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(onClick = { onConfirmClick(productToEdit?.id, nickname, name, price, selectedGroup, imageUrlForDisplay) }, enabled = name.isNotBlank() && price.isNotBlank()) {
                            Text(confirmButtonText)
                        }
                    }
                }
            }
        }
    }

    if (showAddCategoryDialog) {
        var newCategoryName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddCategoryDialog = false },
            title = { Text("เพิ่มหมวดหมู่ใหม่") },
            text = { OutlinedTextField(value = newCategoryName, onValueChange = { newCategoryName = it }, label = { Text("ชื่อหมวดหมู่") }) },
            confirmButton = {
                Button(onClick = { onAddNewCategory(newCategoryName); showAddCategoryDialog = false }, enabled = newCategoryName.isNotBlank()) { Text("เพิ่ม") }
            },
            dismissButton = { TextButton(onClick = { showAddCategoryDialog = false }) { Text("ยกเลิก") } }
        )
    }
}

// --- 👇 วางโค้ด AddCategoryDialog Composable function ตรงนี้ ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddCategoryDialog(
    onDismissRequest: () -> Unit,
    onConfirmClick: (newCategoryName: String) -> Unit,
) {
    var newCategoryName by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismissRequest) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = MaterialTheme.shapes.large
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "เพิ่มหมวดหมู่ใหม่",
                    style = MaterialTheme.typography.titleLarge
                )

                OutlinedTextField(
                    value = newCategoryName,
                    onValueChange = { newCategoryName = it },
                    label = { Text("ชื่อหมวดหมู่") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismissRequest) {
                        Text("ยกเลิก")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val trimmedName = newCategoryName.trim()
                            if (trimmedName.isNotBlank()) {
                                onConfirmClick(trimmedName)
                            }
                        },
                        enabled = newCategoryName.trim().isNotBlank()
                    ) {
                        Text("เพิ่ม")
                    }
                }
            }
        }
    }
}

@Composable
fun ConfirmDeleteDialog(
    productName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ยืนยันการลบ") },
        text = { Text("คุณต้องการลบสินค้า '$productName' ใช่หรือไม่?") },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error
                )
            ) {
                Text("ลบ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("ยกเลิก")
            }
        }
    )
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddPayDialog(
    onDismissRequest: () -> Unit,
    // รับ lambda ที่จะเรียก addProduct จาก ViewModel
    onConfirmAddProduct: (name: String, price: Double) -> Unit
) {
    var productName by remember { mutableStateOf("") }
    var productPriceString by remember { mutableStateOf("") }

    var nameError by remember { mutableStateOf<String?>(null) }
    var priceError by remember { mutableStateOf<String?>(null) }

    fun validateFields(): Boolean {
        nameError = if (productName.isBlank()) "กรุณาใส่ชื่อสินค้า" else null
        val priceValue = productPriceString.toDoubleOrNull()
        priceError = if (priceValue == null || priceValue <= 0) "กรุณาใส่ราคาที่ถูกต้อง" else null
        return nameError == null && priceError == null
    }

    Dialog(onDismissRequest = onDismissRequest) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = MaterialTheme.shapes.large
        ) {
            Column(
                modifier = Modifier
                    .padding(all = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "เพิ่มสินค้า (อย่างง่าย)",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )

                // ชื่อสินค้า (name)
                OutlinedTextField(
                    value = productName,
                    onValueChange = { productName = it; nameError = null },
                    label = { Text("ชื่อสินค้า") },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next
                    ),
                    singleLine = true,
                    isError = nameError != null,
                    supportingText = nameError?.let { { Text(it) } }
                )

                // ยอด/ราคา (price)
                OutlinedTextField(
                    value = productPriceString,
                    onValueChange = { newPrice ->
                        // อนุญาตให้ใส่เฉพาะตัวเลขและจุดทศนิยม
                        if (newPrice.all { char -> char.isDigit() || char == '.' } && newPrice.count { it == '.' } <= 1) {
                            productPriceString = newPrice
                        }
                        priceError = null
                    },
                    label = { Text("ราคา") },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal, // ใช้ Decimal สำหรับราคา
                        imeAction = ImeAction.Done
                    ),
                    singleLine = true,
                    isError = priceError != null,
                    supportingText = priceError?.let { { Text(it) } }
                )

                Spacer(modifier = Modifier.height(8.dp))

                // ปุ่ม
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismissRequest) {
                        Text("ยกเลิก")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (validateFields()) {
                                val name = productName.trim()
                                val price = productPriceString.toDoubleOrNull() ?: 0.0 // ควรมีการจัดการที่ดีกว่าถ้า toDoubleOrNull เป็น null
                                onConfirmAddProduct(name, price)
                            }
                        }
                    ) {
                        Text("บันทึกสินค้า")
                    }
                }
            }
        }
    }
}