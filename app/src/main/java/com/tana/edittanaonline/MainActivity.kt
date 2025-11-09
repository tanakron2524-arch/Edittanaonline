package com.tana.edittanaonline

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.tana.edittanaonline.pos.PosScreen
import com.tana.edittanaonline.ui.theme.MyEditTanaOnLineTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MyEditTanaOnLineTheme()   { // << ใช้ Theme ของแอปคุณ
                // เราจะเรียก AppNavigation แค่ตัวเดียว
                // ซึ่งมันจะจัดการสร้าง Surface, NavHost, Drawer, และ Scaffold ทั้งหมดเอง
                PosScreen()
            }
        }
    }
}
