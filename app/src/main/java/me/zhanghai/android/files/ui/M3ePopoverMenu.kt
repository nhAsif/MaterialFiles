/*
 * Copyright (c) 2026 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.ui

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.RippleDrawable
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.PopupWindow
import androidx.annotation.DrawableRes
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import com.google.android.material.shape.CornerFamily
import com.google.android.material.shape.MaterialShapeDrawable
import com.google.android.material.shape.ShapeAppearanceModel
import me.zhanghai.android.files.databinding.M3ePopoverMenuBinding
import me.zhanghai.android.files.databinding.M3ePopoverMenuItemBinding
import me.zhanghai.android.files.theme.custom.ActivePalette
import me.zhanghai.android.files.theme.custom.CustomThemeHelper
import me.zhanghai.android.files.util.dpToDimension
import me.zhanghai.android.files.util.dpToDimensionPixelSize
import me.zhanghai.android.files.util.getColorByAttr
import me.zhanghai.android.files.util.getColorStateListByAttr

object M3ePopoverMenu {
    sealed class Entry {
        data class Item(
            val title: CharSequence,
            @DrawableRes val iconRes: Int? = null,
            val isChecked: Boolean = false,
            val isAccentAction: Boolean = false,
            val isDestructive: Boolean = false,
            val onClick: () -> Unit
        ) : Entry()

        data object Divider : Entry()
    }

    fun showAbove(
        anchor: View,
        entries: List<Entry>,
        widthDp: Int = 240,
        alignEnd: Boolean = false,
        onDismiss: (() -> Unit)? = null
    ): PopupWindow = showInternal(
        anchor = anchor,
        entries = entries,
        widthDp = widthDp,
        above = true,
        alignEnd = alignEnd,
        onDismiss = onDismiss
    )

    fun showBelow(
        anchor: View,
        entries: List<Entry>,
        widthDp: Int = 224,
        alignEnd: Boolean = true,
        onDismiss: (() -> Unit)? = null
    ): PopupWindow = showInternal(
        anchor = anchor,
        entries = entries,
        widthDp = widthDp,
        above = false,
        alignEnd = alignEnd,
        onDismiss = onDismiss
    )

    private fun showInternal(
        anchor: View,
        entries: List<Entry>,
        widthDp: Int,
        above: Boolean,
        alignEnd: Boolean,
        onDismiss: (() -> Unit)?
    ): PopupWindow {
        val context = anchor.context
        val palette = CustomThemeHelper.getActivePalette()
        val inflater = LayoutInflater.from(context)
        val menuBinding = M3ePopoverMenuBinding.inflate(inflater)

        val widthPx = context.dpToDimensionPixelSize(widthDp)
        menuBinding.menuScrollView.updateLayoutParams<ViewGroup.LayoutParams> {
            width = widthPx
        }

        val cardBg = palette?.surfaceContainerHighColor ?: context.getColorByAttr(
            com.google.android.material.R.attr.colorSurfaceContainerHigh
        )
        val cardShape = ShapeAppearanceModel.builder()
            .setAllCorners(CornerFamily.ROUNDED, context.dpToDimension(24f))
            .build()
        menuBinding.menuScrollView.background = MaterialShapeDrawable(cardShape).apply {
            fillColor = ColorStateList.valueOf(cardBg)
        }
        menuBinding.menuScrollView.elevation = context.dpToDimension(12f)
        menuBinding.menuScrollView.clipToOutline = true

        lateinit var popup: PopupWindow
        for (entry in entries) {
            when (entry) {
                Entry.Divider -> {
                    val divider = View(context).apply {
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            context.dpToDimensionPixelSize(1)
                        ).apply {
                            val marginV = context.dpToDimensionPixelSize(4)
                            setMargins(0, marginV, 0, marginV)
                        }
                        setBackgroundColor(
                            palette?.outlineColor ?: context.getColorByAttr(
                                com.google.android.material.R.attr.colorOutlineVariant
                            )
                        )
                    }
                    menuBinding.menuContainer.addView(divider)
                }
                is Entry.Item -> {
                    val itemBinding = M3ePopoverMenuItemBinding.inflate(
                        inflater, menuBinding.menuContainer, false
                    )
                    bindItem(itemBinding, entry, palette, context) {
                        popup.dismiss()
                        entry.onClick()
                    }
                    menuBinding.menuContainer.addView(itemBinding.root)
                }
            }
        }

        popup = PopupWindow(
            menuBinding.root,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            true
        ).apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            isOutsideTouchable = true
            elevation = context.dpToDimension(12f)
            if (onDismiss != null) {
                setOnDismissListener { onDismiss() }
            }
        }

        menuBinding.root.measure(
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        val popupW = menuBinding.root.measuredWidth
        val popupH = menuBinding.root.measuredHeight

        val anchorLoc = IntArray(2)
        anchor.getLocationInWindow(anchorLoc)
        val screenW = context.resources.displayMetrics.widthPixels
        val marginPx = context.dpToDimensionPixelSize(12)

        val x = if (alignEnd) {
            (anchorLoc[0] + anchor.width - popupW).coerceIn(marginPx, screenW - popupW - marginPx)
        } else {
            anchorLoc[0].coerceIn(marginPx, screenW - popupW - marginPx)
        }
        val gapPx = context.dpToDimensionPixelSize(8)
        val y = if (above) {
            (anchorLoc[1] - popupH - gapPx).coerceAtLeast(marginPx)
        } else {
            anchorLoc[1] + anchor.height + gapPx
        }

        menuBinding.root.alpha = 0f
        menuBinding.root.scaleX = 0.94f
        menuBinding.root.scaleY = 0.94f
        popup.showAtLocation(anchor, Gravity.NO_GRAVITY, x, y)
        menuBinding.root.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(180L)
            .start()
        return popup
    }

    private fun bindItem(
        binding: M3ePopoverMenuItemBinding,
        item: Entry.Item,
        palette: ActivePalette?,
        context: Context,
        onClick: () -> Unit
    ) {
        val radius = context.dpToDimension(if (item.isChecked) 999f else 14f)
        val shape = ShapeAppearanceModel.builder()
            .setAllCorners(CornerFamily.ROUNDED, radius)
            .build()
        val fillColor = when {
            item.isChecked -> palette?.secondaryContainerColor ?: context.getColorByAttr(
                com.google.android.material.R.attr.colorSecondaryContainer
            )
            else -> Color.TRANSPARENT
        }
        binding.itemRoot.background = MaterialShapeDrawable(shape).apply {
            this.fillColor = ColorStateList.valueOf(fillColor)
        }
        val mask = MaterialShapeDrawable(shape).apply {
            this.fillColor = ColorStateList.valueOf(Color.WHITE)
        }
        val rippleColor = if (palette != null) {
            ColorStateList.valueOf(palette.rippleColor)
        } else {
            context.getColorStateListByAttr(androidx.appcompat.R.attr.colorControlHighlight)
        }
        binding.itemRoot.foreground = RippleDrawable(rippleColor, null, mask)

        val textColor = when {
            item.isChecked -> palette?.onSecondaryContainerColor ?: context.getColorByAttr(
                com.google.android.material.R.attr.colorOnSecondaryContainer
            )
            item.isAccentAction -> palette?.primaryColor ?: context.getColorByAttr(
                androidx.appcompat.R.attr.colorPrimary
            )
            item.isDestructive -> context.getColorByAttr(
                androidx.appcompat.R.attr.colorError
            )
            else -> palette?.onSurfaceColor ?: context.getColorByAttr(
                com.google.android.material.R.attr.colorOnSurface
            )
        }
        val iconColor = when {
            item.isChecked -> textColor
            item.isDestructive -> textColor
            else -> palette?.onSurfaceVariantColor ?: context.getColorByAttr(
                com.google.android.material.R.attr.colorOnSurfaceVariant
            )
        }

        binding.titleText.text = item.title
        binding.titleText.setTextColor(textColor)
        binding.titleText.typeface = if (item.isChecked || item.isAccentAction) {
            Typeface.DEFAULT_BOLD
        } else {
            Typeface.DEFAULT
        }
        if (item.isAccentAction && item.iconRes == null) {
            binding.titleText.gravity = Gravity.CENTER
        } else {
            binding.titleText.gravity = Gravity.START or Gravity.CENTER_VERTICAL
        }

        if (item.iconRes != null) {
            binding.iconImage.isVisible = true
            binding.iconImage.setImageResource(item.iconRes)
            binding.iconImage.imageTintList = ColorStateList.valueOf(iconColor)
        } else {
            binding.iconImage.isVisible = false
        }

        binding.checkImage.isVisible = item.isChecked
        if (item.isChecked) {
            binding.checkImage.imageTintList = ColorStateList.valueOf(textColor)
        }

        binding.itemRoot.setOnClickListener { onClick() }
    }
}
