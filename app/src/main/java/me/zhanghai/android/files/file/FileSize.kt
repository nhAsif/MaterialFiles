/*
 * Copyright (c) 2020 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.file

import android.content.Context
import android.text.format.Formatter
import me.zhanghai.android.files.R
import me.zhanghai.android.files.util.getQuantityString

@JvmInline
value class FileSize(val value: Long) {

    /* @see android.text.format.Formatter#formatBytes(Resources, long, int) */
    val isHumanReadableInBytes: Boolean
        get() = value <= 900

    fun formatInBytes(context: Context): String =
        context.getQuantityString(R.plurals.size_in_bytes_format, value.toInt(), value)

    fun formatHumanReadable(context: Context): String =
        Formatter.formatFileSize(context, value)

    fun formatIec(): String {
        val bytes = value.coerceAtLeast(0L)
        if (bytes < 1024L) {
            return "$bytes B"
        }
        val units = arrayOf("KiB", "MiB", "GiB", "TiB")
        var current = bytes.toDouble()
        var unitIndex = -1
        while (current >= 1024.0 && unitIndex < units.lastIndex) {
            current /= 1024.0
            unitIndex++
        }
        val formatted = when {
            current >= 100.0 -> String.format(java.util.Locale.US, "%.1f", current)
            current >= 10.0 -> String.format(java.util.Locale.US, "%.2f", current)
            else -> String.format(java.util.Locale.US, "%.2f", current)
        }
        return "$formatted ${units[unitIndex]}"
    }
}

fun Long.asFileSize(): FileSize = FileSize(this)
