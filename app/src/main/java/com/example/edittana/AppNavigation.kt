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
import com.example.edittana.bill.DiaryScreen
import com.example.edittana.bill.ReportScreen
import com.example.edittana.pay.PayScreen
import com.example.edittana.product.ManageProductsScreen
import com.example.edittana.setting.SettingScreen
import kotlinx.coroutines.launch

object AppDestinations {
    const val BUY_SCREEN = "buy_screen"
    const val SETTING_SCREEN = "setting_screen"
    const val SALES_SCREEN = "sales_screen"
    const val PRODUCT_SCREEN = "product_screen"
    const val REPORT_SCREEN = "report_screen"
    const val PAY_SCREEN = "money_screen"
    const val DIARY_SCREEN = "diary"
    const val SETTINGS_SCREEN = "billdetail_screen"

}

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
    val navigateToDiaryScreen: () -> Unit = {
        navController.navigate(AppDestinations.DIARY_SCREEN) { launchSingleTop = true }
    }
    val navigateToDiryDetail: () -> Unit = {
        navController.navigate(AppDestinations.DIARY_SCREEN)  { launchSingleTop = true }
    }
    val navigateToSettings: () -> Unit = {
        navController.navigate(AppDestinations.SETTING_SCREEN) { launchSingleTop = true }
    }
}


@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val navigationActions = remember(navController) { AppNavigationActions(navController) }
    val openDrawer: () -> Unit = { scope.launch { drawerState.open() } }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            AppDrawer(
                navController = navController,
                drawerState = drawerState,
                scope = scope
            )
        }
    ) {
        NavHost(
            navController = navController,
            startDestination = AppDestinations.BUY_SCREEN // กำหนดหน้าแรก
        ) {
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
                ReportScreen(onNavigateUp = navigationActions.navigateUp)
            }
            composable(AppDestinations.DIARY_SCREEN) {
                DiaryScreen(onNavigateUp = navigationActions.navigateUp)
            }
            composable(AppDestinations.SETTING_SCREEN) {
                SettingScreen(onNavigateUp = navigationActions.navigateUp)
            }
        }
    }
}
