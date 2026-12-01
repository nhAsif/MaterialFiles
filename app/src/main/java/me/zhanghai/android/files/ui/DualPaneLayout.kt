/*
 * Copyright (c) 2026 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.ui

import android.content.Context
import android.util.AttributeSet
import android.view.ViewGroup
import androidx.annotation.AttrRes
import androidx.annotation.StyleRes
import androidx.core.view.isGone

/**
 * Container for single- or dual-pane content that always measures visible children with
 * [MeasureSpec.EXACTLY], avoiding speculative [MeasureSpec.UNSPECIFIED] passes from weighted
 * [android.widget.LinearLayout] into [androidx.viewpager2.widget.ViewPager2].
 */
class DualPaneLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    @AttrRes defStyleAttr: Int = 0,
    @StyleRes defStyleRes: Int = 0
) : ViewGroup(context, attrs, defStyleAttr, defStyleRes) {
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val height = MeasureSpec.getSize(heightMeasureSpec)
        setMeasuredDimension(width, height)

        val visibleChildren = (0..<childCount)
            .map { getChildAt(it) }
            .filter { !it.isGone }
        if (visibleChildren.isEmpty()) {
            return
        }

        val heightSpec = MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY)
        var fixedWidth = 0
        var weightedCount = 0
        for (child in visibleChildren) {
            if (child.layoutParams.width > 0) {
                fixedWidth += child.layoutParams.width
            } else {
                weightedCount++
            }
        }
        val remainingWidth = (width - fixedWidth).coerceAtLeast(0)
        val baseWeightedWidth = if (weightedCount > 0) remainingWidth / weightedCount else 0
        val extraPixel = if (weightedCount > 0) remainingWidth % weightedCount else 0
        var weightedIndex = 0

        for (child in visibleChildren) {
            val lpWidth = child.layoutParams.width
            val childWidth = if (lpWidth > 0) {
                lpWidth
            } else {
                val extra = if (weightedIndex < extraPixel) 1 else 0
                weightedIndex++
                baseWeightedWidth + extra
            }
            child.measure(MeasureSpec.makeMeasureSpec(childWidth, MeasureSpec.EXACTLY), heightSpec)
        }
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val isRtl = layoutDirection == LAYOUT_DIRECTION_RTL
        val width = r - l
        val height = b - t
        var x = if (isRtl) width else 0
        for (index in 0..<childCount) {
            val child = getChildAt(index)
            if (child.isGone) {
                continue
            }
            val childWidth = child.measuredWidth
            if (isRtl) {
                val right = x
                val left = right - childWidth
                child.layout(left, 0, right, height)
                x = left
            } else {
                val left = x
                val right = left + childWidth
                child.layout(left, 0, right, height)
                x = right
            }
        }
    }

    override fun generateDefaultLayoutParams(): LayoutParams =
        LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
}
