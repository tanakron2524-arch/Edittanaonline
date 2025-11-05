package com.tana.edittanaonline.setting

import androidx.compose.ui.graphics.vector.ImageVector

// 1. กำหนด "ประเภท" ของ Input ที่เราจะรองรับ
enum class SettingInputType {
    TEXT, // ช่องกรอกข้อความธรรมดา
    TEXT_WITH_SCAN, // ช่องกรอกข้อความที่มีปุ่มแสกน (แบบ IP)
    NUMBER, // ช่องกรอกตัวเลข (แบบ Port)
    SWITCH // สวิตช์เปิด/ปิด
    // อนาคตอาจเพิ่ม: DROPDOWN, SLIDER, etc.
}

// 2. สร้าง "พิมพ์เขียว" ของการตั้งค่าแต่ละรายการ
data class SettingItem(
    val id: String, // ID เฉพาะสำหรับแต่ละการตั้งค่า เช่น "printer_ip", "receipt_header"
    val title: String, // ชื่อที่จะแสดงบน Card เช่น "IP Address ของเครื่องพิมพ์"
    val value: String, // ค่าปัจจุบันของการตั้งค่า
    val label: String, // ข้อความ Label บน OutlinedTextField
    val icon: ImageVector? = null, // ไอคอน (ถ้ามี)
    val inputType: SettingInputType, // ประเภทของ Input
    val isEnabled: Boolean = true // เปิด/ปิดการใช้งาน Input
)

// 3. สร้างพิมพ์เขียวสำหรับ "กลุ่ม" ของการตั้งค่า (ที่อยู่ใน Card เดียวกัน)
data class SettingSection(
    val id: String, // ID ของกลุ่ม เช่น "printer", "receipt"
    val title: String, // ชื่อของ Card เช่น "ตั้งค่าเครื่องพิมพ์"
    val isExpanded: Boolean,
    val items: List<SettingItem> // รายการตั้งค่าทั้งหมดที่อยู่ในกลุ่มนี้
)
