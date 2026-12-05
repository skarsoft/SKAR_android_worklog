package com.skar.worklog.ui.common

import androidx.compose.runtime.staticCompositionLocalOf
import com.skar.worklog.settings.Formatters

val LocalFormatters = staticCompositionLocalOf<Formatters> { error("Formatters not provided") }
