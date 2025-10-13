package com.example.edittana

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.example.edittana.ui.theme.MyTanakornTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // ทำให้แอปแสดงผลแบบเต็มขอบจอ (Edge-to-Edge)
       // WindowCompat.setDecorFitsSystemWindows(this.window, false)

        setContent {
            MyTanakornTheme { // << ใช้ Theme ของแอปคุณ
                // เราจะเรียก AppNavigation แค่ตัวเดียว
                // ซึ่งมันจะจัดการสร้าง Surface, NavHost, Drawer, และ Scaffold ทั้งหมดเอง
                AppNavigation()
            }
        }
    }
}
