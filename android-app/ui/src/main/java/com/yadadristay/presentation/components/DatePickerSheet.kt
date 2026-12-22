package com.yadadristay.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yadadristay.presentation.designsystem.BottomSheetModal
import com.yadadristay.presentation.designsystem.PrimaryButton
import com.yadadristay.ui.theme.Brand
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private const val ISO_PATTERN = "yyyy-MM-dd"

private fun isoToCalendar(iso: String?): Calendar? {
    if (iso.isNullOrBlank()) return null
    return runCatching {
        val date = SimpleDateFormat(ISO_PATTERN, Locale.US).parse(iso) ?: return null
        Calendar.getInstance().apply { time = date }
    }.getOrNull()
}

private fun calendarToIso(calendar: Calendar): String =
    SimpleDateFormat(ISO_PATTERN, Locale.US).format(calendar.time)

private fun startOfDay(calendar: Calendar): Calendar =
    (calendar.clone() as Calendar).apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

private fun sameDay(a: Calendar, b: Calendar): Boolean =
    a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
        a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)

private fun addDays(calendar: Calendar, days: Int): Calendar =
    (calendar.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, days) }

private fun shortLabel(calendar: Calendar): String =
    SimpleDateFormat("d MMM", Locale.US).format(calendar.time)

private fun monthLabel(calendar: Calendar): String =
    SimpleDateFormat("MMMM yyyy", Locale.US).format(calendar.time)

/**
 * Brand date picker bottom sheet: pick check-in, then check-out.
 * Shows a brand range band, mutes past days and shows the night count on the apply button.
 */
@Composable
fun StayDatePickerSheet(
    initialCheckIn: String?,
    initialCheckOut: String?,
    onDismiss: () -> Unit,
    onConfirm: (checkIn: String, checkOut: String) -> Unit
) {
    val today = remember { startOfDay(Calendar.getInstance()) }

    val startCalendar = remember(initialCheckIn) {
        startOfDay(isoToCalendar(initialCheckIn) ?: today).let { picked ->
            if (picked.before(today)) today else picked
        }
    }
    var checkIn by remember(initialCheckIn) { mutableStateOf(startCalendar) }
    var checkOut by remember(initialCheckOut) {
        mutableStateOf(
            startOfDay(isoToCalendar(initialCheckOut) ?: addDays(startCalendar, 1)).let { out ->
                if (out.after(startCalendar)) out else addDays(startCalendar, 1)
            }
        )
    }
    val currentMonth = remember {
        (today.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }
    var shownMonth by remember {
        mutableStateOf((checkIn.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) })
    }
    // The first tap always chooses check-in, so a future check-in can replace the default today.
    var selectingStart by remember { mutableStateOf(true) }

    val year = shownMonth.get(Calendar.YEAR)
    val month = shownMonth.get(Calendar.MONTH)
    val days: List<Calendar?> = remember(year, month) {
        val first = (shownMonth.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }
        val leadingBlanks = first.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
        val daysInMonth = first.getActualMaximum(Calendar.DAY_OF_MONTH)
        val cells = MutableList<Calendar?>(42) { null }
        for (day in 1..daysInMonth) {
            val date = (first.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, day) }
            cells[leadingBlanks + day - 1] = date
        }
        cells
    }

    val nights = (((checkOut.timeInMillis - checkIn.timeInMillis) / 86_400_000L).toInt()).coerceAtLeast(1)
    val canGoBack = shownMonth.after(currentMonth)

    BottomSheetModal(onDismiss = onDismiss) { modifier ->
        Column(
            modifier = modifier.padding(horizontal = 20.dp).padding(top = 20.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Select dates",
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Brand.TextPrimary
            )
            Text(
                text = if (selectingStart) "Tap your check-in date" else "Tap your check-out date",
                fontSize = 12.sp,
                color = Brand.TextSecondary
            )

            // Selected range summary
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brand.PrimaryTint, androidx.compose.foundation.shape.RoundedCornerShape(Brand.RadiusInput))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Check-in", fontSize = 11.sp, color = Brand.TextSecondary)
                    Text(shortLabel(checkIn), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Brand.TextPrimary)
                }
                Text(
                    text = "$nights ${if (nights == 1) "Night" else "Nights"}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Brand.Primary,
                    modifier = Modifier
                        .background(Brand.Surface, CircleShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp), horizontalAlignment = Alignment.End) {
                    Text("Check-out", fontSize = 11.sp, color = Brand.TextSecondary)
                    Text(shortLabel(checkOut), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Brand.TextPrimary)
                }
            }

            // Month header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { if (canGoBack) shownMonth = addDays(shownMonth, -1).apply { set(Calendar.DAY_OF_MONTH, 1) } },
                    enabled = canGoBack
                ) {
                    Icon(
                        imageVector = Icons.Filled.ChevronLeft,
                        contentDescription = "Previous month",
                        tint = if (canGoBack) Brand.TextPrimary else Brand.Divider
                    )
                }
                Text(
                    text = monthLabel(shownMonth),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Brand.TextPrimary
                )
                IconButton(onClick = { shownMonth = addDays(shownMonth, 1).apply { set(Calendar.DAY_OF_MONTH, 1) } }) {
                    Icon(
                        imageVector = Icons.Filled.ChevronRight,
                        contentDescription = "Next month",
                        tint = Brand.TextPrimary
                    )
                }
            }

            // Weekday labels
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("S", "M", "T", "W", "T", "F", "S").forEach { label ->
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Brand.TextSecondary,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Day grid
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                days.chunked(7).forEach { week ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        week.forEach { date ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (date != null) {
                                    val isStart = sameDay(date, checkIn)
                                    val isEnd = sameDay(date, checkOut)
                                    val inRange = date.after(checkIn) && date.before(checkOut)
                                    val isPast = date.before(today)
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                if (inRange) Color(0xFFCCFBF1) else Color.Transparent
                                            )
                                            .clickable(enabled = !isPast) {
                                                if (selectingStart) {
                                                    checkIn = date
                                                    checkOut = addDays(date, 1)
                                                    selectingStart = false
                                                } else if (date.after(checkIn)) {
                                                    checkOut = date
                                                } else {
                                                    checkIn = date
                                                    checkOut = addDays(date, 1)
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .background(
                                                    if (isStart || isEnd) Brand.Primary else Color.Transparent,
                                                    CircleShape
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "${date.get(Calendar.DAY_OF_MONTH)}",
                                                fontSize = 14.sp,
                                                fontWeight = if (isStart || isEnd) FontWeight.Bold else FontWeight.Normal,
                                                color = when {
                                                    isStart || isEnd -> Color.White
                                                    isPast -> Brand.TextSecondary.copy(alpha = 0.35f)
                                                    else -> Brand.TextPrimary
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            PrimaryButton(
                text = "Apply Dates ($nights ${if (nights == 1) "Night" else "Nights"})",
                onClick = { onConfirm(calendarToIso(checkIn), calendarToIso(checkOut)) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
