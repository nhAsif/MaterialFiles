/*
 * Copyright (c) 2026 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.navigation

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

enum class DrawerSection {
    STORAGES,
    MEDIA_CATEGORIES,
    STANDARD_DIRECTORIES,
    BOOKMARKS
}

@Parcelize
data class DrawerConfig(
    val showStorages: Boolean = true,
    val showStorageVolumes: Boolean = true,
    val showMediaCategories: Boolean = true,
    val showStandardDirectories: Boolean = true,
    val showBookmarks: Boolean = true,
    val sectionOrder: List<DrawerSection> = listOf(
        DrawerSection.STORAGES,
        DrawerSection.MEDIA_CATEGORIES,
        DrawerSection.STANDARD_DIRECTORIES,
        DrawerSection.BOOKMARKS
    )
) : Parcelable
