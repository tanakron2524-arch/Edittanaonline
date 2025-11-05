package com.tana.edittanaonline.forms

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ThaiKeyboard(
    modifier: Modifier = Modifier,
    text: String,
    onTextChanged: (String) -> Unit,
    onConfirm: (String) -> Unit,
) {
    var isShifted by remember { mutableStateOf(false) }

    // แป้นพิมพ์แถวบน (ตัวเลขและสัญลักษณ์)
    val row1Shift = "+๑๒๓๔ู฿๕๖๗๘๙๐"
    // แป้นพิมพ์แถวบน (ตัวอักษร)
    val row1 = "ๅ/-ภถุึคตจขช"

    // แป้นพิมพ์แถวสอง (สัญลักษณ์)
    val row2Shift = "๐\"ฎฑธํ๊ณฯฮฺ์"
    // แป้นพิมพ์แถวสอง (ตัวอักษร)
    val row2 = "ไำพะัีรนยบลฟ"

    // แป้นพิมพ์แถวสาม (สัญลักษณ์)
    val row3Shift = "ฃโฌ็๋ษศซ."
    // แป้นพิมพ์แถวสาม (ตัวอักษร)
    val row3 = "ฟหกดเ้่าสวง"

    // แป้นพิมพ์แถวล่าง (สัญลักษณ์)
    val row4Shift = "()ฉฮ?ฒฬฦ"
    // แป้นพิมพ์แถวล่าง (ตัวอักษร)
    val row4 = "ผปแอิืทมใฝ"


    fun handleKeyPress(key: String) {
        onTextChanged(text + key)
    }

    fun handleBackspace() {
        if (text.isNotEmpty()) {
            onTextChanged(text.dropLast(1))
        }
    }

    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // --- ช่องแสดงข้อความ (ถูกลบออกไปแล้ว) ---


        // --- แถวของคีย์บอร์ด ---
        val keysToShow1 = if (isShifted) row1Shift else row1
        KeyboardRow(keys = keysToShow1, onKeyClick = { handleKeyPress(it) })

        val keysToShow2 = if (isShifted) row2Shift else row2
        KeyboardRow(keys = keysToShow2, onKeyClick = { handleKeyPress(it) })

        val keysToShow3 = if (isShifted) row3Shift else row3
        KeyboardRow(keys = keysToShow3, onKeyClick = { handleKeyPress(it) })

        // --- แถวที่ 4 + ปุ่มพิเศษ ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Key(key = "⇧", modifier = Modifier.weight(1.5f), isSpecial = true) { isShifted = !isShifted }
            val keysToShow4 = if (isShifted) row4Shift else row4
            keysToShow4.forEach { char ->
                Key(key = char.toString(), modifier = Modifier.weight(1f)) { handleKeyPress(char.toString()) }
            }
            Key(icon = Icons.Default.Backspace, modifier = Modifier.weight(1.5f), isSpecial = true) { handleBackspace() }
        }

        // --- แถวล่างสุด (Space & Enter) ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
        ) {
           // Key(key = " ", modifier = Modifier.weight(5f)) { handleKeyPress(" ") }
          //  Key(key = "Enter", modifier = Modifier.weight(2f)) { onConfirm(text) }
        }
    }
}
@Composable
private fun KeyboardRow(keys: String, onKeyClick: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
    ) {
        keys.forEach { char ->
            // VVVVVV --- แก้ไขโดยการเพิ่ม Modifier.weight(1f) เข้าไปที่นี่ --- VVVVVV
            Key(modifier = Modifier.weight(1f), key = char.toString()) { onKeyClick(char.toString()) }
        }
    }
}

@Composable
private fun RowScope.Key(
    modifier: Modifier = Modifier,
    key: String? = null,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    isSpecial: Boolean = false,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(6.dp))
            .clickable { onClick() },
        color = if (isSpecial) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (icon != null) {
                Icon(imageVector = icon, contentDescription = key)
            } else {
                Text(key ?: "", fontSize = 18.sp, textAlign = TextAlign.Center,fontWeight = FontWeight.Bold)
            }
        }
    }
}


@Preview(showBackground = true, widthDp = 500)
@Composable
fun ThaiKeyboardPreview() {
    MaterialTheme {
        var text by remember { mutableStateOf("ทดสอบการพิมพ์") }
        ThaiKeyboard(
            text = text,
            onTextChanged = { text = it },
            onConfirm = {}
        )
    }
}