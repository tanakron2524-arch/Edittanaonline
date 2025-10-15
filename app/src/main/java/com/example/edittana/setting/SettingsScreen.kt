package com.example.edittana.setting

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

// Enum ไม่มีการเปลี่ยนแปลง
enum class SettingRoute {
    PRINTER_SETTINGS,
    RECEIPT_SETTINGS,
    DISPLAY_SETTINGS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingScreen(
    onNavigateUp: () -> Unit,
    settingViewModel: SettingViewModel = viewModel(),
) {
    val uiState by settingViewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("ตั้งค่า") },
                navigationIcon = {
                    IconButton(onClick = onNavigateUp) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "ย้อนกลับ")
                    }
                },
                actions = {
                    TextButton(
                        onClick = { settingViewModel.saveSettings() },
                        enabled = !uiState.isScanning
                    ) {
                        Text("บันทึก")
                    }
                }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                PrinterSettingsGroup(uiState = uiState, viewModel = settingViewModel)
            }
            item {
                ReceiptSettingsGroup(uiState = uiState, viewModel = settingViewModel)
            }
            item {
                DisplaySettingsGroup(uiState = uiState, viewModel = settingViewModel)
            }
        }
    }
}

// --- Composable สำหรับแต่ละกลุ่ม ---


@Composable
private fun PrinterSettingsGroup(uiState: SettingUiState, viewModel: SettingViewModel) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SettingHeader(title = "ตั้งค่าเครื่องพิมพ์")
            OutlinedTextField(
                value = uiState.printerIp,
                onValueChange = { viewModel.onIpChange(it) },
                label = { Text("IP Address ของเครื่องพิมพ์") },
                modifier = Modifier.fillMaxWidth(),
                enabled = !uiState.isScanning,
                // --- VVVVVV เพิ่มไอคอนค้นหาที่หายไปกลับมา VVVVVV ---
                trailingIcon = {
                    if (uiState.isScanning) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    } else {
                        IconButton(onClick = { viewModel.scanForPrinterIp() }) {
                            Icon(Icons.Default.Search, contentDescription = "ค้นหา IP อัตโนมัติ")
                        }
                    }
                }
            )
            OutlinedTextField(
                value = uiState.printerPort,
                onValueChange = { viewModel.onPortChange(it) },
                label = { Text("Port (ปกติคือ 9100)") },
                modifier = Modifier.fillMaxWidth(),
                enabled = !uiState.isScanning
            )
        }
    }
}

@Composable
private fun ReceiptSettingsGroup(uiState: SettingUiState, viewModel: SettingViewModel) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SettingHeader(title = "ตั้งค่าใบเสร็จ")
            OutlinedTextField(
                value = uiState.receiptShopName,
                onValueChange = { viewModel.onShopNameChange(it) },
                label = { Text("ชื่อร้าน") },
                modifier = Modifier.fillMaxWidth()
            )
            // --- VVVVVV เพิ่ม Text Fields ของใบเสร็จที่ขาดไป VVVVVV ---
            OutlinedTextField(
                value = uiState.receiptHeader,
                onValueChange = { viewModel.onReceiptHeaderChange(it) },
                label = { Text("ที่อยู่ / ข้อความหัวใบเสร็จ") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = uiState.receiptPhone,
                onValueChange = { viewModel.onReceiptPhoneChange(it) },
                label = { Text("เบอร์โทรศัพท์") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = uiState.receiptCuion,
                onValueChange = { viewModel.onReceiptCuionChange(it) },
                label = { Text("ท้ายใบเสร็จ") },
                modifier = Modifier.fillMaxWidth()
            )
            // --- ^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^ ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("พิมพ์ใบเสร็จอัตโนมัติ (เมื่อซื้อ)")
                Switch(
                    checked = uiState.autoPrint,
                    onCheckedChange = { viewModel.onAutoPrintChange(it) }
                )
            }
        }
    }
}
// --- (อัปเกรด) DisplaySettingsGroup ให้มีครบทุกตัวเลือก ---
@Composable
private fun DisplaySettingsGroup(uiState: SettingUiState, viewModel: SettingViewModel) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SettingHeader(title = "ตั้งค่าการแสดงผลสินค้า")

            // --- ความมนของขอบ ---
            Text("ความมนของขอบไอเทม", style = MaterialTheme.typography.titleMedium)
            RadiusSelector(
                options = listOf(4, 8, 16),
                selectedOption = uiState.itemCornerRadius,
                onOptionSelected = { radius -> viewModel.onCornerRadiusChange(radius) }
            )

            // --- สีขอบของปุ่ม ---
            Text("สีขอบของปุ่ม", style = MaterialTheme.typography.titleMedium)
            ColorPicker(
                colors = listOf(Color.Black, Color.Gray, Color.LightGray, MaterialTheme.colorScheme.primary),
                selectedColor = Color(uiState.itemBorderColor.toULong()),
                onColorSelected = { viewModel.onBorderColorChange(it) }
            )

            // --- สีพื้นหลังปุ่ม ---
            Text("สีพื้นหลังปุ่ม", style = MaterialTheme.typography.titleMedium)
            ColorPicker(
                colors = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary, Color(0xFF4CAF50), Color(0xFFF44336)),
                selectedColor = Color(uiState.itemButtonColor.toULong()),
                onColorSelected = { viewModel.onButtonColorChange(it) }
            )

            // --- รูปแบบแสดงผล ---
            Text("รูปแบบแสดงผลของสินค้า", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                LayoutPreviewCard(
                    modifier = Modifier.weight(1f),
                    isSelected = uiState.itemLayout == "COLUMN",
                    onClick = { viewModel.onLayoutChange("COLUMN") }
                ) {
                    ColumnLayoutPreview()
                }
                LayoutPreviewCard(
                    modifier = Modifier.weight(1f),
                    isSelected = uiState.itemLayout == "ROW",
                    onClick = { viewModel.onLayoutChange("ROW") }
                ) {
                    RowLayoutPreview()
                }
            }
        }
    }
}


// --- Composable ย่อยๆ ที่ใช้ร่วมกัน ---

@Composable
private fun SettingHeader(title: String) {
    Text(text = title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
}

@Composable
private fun RadiusSelector(
    options: List<Int>,
    selectedOption: Int,
    onOptionSelected: (Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { option ->
            val isSelected = selectedOption == option
            OutlinedButton(
                onClick = { onOptionSelected(option) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(option.dp),
                colors = if (isSelected) ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.primaryContainer) else ButtonDefaults.outlinedButtonColors()
            ) {
                Text("$option dp")
            }
        }
    }
}

// --- (เพิ่มใหม่) Composable ย่อยๆ สำหรับส่วนแสดงผล ---
@Composable
private fun ColorPicker(
    colors: List<Color>,
    selectedColor: Color,
    onColorSelected: (Color) -> Unit,
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(colors) { color ->
            val isSelected = selectedColor == color
            val borderModifier = if (isSelected) {
                Modifier.border(BorderStroke(3.dp, MaterialTheme.colorScheme.primary), CircleShape)
            } else {
                Modifier.border(BorderStroke(1.dp, MaterialTheme.colorScheme.outline), CircleShape)
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(color)
                    .then(borderModifier)
                    .clickable { onColorSelected(color) }
            )
        }
    }
}

@Composable
private fun LayoutPreviewCard(
    modifier: Modifier = Modifier,
    isSelected: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val borderColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    Card(
        modifier = modifier.clickable(onClick = onClick),
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Box(
            modifier = Modifier.padding(12.dp),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

@Composable
private fun ColumnLayoutPreview() {
    Column(
        modifier = Modifier.width(80.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(4.dp)))
        Box(modifier = Modifier
            .width(60.dp)
            .height(8.dp)
            .background(
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                RoundedCornerShape(2.dp)
            ))
        Box(modifier = Modifier
            .width(40.dp)
            .height(8.dp)
            .background(
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                RoundedCornerShape(2.dp)
            ))
    }
}

@Composable
private fun RowLayoutPreview() {
    Row(
        modifier = Modifier.height(50.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(modifier = Modifier
            .size(40.dp)
            .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(4.dp)))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(modifier = Modifier
                .width(70.dp)
                .height(8.dp)
                .background(
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                    RoundedCornerShape(2.dp)
                ))
            Box(modifier = Modifier
                .width(50.dp)
                .height(8.dp)
                .background(
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                    RoundedCornerShape(2.dp)
                ))
        }
    }
}

@Preview(showBackground = true)
@Composable
fun SettingScreenPreview() {
    MaterialTheme {
        SettingScreen(onNavigateUp = {})
    }
}