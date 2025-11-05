package com.tana.edittanaonline.setting

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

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
                .padding(paddingValues)
                .imePadding(), // <--- เพิ่มบรรทัดนี้เข้ามา
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                PrinterSettingsGroup(uiState = uiState, viewModel = settingViewModel)
            }
            item {
                ReceiptSettingsGroup(uiState = uiState, viewModel = settingViewModel)
            }
        }
    }
}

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

@Composable
private fun SettingHeader(title: String) {
    Text(text = title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
}
