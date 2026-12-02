/*
 * Copyright (c) 2026 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.filelist

import android.os.Parcelable
import java8.nio.file.Path
import kotlinx.parcelize.Parcelize
import kotlinx.parcelize.WriteWith
import me.zhanghai.android.files.util.ParcelableParceler
import java.util.UUID
import java.util.concurrent.atomic.AtomicLong

private val tabIdGenerator = AtomicLong(System.currentTimeMillis())

@Parcelize
data class TabInfo(
    val id: Long = tabIdGenerator.incrementAndGet(),
    var path: @WriteWith<ParcelableParceler> Path,
    var title: String? = null,
    var isHome: Boolean = false
) : Parcelable

@Parcelize
data class TabLayoutPreset(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val tabs: List<TabInfo>
) : Parcelable
