package com.example.edittana.setting

import android.app.Application
import android.content.Context
import android.net.wifi.WifiManager
import android.text.format.Formatter
import android.widget.Toast
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket

// Data class สำหรับจัดการสถานะของหน้าจอ
data class SettingUiState(
    val printerIp: String = "",
    val printerPort: String = "9100",
    val isScanning: Boolean = false,
    val receiptShopName: String = "", // สำหรับเก็บชื่อร้าน
    val receiptHeader: String = "", // สำหรับเก็บข้อความหัวใบเสร็จ
    val receiptPhone: String = "",
    val receiptCuion: String = "",
    val autoPrint: Boolean = false,
    // State ควบคุมการขยาย/หด
    val isPrinterCardExpanded: Boolean = false,
    val isReceiptCardExpanded: Boolean = false,
    val itemCornerRadius: Int = 8,
    val itemBorderColor: Long = Color.Gray.value.toLong(), // สีขอบ
    val itemButtonColor: Long = Color.Blue.value.toLong(), // สีปุ่ม
    val itemLayout: String = "COLUMN", // รูปแบบ Layout
)

class SettingViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsManager = SettingsManager(application)

    private val _uiState = MutableStateFlow(SettingUiState())
    val uiState: StateFlow<SettingUiState> = _uiState.asStateFlow()

    // ในไฟล์ SettingViewModel.kt, ภายใน class SettingViewModel
    init {
        _uiState.update { currentState ->
            currentState.copy(
                printerIp = settingsManager.getPrinterIpAddress() ?: "",
                printerPort = settingsManager.getPrinterPort().toString(),
                receiptShopName = settingsManager.getReceiptShopName() ?:"ชื่อร้าน", // <<< เพิ่มบรรทัดนี้
                receiptHeader = settingsManager.getReceiptHeader() ?: "ที่อยู่ติดต่อ", // <<< เพิ่มบรรทัดนี้
                receiptPhone = settingsManager.getReceiptPhone() ?: "012-345-6789",
                receiptCuion = settingsManager.getReceiptCuion() ?: "ขอบคุณที่ใช้บริการ",
                autoPrint = settingsManager.getAutoPrint()
            )
        }
    }
    val shopName = settingsManager.getReceiptHeader()
    val phone = settingsManager.getReceiptPhone()
    val headerText = settingsManager.getReceiptHeader() // <--- ค่า "หัวบิล" ที่คุณว่าไม่มา
    val cuionText = settingsManager.getReceiptCuion()

    // *** เพิ่ม Log ตรงนี้เพื่อตรวจสอบค่าที่อ่านได้ ***

    fun onBorderColorChange(color: Color) { _uiState.update { it.copy(itemBorderColor = color.value.toLong()) } }
    fun onButtonColorChange(color: Color) { _uiState.update { it.copy(itemButtonColor = color.value.toLong()) } }
    fun onLayoutChange(layout: String) { _uiState.update { it.copy(itemLayout = layout) } }


    fun onIpChange(newIp: String) {
        _uiState.update { it.copy(printerIp = newIp) }
    }

    fun onPortChange(newPort: String) {
        _uiState.update { it.copy(printerPort = newPort) }
    }


    // ในไฟล์ SettingViewModel.kt, ภายใน class SettingViewModel
    // ... (ต่อจากฟังก์ชัน onPortChange)
    fun  onShopNameChange(newShopName: String) {
        _uiState.update { it.copy(receiptShopName = newShopName) }
    }
    fun onReceiptHeaderChange(newHeader: String) {
        _uiState.update { it.copy(receiptHeader = newHeader) }
    }
    fun onReceiptPhoneChange(newPhone: String) {
        _uiState.update { it.copy(receiptPhone = newPhone) }
    }
    fun onReceiptCuionChange(newCuion: String) {
        _uiState.update { it.copy(receiptCuion = newCuion) }
    }
    fun onAutoPrintChange(newValue: Boolean) {
        _uiState.update { it.copy(autoPrint = newValue) }
    }

    fun onCardToggled(cardName: String) {
        _uiState.update { currentState ->
            when (cardName) {
                "printer" -> currentState.copy(
                    isPrinterCardExpanded = !currentState.isPrinterCardExpanded,
                    isReceiptCardExpanded = false // ปิดการ์ดอื่น
                )
                "receipt" -> currentState.copy(
                    isReceiptCardExpanded = !currentState.isReceiptCardExpanded,
                    isPrinterCardExpanded = false // ปิดการ์ดอื่น
                )
                else -> currentState
            }
        }
    }
    fun onCornerRadiusChange(radius: Int) {
        _uiState.update { it.copy(itemCornerRadius = radius) }
    }
    // --- แก้ไขฟังก์ชัน saveSettings ให้บันทึกทุกอย่าง ---
    fun saveSettings() {
        val ip = _uiState.value.printerIp
        val port = _uiState.value.printerPort.toIntOrNull() ?: 9100
        val shopName = _uiState.value.receiptShopName // <<< เพิ่ม
        val header = _uiState.value.receiptHeader // <<< เพิ่ม
        val phone = _uiState.value.receiptPhone
        val cuion = _uiState.value.receiptCuion
        val autoPrint = _uiState.value.autoPrint


        settingsManager.savePrinterIpAddress(ip)
        settingsManager.savePrinterPort(port)
        settingsManager.saveReceiptShopName(shopName) // <<< เพิ่ม
        settingsManager.saveReceiptHeader(header) // <<< เพิ่ม
        settingsManager.saveReceiptPhone(phone)
        settingsManager.saveReceiptCuion(cuion)
        settingsManager.saveAutoPrint(autoPrint)


        Toast.makeText(getApplication(), "บันทึกการตั้งค่าทั้งหมดแล้ว ${shopName}", Toast.LENGTH_SHORT).show()
    }

    // ... (โค้ดส่วนที่เหลือเหมือนเดิม) ...



    // --- ฟังก์ชันหัวใจหลัก: ค้นหา IP เครื่องพิมพ์ ---
    fun scanForPrinterIp() {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanning = true) } // เริ่มสแกน
            val context = getApplication<Application>().applicationContext
            val foundIp = findPrinterOnNetwork(context)

            _uiState.update { it.copy(isScanning = false) } // สแกนเสร็จ

            if (foundIp != null) {
                _uiState.update { it.copy(printerIp = foundIp) }
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "พบเครื่องพิมพ์ที่: $foundIp", Toast.LENGTH_LONG).show()
                }
            } else {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "ไม่พบเครื่องพิมพ์ในเครือข่าย", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private suspend fun findPrinterOnNetwork(context: Context): String? = withContext(Dispatchers.IO) {
        val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        val connectionInfo = wifiManager.connectionInfo
        if (connectionInfo == null || connectionInfo.ipAddress == 0) {
            return@withContext null // ไม่ได้เชื่อมต่อ WiFi
        }

        val ipAddress = connectionInfo.ipAddress
        val ipAddressString = Formatter.formatIpAddress(ipAddress) // deprecated but works well for this
        val subnet = ipAddressString.substring(0, ipAddressString.lastIndexOf("."))

        for (i in 1..254) {
            val host = "$subnet.$i"
            if (isPortOpen(host, 9100, 50)) { // ลด timeout ให้สแกนเร็วขึ้น
                return@withContext host // เจอแล้ว! คืนค่า IP ที่เจอ
            }
        }
        return@withContext null // ไม่เจอ
    }

    private fun isPortOpen(ip: String, port: Int, timeout: Int): Boolean {
        return try {
            val socket = Socket()
            socket.connect(InetSocketAddress(ip, port), timeout)
            socket.close()
            true
        } catch (e: Exception) {
            false
        }
    }
}
