/*
 * Copyright (c) 2026 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.filelist

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.RippleDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.annotation.ColorInt
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.ViewModel
import com.google.android.material.shape.CornerFamily
import com.google.android.material.shape.MaterialShapeDrawable
import com.google.android.material.shape.ShapeAppearanceModel
import java8.nio.file.Path
import me.zhanghai.android.files.R
import me.zhanghai.android.files.databinding.HomeFragmentBinding
import me.zhanghai.android.files.databinding.HomeStorageCardBinding
import me.zhanghai.android.files.databinding.HomeTileItemBinding
import me.zhanghai.android.files.file.asFileSize
import me.zhanghai.android.files.navigation.MediaCategory
import me.zhanghai.android.files.settings.Settings
import me.zhanghai.android.files.theme.custom.ActivePalette
import me.zhanghai.android.files.theme.custom.CustomThemeHelper
import me.zhanghai.android.files.util.dpToDimension
import me.zhanghai.android.files.util.dpToDimensionPixelSize
import me.zhanghai.android.files.util.getColorByAttr
import me.zhanghai.android.files.util.getColorStateListByAttr

class HomeFragment : Fragment() {
    private lateinit var binding: HomeFragmentBinding
    private val viewModel by viewModels<HomeViewModel>()

    var listener: Listener? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = HomeFragmentBinding.inflate(inflater, container, false)
        .also { binding = it }
        .root

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.swipeRefreshLayout.setOnRefreshListener {
            refresh()
        }

        viewModel.statsLiveData.observe(viewLifecycleOwner) { stats ->
            binding.swipeRefreshLayout.isRefreshing = stats.isLoading &&
                binding.categoriesContainer.childCount == 0
            renderStats(stats)
            listener?.onHomeFolderCountChanged(stats.shortcuts.size + stats.categories.size + stats.storages.size)
        }
        Settings.BOOKMARK_DIRECTORIES.observe(viewLifecycleOwner) {
            viewModel.statsLiveData.reload()
        }
        Settings.THEME_SKIN.observe(viewLifecycleOwner) { applyActiveSkin() }
        Settings.CUSTOM_PALETTE.observe(viewLifecycleOwner) { applyActiveSkin() }
        Settings.CUSTOM_FOLDER_COLOR.observe(viewLifecycleOwner) { applyActiveSkin() }
        applyActiveSkin()
    }

    fun refresh() {
        viewModel.statsLiveData.reload()
    }

    private fun applyActiveSkin() {
        val context = context ?: return
        val palette = CustomThemeHelper.getActivePalette()
        val bgColor = palette?.backgroundColor ?: context.getColorByAttr(
            com.google.android.material.R.attr.colorSurface
        )
        val labelColor = palette?.onSurfaceVariantColor ?: context.getColorByAttr(
            com.google.android.material.R.attr.colorOnSurfaceVariant
        )
        binding.scrollView.setBackgroundColor(bgColor)
        binding.storageSectionLabel.setTextColor(labelColor)
        binding.categoriesSectionLabel.setTextColor(labelColor)
        binding.shortcutSectionLabel.setTextColor(labelColor)
        val primaryColor = palette?.primaryColor
            ?: context.getColorByAttr(androidx.appcompat.R.attr.colorPrimary)
        binding.swipeRefreshLayout.setColorSchemeColors(primaryColor)
        binding.swipeRefreshLayout.setProgressBackgroundColorSchemeColor(
            palette?.surfaceContainerHighColor ?: context.getColorByAttr(
                com.google.android.material.R.attr.colorSurfaceContainerHigh
            )
        )
        viewModel.statsLiveData.value?.let { renderStats(it) }
    }

    private fun renderStats(stats: HomeStats) {
        val context = context ?: return
        val palette = CustomThemeHelper.getActivePalette()
        val inflater = LayoutInflater.from(context)

        binding.storageContainer.removeAllViews()
        for (storage in stats.storages) {
            val cardBinding = HomeStorageCardBinding.inflate(inflater, binding.storageContainer, false)
            val cardBg = palette?.surfaceContainerColor ?: context.getColorByAttr(
                com.google.android.material.R.attr.colorSurfaceContainer
            )
            applyRoundedCardBackground(cardBinding.storageCard, cardBg, 24f, palette)
            applySquircleBackground(
                cardBinding.iconContainer,
                ContextCompat.getColor(context, R.color.m3e_cat_image),
                16f
            )
            cardBinding.iconImage.setImageResource(
                if (storage.isPrimary) R.drawable.device_icon_white_24dp else R.drawable.sd_card_icon_white_24dp
            )
            cardBinding.titleText.text = storage.title
            cardBinding.titleText.setTextColor(
                palette?.onSurfaceColor ?: context.getColorByAttr(
                    com.google.android.material.R.attr.colorOnSurface
                )
            )
            val usedStr = storage.usedBytes.asFileSize().formatIec()
            val totalStr = storage.totalBytes.asFileSize().formatIec()
            cardBinding.capacityText.text = "$usedStr / $totalStr"
            cardBinding.capacityText.setTextColor(
                palette?.onSurfaceVariantColor ?: context.getColorByAttr(
                    com.google.android.material.R.attr.colorOnSurfaceVariant
                )
            )
            cardBinding.percentBadgeText.text = "${storage.usedPercent}%"
            applyRoundedCardBackground(
                cardBinding.percentBadgeText,
                palette?.secondaryContainerColor ?: context.getColorByAttr(
                    com.google.android.material.R.attr.colorSecondaryContainer
                ),
                999f,
                palette,
                clickableRipple = false
            )
            cardBinding.percentBadgeText.setTextColor(
                palette?.onSecondaryContainerColor ?: context.getColorByAttr(
                    com.google.android.material.R.attr.colorOnSecondaryContainer
                )
            )
            cardBinding.storageProgress.progress = storage.usedPercent
            cardBinding.storageProgress.setIndicatorColor(
                palette?.primaryColor ?: context.getColorByAttr(androidx.appcompat.R.attr.colorPrimary)
            )
            cardBinding.storageProgress.trackColor = palette?.surfaceContainerHighestColor
                ?: context.getColorByAttr(com.google.android.material.R.attr.colorSurfaceContainerHighest)

            cardBinding.storageCard.setOnClickListener {
                listener?.onOpenStorage(storage.path)
            }
            binding.storageContainer.addView(cardBinding.root)
        }

        val tileBg = palette?.surfaceContainerLowColor ?: context.getColorByAttr(
            com.google.android.material.R.attr.colorSurfaceContainerLow
        )
        val titleColor = palette?.onSurfaceColor ?: context.getColorByAttr(
            com.google.android.material.R.attr.colorOnSurface
        )
        val metaColor = palette?.onSurfaceVariantColor ?: context.getColorByAttr(
            com.google.android.material.R.attr.colorOnSurfaceVariant
        )

        renderTwoColumnGrid(
            container = binding.categoriesContainer,
            items = stats.categories,
            inflater = inflater
        ) { tileBinding, entry ->
            applyRoundedCardBackground(tileBinding.tileCard, tileBg, 20f, palette)
            applySquircleBackground(
                tileBinding.iconContainer,
                ContextCompat.getColor(context, entry.colorRes),
                14f
            )
            tileBinding.iconImage.setImageResource(entry.iconRes)
            tileBinding.titleText.text = getString(entry.labelRes)
            tileBinding.titleText.setTextColor(titleColor)
            tileBinding.metaText.text = HomeStatsLiveData.formatCategoryMeta(entry.totalBytes, entry.count)
            tileBinding.metaText.setTextColor(metaColor)
            tileBinding.tileCard.setOnClickListener {
                listener?.onOpenCategory(entry.category)
            }
        }

        binding.shortcutSectionLabel.isVisible = stats.shortcuts.isNotEmpty()
        binding.shortcutContainer.isVisible = stats.shortcuts.isNotEmpty()
        renderTwoColumnGrid(
            container = binding.shortcutContainer,
            items = stats.shortcuts,
            inflater = inflater
        ) { tileBinding, entry ->
            applyRoundedCardBackground(tileBinding.tileCard, tileBg, 20f, palette)
            applySquircleBackground(
                tileBinding.iconContainer,
                ContextCompat.getColor(context, R.color.m3e_cat_image),
                14f
            )
            tileBinding.iconImage.setImageResource(R.drawable.m3e_bookmark_icon_24dp)
            tileBinding.titleText.text = entry.title
            tileBinding.titleText.setTextColor(titleColor)
            tileBinding.metaText.text = when {
                entry.totalBytes != null && entry.itemCount != null ->
                    "${entry.totalBytes.asFileSize().formatIec()} | ${entry.itemCount}"
                entry.itemCount != null ->
                    "<dir> | ${entry.itemCount}"
                else -> getString(R.string.home_shortcut_dir)
            }
            tileBinding.metaText.setTextColor(metaColor)
            tileBinding.tileCard.setOnClickListener {
                listener?.onOpenStorage(entry.path)
            }
        }
    }

    private fun <T> renderTwoColumnGrid(
        container: LinearLayout,
        items: List<T>,
        inflater: LayoutInflater,
        bindTile: (HomeTileItemBinding, T) -> Unit
    ) {
        container.removeAllViews()
        val context = container.context
        val gapPx = context.dpToDimensionPixelSize(8)
        var i = 0
        while (i < items.size) {
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    if (i + 2 < items.size) {
                        bottomMargin = gapPx
                    }
                }
            }
            val leftBinding = HomeTileItemBinding.inflate(inflater, row, false)
            (leftBinding.root.layoutParams as LinearLayout.LayoutParams).marginEnd = gapPx / 2
            bindTile(leftBinding, items[i])
            row.addView(leftBinding.root)

            if (i + 1 < items.size) {
                val rightBinding = HomeTileItemBinding.inflate(inflater, row, false)
                (rightBinding.root.layoutParams as LinearLayout.LayoutParams).marginStart = gapPx / 2
                bindTile(rightBinding, items[i + 1])
                row.addView(rightBinding.root)
            } else {
                val spacer = View(context).apply {
                    layoutParams = LinearLayout.LayoutParams(0, 0, 1f).apply {
                        marginStart = gapPx / 2
                    }
                }
                row.addView(spacer)
            }
            container.addView(row)
            i += 2
        }
    }

    private fun applyRoundedCardBackground(
        view: View,
        @ColorInt fillColorInt: Int,
        radiusDp: Float,
        palette: ActivePalette?,
        clickableRipple: Boolean = true
    ) {
        val context = view.context
        val radius = context.dpToDimension(radiusDp)
        val shapeModel = ShapeAppearanceModel.builder()
            .setAllCorners(CornerFamily.ROUNDED, radius)
            .build()
        val drawable = MaterialShapeDrawable(shapeModel).apply {
            fillColor = ColorStateList.valueOf(fillColorInt)
        }
        view.background = drawable
        if (clickableRipple) {
            val mask = MaterialShapeDrawable(shapeModel).apply {
                fillColor = ColorStateList.valueOf(Color.WHITE)
            }
            val rippleColor = if (palette != null) {
                ColorStateList.valueOf(palette.rippleColor)
            } else {
                context.getColorStateListByAttr(androidx.appcompat.R.attr.colorControlHighlight)
            }
            view.foreground = RippleDrawable(rippleColor, null, mask)
        }
    }

    private fun applySquircleBackground(
        view: View,
        @ColorInt fillColorInt: Int,
        radiusDp: Float
    ) {
        val radius = view.context.dpToDimension(radiusDp)
        val shapeModel = ShapeAppearanceModel.builder()
            .setAllCorners(CornerFamily.ROUNDED, radius)
            .build()
        view.background = MaterialShapeDrawable(shapeModel).apply {
            fillColor = ColorStateList.valueOf(fillColorInt)
        }
    }

    class HomeViewModel : ViewModel() {
        val statsLiveData = HomeStatsLiveData()
    }

    interface Listener {
        fun onOpenStorage(path: Path)
        fun onOpenCategory(category: MediaCategory)
        fun onHomeFolderCountChanged(count: Int) {}
    }
}
