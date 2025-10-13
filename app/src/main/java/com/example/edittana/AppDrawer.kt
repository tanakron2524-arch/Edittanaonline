package com.example.edittana

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddModerator
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState

@Composable
fun AppDrawer(
    navController: NavHostController, // <<< รับ NavController
    closeDrawer: () -> Unit,
    actions: AppNavigationActions, // <<< รับ Actions
) {
    // ดึงข้อมูลหน้าจอปัจจุบันจาก navController
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    ModalDrawerSheet {
        Column(Modifier.padding(vertical = 12.dp)
        ) {
            // --- เมนูหน้าหลัก (BuyScreen) ---
            NavigationDrawerItem(
                icon = { Icon(Icons.Default.Home, contentDescription = null) },
                label = { Text("หน้าซื้อ") },
                // เช็คว่าอยู่หน้านี้หรือไม่
                selected = currentRoute == AppDestinations.BUY_SCREEN,
                onClick = {
                    actions.navigateToBuyScreen() // ใช้ action ในการนำทาง
                    closeDrawer()
                },
                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
            )

            // --- เมนูตั้งค่า ---


            // --- 2. เมนู "ขาย" (Sales) ---
           /* NavigationDrawerItem(
                icon = { Icon(Icons.Default.PointOfSale, contentDescription = null) },
                label = { Text("ขาย") },
                selected = currentRoute == AppDestinations.SALES_SCREEN,
                onClick = {
                    actions.navigateToSalesScreen()
                    closeDrawer()
                }
            )*/

            // --- 3. เมนู "สินค้า" (Product) ---
            NavigationDrawerItem(
                icon = { Icon(Icons.Default.Inventory, contentDescription = null) },
                label = { Text("สินค้า") },
                selected = currentRoute == AppDestinations.PRODUCT_SCREEN,
                onClick = {
                    actions.navigateToProductScreen()
                    closeDrawer()
                }
            )
            NavigationDrawerItem(
                icon = { Icon(Icons.Default.AddModerator, contentDescription = null) },
                label = { Text("ขาย/จ่าย/เงิน") },
                selected = currentRoute == AppDestinations.PAY_SCREEN,
                onClick = {
                    actions.navigateToPayScreen()
                    closeDrawer()
                }
            )
            // --- 4. เมนู "รายงาน" (Report) ---
            NavigationDrawerItem(
                icon = { Icon(Icons.Default.Assessment, contentDescription = null) },
                label = { Text("ใบเสร็จ") },
                selected = currentRoute == AppDestinations.REPORT_SCREEN,
                onClick = {
                    actions.navigateToReportBillScreen()
                    closeDrawer()
                }
            )
            // --- 4. เมนู "รายงาน" (Report) ---
            NavigationDrawerItem(
                icon = { Icon(Icons.Default.CalendarMonth, contentDescription = null) },
                label = { Text("รายวัน") },
                selected = currentRoute == AppDestinations.DIARYDETAIL_SCREEN,
                onClick = {
                    actions.navigateToDiryDetail()
                    closeDrawer()
                }
            )

            // --- 5. เมนู "ตั้งค่า" (Settings) ---
            NavigationDrawerItem(
                icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                label = { Text("ตั้งค่า") },
                selected = currentRoute == AppDestinations.SETTING_SCREEN,
                onClick = {
                    actions.navigateToSettings()
                    closeDrawer()
                }
            )

            // เพิ่มเมนูอื่นๆ ที่น
            // เพิ่มเมนูอื่นๆ ที่นี่
        }
    }
}
