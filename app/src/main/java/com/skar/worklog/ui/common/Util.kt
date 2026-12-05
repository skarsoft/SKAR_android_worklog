package com.skar.worklog.ui.common

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.skar.worklog.R
import com.skar.worklog.data.LocationFix
import java.util.Locale

fun LocationFix.describe(): String = buildString {
    append(String.format(Locale.US, "%.5f, %.5f", latitude, longitude))
    accuracy?.let { append(String.format(Locale.US, "  ±%.0f m", it)) }
}

fun openMap(context: Context, latitude: Double, longitude: Double) {
    val coords = String.format(Locale.US, "%.6f,%.6f", latitude, longitude)
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:$coords?q=$coords"))
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, R.string.no_map_app, Toast.LENGTH_SHORT).show()
    }
}
