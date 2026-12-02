/*
 * Copyright (c) 2026 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.navigation

import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import me.zhanghai.android.files.R

enum class MediaCategory(
    val id: Long,
    @StringRes val titleRes: Int,
    @DrawableRes val iconRes: Int,
    @ColorRes val colorRes: Int,
    val contentUriPath: String
) {
    IMAGES(
        10001L,
        R.string.navigation_media_images,
        R.drawable.image_icon_white_24dp,
        R.color.m3e_cat_image,
        "content://mix/image"
    ),
    VIDEOS(
        10002L,
        R.string.navigation_media_videos,
        R.drawable.m3e_play_arrow_24dp,
        R.color.m3e_cat_video,
        "content://mix/video"
    ),
    AUDIO(
        10003L,
        R.string.navigation_media_audio,
        R.drawable.audio_icon_white_24dp,
        R.color.m3e_cat_audio,
        "content://mix/audio"
    ),
    DOCUMENTS(
        10004L,
        R.string.navigation_media_documents,
        R.drawable.document_icon_white_24dp,
        R.color.m3e_cat_document,
        "content://mix/document"
    ),
    APKS(
        10005L,
        R.string.navigation_media_apks,
        R.drawable.m3e_apps_icon_24dp,
        R.color.m3e_cat_app,
        "content://mix/apk"
    ),
    RECENT(
        10006L,
        R.string.navigation_media_recent,
        R.drawable.m3e_schedule_icon_24dp,
        R.color.m3e_cat_recent,
        "content://mix/recent"
    )
}
