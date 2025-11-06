package com.tana.edittanaonline.forms

// import androidx.compose.ui.geometry.isEmpty // ลบ import ที่ไม่ได้ใช้ออก

import android.util.Log
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.DecimalFormat


enum class PaymentMethod {
    CASH, TRANSFER
}

// Function to format a number string with commas and handle decimal points
fun formatNumberString(input: String): String {
    if (input.isEmpty()) return ""

    // Separate integer and decimal parts
    val parts = input.split('.')
    val integerPartString = parts[0]
    val decimalPartString = if (parts.size > 1) parts[1] else null

    if (integerPartString.isEmpty() && decimalPartString == null) return "" // Handle just "."
    if (integerPartString.isEmpty() && decimalPartString != null) return "0.${decimalPartString}"


    val formatter = DecimalFormat("#,###")
    var formattedIntegerPart = try {
        // Handle cases where integerPartString might be just "-" or empty
        if (integerPartString == "-" || integerPartString.isEmpty()) {
            integerPartString
        } else {
            formatter.format(integerPartString.toLongOrNull() ?: 0L)
        }
    } catch (e: NumberFormatException) {
        integerPartString // Fallback if parsing fails (shouldn't happen with valid numbers)
    }  catch (e: IllegalArgumentException) {
        integerPartString
    }


    return if (decimalPartString != null) {
        // If the input was just ".", return "0."
        if (input == ".") "0."
        // If the input ends with a ".", append it
        else if (input.endsWith(".") && !decimalPartString.endsWith(".")) {
            "$formattedIntegerPart."
        }
        else {
            "$formattedIntegerPart.$decimalPartString"
        }
    } else {
        // If the input ends with a ".", append it
        if (input.endsWith(".")) {
            "$formattedIntegerPart."
        } else {
            formattedIntegerPart
        }
    }
}

@Composable
fun NumPad(
    modifier: Modifier = Modifier,
    onNumberClick: (String) -> Unit,
    onBackSpaceClick: () -> Unit,
    onConfirmClick: () -> Unit,
) {
    val buttons = listOf(
        "1", "2", "3",
        "4", "5", "6",
        "7", "8", "9",
        "Bs", "0", "."
    )

    Column(
        modifier = modifier.padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        buttons.chunked(3).forEach { rowButtons ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                rowButtons.forEach { buttonText ->
                    NumPadButton(
                        onClick = {
                            when (buttonText) {
                                "Bs" -> onBackSpaceClick()
                                "." -> onNumberClick(buttonText)
                                else -> onNumberClick(buttonText)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        if (buttonText == "Bs") {
                            Icon(
                                imageVector = Icons.Filled.Backspace,
                                contentDescription = "Backspace",
                                modifier = Modifier.size(32.dp) // <<< 1. เพิ่มขนาดไอคอน Backspace ด้วย
                            )
                        } else {
                            // VVVVV --- 2. แก้ไขขนาดตัวอักษรตรงนี้ --- VVVVV
                            Text(
                                text = buttonText,
                                fontSize = 28.sp, // <<< เพิ่มขนาดจาก 24.sp เป็น 28.sp (หรือค่าที่คุณต้องการ)
                                fontWeight = FontWeight.Medium // <<< ทำให้ตัวอักษรหนาขึ้นเล็กน้อย
                            )
                        }
                    }
                }
            }
        }
        // ... (ปุ่ม Confirm แยก ถ้ามี)
    }
}

@Composable
fun NumPadButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit, // เปลี่ยนจาก text: String เป็น content: @Composable
) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
            .aspectRatio(2f)
            .padding(2.dp)
    ) {
        // ใช้ Box เพื่อให้ Icon หรือ Text อยู่ตรงกลางปุ่มได้ง่าย
        Box(
            modifier = Modifier.fillMaxSize(), // ทำให้ Box เต็มพื้นที่ Button
            contentAlignment = Alignment.Center // จัด Icon/Text ให้อยู่กลาง
        ) {
            content() // แสดง content ที่ส่งเข้ามา (Icon หรือ Text)
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DataEntryScreen(
    caption: String,
    selected: Double,
    onCloseClick: () -> Unit,
    onConfirmWithValue: (enteredValue: String) -> Unit,
    onCaptionClick: () -> Unit = {}, // <<<< 1. [ใหม่] เพิ่ม Lambda สำหรับการคลิก Caption

) {
    var enteredValue by remember { mutableStateOf("") }
    var confirmationMessage by remember { mutableStateOf<String?>(null) }
    val inputEditText : String by remember { mutableStateOf(enteredValue) }
    val displayValue = remember(enteredValue) {
        formatNumberString(enteredValue)
    }

    Box(
        modifier = Modifier
            // .fillMaxSize()
            .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .wrapContentHeight(),
            shape = RoundedCornerShape(12.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Box {
                Column(
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.height(28.dp))
                    var focusindex by remember { mutableStateOf<String?>(null) }
                    // --- VVVVVV [แก้ไข] ทำให้ Text คลิกได้ VVVVVV ---
                    Text(
                        text = "${caption}: ${selected}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clickable { onCaptionClick() } // <<<< 2. [ใหม่] ทำให้คลิกได้
                            .padding(bottom = 12.dp)
                    )
                    // --- ^^^^^^ [แก้ไข] ทำให้ Text คลิกได้ ^^^^^^ ---

                    HorizontalDivider(
                        modifier = Modifier.fillMaxWidth(),
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    Text(
                        text = if (displayValue.isEmpty() && !enteredValue.endsWith(".")) "0" else displayValue,
                        fontSize = 32.sp,
                        modifier = Modifier
                            // <<<< [ใหม่] ทำให้คลิกได้ตัวที่ 2
                            .padding(bottom = 8.dp),
                        style = MaterialTheme.typography.displaySmall,
                        maxLines = 1,
                        color = MaterialTheme.colorScheme.primary
                    )

                    NumPad(
                        modifier = Modifier.padding(horizontal = 4.dp),
                        onNumberClick = { number ->
                            if (enteredValue.length < 12) {
                                if (number == "." && enteredValue.contains(".")) {
                                    // Do nothing
                                } else if (number == "." && enteredValue.isEmpty()) {
                                    enteredValue = "0."
                                } else {
                                    enteredValue += number
                                }
                            }
                            confirmationMessage = null
                        },
                        onBackSpaceClick = {
                            if (enteredValue.isNotEmpty()) {
                                enteredValue = enteredValue.dropLast(1)
                            }
                            confirmationMessage = null
                        },
                        onConfirmClick = {
                            if (enteredValue.isNotEmpty() && enteredValue != "0.") {
                                confirmationMessage = "ยืนยันค่า: ${formatNumberString(enteredValue)}"
                                println("ค่าที่ยืนยัน: $enteredValue (Raw), ${formatNumberString(enteredValue)} (Formatted)")
                            } else {
                                confirmationMessage = "กรุณาป้อนค่าก่อนยืนยัน"
                            }
                        }
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp)
                    ) {
                        Button(
                            onClick = {
                                Log.d("DataEntryScreen_Confirm", "Confirm button clicked. Value: '$enteredValue'")
                                if (enteredValue.isNotBlank() && enteredValue != "." && enteredValue != "0.") {
                                    Log.d("DataEntryScreen_Confirm", "Value is valid. Calling onConfirmWithValue with '$enteredValue'.")
                                    onConfirmWithValue(enteredValue)
                                } else {
                                    Log.w("DataEntryScreen_Confirm", "Invalid value ('$enteredValue'). Not calling onConfirmWithValue.")
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth(0.9f)
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("ยืนยัน", fontSize = 24.sp)
                        }
                    }
                }
                IconButton(
                    onClick = {
                        Log.d("DataEntryScreen", "Internal Close button clicked, invoking onCloseClick lambda.")
                        onCloseClick()
                    },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 4.dp, end = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "ปิด",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}



