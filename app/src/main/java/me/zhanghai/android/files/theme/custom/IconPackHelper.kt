/*
 * Copyright (c) 2026 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.theme.custom

import android.content.Context
import android.content.res.ColorStateList
import android.util.TypedValue
import android.widget.ImageView
import androidx.annotation.StringRes
import coil.dispose
import coil.load
import me.zhanghai.android.files.R
import me.zhanghai.android.files.file.MimeTypeIcon
import me.zhanghai.android.files.settings.Settings
import me.zhanghai.android.files.util.valueCompat
import java.io.File

enum class IconPackStyle(@StringRes val titleRes: Int) {
    DEFAULT(R.string.icon_pack_default),
    COLORFUL(R.string.icon_pack_colorful),
    OUTLINED_MINIMAL(R.string.icon_pack_minimal),
    PASTEL(R.string.icon_pack_pastel),
    CUSTOM_FOLDER(R.string.icon_pack_custom_folder)
}

object IconPackHelper {
    private val CUSTOM_EXTENSIONS = listOf("png", "webp", "jpg", "jpeg", "svg")

    fun applyFileIcon(
        iconImage: ImageView,
        mimeTypeIcon: MimeTypeIcon,
        defaultTint: ColorStateList? = null,
        palette: ActivePalette? = CustomThemeHelper.getActivePalette(),
        style: IconPackStyle = Settings.ICON_PACK_STYLE.valueCompat
    ) {
        iconImage.dispose()
        if (style == IconPackStyle.CUSTOM_FOLDER) {
            val customFolderPath = Settings.CUSTOM_ICON_PACK_PATH.valueCompat
            if (customFolderPath.isNotEmpty()) {
                val customFile = findCustomIconFile(customFolderPath, mimeTypeIcon)
                if (customFile != null) {
                    iconImage.imageTintList = null
                    iconImage.load(customFile) {
                        error(mimeTypeIcon.resourceId)
                    }
                    return
                }
            }
        }
        iconImage.setImageResource(mimeTypeIcon.resourceId)
        val tintColor = getTintForStyle(iconImage.context, mimeTypeIcon, style, palette)
        iconImage.imageTintList = if (tintColor != null) {
            ColorStateList.valueOf(tintColor)
        } else {
            defaultTint
        }
    }

    fun applyDirectoryThumbnail(
        thumbnailImage: ImageView,
        palette: ActivePalette? = CustomThemeHelper.getActivePalette(),
        style: IconPackStyle = Settings.ICON_PACK_STYLE.valueCompat
    ) {
        thumbnailImage.dispose()
        if (style == IconPackStyle.CUSTOM_FOLDER) {
            val customFolderPath = Settings.CUSTOM_ICON_PACK_PATH.valueCompat
            if (customFolderPath.isNotEmpty()) {
                val customFile = findCustomIconFile(customFolderPath, MimeTypeIcon.DIRECTORY)
                if (customFile != null) {
                    thumbnailImage.imageTintList = null
                    thumbnailImage.load(customFile) {
                        error(R.drawable.file_directory_thumbnail)
                    }
                    return
                }
            }
        }
        thumbnailImage.setImageResource(R.drawable.file_directory_thumbnail)
        val tintColor = getDirectoryTint(thumbnailImage.context, palette, style)
        thumbnailImage.imageTintList = ColorStateList.valueOf(tintColor)
    }

    fun getDirectoryTint(
        context: Context,
        palette: ActivePalette? = CustomThemeHelper.getActivePalette(),
        style: IconPackStyle = Settings.ICON_PACK_STYLE.valueCompat
    ): Int = when (style) {
        IconPackStyle.COLORFUL -> getColorfulTint(MimeTypeIcon.DIRECTORY)
        IconPackStyle.PASTEL -> getPastelTint(MimeTypeIcon.DIRECTORY)
        IconPackStyle.OUTLINED_MINIMAL -> getMinimalTint(context, palette)
        IconPackStyle.DEFAULT, IconPackStyle.CUSTOM_FOLDER ->
            palette?.folderColor ?: resolvePrimaryColor(context)
    }

    fun getTintForStyle(
        context: Context,
        mimeTypeIcon: MimeTypeIcon,
        style: IconPackStyle,
        palette: ActivePalette?
    ): Int? = when (style) {
        IconPackStyle.DEFAULT ->
            if (mimeTypeIcon == MimeTypeIcon.DIRECTORY) palette?.folderColor else null
        IconPackStyle.COLORFUL -> getColorfulTint(mimeTypeIcon)
        IconPackStyle.OUTLINED_MINIMAL -> getMinimalTint(context, palette)
        IconPackStyle.PASTEL -> getPastelTint(mimeTypeIcon)
        IconPackStyle.CUSTOM_FOLDER ->
            if (mimeTypeIcon == MimeTypeIcon.DIRECTORY) palette?.folderColor else null
    }

    private fun findCustomIconFile(folderPath: String, mimeTypeIcon: MimeTypeIcon): File? {
        val folder = File(folderPath)
        if (!folder.isDirectory) {
            return null
        }
        val baseName = mimeTypeIcon.name.lowercase()
        for (ext in CUSTOM_EXTENSIONS) {
            val candidate = File(folder, "$baseName.$ext")
            if (candidate.isFile) {
                return candidate
            }
        }
        if (mimeTypeIcon != MimeTypeIcon.GENERIC) {
            for (ext in CUSTOM_EXTENSIONS) {
                val fallback = File(folder, "generic.$ext")
                if (fallback.isFile) {
                    return fallback
                }
            }
        }
        return null
    }

    private fun getColorfulTint(icon: MimeTypeIcon): Int = when (icon) {
        MimeTypeIcon.DIRECTORY -> 0xFFFFB300.toInt()
        MimeTypeIcon.IMAGE -> 0xFF2196F3.toInt()
        MimeTypeIcon.VIDEO -> 0xFFE53935.toInt()
        MimeTypeIcon.AUDIO -> 0xFF9C27B0.toInt()
        MimeTypeIcon.APK -> 0xFF43A047.toInt()
        MimeTypeIcon.ARCHIVE -> 0xFFFB8C00.toInt()
        MimeTypeIcon.CODE -> 0xFF00897B.toInt()
        MimeTypeIcon.PDF -> 0xFFD32F2F.toInt()
        MimeTypeIcon.DOCUMENT, MimeTypeIcon.WORD, MimeTypeIcon.TEXT -> 0xFF3F51B5.toInt()
        MimeTypeIcon.SPREADSHEET, MimeTypeIcon.EXCEL -> 0xFF2E7D32.toInt()
        MimeTypeIcon.PRESENTATION, MimeTypeIcon.POWERPOINT -> 0xFFE65100.toInt()
        MimeTypeIcon.EBOOK -> 0xFF6D4C41.toInt()
        MimeTypeIcon.FONT -> 0xFF546E7A.toInt()
        MimeTypeIcon.CERTIFICATE -> 0xFF00ACC1.toInt()
        MimeTypeIcon.CALENDAR, MimeTypeIcon.CONTACT, MimeTypeIcon.EMAIL -> 0xFF039BE5.toInt()
        MimeTypeIcon.GENERIC -> 0xFF78909C.toInt()
    }

    private fun getPastelTint(icon: MimeTypeIcon): Int = when (icon) {
        MimeTypeIcon.DIRECTORY -> 0xFFF9E2AF.toInt()
        MimeTypeIcon.IMAGE -> 0xFF89B4FA.toInt()
        MimeTypeIcon.VIDEO -> 0xFFF38BA8.toInt()
        MimeTypeIcon.AUDIO -> 0xFFCBA6F7.toInt()
        MimeTypeIcon.APK -> 0xFFA6E3A1.toInt()
        MimeTypeIcon.ARCHIVE -> 0xFFFAB387.toInt()
        MimeTypeIcon.CODE -> 0xFF94E2D5.toInt()
        MimeTypeIcon.PDF -> 0xFFEBA0AC.toInt()
        MimeTypeIcon.DOCUMENT, MimeTypeIcon.WORD, MimeTypeIcon.TEXT -> 0xFFB4BEFE.toInt()
        MimeTypeIcon.SPREADSHEET, MimeTypeIcon.EXCEL -> 0xFFA6E3A1.toInt()
        MimeTypeIcon.PRESENTATION, MimeTypeIcon.POWERPOINT -> 0xFFFAB387.toInt()
        else -> 0xFFBAC2DE.toInt()
    }

    private fun getMinimalTint(context: Context, palette: ActivePalette?): Int {
        if (palette != null) {
            return palette.onSurfaceVariantColor
        }
        val typedValue = TypedValue()
        context.theme.resolveAttribute(
            com.google.android.material.R.attr.colorOnSurfaceVariant, typedValue, true
        )
        return typedValue.data
    }

    private fun resolvePrimaryColor(context: Context): Int {
        val typedValue = TypedValue()
        context.theme.resolveAttribute(androidx.appcompat.R.attr.colorPrimary, typedValue, true)
        return typedValue.data
    }
}
