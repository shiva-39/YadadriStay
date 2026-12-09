package com.yadadristay.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object DateUtils {

    private const val API_DATE_FORMAT = "yyyy-MM-dd"
    private const val DISPLAY_DATE_FORMAT = "dd MMM yyyy"
    private const val DISPLAY_DATETIME_FORMAT = "dd MMM yyyy, hh:mm a"
    private const val TIME_FORMAT = "HH:mm"

    private val apiFormatter = SimpleDateFormat(API_DATE_FORMAT, Locale.US)
    private val displayFormatter = SimpleDateFormat(DISPLAY_DATE_FORMAT, Locale.US)
    private val displayDateTimeFormatter = SimpleDateFormat(DISPLAY_DATETIME_FORMAT, Locale.US)
    private val timeFormatter = SimpleDateFormat(TIME_FORMAT, Locale.US)

    fun formatApiDate(dateString: String): String {
        return try {
            val date = apiFormatter.parse(dateString)
            apiFormatter.format(date)
        } catch (e: Exception) {
            dateString
        }
    }

    fun formatDisplayDate(dateString: String): String {
        return try {
            val date = apiFormatter.parse(dateString)
            displayFormatter.format(date)
        } catch (e: Exception) {
            dateString
        }
    }

    fun formatDisplayDateTime(dateTimeString: String): String {
        return try {
            val date = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).parse(dateTimeString)
            displayDateTimeFormatter.format(date)
        } catch (e: Exception) {
            dateTimeString
        }
    }

    fun formatTime(dateString: String): String {
        return try {
            val date = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).parse(dateString)
            timeFormatter.format(date)
        } catch (e: Exception) {
            dateString
        }
    }

    fun isDateInFuture(dateString: String): Boolean {
        return try {
            val date = apiFormatter.parse(dateString)
            val now = Date()
            date.after(now)
        } catch (e: Exception) {
            false
        }
    }

    fun isDateInPast(dateString: String): Boolean {
        return try {
            val date = apiFormatter.parse(dateString)
            val now = Date()
            date.before(now)
        } catch (e: Exception) {
            false
        }
    }

    fun calculateNights(checkIn: String, checkOut: String): Int {
        return try {
            val inDate = apiFormatter.parse(checkIn)
            val outDate = apiFormatter.parse(checkOut)
            val diffInMillies = outDate.time - inDate.time
            TimeUnit.DAYS.convert(diffInMillies, TimeUnit.MILLISECONDS).toInt()
        } catch (e: Exception) {
            0
        }
    }

    fun addDays(dateString: String, days: Int): String {
        return try {
            val date = apiFormatter.parse(dateString)
            val calendar = java.util.Calendar.getInstance()
            calendar.time = date
            calendar.add(java.util.Calendar.DAY_OF_MONTH, days)
            apiFormatter.format(calendar.time)
        } catch (e: Exception) {
            dateString
        }
    }

    fun getTodayApiFormat(): String {
        return apiFormatter.format(Date())
    }

    fun getTomorrowApiFormat(): String {
        return addDays(getTodayApiFormat(), 1)
    }

    fun getDayAfterTomorrowApiFormat(): String {
        return addDays(getTodayApiFormat(), 2)
    }
}