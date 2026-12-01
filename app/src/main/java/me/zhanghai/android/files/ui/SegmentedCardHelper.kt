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
import com.google.android.material.shape.CornerFamily
import com.google.android.material.shape.MaterialShapeDrawable
import com.google.android.material.shape.ShapeAppearanceModel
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

    private const val LARGE_RADIUS_DP = 20f
    private const val SMALL_RADIUS_DP = 6f
    private const val SELECTED_RADIUS_DP = 24f
    private const val BADGE_RADIUS_DP = 14f

    fun buildShapeAppearance(
        context: Context,
        position: GroupPosition,
        isSelected: Boolean
    ): ShapeAppearanceModel {
        if (isSelected) {
            val radius = context.dpToDimension(SELECTED_RADIUS_DP)
            return ShapeAppearanceModel.builder()
                .setAllCorners(CornerFamily.ROUNDED, radius)
                .build()
        }
        val large = context.dpToDimension(LARGE_RADIUS_DP)
        val small = context.dpToDimension(SMALL_RADIUS_DP)
        val (topRadius, bottomRadius) = when (position) {
            GroupPosition.SINGLE -> large to large
            GroupPosition.TOP -> large to small
            GroupPosition.MIDDLE -> small to small
            GroupPosition.BOTTOM -> small to large
        }
        return ShapeAppearanceModel.builder()
            .setTopLeftCorner(CornerFamily.ROUNDED, topRadius)
            .setTopRightCorner(CornerFamily.ROUNDED, topRadius)
            .setBottomLeftCorner(CornerFamily.ROUNDED, bottomRadius)
            .setBottomRightCorner(CornerFamily.ROUNDED, bottomRadius)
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
                    palette.primaryContainerColor to palette.folderBadgeIconColor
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
                    com.google.android.material.R.attr.colorPrimaryContainer to
                        com.google.android.material.R.attr.colorOnPrimaryContainer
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
}
