package com.tana.edittanaonline.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF100A62),
    secondary = PurpleGrey80,
    tertiary = Pink80
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF2045CB),
    secondary = PurpleGrey40,
    tertiary = Pink40

    /* Other default colors to override
    background = Color(0xFFFFFBFE),
    surface = Color(0xFFFFFBFE),
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = Color.White,
    onBackground = Color(0xFF1C1B1F),
    onSurface = Color(0xFF1C1B1F),
*/
)


@Composable
fun MyEditTanaOnLineTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )

    // VVVVV --- เพิ่มโค้ดส่วนนี้เข้ามา --- VVVVV
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window

            // VVVV --- (ส่วนที่แก้ไขและเพิ่มเติม) --- VVVV

            // 1. ทำให้แอปสามารถวาด UI ทับพื้นที่ของ System Bars ได้
            WindowCompat.setDecorFitsSystemWindows(window, false)

            // 2. สร้าง Controller สำหรับจัดการหน้าต่าง
            val windowInsetsController = WindowCompat.getInsetsController(window, view)

            // 3. สั่งให้ซ่อนแถบสถานะ (Status Bar) และแถบนำทาง (Navigation Bar)
            windowInsetsController.hide(WindowInsetsCompat.Type.systemBars())

            // 4. ตั้งค่าให้แอปกลับมาเป็น Immersive Mode อัตโนมัติเมื่อผู้ใช้ปัดหน้าจอ
            // (ปัดจากขอบบนหรือล่างเพื่อดู System Bars ชั่วคราว)
            windowInsetsController.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

            // 5. ปรับสีไอคอนของ System Bars ที่อาจจะแสดงขึ้นมาชั่วคราวให้เข้ากับธีม
            // (โค้ดส่วนนี้ยังคงมีประโยชน์อยู่)
            windowInsetsController.isAppearanceLightStatusBars = !darkTheme
            windowInsetsController.isAppearanceLightNavigationBars = !darkTheme

            // ^^^^ --- สิ้นสุดส่วนที่แก้ไข --- ^^^^
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}