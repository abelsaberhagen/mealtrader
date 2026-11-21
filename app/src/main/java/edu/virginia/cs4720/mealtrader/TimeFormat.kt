package edu.virginia.cs4720.mealtrader

import android.text.format.DateUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatMessageTime(millis: Long): String {
    if (millis <= 0L) return ""
    val pattern = if (DateUtils.isToday(millis)) "h:mm a" else "MMM d, h:mm a"
    return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(millis))
}

fun formatPreviewTime(millis: Long): String {
    if (millis <= 0L) return ""
    val pattern = if (DateUtils.isToday(millis)) "h:mm a" else "MMM d"
    return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(millis))
}