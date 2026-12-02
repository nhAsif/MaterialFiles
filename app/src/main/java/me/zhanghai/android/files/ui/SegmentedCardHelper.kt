/*
 * Copyright (c) 2026 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.ui

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.RippleDrawable
import android.view.View
import android.widget.ImageView
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import com.google.android.material.shape.CornerFamily
import com.google.android.material.shape.MaterialShapeDrawable
import com.google.android.material.shape.ShapeAppearanceModel
import me.zhanghai.android.files.R
import me.zhanghai.android.files.file.MimeTypeIcon
import me.zhanghai.android.files.theme.custom.ActivePalette
import me.zhanghai.android.files.theme.custom.CustomThemeHelper
import me.zhanghai.android.files.util.dpToDimension
import me.zhanghai.android.files.util.getColorByAttr
import me.zhanghai.android.files.util.getColorStateListByAttr

/**
 * Material 3 Expressive (M3E) segmented card geometry and semantic tonal badge helper.
 */
object SegmentedCardHelper {
    enum class GroupPosition {
        SINGLE,
        TOP,
        MIDDLE,
        BOTTOM
    }

    private const val LARGE_RADIUS_DP = 16f
    private const val SMALL_RADIUS_DP = 16f
    private const val SELECTED_RADIUS_DP = 24f
    private const val BADGE_RADIUS_DP = 16f

    fun buildShapeAppearance(
        context: Context,
        position: GroupPosition,
        isSelected: Boolean
    ): ShapeAppearanceModel {
        val radius = context.dpToDimension(if (isSelected) SELECTED_RADIUS_DP else LARGE_RADIUS_DP)
        return ShapeAppearanceModel.builder()
            .setAllCorners(CornerFamily.ROUNDED, radius)
            .build()
    }

    fun updateListCardBackground(
        view: View,
        position: GroupPosition,
        isSelected: Boolean,
        palette: ActivePalette? = CustomThemeHelper.getActivePalette()
    ) {
        val context = view.context
        val shapeModel = buildShapeAppearance(context, position, isSelected)
        val fillColorInt = if (palette != null) {
            if (isSelected) palette.secondaryContainerColor else palette.surfaceContainerLowColor
        } else {
            context.getColorByAttr(
                if (isSelected) {
                    com.google.android.material.R.attr.colorSecondaryContainer
                } else {
                    com.google.android.material.R.attr.colorSurfaceContainerLow
                }
            )
        }
        val fillColor = ColorStateList.valueOf(fillColorInt)
        val background = (view.background as? MaterialShapeDrawable)?.apply {
            shapeAppearanceModel = shapeModel
            this.fillColor = fillColor
        } ?: MaterialShapeDrawable(shapeModel).apply {
            this.fillColor = fillColor
        }
        view.background = background

        val mask = MaterialShapeDrawable(shapeModel).apply {
            this.fillColor = ColorStateList.valueOf(Color.WHITE)
        }
        val rippleColor = if (palette != null) {
            ColorStateList.valueOf(palette.rippleColor)
        } else {
            context.getColorStateListByAttr(androidx.appcompat.R.attr.colorControlHighlight)
        }
        view.foreground = RippleDrawable(rippleColor, null, mask)
    }

    fun updateGridCardBackground(
        view: View,
        isSelected: Boolean,
        palette: ActivePalette? = CustomThemeHelper.getActivePalette()
    ) {
        updateListCardBackground(view, GroupPosition.SINGLE, isSelected, palette)
    }

    fun applyTonalBadge(
        badgeContainer: View,
        iconImage: ImageView,
        mimeTypeIcon: MimeTypeIcon,
        isSelected: Boolean,
        palette: ActivePalette? = CustomThemeHelper.getActivePalette(),
        applyIconTint: Boolean = true
    ) {
        val context = badgeContainer.context
        val (containerColor, iconColor) = if (palette != null) {
            when (mimeTypeIcon) {
                MimeTypeIcon.DIRECTORY -> if (isSelected) {
                    palette.primaryColor to palette.onPrimaryColor
                } else {
                    palette.surfaceContainerHighestColor to palette.onSurfaceVariantColor
                }
                MimeTypeIcon.ARCHIVE ->
                    palette.tertiaryContainerColor to palette.onTertiaryContainerColor
                MimeTypeIcon.IMAGE, MimeTypeIcon.VIDEO, MimeTypeIcon.AUDIO ->
                    palette.secondaryContainerColor to palette.onSecondaryContainerColor
                else ->
                    palette.surfaceContainerHighestColor to palette.onSurfaceVariantColor
            }
        } else {
            val (containerAttr, iconAttr) = when (mimeTypeIcon) {
                MimeTypeIcon.DIRECTORY -> if (isSelected) {
                    androidx.appcompat.R.attr.colorPrimary to
                        com.google.android.material.R.attr.colorOnPrimary
                } else {
                    com.google.android.material.R.attr.colorSurfaceContainerHighest to
                        com.google.android.material.R.attr.colorOnSurfaceVariant
                }
                MimeTypeIcon.ARCHIVE ->
                    com.google.android.material.R.attr.colorTertiaryContainer to
                        com.google.android.material.R.attr.colorOnTertiaryContainer
                MimeTypeIcon.IMAGE, MimeTypeIcon.VIDEO, MimeTypeIcon.AUDIO ->
                    com.google.android.material.R.attr.colorSecondaryContainer to
                        com.google.android.material.R.attr.colorOnSecondaryContainer
                else ->
                    com.google.android.material.R.attr.colorSurfaceContainerHighest to
                        com.google.android.material.R.attr.colorOnSurfaceVariant
            }
            context.getColorByAttr(containerAttr) to context.getColorByAttr(iconAttr)
        }

        val radius = context.dpToDimension(
            if (isSelected && mimeTypeIcon == MimeTypeIcon.DIRECTORY) 18f else BADGE_RADIUS_DP
        )
        val shapeModel = ShapeAppearanceModel.builder()
            .setAllCorners(CornerFamily.ROUNDED, radius)
            .build()
        val fillColor = ColorStateList.valueOf(containerColor)
        val badgeDrawable = (badgeContainer.background as? MaterialShapeDrawable)?.apply {
            shapeAppearanceModel = shapeModel
            this.fillColor = fillColor
        } ?: MaterialShapeDrawable(shapeModel).apply {
            this.fillColor = fillColor
        }
        badgeContainer.background = badgeDrawable
        if (applyIconTint) {
            iconImage.imageTintList = ColorStateList.valueOf(iconColor)
        }
    }

    fun createSelectionCheckBackground(
        context: Context,
        palette: ActivePalette? = CustomThemeHelper.getActivePalette()
    ): MaterialShapeDrawable {
        val radius = context.dpToDimension(12f)
        val shapeModel = ShapeAppearanceModel.builder()
            .setAllCorners(CornerFamily.ROUNDED, radius)
            .build()
        return MaterialShapeDrawable(shapeModel).apply {
            fillColor = ColorStateList.valueOf(
                palette?.primaryColor ?: context.getColorByAttr(androidx.appcompat.R.attr.colorPrimary)
            )
        }
    }

    fun updateSelectionCheckView(
        checkView: ImageView,
        palette: ActivePalette? = CustomThemeHelper.getActivePalette()
    ) {
        val context = checkView.context
        val fillColor = ColorStateList.valueOf(
            palette?.primaryColor ?: context.getColorByAttr(androidx.appcompat.R.attr.colorPrimary)
        )
        val background = (checkView.background as? MaterialShapeDrawable)?.apply {
            this.fillColor = fillColor
        } ?: createSelectionCheckBackground(context, palette)
        checkView.background = background
        checkView.imageTintList = ColorStateList.valueOf(
            palette?.onPrimaryColor
                ?: context.getColorByAttr(com.google.android.material.R.attr.colorOnPrimary)
        )
    }

    data class FolderBadgeSpec(
        @ColorRes val colorRes: Int,
        @DrawableRes val iconRes: Int
    )

    fun resolveFolderCategoryBadge(folderName: String): FolderBadgeSpec? =
        when (folderName.lowercase()) {
            "alarms", "music", "ringtones", "podcasts", "notifications" ->
                FolderBadgeSpec(R.color.m3e_cat_audio, R.drawable.audio_icon_white_24dp)
            "audiobooks" ->
                FolderBadgeSpec(R.color.m3e_cat_video, R.drawable.document_icon_white_24dp)
            "dcim", "pictures", "screenshots" ->
                FolderBadgeSpec(R.color.m3e_cat_video, R.drawable.image_icon_white_24dp)
            "documents" ->
                FolderBadgeSpec(R.color.m3e_cat_archive, R.drawable.document_icon_white_24dp)
            "download", "downloads" ->
                FolderBadgeSpec(R.color.m3e_cat_recent, R.drawable.m3e_apps_icon_24dp)
            "movies", "videos" ->
                FolderBadgeSpec(R.color.m3e_cat_archive, R.drawable.m3e_play_arrow_24dp)
            else -> null
        }

    fun applyFolderCategoryBadge(badgeView: ImageView, spec: FolderBadgeSpec) {
        val context = badgeView.context
        val circleShape = ShapeAppearanceModel.builder()
            .setAllCorners(CornerFamily.ROUNDED, context.dpToDimension(999f))
            .build()
        badgeView.background = MaterialShapeDrawable(circleShape).apply {
            fillColor = ColorStateList.valueOf(ContextCompat.getColor(context, spec.colorRes))
        }
        val pad = (4 * context.resources.displayMetrics.density).toInt()
        badgeView.setPadding(pad, pad, pad, pad)
        badgeView.setImageResource(spec.iconRes)
        badgeView.imageTintList = ColorStateList.valueOf(
            ContextCompat.getColor(context, R.color.m3e_on_cat)
        )
    }
}
