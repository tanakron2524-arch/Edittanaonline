package com.tana.edittanaonline.forms

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.tana.edittanaonline.product.Product

@Composable
fun AddPayDialog(
    productToEdit: Product? = null,
    onDismissRequest: () -> Unit,
    onConfirmAddProduct: (String, Double) -> Unit
) {
    var name by remember { mutableStateOf(productToEdit?.name ?: "") }
    var price by remember { mutableStateOf(productToEdit?.price?.toString() ?: "") }
    var isNameError by remember { mutableStateOf(false) }
    var isPriceError by remember { mutableStateOf(false) }
    val nameFocusRequester = remember { FocusRequester() }
    val priceFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        if (productToEdit == null) {
            nameFocusRequester.requestFocus()
        }
    }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(if (productToEdit == null) "เพิ่มรายการจ่าย" else "แก้ไขรายการจ่าย") },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; isNameError = false },
                    label = { Text("ชื่อรายการ") },
                    isError = isNameError,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().focusRequester(nameFocusRequester),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { priceFocusRequester.requestFocus() })
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = price,
                    onValueChange = { price = it; isPriceError = false },
                    label = { Text("จำนวนเงิน") },
                    isError = isPriceError,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = {
                        val priceDouble = price.toDoubleOrNull()
                        if (name.isNotBlank() && priceDouble != null && priceDouble > 0) {
                            onConfirmAddProduct(name, priceDouble)
                        } else {
                            if (name.isBlank()) isNameError = true
                            if (priceDouble == null || priceDouble <= 0) isPriceError = true
                        }
                    }),
                    modifier = Modifier.fillMaxWidth().focusRequester(priceFocusRequester)
                )
            }
        },
        confirmButton = {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = onDismissRequest) {
                    Text("ยกเลิก")
                }
                TextButton(
                    onClick = {
                        val priceDouble = price.toDoubleOrNull()
                        if (name.isNotBlank() && priceDouble != null && priceDouble > 0) {
                            onConfirmAddProduct(name, priceDouble)
                        } else {
                            if (name.isBlank()) isNameError = true
                            if (priceDouble == null || priceDouble <= 0) isPriceError = true
                        }
                    }
                ) {
                    Text("บันทึก")
                }
            }
        }
    )
}
