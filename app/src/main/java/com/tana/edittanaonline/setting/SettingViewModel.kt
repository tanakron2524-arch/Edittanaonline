package com.tana.edittanaonline.setting

import android.app.Application
import android.content.Context
import android.net.wifi.WifiManager
import android.text.format.Formatter
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket

data class SettingUiState(
    val printerIp: String = "",
    val printerPort: String = "9100",
    val isScanning: Boolean = false,
    val receiptShopName: String = "",
    val receiptHeader: String = "",
    val receiptPhone: String = "",
    val receiptCuion: String = "",
    val autoPrint: Boolean = false
)

class SettingViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsManager = SettingsManager(application)

    private val _uiState = MutableStateFlow(SettingUiState())
    val uiState: StateFlow<SettingUiState> = _uiState.asStateFlow()

    init {
        loadSettings()
    }

    private fun loadSettings() {


        _uiState.update { currentState ->
            currentState.copy(
                printerIp = settingsManager.getPrinterIpAddress() ?: "",
                printerPort = settingsManager.getPrinterPort().toString(),
                receiptShopName = settingsManager.getReceiptShopName() ?: "ไทยฐามณีคลองหลวง",
                receiptHeader = settingsManager.getReceiptHeader() ?: "",
                receiptPhone = settingsManager.getReceiptPhone() ?: "094-348-1771,063-852-8059",
                receiptCuion = settingsManager.getReceiptCuion() ?: "ขอบคุณที่ใช้บริการ",
                autoPrint = settingsManager.getAutoPrint()
            )
        }
    }

    fun onIpChange(newIp: String) {
        _uiState.update { it.copy(printerIp = newIp) }
    }

    fun onPortChange(newPort: String) {
        _uiState.update { it.copy(printerPort = newPort) }
    }

    fun onShopNameChange(newShopName: String) {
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

    fun saveSettings() {
        val ui = _uiState.value
        settingsManager.savePrinterIpAddress(ui.printerIp)
        settingsManager.savePrinterPort(ui.printerPort.toIntOrNull() ?: 9100)
        settingsManager.saveReceiptShopName(ui.receiptShopName)
        settingsManager.saveReceiptHeader(ui.receiptHeader)
        settingsManager.saveReceiptPhone(ui.receiptPhone)
        settingsManager.saveReceiptCuion(ui.receiptCuion)
        settingsManager.saveAutoPrint(ui.autoPrint)
        Toast.makeText(getApplication(), "บันทึกการตั้งค่าแล้ว", Toast.LENGTH_SHORT).show()
    }

    fun scanForPrinterIp() {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanning = true) }
            val context = getApplication<Application>().applicationContext
            val foundIp = findPrinterOnNetwork(context)

            _uiState.update { it.copy(isScanning = false) }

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
            return@withContext null
        }

        val ipAddress = connectionInfo.ipAddress
        val ipAddressString = Formatter.formatIpAddress(ipAddress)
        val subnet = ipAddressString.substring(0, ipAddressString.lastIndexOf("."))

        for (i in 1..254) {
            val host = "$subnet.$i"
            if (host == ipAddressString) continue // Skip self
            if (isPortOpen(host, 9100, 50)) {
                return@withContext host
            }
        }
        return@withContext null
    }

    private fun isPortOpen(ip: String, port: Int, timeout: Int): Boolean {
        return try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(ip, port), timeout)
            }
            true
        } catch (e: Exception) {
            false
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                val application = checkNotNull(extras[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                return SettingViewModel(application) as T
            }
        }
    }
}