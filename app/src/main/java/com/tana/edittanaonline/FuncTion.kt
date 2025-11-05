package com.tana.edittanaonline

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import java.text.DecimalFormat

@Composable
fun RemoveConfirmationDialog(
    itemName: String,   // รับแค่ "ชื่อ" ของไอเทมที่จะลบมาแสดง
    onConfirm: () -> Unit, // Callback เมื่อกดยืนยัน
    onDismiss: () -> Unit,  // Callback เมื่อกดปิดหรือยกเลิก
) {
    AlertDialog(
        onDismissRequest = onDismiss, // เมื่อกดพื้นที่นอก Dialog ให้เรียก onDismiss
        title = { Text("ยืนยันการลบ") },
        text = { Text("คุณต้องการลบ '$itemName' ออกจากตะกร้าหรือไม่?") },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm() // เรียก onConfirm กลับไปให้ ViewModel จัดการต่อ
                }
            ) {
                Text("ยืนยัน")
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    onDismiss() // เรียก onDismiss กลับไป
                }
            ) {
                Text("ยกเลิก")
            }
        }
    )
}

// ในไฟล์ FuncTion.kt
// ในไฟล์ FuncTion.kt
// *** คัดลอกไปวางทับ fun viewDialog ตัวเก่าทั้งหมด ***
// ในไฟล์ FuncTion.kt
// *** คัดลอกไปวางทับ fun viewDialog ตัวเก่าทั้งหมด ***
// ในไฟล์ FuncTion.kt
// *** คัดลอกไปวางทับ fun viewDialog ตัวเก่าทั้งหมด ***

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ViewDialog(


    showDialog: Boolean,
    currentTotal: Double,
    paymentMethods: List<String>,
    selectedPayment: String,
    status: String,
    onPaymentSelected: (String) -> Unit,
    onDismissRequest: () -> Unit,
    onConfirm: (seller: String, payment: String) -> Unit,
    itemsInCart: List<CartItem>,
) {
    // ไม่จำเป็นต้องคำนวณ total ใหม่ เพราะ currentTotal ถูกส่งมาแล้ว
    // val actualTotal = itemsInCart.sumOf { (it.product.price ?: it.product.price) * it.quantity }

    if (showDialog) {
        // ใช้ Dialog เป็น Container หลัก
        Dialog(onDismissRequest = onDismissRequest) {
            // ใช้ Card เพื่อสร้างพื้นหลังและขอบโค้งมนสวยงาม
            Card(
                modifier = Modifier
                    .width(404.dp) // ทำให้ Dialog กว้างเกือบเต็มจอ
                    .wrapContentHeight(),
                shape = RoundedCornerShape(16.dp), // ขอบโค้งมนมากขึ้น
            ) {
                Column(
                    modifier = Modifier.padding(24.dp) // เพิ่ม Padding รอบๆ ให้ดูโปร่ง
                ) {
                    val decimalFormat = DecimalFormat("#,##0.##")
                    // --- 1. Title ---
                    Text(
                        text = "ข้อมูลการ${status}",
                        style = MaterialTheme.typography.headlineSmall, // ใช้ Style ที่ใหญ่และชัดเจน
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    // --- 2. Item List ---
                    Text(
                        "รายการสินค้า:",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    // --- 2.1 Table Header ---
                    Row(modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp)) {
                        Text("สินค้า [ราคา]", modifier = Modifier.weight(3f), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("จำนวน", modifier = Modifier.weight(1f), textAlign = TextAlign.End, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("รวม", modifier = Modifier.weight(1.5f), textAlign = TextAlign.End, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                    HorizontalDivider(modifier = Modifier.padding(bottom = 8.dp))

                    // --- 2.2 Table Body (ใช้ LazyColumn เพื่อรองรับรายการเยอะๆ) ---
                    Column(modifier = Modifier.fillMaxWidth()) {
                        itemsInCart.forEach { cartItem ->
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                                Text(
                                    text = "${cartItem.name} [${decimalFormat.format(cartItem.price)}]",
                                    modifier = Modifier.weight(3f),
                                    fontSize = 18.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = decimalFormat.format(cartItem.quantity),
                                    modifier = Modifier.weight(1f),
                                    textAlign = TextAlign.End,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = decimalFormat.format(cartItem.total),
                                    modifier = Modifier.weight(1.5f),
                                    textAlign = TextAlign.End,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(top = 8.dp, bottom = 16.dp))

                    // --- 3. Total Amount ---
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(
                            "ยอดรวม: ",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "฿${"%,.0f".format(currentTotal)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))

                    // --- 4. Payment Method ---
                    Row(modifier = Modifier.fillMaxWidth()) {
                        paymentMethods.forEach { method ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .selectable(
                                        selected = (method == selectedPayment),
                                        onClick = { onPaymentSelected(method) }
                                    )
                                    .padding(end = 16.dp) // เพิ่มระยะห่างระหว่างตัวเลือก
                            ) {
                                RadioButton(
                                    selected = (method == selectedPayment),
                                    onClick = { onPaymentSelected(method) }
                                )
                                Text(text = method, style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                        TextButton(onClick = onDismissRequest) {
                            Text("ยกเลิก")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { onConfirm(status, selectedPayment) }
                        ) {
                            Text("บันทึกใบรับซื้อ")
                        }
                    }
                    }
                    Spacer(modifier = Modifier.height(24.dp))

                    // --- 5. Action Buttons ---
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        
                } // End Column
            } // End Card
        } // End Dialog
    }
}
