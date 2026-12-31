package com.aitranslatorpro.utilis

import android.content.Context
import android.text.format.DateFormat
import android.text.format.DateUtils
import com.aitranslatorpro.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** "Today, 10:42 AM", "Yesterday" or "May 24". */
fun formatNoteTime(context: Context, millis: Long): String {
    val timeFormat = DateFormat.getTimeFormat(context)
    return when {
        DateUtils.isToday(millis) ->
            context.getString(R.string.time_today_format, timeFormat.format(Date(millis)))
        DateUtils.isToday(millis + DateUtils.DAY_IN_MILLIS) -> context.getString(R.string.time_yesterday)
        else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(millis))
    }
}

/** "Just now", "5 minutes ago", "Yesterday"... */
fun formatSavedTime(context: Context, millis: Long): String {
    val now = System.currentTimeMillis()
    if (now - millis < DateUtils.MINUTE_IN_MILLIS) return context.getString(R.string.saved_time_just_now)
    return DateUtils.getRelativeTimeSpanString(
        millis, now, DateUtils.MINUTE_IN_MILLIS, DateUtils.FORMAT_ABBREV_RELATIVE
    ).toString()
}
