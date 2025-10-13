package com.example.edittana.setting

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel


@OptIn(ExperimentalMaterial3Api::class)
// ในไฟล์ SettingScreen.kt
@Composable
fun SettingScreen(
    onNavigateUp: () -> Unit, // <<< เปลี่ยนเป็น onNavigateUp
    settingViewModel: SettingViewModel = viewModel(),
) {
    val uiState by settingViewModel.uiState.collectAsState()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("ตั้งค่า") },
                navigationIcon = {
                    // เปลี่ยน Icon และ Action
                    IconButton(onClick = onNavigateUp) { // <<< เรียก onNavigateUp
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack, // <<< ใช้ไอคอนลูกศรกลับ
                            contentDescription = "ย้อนกลับ"
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // --- การ์ดตั้งค่าเครื่องพิมพ์ ---
            ExpandableSettingCard(
                title = "ตั้งค่าเครื่องพิมพ์",
                isExpanded = uiState.isPrinterCardExpanded,
                onCardClick = { settingViewModel.onCardToggled("printer") }
            ) {
                // เนื้อหาข้างในการ์ดเครื่องพิมพ์
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    OutlinedTextField(
                        value = uiState.printerIp,
                        onValueChange = { settingViewModel.onIpChange(it) },
                        label = { Text("IP Address ของเครื่องพิมพ์") },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !uiState.isScanning,
                        trailingIcon = {
                            if (uiState.isScanning) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = "ค้นหา IP อัตโนมัติ",
                                    modifier = Modifier.clickable { settingViewModel.scanForPrinterIp() }
                                )
                            }
                        }
                    )

                    OutlinedTextField(
                        value = uiState.printerPort,
                        onValueChange = { settingViewModel.onPortChange(it) },
                        label = { Text("Port (ปกติคือ 9100)") },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !uiState.isScanning
                    )

                }
            }

            // --- การ์ดตั้งค่าหัวใบเสร็จ ---
            ExpandableSettingCard(
                title = "ตั้งค่าใบเสร็จ",
                isExpanded = uiState.isReceiptCardExpanded,
                onCardClick = { settingViewModel.onCardToggled("receipt") }
            ) {
                // เนื้อหาข้างในการ์ดหัวใบเสร็จ
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    OutlinedTextField(
                        value = uiState.receiptShopName,
                        onValueChange = { settingViewModel.onShopNameChange(it) },
                        label = { Text("ชื่อร้าน") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = uiState.receiptHeader,
                        onValueChange = { settingViewModel.onReceiptHeaderChange(it) },
                        label = { Text("ที่อยู่") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = uiState.receiptPhone,
                        onValueChange = { settingViewModel.onReceiptPhoneChange(it) },
                        label = { Text("เบอร์โทรศัพท์") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = uiState.receiptCuion,
                        onValueChange = { settingViewModel.onReceiptCuionChange(it) },
                        label = { Text("ท้ายใบเสร็จ") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    // --- ตัวเลือกพิมพ์อัตโนมัติ ---
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("พิมพ์ใบเสร็จอัตโนมัติ")
                        Switch(
                            checked = uiState.autoPrint,
                            onCheckedChange = { settingViewModel.onAutoPrintChange(it) }
                        )
                    }
                }
            }





            // --- ปุ่มบันทึกจะอยู่นอกการ์ดทั้งหมด ---
            Spacer(modifier = Modifier.weight(1f)) // ดันปุ่มไปข้างล่าง

            Button(
                onClick = { settingViewModel.saveSettings() },
                modifier = Modifier.fillMaxWidth(),
                enabled = !uiState.isScanning,

            ) {
                Text("บันทึกการตั้งค่าทั้งหมด")
            }
        }
    }
}



