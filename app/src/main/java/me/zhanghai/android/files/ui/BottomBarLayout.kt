/*
 * Copyright (c) 2019 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.ui

import android.content.Context
import android.content.res.ColorStateList
import android.util.AttributeSet
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.FrameLayout
import androidx.annotation.AttrRes
import androidx.annotation.StyleRes
import androidx.core.view.updateLayoutParams
import com.google.android.material.shape.CornerFamily
import com.google.android.material.shape.MaterialShapeDrawable
import com.google.android.material.shape.MaterialShapeUtils
import com.google.android.material.shape.ShapeAppearanceModel
import me.zhanghai.android.files.util.dpToDimension
import me.zhanghai.android.files.util.dpToDimensionPixelSize
import me.zhanghai.android.files.util.getColorByAttr

class BottomBarLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    @AttrRes defStyleAttr: Int = 0,
    @StyleRes defStyleRes: Int = 0
) : FrameLayout(context, attrs, defStyleAttr, defStyleRes) {
    private val floatingMarginHorizontal = context.dpToDimensionPixelSize(16)
    private val floatingMarginBottom = context.dpToDimensionPixelSize(16)

    init {
        val shapeModel = ShapeAppearanceModel.builder()
            .setAllCorners(CornerFamily.ROUNDED, context.dpToDimension(28f))
            .build()
        this.background = MaterialShapeDrawable(shapeModel).apply {
            fillColor = ColorStateList.valueOf(
                context.getColorByAttr(
                    com.google.android.material.R.attr.colorSurfaceContainerHighest
                )
            )
            initializeElevationOverlay(context)
            elevation = context.dpToDimension(6f)
        }
        elevation = context.dpToDimension(6f)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()

        updateLayoutParams<ViewGroup.MarginLayoutParams> {
            marginStart = floatingMarginHorizontal
            marginEnd = floatingMarginHorizontal
            bottomMargin = floatingMarginBottom
        }
        MaterialShapeUtils.setParentAbsoluteElevation(this)
    }

    override fun onApplyWindowInsets(insets: WindowInsets): WindowInsets {
        @Suppress("DEPRECATION")
        val bottomInset = insets.systemWindowInsetBottom
        updateLayoutParams<ViewGroup.MarginLayoutParams> {
            bottomMargin = floatingMarginBottom + bottomInset
        }
        return insets
    }

    override fun setElevation(elevation: Float) {
        super.setElevation(elevation)

        MaterialShapeUtils.setElevation(this, elevation)
    }
}
