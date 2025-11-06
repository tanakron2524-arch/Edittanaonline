package com.tana.edittanaonline.bill

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tana.edittanaonline.CartItem
import dev.shreyaspatil.capturable.Capturable
import dev.shreyaspatil.capturable.controller.rememberCaptureController
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.time.chrono.ThaiBuddhistChronology
import java.util.Date
import java.util.Locale




@Composable
fun RemoveConfirmationDialog(
    itemName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ยืนยันการลบ") },
        text = { Text("คุณต้องการลบ '$itemName' ออกจากตะกร้าหรือไม่?") },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text("ยืนยัน")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("ยกเลิก")
            }
        }
    )
}

@Composable
fun ReceiptContentFromBill(
    shopName: String,
    shopPhone: String,
    receiptCuion: String,
    bill: BillDisplayItem, // <--- รับ BillDisplayItem เข้ามาที่นี่
    modifier: Modifier = Modifier
) {
    // แปลงค่าเวลาจาก bill.timestamp ที่เป็น Long มาเป็น String ที่จัดรูปแบบแล้ว
    // หมายเหตุ: ใน BillDisplayItem ปัจจุบันไม่มี timestamp, แต่มี formattedFullDate
    // เราจะใช้ formattedFullDate ที่เตรียมไว้แล้วแทน
    val displayDate = bill.formattedFullDate
    val decimalFormat = DecimalFormat("#,##0.##")

    Column(
        modifier = modifier
            .width(404.dp)
            .background(MaterialTheme.colorScheme.surface)
            .padding(12.dp)
    ) {
        // --- ใช้ข้อมูลจาก `bill` ที่ส่งเข้ามา ---

        Text(
            shopName,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.Start
        ) {
            Text("เบอร์ : $shopPhone", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
            Text("วันที่ : $displayDate", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold) // <-- ใช้เวลาจากบิล
        }
        Spacer(modifier = Modifier.height(12.dp))

        Row(modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp)) {
            Text("สินค้า [ราคา]", modifier = Modifier.weight(3f), fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text("จำนวน", modifier = Modifier.weight(1f), textAlign = TextAlign.End, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text("รวม", modifier = Modifier.weight(1.5f), textAlign = TextAlign.End, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp) // <-- หนา 2.dp
                .background(color = androidx.compose.ui.graphics.Color.Black) // <-- สีดำ
        )
        Column(modifier = Modifier.fillMaxWidth()) {
            // ใช้ bill.itemsInBill ที่อยู่ใน BillDisplayItem
            bill.itemsInBill.forEach { item ->
                Row(modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp)) {
                    Text(
                        text = "${item.productName} [${decimalFormat.format(item.unitPrice)}]",
                        modifier = Modifier.weight(3f),
                        fontSize = 18.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = decimalFormat.format(item.quantity),
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.End,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = decimalFormat.format(item.quantity * item.unitPrice),
                        modifier = Modifier.weight(1.5f),
                        textAlign = TextAlign.End,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp) // <-- หนา 2.dp
                .background(color = androidx.compose.ui.graphics.Color.Black) // <-- สีดำ
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                "ยอดรวม: ",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            // ใช้ bill.formattedAmount ที่อยู่ใน BillDisplayItem
            Text(
                bill.formattedAmount,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = receiptCuion,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
            fontWeight = FontWeight.Bold
        )
    }
}


@Composable
fun CaptureBillConfirmationDialog( // <--- ตั้งชื่อใหม่ให้ชัดเจน
    showDialog: Boolean,
    triggerCapture: Boolean, // <--- เพิ่มพารามิเตอร์นี้
    shopName: String,
    shopPhone: String,
    receiptCuion: String,
    bill: BillDisplayItem, // <--- รับ BillDisplayItem เข้ามาตรงๆ
    onDismissRequest: () -> Unit,
    onConfirmPrint: (Bitmap) -> Unit
) {
    if (showDialog) {
        val captureController = rememberCaptureController()

        Box(modifier = Modifier.alpha(0f)) {
            Capturable(
                controller = captureController,
                onCaptured = { bitmap, error ->
                    if (bitmap != null) {
                        onConfirmPrint(bitmap.asAndroidBitmap())
                    }
                    onDismissRequest()
                }
            ) {
                // --- เรียกใช้ Content ที่รับ BillDisplayItem ---
                ReceiptContentFromBill(
                    shopName = shopName,
                    shopPhone = shopPhone,
                    receiptCuion = receiptCuion,
                    bill = bill // <--- ส่ง bill ที่รับมาเข้าไป
                )
            }


            // LaunchedEffect จะทำงานเมื่อ triggerCapture เปลี่ยนเป็น true เท่านั้น
            LaunchedEffect(triggerCapture) {
                if (triggerCapture) {
                    captureController.capture()
                }
            }
        }
    }
}


@Composable
fun ReceiptBuyContent(
    shopName: String,
    shopPhone: String,
    itemsInCart: List<CartItem>,
    currentTotal: Double,
    status: String,
    receiptCuion: String,
    modifier: Modifier = Modifier
) {

    val decimalFormat = DecimalFormat("#,##0.##")
    val sdf = SimpleDateFormat("dd/MM/yy HH:mm", Locale.getDefault(   ))
    // 2. ดึงเวลาปัจจุบันของเครื่องมาจัดรูปแบบ
    val displayDate = sdf.format(java.util.Date())
    val thaiBuddhistChronology = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault(   )).applyLocalizedPattern("yMd H:mm")


    val   thaidisplayDate= displayDate

    Column(
        modifier = modifier
            .width(404.dp)
            .background(MaterialTheme.colorScheme.surface)
            .padding(12.dp)
    ) {
        Text(
            shopName,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.Start
        ) {
            Text("เบอร์ : $shopPhone", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
            Text("วันที่ : $thaidisplayDate", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(12.dp))


        Row(modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp)) {
            Text("สินค้า [ราคา]", modifier = Modifier.weight(3f), fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text("จำนวน", modifier = Modifier.weight(1f), textAlign = TextAlign.End, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text("รวม", modifier = Modifier.weight(1.5f), textAlign = TextAlign.End, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp) // <-- หนา 2.dp
                .background(color = androidx.compose.ui.graphics.Color.Black) // <-- สีดำ
        )

        Column(modifier = Modifier.fillMaxWidth()) {
            itemsInCart.forEach { cartItem ->
                Row(modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp)) {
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

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp) // <-- หนา 2.dp
                .background(color = androidx.compose.ui.graphics.Color.Black) // <-- สีดำ
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            Spacer(modifier = Modifier.height(12.dp))


            Text(
                "ยอดรวม:${decimalFormat.format(currentTotal)}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold

            )
        }
        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = receiptCuion, // Changed from hardcoded text
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun CaptureBuyDialog(
    showDialog: Boolean,
    triggerCapture: Boolean, // <--- เพิ่มพารามิเตอร์นี้
    shopName: String,
    shopPhone: String,
    receiptCuion: String,
    cartItems: List<CartItem>,
    cartTotal: Double,
    status: String,
    onDismissRequest: () -> Unit,
    onConfirmPrint: (Bitmap) -> Unit
) {
    if (showDialog) {
        val captureController = rememberCaptureController()

        Box(modifier = Modifier.alpha(0f)) {
            Capturable(
                controller = captureController,
                onCaptured = { bitmap, error ->
                    if (bitmap != null) {
                        onConfirmPrint(bitmap.asAndroidBitmap())
                    }
                    onDismissRequest()
                }
            ) {
                ReceiptBuyContent(
                    shopName = shopName,
                    shopPhone = shopPhone,
                    itemsInCart = cartItems,
                    currentTotal = cartTotal,
                    status = status,
                    receiptCuion = receiptCuion
                )
            }
        }

        // LaunchedEffect จะทำงานเมื่อ triggerCapture เปลี่ยนเป็น true เท่านั้น
        LaunchedEffect(triggerCapture) {
            if (triggerCapture) {
                captureController.capture()
            }
        }
    }
}


// ในไฟล์ ReceiptDialogs.kt
