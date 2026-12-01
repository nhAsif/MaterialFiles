/*
 * Copyright (c) 2026 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import me.zhanghai.android.files.R

enum class MediaCategory(
    val id: Long,
    @StringRes val titleRes: Int,
    @DrawableRes val iconRes: Int
) {
    IMAGES(10001L, R.string.navigation_media_images, R.drawable.image_icon_white_24dp),
    VIDEOS(10002L, R.string.navigation_media_videos, R.drawable.video_icon_white_24dp),
    AUDIO(10003L, R.string.navigation_media_audio, R.drawable.audio_icon_white_24dp),
    DOCUMENTS(10004L, R.string.navigation_media_documents, R.drawable.document_icon_white_24dp),
    APKS(10005L, R.string.navigation_media_apks, R.drawable.file_apk_icon)
}
