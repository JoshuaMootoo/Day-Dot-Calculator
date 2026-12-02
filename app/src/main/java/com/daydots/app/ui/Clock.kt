package com.daydots.app.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.TimeZone

/** The phone's current local date and time, using its own clock and time zone. */
fun phoneNow(): ZonedDateTime {
    TimeZone.setDefault(null) // pick up a time zone change straight away
    return ZonedDateTime.now(ZoneId.systemDefault())
}

/**
 * One shared "now" for the whole screen. Updates every minute, when the date,
 * clock or time zone changes, and whenever the app is resumed.
 */
@Composable
fun rememberPhoneNow(): ZonedDateTime {
    val context = LocalContext.current
    var now by remember { mutableStateOf(phoneNow()) }

    LifecycleResumeEffect(context) {
        now = phoneNow()
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, i: Intent?) { now = phoneNow() }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_LOCALE_CHANGED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        onPauseOrDispose { context.unregisterReceiver(receiver) }
    }
    return now
}
