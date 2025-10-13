package com.example.edittana

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

// ใน BuyScreen.kt หรือไฟล์ใหม่ เช่น CartComposables.kt
@Composable
fun CartItemRow(
    cartItem: CartItem,
    onItemClicked: (CartItem) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp) // เพิ่มระยะห่างระหว่าง Card
            .clickable { onItemClicked(cartItem) }, // ทำให้ทั้ง Card คลิกได้
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp), // เพิ่มเงาเล็กน้อย
        shape = RoundedCornerShape(8.dp) // ทำให้มุมมน
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onItemClicked(cartItem) }
                .padding(vertical = 8.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // --- แก้ไขจุดที่ 1: ลบ val product ทิ้งไป ---
            // val product = cartItem.product // <--- ไม่จำเป็นอีกต่อไป

            // --- แก้ไขจุดที่ 2: ใช้ cartItem.price โดยตรง ---
            // ใช้ราคาที่ "ล็อก" ไว้ในตะกร้า ไม่ใช่ราคาจากฐานข้อมูล
            val priceText = if (cartItem.price % 1 == 0.0) {
                "%,.0f ".format(cartItem.price)
            } else {
                "%,.1f ".format(cartItem.price)
            }

            val qualityText = if (cartItem.quantity % 1 == 0.0) {
                "%,.0f ".format(cartItem.quantity)
            } else {
                "%,.1f ".format(cartItem.quantity)
            }

            // ส่วนข้อมูลสินค้า (ชื่อ, ราคาต่อหน่วย)
            Column(modifier = Modifier.weight(0.6f)) {
                Text(
                    // ที่คุณชี้ <caret> มา เราได้เปลี่ยนไปใช้ cartItem.productName แล้ว
                    // และตอนนี้เราจะใช้ priceText ที่ถูกต้องด้วย
                    text = "${cartItem.nickname} [ ${priceText} ]",
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                // --- บรรทัดล่าง: จำนวน และ ผลคูณ ---
                Text(
                    // --- แก้ไขจุดที่ 3: ใช้ cartItem.total ที่คำนวณไว้ล่วงหน้า ---
                    // ไม่ต้องคำนวณ price * quantity ซ้ำซ้อนที่นี่อีกแล้ว
                    text = " ${qualityText}    ${"%,.0f".format(cartItem.total)}",
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}


// Preview สำหรับ CartItemRow (optional แต่มีประโยชน์)

