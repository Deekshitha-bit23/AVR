package com.deeksha.avr.utils

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*
import com.google.firebase.Timestamp

object FormatUtils {
    
    // Currency formatting - replaces all formatCurrency duplicates
    fun formatCurrency(amount: Double): String {
        return NumberFormat.getCurrencyInstance(Locale("en", "IN")).format(amount)
    }
    
    // Simple currency formatting for exports
    fun formatCurrencySimple(amount: Double): String {
        return "₹${String.format("%.2f", amount)}"
    }
    
    // Currency formatting without decimals
    fun formatCurrencyWithoutDecimals(amount: Double): String {
        val formatter = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
        formatter.maximumFractionDigits = 2
        return formatter.format(amount)
    }
    
    // Date formatting utilities - handles both Timestamp? and String? (dd/MM/yyyy format)
    fun formatDate(timestamp: Timestamp?, pattern: String = "dd/MM/yyyy"): String {
        return timestamp?.let {
            SimpleDateFormat(pattern, Locale.getDefault()).format(it.toDate())
        } ?: "N/A"
    }
    
    fun formatDate(dateString: String?, pattern: String = "dd/MM/yyyy"): String {
        if (dateString == null) return "N/A"
        return try {
            val inputFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            val outputFormat = SimpleDateFormat(pattern, Locale.getDefault())
            val date = inputFormat.parse(dateString)
            date?.let { outputFormat.format(it) } ?: dateString
        } catch (e: Exception) {
            dateString // Return as-is if parsing fails
        }
    }
    
    fun formatDateShort(timestamp: Timestamp?): String {
        return formatDate(timestamp, "dd/MM")
    }
    
    fun formatDateShort(dateString: String?): String {
        return formatDate(dateString, "dd/MM")
    }
    
    fun formatDateLong(timestamp: Timestamp?): String {
        return formatDate(timestamp, "dd MMM yyyy")
    }
    
    fun formatDateLong(dateString: String?): String {
        return formatDate(dateString, "dd MMM yyyy")
    }
    
    fun formatDateTime(timestamp: Timestamp?): String {
        return formatDate(timestamp, "dd/MM/yyyy HH:mm")
    }
    
    // Helper to parse String date to Timestamp
    fun parseStringDateToTimestamp(dateString: String?): Timestamp? {
        if (dateString == null) return null
        return try {
            val inputFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            val date = inputFormat.parse(dateString)
            date?.let { Timestamp(it) }
        } catch (e: Exception) {
            null
        }
    }
    
    // Helper to convert String date to milliseconds for calculateDaysLeft
    fun parseStringDateToMillis(dateString: String?): Long? {
        if (dateString == null) return null
        return try {
            val inputFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            val date = inputFormat.parse(dateString)
            date?.time
        } catch (e: Exception) {
            null
        }
    }
    
    // Current timestamp for file naming
    fun getCurrentTimestamp(): String {
        return SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
    }
    
    // Calculate days between dates
    fun calculateDaysLeft(endDate: Long): Long {
        val currentTime = System.currentTimeMillis()
        val diffInMillis = endDate - currentTime
        return diffInMillis / (1000 * 60 * 60 * 24)
    }
    
    // Calculate days left from String date (dd/MM/yyyy format)
    fun calculateDaysLeft(endDate: String?): Long {
        val endDateMillis = parseStringDateToMillis(endDate) ?: return 0L
        return calculateDaysLeft(endDateMillis)
    }
    
    // Project initials generator
    fun getProjectInitials(projectName: String): String {
        return projectName
            .split(" ")
            .take(2)
            .map { it.firstOrNull()?.uppercaseChar() ?: "" }
            .joinToString("")
            .ifEmpty { projectName.take(2).uppercase() }
    }
    
    // Format time ago for notifications
    /**
     * Extract display name from department name.
     * If department name is in format "phaseDocumentId_enteredDepartmentName",
     * returns "enteredDepartmentName". Otherwise returns the name as-is.
     * This is used only for display purposes - backend operations should use the full format.
     */
    fun getDepartmentDisplayName(departmentName: String): String {
        return if (departmentName.contains("_")) {
            // Extract everything after the first underscore
            departmentName.substringAfter("_")
        } else {
            // Return as-is for backward compatibility (old format without prefix)
            departmentName
        }
    }
    
    fun formatTimeAgo(timestamp: Timestamp?): String {
        if (timestamp == null) return "Unknown"
        
        val now = System.currentTimeMillis()
        val timestampMillis = timestamp.toDate().time
        val diffInMillis = now - timestampMillis
        
        return when {
            diffInMillis < 60_000 -> "Just now"
            diffInMillis < 3_600_000 -> "${diffInMillis / 60_000}m ago"
            diffInMillis < 86_400_000 -> "${diffInMillis / 3_600_000}h ago"
            diffInMillis < 604_800_000 -> "${diffInMillis / 86_400_000}d ago"
            else -> formatDateShort(timestamp)
        }
    }
    
    // Format timestamp for message documents: "26 November 2025 at 16:19:02 UTC+5:30"
    fun formatMessageTimestamp(timestamp: Timestamp): String {
        val date = timestamp.toDate()
        val calendar = Calendar.getInstance()
        calendar.time = date
        
        val dayOfMonth = calendar.get(Calendar.DAY_OF_MONTH)
        val monthNames = arrayOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
        )
        val monthName = monthNames[calendar.get(Calendar.MONTH)]
        val year = calendar.get(Calendar.YEAR)
        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        val minute = calendar.get(Calendar.MINUTE)
        val second = calendar.get(Calendar.SECOND)
        
        // Get timezone offset
        val timeZone = calendar.timeZone
        val offsetInMillis = timeZone.getOffset(date.time)
        val offsetHours = offsetInMillis / (1000 * 60 * 60)
        val offsetMinutes = Math.abs(offsetInMillis / (1000 * 60)) % 60
        val offsetSign = if (offsetInMillis >= 0) "+" else "-"
        val offsetString = String.format("%s%02d:%02d", offsetSign, Math.abs(offsetHours), offsetMinutes)
        
        return String.format(
            "%d %s %d at %02d:%02d:%02d UTC%s",
            dayOfMonth, monthName, year, hour, minute, second, offsetString
        )
    }
    
    // Parse timestamp string format "26 November 2025 at 16:19:02 UTC+5:30" back to Date
    fun parseMessageTimestamp(timestampString: String): Date? {
        if (timestampString.isBlank()) return null
        
        return try {
            // Pattern: "26 November 2025 at 16:19:02 UTC+5:30"
            val pattern = "d MMMM yyyy 'at' HH:mm:ss 'UTC'z"
            val formatter = SimpleDateFormat(pattern, Locale.ENGLISH)
            formatter.parse(timestampString)
        } catch (e: Exception) {
            // Try alternative parsing if the first fails
            try {
                // Handle without UTC prefix: "26 November 2025 at 16:19:02 +5:30"
                val pattern2 = "d MMMM yyyy 'at' HH:mm:ss z"
                val formatter2 = SimpleDateFormat(pattern2, Locale.ENGLISH)
                formatter2.parse(timestampString)
            } catch (e2: Exception) {
                null
            }
        }
    }
} 