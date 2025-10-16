package com.example.edittana

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Money
import androidx.compose.material.icons.filled.ProductionQuantityLimits
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Divider
import androidx.compose.material3.DrawerState
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Composable
fun AppDrawer(
    navController: NavController,
    drawerState: DrawerState,
    scope: CoroutineScope
) {
    ModalDrawerSheet {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("เมนู")
        }
        Divider()

        NavigationDrawerItem(
            label = { Text("ซื้อ") },
            icon = { Icon(Icons.Default.ShoppingCart, contentDescription = "ซื้อ") },
            selected = false,
            onClick = {
                navController.navigate("buy_screen") // Corrected route
                scope.launch { drawerState.close() }
            }
        )
        NavigationDrawerItem(
            label = { Text("สินค้า") },
            icon = { Icon(Icons.Default.ProductionQuantityLimits, contentDescription = "สินค้า") },
            selected = false,
            onClick = {
                navController.navigate("product_screen") // Corrected route
                scope.launch { drawerState.close() }
            }
        )
        NavigationDrawerItem(
            label = { Text("จ่าย/ขาย/เงิน") },
            icon = { Icon(Icons.Default.Money, contentDescription = "จ่าย") },
            selected = false,
            onClick = {
                navController.navigate("money_screen") // Corrected route
                scope.launch { drawerState.close() }
            }
        )
        NavigationDrawerItem(
            label = { Text("ใบเสร็จ") },
            icon = { Icon(Icons.Default.Receipt, contentDescription = "รายงานบิล") },
            selected = false,
            onClick = {
                navController.navigate("report_screen") // Corrected route
                scope.launch { drawerState.close() }
            }
        )
        NavigationDrawerItem(
            label = { Text("รายละเอียด") },
            icon = { Icon(Icons.Default.DateRange, contentDescription = "ไดอารี่สรุป") },
            selected = false,
            onClick = {
                navController.navigate("diary") // Corrected route
                scope.launch { drawerState.close() }
            }
        )
        NavigationDrawerItem(
            label = { Text("ตั้งค่า") },
            icon = { Icon(Icons.Default.Settings, contentDescription = "ตั้งค่า") },
            selected = false,
            onClick = {
                navController.navigate("setting_screen") // Corrected route
                scope.launch { drawerState.close() }
            }
        )
    }
}