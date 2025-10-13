package com.example.edittana


import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.edittana.bill.BillScreenRedesigned
import com.example.edittana.bill_redesign.DailySummaryScreen
import com.example.edittana.pay.PayScreen
import com.example.edittana.setting.SettingScreen
import kotlinx.coroutines.launch

// --- Step 1: สร้าง Destinations และ Actions ---

// --- Step 1: Destinations ---
// ทำให้สะอาดขึ้นโดยเก็บ Route ที่ใช้งานจริงเท่านั้น
object AppDestinations {
    const val BUY_SCREEN = "buy_screen"
    const val SETTING_SCREEN = "setting_screen"
    const val SALES_SCREEN = "sales_screen"
    const val PRODUCT_SCREEN = "product_screen"
    const val REPORT_SCREEN = "report_screen" // ใช้ชื่อนี้สำหรับหน้ารายงานสรุปรายวัน
    const val PAY_SCREEN = "money_screen"
    // VVVV --- เพิ่ม Route สำหรับหน้ารายละเอียดบิล --- VVVV
    const val DIARYDETAIL_SCREEN = "billdetail_screen"

}


// --- Step 2: Navigation Actions ---
// จัดการฟังก์ชันการนำทางให้เป็นระเบียบ
class AppNavigationActions(private val navController: NavHostController) {
    val navigateUp: () -> Unit = {
        navController.navigateUp()
    }
    val navigateToBuyScreen: () -> Unit = {
        navController.navigate(AppDestinations.BUY_SCREEN) { launchSingleTop = true }
    }

    val navigateToSalesScreen: () -> Unit = {
        navController.navigate(AppDestinations.SALES_SCREEN) { launchSingleTop = true }
    }
    val navigateToReportBillScreen: () -> Unit = {
        navController.navigate(AppDestinations.REPORT_SCREEN) { launchSingleTop = true }
    }
    val navigateToProductScreen: () -> Unit = {
        navController.navigate(AppDestinations.PRODUCT_SCREEN) { launchSingleTop = true }
    }
    val navigateToPayScreen: () -> Unit = {
        navController.navigate(AppDestinations.PAY_SCREEN) { launchSingleTop = true }
    }
    val navigateToDiryDetail: () -> Unit = {
        navController.navigate(AppDestinations.DIARYDETAIL_SCREEN)  { launchSingleTop = true }
    }
    val navigateToSettings: () -> Unit = {
        navController.navigate(AppDestinations.SETTING_SCREEN) { launchSingleTop = true }
    }
    // VVVV --- เพิ่ม Action สำหรับไปหน้ารายละเอียดบิล --- VVVV


}


// --- Step 3: AppNavigation Composable ---
@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val navigationActions = remember(navController) { AppNavigationActions(navController) }
    val openDrawer: () -> Unit = { scope.launch { drawerState.open() } }
    val closeDrawer: () -> Unit = { scope.launch { drawerState.close() } }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            AppDrawer(
                navController = navController,
                closeDrawer = closeDrawer,
                actions = navigationActions
            )
        }
    ) {
        NavHost(
            navController = navController,
            startDestination = AppDestinations.BUY_SCREEN // กำหนดหน้าแรก
        ) {
            // --- กำหนดเส้นทางของแต่ละหน้าจอ ---
            composable(AppDestinations.BUY_SCREEN) {
                BuyScreen(onOpenDrawer = openDrawer)
            }
          
            composable(AppDestinations.PRODUCT_SCREEN) {
                ManageProductsScreen(onNavigateUp = navigationActions.navigateUp)
            }
            composable(AppDestinations.PAY_SCREEN) {
                PayScreen(onNavigateUp = navigationActions.navigateUp)
            }
            composable(AppDestinations.REPORT_SCREEN) {
                BillScreenRedesigned(onNavigateUp = navigationActions.navigateUp)
            }

            // --- หน้ารายงานสรุปรายวัน (ที่แก้ไขแล้ว) ---
            composable(AppDestinations.DIARYDETAIL_SCREEN) {
                DailySummaryScreen(
                    onNavigateUp = navigationActions.navigateUp,
                    onBillClick = { /* ยังไม่ทำอะไร */ }
                )
            }
            composable(AppDestinations.SETTING_SCREEN) {
                SettingScreen(onNavigateUp = navigationActions.navigateUp)
            }



        }
    }
}