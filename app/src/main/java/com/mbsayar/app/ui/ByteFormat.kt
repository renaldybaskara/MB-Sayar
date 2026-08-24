package com.mbsayar.app.ui

import android.content.Context
import android.text.format.Formatter

fun formatBytes(context: Context, bytes: Long): String =
    Formatter.formatShortFileSize(context, bytes)
