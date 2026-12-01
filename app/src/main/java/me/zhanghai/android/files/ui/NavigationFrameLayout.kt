/*
 * Copyright (c) 2019 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.ui

import android.content.Context
import android.content.res.ColorStateList
import android.util.AttributeSet
import android.view.WindowInsets
import android.widget.FrameLayout
import androidx.annotation.AttrRes
import androidx.annotation.StyleRes
import com.google.android.material.shape.CornerFamily
import com.google.android.material.shape.MaterialShapeDrawable
import com.google.android.material.shape.MaterialShapeUtils
import com.google.android.material.shape.ShapeAppearanceModel
import me.zhanghai.android.files.theme.custom.ActivePalette
import me.zhanghai.android.files.theme.custom.CustomThemeHelper
import me.zhanghai.android.files.util.dpToDimension
import me.zhanghai.android.files.util.getColorByAttr

class NavigationFrameLayout : FrameLayout {
    constructor(context: Context) : super(context)

    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs)

    constructor(context: Context, attrs: AttributeSet?, @AttrRes defStyleAttr: Int) : super(
        context, attrs, defStyleAttr
    )

    constructor(
        context: Context,
        attrs: AttributeSet?,
        @AttrRes defStyleAttr: Int,
        @StyleRes defStyleRes: Int
    ) : super(context, attrs, defStyleAttr, defStyleRes)

    init {
        val endRadius = context.dpToDimension(28f)
        val shapeModel = ShapeAppearanceModel.builder()
            .setTopRightCorner(CornerFamily.ROUNDED, endRadius)
            .setBottomRightCorner(CornerFamily.ROUNDED, endRadius)
            .build()
        this.background = MaterialShapeDrawable(shapeModel).apply {
            fillColor = ColorStateList.valueOf(
                context.getColorByAttr(
                    com.google.android.material.R.attr.colorSurfaceContainerLow
                )
            )
            initializeElevationOverlay(context)
            elevation = this@NavigationFrameLayout.elevation
        }
        clipToOutline = true
        applyPalette(CustomThemeHelper.getActivePalette())
    }

    fun applyPalette(palette: ActivePalette?) {
        val fillColorInt = palette?.surfaceContainerLowColor ?: context.getColorByAttr(
            com.google.android.material.R.attr.colorSurfaceContainerLow
        )
        (background as? MaterialShapeDrawable)?.fillColor = ColorStateList.valueOf(fillColorInt)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()

        MaterialShapeUtils.setParentAbsoluteElevation(this)
    }

    override fun setElevation(elevation: Float) {
        super.setElevation(elevation)

        MaterialShapeUtils.setElevation(this, elevation)
    }

    override fun onApplyWindowInsets(insets: WindowInsets): WindowInsets = insets
}
