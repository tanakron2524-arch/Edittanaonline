package com.tana.edittanaonline.model

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoSizeSelectActual
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.tana.edittanaonline.R
import com.tana.edittanaonline.product.Product
import java.io.File

// ========================================================================================= //
//                                 ชุดเครื่องมือการ์ดสำเร็จรูป 4 รูปแบบ (Toolkit)                           //
// ========================================================================================= //

// ------------------------------------ แบบที่ 1: Grid Card (แนวตั้ง) ------------------------------------ //
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StandardGridCard(
    product: Product,
    onClick: (Product) -> Unit,
    onLongClick: ((Product) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = { onClick(product) },
                onLongClick = if (onLongClick != null) {
                    { onLongClick(product) }
                } else null
            ),
        shape = RoundedCornerShape(8.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                val imageUrl = product.imageUrl
                if (!imageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = File(imageUrl),
                        contentDescription = product.name,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.AddPhotoAlternate,
                        contentDescription = "No Image",
                        modifier = Modifier.size(32.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    minLines = 2
                )
                Text(
                    text = "ราคา: ${"%,.0f".format(product.price)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1
                )
            }
        }
    }
}


// ------------------------------------ แบบที่ 2: List Card (แนวนอน พร้อมปุ่ม) ------------------------------------ //
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ProductListItem(
    product: Product,
    onEditClick: (Product) -> Unit,
    onDeleteClick: (Product) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(8.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp), // เพิ่ม padding รอบๆ Row
            verticalAlignment = Alignment.CenterVertically
        ) {
            // --- ส่วนรูปภาพ ---
            Box(
                modifier = Modifier
                    .size(80.dp) // ปรับขนาดรูปภาพ
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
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
                            .size(32.dp)
                            .align(Alignment.Center),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp)) // เพิ่มระยะห่าง

            // --- ส่วนข้อมูล (ชื่อและราคา) ---
            Column(
                modifier = Modifier.weight(1f), // ให้ขยายเต็มพื้นที่ที่เหลือ
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = product.name,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "ราคา: ${"%,.0f".format(product.price)}",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 4.dp),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.width(8.dp)) // เพิ่มระยะห่างก่อนถึงปุ่ม

            // --- ส่วนปุ่ม (แก้ไขและลบ) ---
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // ปุ่มแก้ไข
                IconButton(
                    onClick = { onEditClick(product) },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "แก้ไข",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                // ปุ่มลบ
                IconButton(
                    onClick = { onDeleteClick(product) },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "ลบ",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}


// ------------------------------------ แบบที่ 3: List Card (แนวนอน คลิกได้ทั้งใบ) ------------------------------------ //
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MyUiProductItem(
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
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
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
// ------------------------------------ แบบที่ 4: Grid Card (แนวตั้ง พร้อมปุ่ม) ------------------------------------ //

// ========================================================================================= //
//                             การ์ดแสดงผลสำหรับ Prototype และ Preview                             //
// ========================================================================================= //

/**
 * การ์ดแสดงผลแนวตั้งสำหรับ Preview โดยเฉพาะ (ใช้ Column เป็นหลัก)
 * - เอาระบบแสดงรูปมาจาก StandardGridCard (แบบที่ 1)
 * - จัดวางข้อความอยู่ตรงกลาง
 * - รับข้อมูลเป็น String ล้วนๆ เพื่อการออกแบบ UI โดยไม่ต้องสนใจ Data Type
 */
@Composable
private fun VerticalDisplayCard(
    modifier: Modifier = Modifier,
    imageUrl: String? = null, // << รับ imageUrl เข้ามาเพื่อเช็คเงื่อนไข
    title: String,
    price: String
) {
    Card(
        modifier = modifier, // รับ modifier จากข้างนอก
        shape = RoundedCornerShape(8.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        // *** ใช้ Column เป็นโครงสร้างหลัก ***
        Column {
            // --- ส่วนรูปภาพ: นำเงื่อนไขมาจาก StandardGridCard (แบบที่ 1) ---
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f) // ทำให้เป็นสี่เหลี่ยมจัตุรัส
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                // เงื่อนไขเช็ครูปภาพ เหมือนกับ StandardGridCard เป๊ะๆ
                if (!imageUrl.isNullOrBlank()) {
                    // ถ้ามี URL รูปภาพ (เราจะจำลองใน Preview)
                    AsyncImage(
                        model = imageUrl, // ใน Preview เราจะส่ง URL จำลองเข้ามา
                        contentDescription = title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                        // เพิ่ม error placeholder ในกรณีโหลดรูปไม่สำเร็จ
                        error = painterResource(id = R.drawable.placeholder_image)
                    )
                } else {
                    // ถ้าไม่มี URL รูปภาพ ให้แสดง Icon สำรอง
                    Icon(
                        imageVector = Icons.Default.PhotoSizeSelectActual,
                        contentDescription = "Placeholder Image",
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                }
            }

            // --- ส่วนข้อความ: จัดให้อยู่ตรงกลาง ---
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp, horizontal = 8.dp), // เพิ่มระยะห่างแนวตั้ง
                // *** จัดทุกอย่างใน Column นี้ให้อยู่ตรงกลางแนวนอน ***
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp) // ระยะห่างระหว่างชื่อกับราคา
            ) {
                // ชื่อสินค้า
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    // จัดข้อความให้อยู่ตรงกลางด้วย
                    textAlign = TextAlign.Center
                )

                // ราคาสินค้า
                Text(
                    text = "ราคา: $price บาท",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    // จัดข้อความให้อยู่ตรงกลางด้วย
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

// --- Preview สำหรับ VerticalDisplayCard ---
@Preview(
    name = "DESIGN: Vertical Card (No Image)", // Preview แบบไม่มีรูป
    group = "Vertical Card Design", // จัดกลุ่ม Preview
    showBackground = true,
    backgroundColor = 0xFFF5F5F5L
)
@Composable
private fun VerticalDisplayCard_NoImage_Preview() {
    MaterialTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            VerticalDisplayCard(
                modifier = Modifier.width(200.dp),
                imageUrl = null, // << ทดสอบกรณีไม่มีรูป
                title = "เสื้อยืด (ตัวอย่างไม่มีรูปภาพ)",
                price = "490"
            )
        }
    }
}

@Preview(
    name = "DESIGN: Vertical Card (With Image)", // Preview แบบมีรูป
    group = "Vertical Card Design", // จัดกลุ่ม Preview
    showBackground = true,
    backgroundColor = 0xFFF5F5F5L
)
@Composable
private fun VerticalDisplayCard_WithImage_Preview() {
    MaterialTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            VerticalDisplayCard(
                modifier = Modifier.width(200.dp),
                // ใส่ URL รูปปลอมๆ เข้าไป (Coil จะแสดง error placeholder ซึ่งก็คือรูปที่เราต้องการ)
                imageUrl = "https://example.com/image.jpg",
                title = "เสื้อยืด (ตัวอย่างมีรูปภาพ)",
                price = "590"
            )
        }
    }
}
