// อย่าลืมเพิ่ม import ที่จำเป็นเหล่านี้ที่ด้านบนของไฟล์
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.edittana.CartItem


@Composable
fun CartItemRow(
    cartItem: CartItem,
    onItemClicked: (CartItem) -> Unit, // Composable นี้จะใช้สำหรับการ "ลบ" เท่านั้น
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        // 1. เพิ่มเส้นขอบ
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp), // ทำให้ดูเรียบๆ
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // --- ส่วนข้อมูลสินค้า (ชื่อ, ราคา, จำนวน, รวม) ---
            Column(modifier = Modifier.weight(1f)) {

                val priceText = if (cartItem.price % 1 == 0.0) {
                    "%,.0f".format(cartItem.price)
                } else {
                    "%,.1f".format(cartItem.price)
                }
                val qualityText = if (cartItem.quantity % 1 == 0.0) {
                    "%,.0f".format(cartItem.quantity)
                } else {
                    "%,.1f".format(cartItem.quantity)
                }

                // บรรทัดบน: ชื่อสินค้า และ ราคาต่อหน่วย
                Text(
                    text = "${cartItem.name} [${priceText}]",
                    style = MaterialTheme.typography.titleMedium, // ขยายขนาดตัวอักษรเล็กน้อย
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                // 3. บรรทัดล่าง: จำนวน และ ผลคูณ (พร้อม Label)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "จำนวน:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = qualityText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(8.dp)) // เพิ่มระยะห่าง
                    Text(
                        text = "รวม:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "%,.0f".format(cartItem.total),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // 2. เพิ่มไอคอนลบไว้ด้านขวา
            IconButton(onClick = { onItemClicked(cartItem) }) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "ลบ ${cartItem.name} ออกจากตะกร้า",
                    tint = MaterialTheme.colorScheme.error // ใช้สีแดงเพื่อสื่อถึงการลบ
                )
            }
        }
    }
}