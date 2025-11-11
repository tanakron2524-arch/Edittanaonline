package com.tana.edittanaonline

import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.tana.edittanaonline.bill.BillScreen
//import com.tana.edittanaonline.bill.BillDetailScreen
//import com.tana.edittanaonline.bill.DiaryScreen
import com.tana.edittanaonline.bill.BillScreen
import com.tana.edittanaonline.pay.PayScreen
import com.tana.edittanaonline.product.ManageProductsScreen
import com.tana.edittanaonline.setting.SettingScreen
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter

object AppDestinations {
    const val BUY_SCREEN = "buy_screen"
    const val SETTING_SCREEN = "setting_screen"
    const val SALES_SCREEN = "sales_screen"
    const val PRODUCT_SCREEN = "product_screen"
    const val REPORT_SCREEN = "report_screen"
    const val PAY_SCREEN = "money_screen"
    const val DIARY_SCREEN = "diary"
    const val REPORT_DETAIL_SCREEN = "report_detail"
}

object DiaryDetailDest {
    const val dateArg = "diary_date"
    // แก้ไข Typo: ใช้ชื่อ Route ที่ถูกต้อง
    val route = "${AppDestinations.REPORT_DETAIL_SCREEN}/{${dateArg}}"
}

class AppNavigationActions(private val navController: NavHostController) {
    val navigateUp: () -> Unit = {
        navController.navigateUp()
    }
    private fun navigateToTopLevelScreen(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }
    val navigateToBuyScreen: () -> Unit = { navigateToTopLevelScreen(AppDestinations.BUY_SCREEN) }
    val navigateToProductScreen: () -> Unit = { navigateToTopLevelScreen(AppDestinations.PRODUCT_SCREEN) }
    val navigateToPayScreen: () -> Unit = { navigateToTopLevelScreen(AppDestinations.PAY_SCREEN) }
    val navigateToReportBillScreen: () -> Unit = { navigateToTopLevelScreen(AppDestinations.REPORT_SCREEN) }
   // val navigateToDiaryScreen: () -> Unit = { navigateToTopLevelScreen(AppDestinations.DIARY_SCREEN) }
  //  val navigateToSalesScreen: () -> Unit = { navigateToTopLevelScreen(AppDestinations.SALES_SCREEN) }
    val navigateToSettings: () -> Unit = { navigateToTopLevelScreen(AppDestinations.SETTING_SCREEN) }

    // แก้ไข Typo: ใช้ชื่อ Route ที่ถูกต้อง
    val navigateToDiaryDetail: (String) -> Unit = { date ->
        navController.navigate("${AppDestinations.REPORT_DETAIL_SCREEN}/${date}")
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
            // === แก้ไขจุดที่สำคัญที่สุด: เรียก AppDrawer แบบเดิมที่คุณมีอยู่ ===
            AppDrawer(
                navController = navController,
                drawerState = drawerState,
                scope = scope
            )
        }
    ) {
        NavHost(
            navController = navController,
            startDestination = AppDestinations.BUY_SCREEN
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
                BillScreen(onNavigateUp = navigationActions.navigateUp)
            }

            composable(AppDestinations.SETTING_SCREEN) {
                SettingScreen(onNavigateUp = navigationActions.navigateUp)
            }
        }
    }
}

