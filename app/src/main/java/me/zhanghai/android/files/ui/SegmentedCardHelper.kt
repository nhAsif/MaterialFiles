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
        isSelected: Boolean
    ) {
        val context = view.context
        val shapeModel = buildShapeAppearance(context, position, isSelected)
        val fillColor = ColorStateList.valueOf(
            context.getColorByAttr(
                if (isSelected) {
                    com.google.android.material.R.attr.colorSecondaryContainer
                } else {
                    com.google.android.material.R.attr.colorSurfaceContainerLow
                }
            )
        )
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
        val rippleColor = context.getColorStateListByAttr(
            androidx.appcompat.R.attr.colorControlHighlight
        )
        view.foreground = RippleDrawable(rippleColor, null, mask)
    }

    fun updateGridCardBackground(
        view: View,
        isSelected: Boolean
    ) {
        updateListCardBackground(view, GroupPosition.SINGLE, isSelected)
    }

    fun applyTonalBadge(
        badgeContainer: View,
        iconImage: ImageView,
        mimeTypeIcon: MimeTypeIcon,
        isSelected: Boolean
    ) {
        val context = badgeContainer.context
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

        val radius = context.dpToDimension(
            if (isSelected && mimeTypeIcon == MimeTypeIcon.DIRECTORY) 18f else BADGE_RADIUS_DP
        )
        val shapeModel = ShapeAppearanceModel.builder()
            .setAllCorners(CornerFamily.ROUNDED, radius)
            .build()
        val fillColor = ColorStateList.valueOf(context.getColorByAttr(containerAttr))
        val badgeDrawable = (badgeContainer.background as? MaterialShapeDrawable)?.apply {
            shapeAppearanceModel = shapeModel
            this.fillColor = fillColor
        } ?: MaterialShapeDrawable(shapeModel).apply {
            this.fillColor = fillColor
        }
        badgeContainer.background = badgeDrawable
        iconImage.imageTintList = ColorStateList.valueOf(context.getColorByAttr(iconAttr))
    }

    fun createSelectionCheckBackground(context: Context): MaterialShapeDrawable {
        val radius = context.dpToDimension(12f)
        val shapeModel = ShapeAppearanceModel.builder()
            .setAllCorners(CornerFamily.ROUNDED, radius)
            .build()
        return MaterialShapeDrawable(shapeModel).apply {
            fillColor = ColorStateList.valueOf(
                context.getColorByAttr(androidx.appcompat.R.attr.colorPrimary)
            )
        }
    }
}
