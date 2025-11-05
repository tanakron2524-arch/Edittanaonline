package com.tana.edittanaonline.forms


// ... imports อื่นๆ

//import android.icu.text.DecimalFormat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.tana.edittanaonline.product.Product
import java.text.DecimalFormat


private enum class NumpadFocus { QUANTITY, PRICE }
private fun formatWithCommas(numberString: String): String {
    // ถ้าว่าง หรือมีแค่จุด หรือลงท้ายด้วยจุด ให้แสดงผลตามที่พิมพ์เลย
    if (numberString.isEmpty() || numberString == "." || numberString.endsWith(".")) {
        return numberString
    }

    // ถ้ามีทศนิยม ให้แยกส่วนจำนวนเต็มออกมา
    val integerPartString = numberString.split('.').getOrNull(0) ?: return numberString
    val decimalPart = if (numberString.contains(".")) "." + numberString.split('.')[1] else ""

    // แปลงส่วนจำนวนเต็มเป็น Double เพื่อจัดการ
    val integerValue = integerPartString.toDoubleOrNull() ?: return numberString // ถ้าแปลงไม่ได้ ให้คืนค่าเดิม

    // ใช้ DecimalFormat ในการจัดรูปแบบ
    val formatter = DecimalFormat("#,###")
    val formattedInteger = formatter.format(integerValue)

    // เอามารวมกับส่วนทศนิยม (ถ้ามี)
    return formattedInteger + decimalPart
}

@Composable
fun QuantityPriceNumpadDialog(
    product: Product, // <--- แก้ไขเป็นแบบนี้
    onDismiss: () -> Unit,
    onConfirm: (quantity: Double, price: Double) -> Unit,
) {
    val doubleFormat =DecimalFormat("#,##0.#")
    var quantityString by remember { mutableStateOf("0") }
    var priceString by remember { mutableStateOf(String.format(doubleFormat.format(product.price), product.price ?: 0.0)) }
    var currentFocus by remember { mutableStateOf(NumpadFocus.QUANTITY) }

    val activeColor = MaterialTheme.colorScheme.primary
    val inactiveColor = Color(0xFFF5F5F5)

    Dialog(
        onDismissRequest = onDismiss,
        // VVVVVV --- เพิ่ม 2 บรรทัดนี้เข้าไปครับ --- VVVVVV
        properties = DialogProperties(
            dismissOnClickOutside = false
        )
    ) {
        Card(
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth() // <<-- ทำให้ Dialog กว้างเต็มหน้าจอ
                .padding(horizontal = 8.dp), // <<-- เว้นขอบซ้ายขวาไว้ 24.dp // 1. ปรับความกว้างเป็น 350.dp
            colors = CardDefaults.cardColors(
                containerColor = Color.LightGray.copy(alpha = 0.9f) // 2. กำหนดสีพื้นหลังเป็นเทาอ่อน
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // --- ส่วนแสดงผล ---
                Text(product.name ?: "สินค้า", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // ช่องจำนวน
                    Column(modifier = Modifier.weight(1f)) {
                        Text("จำนวน", style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = 2.dp,
                                    color = if (currentFocus == NumpadFocus.QUANTITY) activeColor else Color.Transparent,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clip(RoundedCornerShape(8.dp))
                                .background(inactiveColor)
                                .clickable { currentFocus = NumpadFocus.QUANTITY }
                                .padding(vertical = 12.dp)
                        ) {
                            Text(
                                text = formatWithCommas(quantityString), // <<< เรียกใช้ฟังก์ชันที่นี่
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.align(Alignment.Center)
                            )

                        }
                    }
                    // ช่องราคา
                    Column(modifier = Modifier.weight(1f)) {
                        Text("ราคา", style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = 2.dp,
                                    color = if (currentFocus == NumpadFocus.PRICE) activeColor else Color.Transparent,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clip(RoundedCornerShape(8.dp))
                                .background(inactiveColor)
                                .clickable { currentFocus = NumpadFocus.PRICE }
                                .padding(vertical = 12.dp)
                        ) {
                            Text(
                                text = formatWithCommas(priceString), // <<< เรียกใช้ฟังก์ชันที่นี่ด้วย
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))

                // --- ส่วนปุ่มกด Numpad ---
                val numpadKeys = listOf(listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("ลบ", "0", ".") // ใช้ "ลบ" เป็นตัวแทนของ Backspace
                )
                numpadKeys.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                    ) {
                        row.forEach { key ->
                            Button(
                                onClick = {
                                    val currentString = if (currentFocus == NumpadFocus.QUANTITY) quantityString else priceString
                                    val newString = when (key) {
                                        "ลบ" -> currentString.dropLast(1).ifEmpty { "0" }
                                        "." -> if (currentString.contains(".")) currentString else "$currentString."
                                        else -> if (currentString == "0" && key != ".") key else currentString + key
                                    }
                                    if (currentFocus == NumpadFocus.QUANTITY) {
                                        quantityString = newString
                                    } else {
                                        priceString = newString
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f) // <<-- ให้ปุ่มแบ่งความกว้างเท่าๆ กัน
                                    .height(70.dp) // <<-- คงความสูงไว้เท่าเดิม
                                    .border(BorderStroke(1.dp, Color.Black), shape = RoundedCornerShape(8.dp)),                                shape = RoundedCornerShape(8.dp),
                                // --- (แก้ไข) เปลี่ยนสีปุ่ม "ลบ" ให้ดูแตกต่าง ---
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White, // พื้นหลังปุ่มเป็นสีขาว
                                    contentColor = Color.Black    // ตัวอักษรและไอคอนเป็นสีดำ

                                ),
                            ) {
                                // --- (หัวใจหลัก) ถ้า key คือ "ลบ" ให้แสดง Icon ---
                                if (key == "ลบ") {
                                    Icon(
                                        imageVector = Icons.Default.Backspace,
                                        contentDescription = "ลบตัวอักษร"
                                    )
                                } else {
                                    Text(key, fontSize = 24.sp)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }

                Spacer(Modifier.height(16.dp))
                // --- ส่วนปุ่มยืนยัน/ยกเลิก ---
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // ปุ่ม "ยกเลิก" ที่ล็อคสีแล้ว
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f) // <<-- ให้ปุ่มแบ่งความกว้างเท่าๆ กัน
                            .height(70.dp),
                        shape = RoundedCornerShape(8.dp),
                        // กำหนดสีเส้นขอบให้เป็นสีเทาเข้ม จะได้มองเห็นชัดบนพื้นหลังสีเทาอ่อน
                        border = BorderStroke(1.dp, Color.Gray),
                        // กำหนดสีปุ่มให้เหมือนปุ่ม Numpad (ตัวอักษรสีดำ)
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Black)
                    ) {
                        Text("ยกเลิก")
                    }

                    // ปุ่ม "ตกลง" ที่ล็อคสีแล้ว
                    Button(
                        onClick = {
                            val finalQuantity = quantityString.toDoubleOrNull() ?: 0.0
                            val finalPrice = priceString.toDoubleOrNull() ?: 0.0
                            if (finalQuantity > 0 && finalPrice >= 0) {
                                onConfirm(finalQuantity, finalPrice)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(70.dp)
                            .border(BorderStroke(1.dp, Color.Black), shape = RoundedCornerShape(8.dp)),
                        shape = RoundedCornerShape(8.dp),
                        // กำหนดสีปุ่มให้เหมือนปุ่ม Numpad (พื้นหลังขาว, ตัวอักษรดำ)
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color.Black
                        )
                    ) {
                        Text("ตกลง",style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
