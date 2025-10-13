



plugins {
    //id ("com.android.application" )
    //id ("org.jetbrains.kotlin.android")
    //id ("kotlin-kapt")
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    id("org.jetbrains.kotlin.plugin.serialization") version "2.2.20" // หรือเวอร์ชัน Kotlin ที่คุณใช้
}


android {
    namespace = "com.example.edittana"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.edittana"
        minSdk = 30
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    // ใช้ BOM (Bill of Materials) เพื่อจัดการเวอร์ชันของ Compose ให้อัตโนมัติ
    // ใช้เวอร์ชันล่าสุดที่เสถียร จะดีกว่า 2024.04.00
    implementation(platform("androidx.compose:compose-bom:2025.09.00"))
    implementation(libs.play.services.analytics.impl)
    implementation(libs.androidx.compose.ui.text)
    implementation(libs.protolite.well.known.types)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.room.common.jvm)
    implementation(libs.places)
    implementation(libs.androidx.media3.common.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.engage.core)
    implementation(libs.androidx.core.i18n)
    implementation(libs.androidx.compose.foundation.layout)
    testImplementation(libs.junit.jupiter)
    androidTestImplementation(platform("androidx.compose:compose-bom:2025.08.01"))
    val room_version = "2.6.1"
    // Dependencies พื้นฐานของ AndroidX และ Kotlin
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.9.4") // หรือเวอร์ชันที่คุณใช้
    // Activity Compose (เวอร์ชัน 1.10.1 ที่โปรเจกต์รู้จักอยู่แล้ว ไม่ต้องเพิ่ม 1.9.0 ซ้ำ)
    implementation(libs.androidx.activity.compose)
    implementation("androidx.room:room-runtime:$room_version")
    // annotationProcessor "androidx.room:room-compiler:$room_version" // <--- บรรทัดนี้สำหรับ Java
   // kapt("androidx.room:room-compiler:$room_version") // <--- **สำคัญมาก! บรรทัดนี้สำหรับ Kotlin Annotation Processing**
    implementation("androidx.room:room-ktx:$room_version" )// (แนะนำ) สำหรับ Kotlin Coroutines extensions
    implementation("androidx.core:core-ktx:1.13.1")
    // Compose UI
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3) // ใช้ Material 3 ตัวนี้เป็นหลัก
    implementation(libs.androidx.foundation.layout)
    implementation("androidx.compose.foundation:foundation") // foundation มักจะมากับ BOM

    // Navigation (เปลี่ยนจาก alpha เป็นเวอร์ชัน Stable)
    implementation("androidx.navigation:navigation-compose:2.9.4")

    // Material Icons
    implementation("androidx.compose.material:material-icons-extended")

    // ViewModel สำหรับ Compose
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.4")

    // Coil สำหรับโหลดรูปภาพ
    implementation(libs.coil.compose)

    // GSON (ถ้ายังต้องใช้)
    implementation(libs.gson)

    // Dependencies สำหรับ Testing
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
    implementation("androidx.core:core-splashscreen:1.0.1") // << เพิ่มบรรทัดนี้


    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.4") // หรือเวอร์ชันล่าสุดที่เสถียร
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.4") // แนะนำให้มีตัวนี้ด้วยสำหรับ collectAsStateWithLifecycle
    implementation("androidx.preference:preference-ktx:1.2.1") // Or the latest version

    implementation(libs.kotlinx.serialization.json) // เช็คเวอร์ชันล่าสุด
    implementation("androidx.datastore:datastore-preferences:1.1.7")

    // (Optional) Material Icons Extended for more icons

    implementation(libs.androidx.lifecycle.viewmodel.ktx) // For viewModelScope

}




