package com.tana.edittanaonline

import android.app.Application
import java.text.DecimalFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.chrono.ThaiBuddhistChronology
import java.time.format.DateTimeFormatter
import java.util.Locale
class MyApplication : Application() {
    private val thaiDateHeaderFormatter =
        DateTimeFormatter.ofPattern("dd MMM yyy", Locale.forLanguageTag("th"))
            .withChronology(ThaiBuddhistChronology.INSTANCE) // <--- เพิ่มบรรทัดนี้

}
