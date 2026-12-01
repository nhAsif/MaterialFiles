/*
 * Copyright (c) 2026 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.theme.custom

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextUtils
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.annotation.ColorInt
import androidx.core.graphics.ColorUtils
import androidx.core.view.isVisible
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.shape.CornerFamily
import com.google.android.material.shape.MaterialShapeDrawable
import com.google.android.material.shape.ShapeAppearanceModel
import me.zhanghai.android.files.R
import me.zhanghai.android.files.app.AppActivity
import me.zhanghai.android.files.databinding.ThemeCustomizationActivityBinding
import me.zhanghai.android.files.file.MimeTypeIcon
import me.zhanghai.android.files.filelist.FileListActivity
import me.zhanghai.android.files.settings.Settings
import me.zhanghai.android.files.ui.SegmentedCardHelper
import me.zhanghai.android.files.util.dpToDimension
import me.zhanghai.android.files.util.dpToDimensionPixelSize
import me.zhanghai.android.files.util.getColorByAttr
import me.zhanghai.android.files.util.valueCompat

class ThemeCustomizationActivity : AppActivity() {
    private lateinit var binding: ThemeCustomizationActivityBinding

    private val skinCardEntries = mutableListOf<Pair<ThemeSkin, View>>()
    private val iconPackCardEntries = mutableListOf<Pair<IconPackStyle, View>>()

    private val pickIconFolderLauncher = registerForActivityResult(
        FileListActivity.OpenDirectoryContract()
    ) { path ->
        if (path != null) {
            Settings.CUSTOM_ICON_PACK_PATH.putValue(path.toString())
            Settings.ICON_PACK_STYLE.putValue(IconPackStyle.CUSTOM_FOLDER)
            updateUi()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ThemeCustomizationActivityBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.setNavigationOnClickListener { finish() }

        buildSkinGrid()
        buildCustomColorRows()
        buildIconPackList()

        binding.presetDarkButton.setOnClickListener {
            applyCustomPreset(
                CustomPalette(
                    primaryColor = 0xFF7AA2F7.toInt(),
                    accentColor = 0xFFBB9AF7.toInt(),
                    surfaceColor = 0xFF24283B.toInt(),
                    backgroundColor = 0xFF1A1B26.toInt()
                ),
                folderColor = 0xFF7AA2F7.toInt()
            )
        }
        binding.presetAmoledButton.setOnClickListener {
            applyCustomPreset(
                CustomPalette(
                    primaryColor = 0xFFF5B041.toInt(),
                    accentColor = 0xFF5DADE2.toInt(),
                    surfaceColor = 0xFF141418.toInt(),
                    backgroundColor = 0xFF000000.toInt()
                ),
                folderColor = 0xFFF5B041.toInt()
            )
        }
        binding.presetLightButton.setOnClickListener {
            applyCustomPreset(
                CustomPalette(
                    primaryColor = 0xFF5B6CE2.toInt(),
                    accentColor = 0xFFEC407A.toInt(),
                    surfaceColor = 0xFFEDEFF7.toInt(),
                    backgroundColor = 0xFFF8F9FD.toInt()
                ),
                folderColor = 0xFF5B6CE2.toInt()
            )
        }

        binding.pickIconPackFolderButton.setOnClickListener {
            pickIconFolderLauncher.launch(null)
        }

        updateUi()
    }

    private fun applyCustomPreset(palette: CustomPalette, @ColorInt folderColor: Int) {
        Settings.CUSTOM_PALETTE.putValue(palette)
        Settings.CUSTOM_FOLDER_COLOR.putValue(folderColor)
        Settings.THEME_SKIN.putValue(ThemeSkin.CUSTOM)
        updateUi()
    }

    private fun buildSkinGrid() {
        binding.skinListContainer.removeAllViews()
        skinCardEntries.clear()
        val dp8 = dpToDimensionPixelSize(8)
        val skins = ThemeSkin.displayOrder
        var index = 0
        while (index < skins.size) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    if (index > 0) topMargin = dp8
                }
            }
            for (col in 0..1) {
                val skin = skins.getOrNull(index + col)
                if (skin != null) {
                    val card = createSkinCard(skin).apply {
                        layoutParams = LinearLayout.LayoutParams(
                            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
                        ).apply {
                            if (col == 0) marginEnd = dp8 / 2 else marginStart = dp8 / 2
                        }
                    }
                    row.addView(card)
                    skinCardEntries.add(skin to card)
                } else {
                    val spacer = View(this).apply {
                        layoutParams = LinearLayout.LayoutParams(
                            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
                        ).apply {
                            marginStart = dp8 / 2
                        }
                    }
                    row.addView(spacer)
                }
            }
            binding.skinListContainer.addView(row)
            index += 2
        }
    }

    private fun createSkinCard(skin: ThemeSkin): View {
        val dp6 = dpToDimensionPixelSize(6)
        val dp10 = dpToDimensionPixelSize(10)
        val dp12 = dpToDimensionPixelSize(12)
        val dp16 = dpToDimensionPixelSize(16)
        val dp24 = dpToDimensionPixelSize(24)

        val previewColors = getSkinPreviewColors(skin)

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp10, dp10, dp10, dp10)
            setOnClickListener {
                Settings.THEME_SKIN.putValue(skin)
                updateUi()
            }
        }

        // Mini mockup swatch strip
        val swatchStrip = FrameLayout(this).apply {
            tag = TAG_SKIN_SWATCH_STRIP
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dpToDimensionPixelSize(46)
            )
            background = GradientDrawable().apply {
                cornerRadius = dpToDimension(12f)
                setColor(previewColors.backgroundColor)
                setStroke(dpToDimensionPixelSize(1), previewColors.outlineColor)
            }
        }

        val innerBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp6, dp6, dp6, dp6)
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }

        // Mini folder badge inside card
        val miniFolderBadge = FrameLayout(this).apply {
            tag = TAG_SKIN_FOLDER_BADGE
            layoutParams = LinearLayout.LayoutParams(dp24, dp24)
            background = GradientDrawable().apply {
                cornerRadius = dpToDimension(8f)
                setColor(previewColors.primaryContainerColor)
            }
        }
        val miniFolderIcon = ImageView(this).apply {
            tag = TAG_SKIN_FOLDER_ICON
            layoutParams = FrameLayout.LayoutParams(dp16, dp16, Gravity.CENTER)
            setImageResource(R.drawable.file_directory_icon)
            imageTintList = ColorStateList.valueOf(previewColors.folderBadgeIconColor)
        }
        miniFolderBadge.addView(miniFolderIcon)
        innerBar.addView(miniFolderBadge)

        // Mini surface bar + accent dots
        val dotRow = LinearLayout(this).apply {
            tag = TAG_SKIN_DOT_ROW
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        for (dotColor in listOf(
            previewColors.surfaceColor,
            previewColors.primaryColor,
            previewColors.accentColor
        )) {
            val dot = View(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp12, dp12).apply {
                    marginStart = dpToDimensionPixelSize(4)
                }
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(dotColor)
                    setStroke(dpToDimensionPixelSize(1), previewColors.outlineColor)
                }
            }
            dotRow.addView(dot)
        }
        innerBar.addView(dotRow)
        swatchStrip.addView(innerBar)

        val checkBadge = ImageView(this).apply {
            tag = TAG_SKIN_CHECK
            layoutParams = FrameLayout.LayoutParams(dp16, dp16, Gravity.TOP or Gravity.END).apply {
                topMargin = dpToDimensionPixelSize(4)
                marginEnd = dpToDimensionPixelSize(4)
            }
            setPadding(dpToDimensionPixelSize(2), dpToDimensionPixelSize(2), dpToDimensionPixelSize(2), dpToDimensionPixelSize(2))
            setImageResource(R.drawable.check_icon_control_normal_24dp)
            isVisible = false
        }
        swatchStrip.addView(checkBadge)

        val titleText = TextView(this).apply {
            tag = TAG_SKIN_TITLE
            text = getString(skin.titleRes)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            textSize = 13.5f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dpToDimensionPixelSize(8)
            }
        }

        val badgeText = TextView(this).apply {
            tag = TAG_SKIN_SUBTITLE
            text = when (skin) {
                ThemeSkin.DEFAULT -> getString(R.string.theme_skin_badge_system)
                ThemeSkin.CUSTOM -> getString(R.string.theme_skin_badge_custom)
                else -> if (skin.isDark == true) {
                    getString(R.string.theme_skin_badge_dark)
                } else {
                    getString(R.string.theme_skin_badge_light)
                }
            }
            textSize = 11f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dpToDimensionPixelSize(2)
            }
        }

        card.addView(swatchStrip)
        card.addView(titleText)
        card.addView(badgeText)
        card.tag = skin
        return card
    }

    private fun getSkinPreviewColors(skin: ThemeSkin): ActivePalette {
        return when (skin) {
            ThemeSkin.DEFAULT -> {
                val primary = getColorByAttr(androidx.appcompat.R.attr.colorPrimary)
                val accent = getColorByAttr(com.google.android.material.R.attr.colorTertiary)
                val surface = getColorByAttr(R.attr.colorAppBarSurface)
                val background = getColorByAttr(
                    com.google.android.material.R.attr.colorSurfaceContainerLowest
                )
                ActivePalette.fromColors(primary, accent, surface, background, primary)
            }
            ThemeSkin.CUSTOM -> {
                val custom = Settings.CUSTOM_PALETTE.valueCompat
                val folder = Settings.CUSTOM_FOLDER_COLOR.valueCompat
                ActivePalette.fromColors(
                    custom.primaryColor,
                    custom.accentColor,
                    custom.surfaceColor,
                    custom.backgroundColor,
                    if (folder != 0) folder else custom.primaryColor
                )
            }
            else -> ActivePalette.fromColors(
                skin.primaryColor!!,
                skin.accentColor!!,
                skin.surfaceColor!!,
                skin.backgroundColor!!,
                skin.folderColor ?: skin.primaryColor
            )
        }
    }

    private fun buildCustomColorRows() {
        binding.customColorRowsContainer.removeAllViews()
        val entries = listOf(
            CustomColorRole.PRIMARY to R.string.theme_custom_primary,
            CustomColorRole.ACCENT to R.string.theme_custom_accent,
            CustomColorRole.SURFACE to R.string.theme_custom_surface,
            CustomColorRole.BACKGROUND to R.string.theme_custom_background,
            CustomColorRole.FOLDER to R.string.theme_custom_folder
        )
        val dp6 = dpToDimensionPixelSize(6)
        val dp12 = dpToDimensionPixelSize(12)
        val dp28 = dpToDimensionPixelSize(28)
        for ((role, labelRes) in entries) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp12, dp12, dp12, dp12)
                tag = role
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = dp6
                }
                setOnClickListener {
                    val currentColor = getCustomRoleColor(role)
                    showColorPickerDialog(getString(labelRes), currentColor) { picked ->
                        setCustomRoleColor(role, picked)
                        Settings.THEME_SKIN.putValue(ThemeSkin.CUSTOM)
                        updateUi()
                    }
                }
            }
            val swatch = View(this).apply {
                tag = TAG_COLOR_SWATCH
                layoutParams = LinearLayout.LayoutParams(dp28, dp28)
            }
            val label = TextView(this).apply {
                tag = TAG_COLOR_LABEL
                text = getString(labelRes)
                textSize = 14.5f
                layoutParams = LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
                ).apply {
                    marginStart = dp12
                }
            }
            val hexText = TextView(this).apply {
                tag = TAG_COLOR_HEX
                textSize = 12.5f
                typeface = android.graphics.Typeface.MONOSPACE
            }
            row.addView(swatch)
            row.addView(label)
            row.addView(hexText)
            binding.customColorRowsContainer.addView(row)
        }
    }

    private fun getCustomRoleColor(role: CustomColorRole): Int {
        val custom = Settings.CUSTOM_PALETTE.valueCompat
        return when (role) {
            CustomColorRole.PRIMARY -> custom.primaryColor
            CustomColorRole.ACCENT -> custom.accentColor
            CustomColorRole.SURFACE -> custom.surfaceColor
            CustomColorRole.BACKGROUND -> custom.backgroundColor
            CustomColorRole.FOLDER -> {
                val folder = Settings.CUSTOM_FOLDER_COLOR.valueCompat
                if (folder != 0) folder else custom.primaryColor
            }
        }
    }

    private fun setCustomRoleColor(role: CustomColorRole, @ColorInt color: Int) {
        val custom = Settings.CUSTOM_PALETTE.valueCompat
        when (role) {
            CustomColorRole.PRIMARY -> {
                Settings.CUSTOM_PALETTE.putValue(custom.copy(primaryColor = color))
            }
            CustomColorRole.ACCENT -> {
                Settings.CUSTOM_PALETTE.putValue(custom.copy(accentColor = color))
            }
            CustomColorRole.SURFACE -> {
                Settings.CUSTOM_PALETTE.putValue(custom.copy(surfaceColor = color))
            }
            CustomColorRole.BACKGROUND -> {
                Settings.CUSTOM_PALETTE.putValue(custom.copy(backgroundColor = color))
            }
            CustomColorRole.FOLDER -> {
                Settings.CUSTOM_FOLDER_COLOR.putValue(color)
            }
        }
    }

    private fun buildIconPackList() {
        binding.iconPackContainer.removeAllViews()
        iconPackCardEntries.clear()
        val dp6 = dpToDimensionPixelSize(6)
        val dp12 = dpToDimensionPixelSize(12)
        val dp22 = dpToDimensionPixelSize(22)

        for (style in IconPackStyle.entries) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp12, dp12, dp12, dp12)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = dp6
                }
                setOnClickListener {
                    Settings.ICON_PACK_STYLE.putValue(style)
                    updateUi()
                }
            }

            val title = TextView(this).apply {
                tag = TAG_ICON_TITLE
                text = getString(style.titleRes)
                textSize = 14.5f
                layoutParams = LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
                )
            }

            val previewIcons = LinearLayout(this).apply {
                tag = TAG_ICON_PREVIEW_GROUP
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            for (mimeIcon in listOf(
                MimeTypeIcon.DIRECTORY, MimeTypeIcon.IMAGE, MimeTypeIcon.ARCHIVE
            )) {
                val img = ImageView(this).apply {
                    tag = mimeIcon
                    layoutParams = LinearLayout.LayoutParams(dp22, dp22).apply {
                        marginEnd = dp6
                    }
                }
                previewIcons.addView(img)
            }

            val check = ImageView(this).apply {
                tag = TAG_ICON_CHECK
                layoutParams = LinearLayout.LayoutParams(dp22, dp22).apply {
                    marginStart = dp6
                }
                setPadding(dpToDimensionPixelSize(3), dpToDimensionPixelSize(3), dpToDimensionPixelSize(3), dpToDimensionPixelSize(3))
                setImageResource(R.drawable.check_icon_control_normal_24dp)
            }

            row.addView(title)
            row.addView(previewIcons)
            row.addView(check)
            binding.iconPackContainer.addView(row)
            iconPackCardEntries.add(style to row)
        }
    }

    private fun updateUi() {
        CustomThemeHelper.applySkinOverlay(this)
        val activePalette = CustomThemeHelper.getActivePalette()
        val uiPalette = activePalette ?: getSkinPreviewColors(ThemeSkin.DEFAULT)
        val currentSkin = Settings.THEME_SKIN.valueCompat
        val currentIconPack = Settings.ICON_PACK_STYLE.valueCompat

        // Skin the Theme Studio activity itself
        binding.rootLayout.setBackgroundColor(uiPalette.backgroundColor)
        binding.toolbar.setBackgroundColor(uiPalette.surfaceColor)
        binding.toolbar.setTitleTextColor(uiPalette.onSurfaceColor)
        binding.toolbar.navigationIcon?.setTint(uiPalette.onSurfaceVariantColor)
        binding.previewSectionTitle.setTextColor(uiPalette.primaryColor)
        binding.skinSectionTitle.setTextColor(uiPalette.primaryColor)
        binding.iconPackSectionTitle.setTextColor(uiPalette.primaryColor)
        binding.customPresetsLabel.setTextColor(uiPalette.onSurfaceColor)
        binding.sectionDivider.setBackgroundColor(uiPalette.dividerColor)
        binding.iconPackFolderText.setTextColor(uiPalette.onSurfaceVariantColor)

        // Update Live Preview Card
        updatePreviewCard(uiPalette, currentIconPack)

        // Update Skin Cards
        for ((skin, card) in skinCardEntries) {
            val isSelected = skin == currentSkin
            val cardShape = ShapeAppearanceModel.builder()
                .setAllCorners(CornerFamily.ROUNDED, dpToDimension(18f))
                .build()
            card.background = MaterialShapeDrawable(cardShape).apply {
                fillColor = ColorStateList.valueOf(
                    if (isSelected) uiPalette.secondaryContainerColor
                    else uiPalette.surfaceContainerLowColor
                )
                strokeWidth = dpToDimension(if (isSelected) 2f else 1f)
                strokeColor = ColorStateList.valueOf(
                    if (isSelected) uiPalette.primaryColor else uiPalette.outlineColor
                )
            }
            val titleView = card.findViewWithTag<TextView>(TAG_SKIN_TITLE)
            val subtitleView = card.findViewWithTag<TextView>(TAG_SKIN_SUBTITLE)
            val checkView = card.findViewWithTag<ImageView>(TAG_SKIN_CHECK)
            titleView?.setTextColor(
                if (isSelected) uiPalette.onSecondaryContainerColor else uiPalette.onSurfaceColor
            )
            subtitleView?.setTextColor(
                if (isSelected) uiPalette.onSecondaryContainerColor else uiPalette.onSurfaceVariantColor
            )
            checkView?.apply {
                isVisible = isSelected
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(uiPalette.primaryColor)
                }
                imageTintList = ColorStateList.valueOf(uiPalette.onPrimaryColor)
            }
        }

        // Update Custom skin card swatch strip in real time
        skinCardEntries.firstOrNull { it.first == ThemeSkin.CUSTOM }?.second?.let { customCard ->
            val customColors = getSkinPreviewColors(ThemeSkin.CUSTOM)
            customCard.findViewWithTag<FrameLayout>(TAG_SKIN_SWATCH_STRIP)?.background =
                GradientDrawable().apply {
                    cornerRadius = dpToDimension(12f)
                    setColor(customColors.backgroundColor)
                    setStroke(dpToDimensionPixelSize(1), customColors.outlineColor)
                }
            customCard.findViewWithTag<FrameLayout>(TAG_SKIN_FOLDER_BADGE)?.background =
                GradientDrawable().apply {
                    cornerRadius = dpToDimension(8f)
                    setColor(customColors.primaryContainerColor)
                }
            customCard.findViewWithTag<ImageView>(TAG_SKIN_FOLDER_ICON)?.imageTintList =
                ColorStateList.valueOf(customColors.folderBadgeIconColor)
            customCard.findViewWithTag<LinearLayout>(TAG_SKIN_DOT_ROW)?.let { dotRow ->
                val dotColors = listOf(
                    customColors.surfaceColor, customColors.primaryColor, customColors.accentColor
                )
                for (i in 0 until minOf(dotRow.childCount, dotColors.size)) {
                    dotRow.getChildAt(i).background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(dotColors[i])
                        setStroke(dpToDimensionPixelSize(1), customColors.outlineColor)
                    }
                }
            }
        }

        if (currentSkin == ThemeSkin.CUSTOM) {
            binding.customPaletteContainer.isVisible = true
            for (i in 0 until binding.customColorRowsContainer.childCount) {
                val row = binding.customColorRowsContainer.getChildAt(i) as LinearLayout
                val role = row.tag as CustomColorRole
                val color = getCustomRoleColor(role)
                val rowShape = ShapeAppearanceModel.builder()
                    .setAllCorners(CornerFamily.ROUNDED, dpToDimension(16f))
                    .build()
                row.background = MaterialShapeDrawable(rowShape).apply {
                    fillColor = ColorStateList.valueOf(uiPalette.surfaceContainerLowColor)
                    strokeWidth = dpToDimension(1f)
                    strokeColor = ColorStateList.valueOf(uiPalette.outlineColor)
                }
                row.findViewWithTag<View>(TAG_COLOR_SWATCH)?.background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(color)
                    setStroke(dpToDimensionPixelSize(1), uiPalette.outlineColor)
                }
                row.findViewWithTag<TextView>(TAG_COLOR_LABEL)
                    ?.setTextColor(uiPalette.onSurfaceColor)
                row.findViewWithTag<TextView>(TAG_COLOR_HEX)?.apply {
                    text = String.format("#%06X", 0xFFFFFF and color)
                    setTextColor(uiPalette.onSurfaceVariantColor)
                }
            }
        } else {
            binding.customPaletteContainer.isVisible = false
        }

        // Update Icon Pack Cards
        for ((style, row) in iconPackCardEntries) {
            val isSelected = style == currentIconPack
            val rowShape = ShapeAppearanceModel.builder()
                .setAllCorners(CornerFamily.ROUNDED, dpToDimension(16f))
                .build()
            row.background = MaterialShapeDrawable(rowShape).apply {
                fillColor = ColorStateList.valueOf(
                    if (isSelected) uiPalette.secondaryContainerColor
                    else uiPalette.surfaceContainerLowColor
                )
                strokeWidth = dpToDimension(if (isSelected) 2f else 1f)
                strokeColor = ColorStateList.valueOf(
                    if (isSelected) uiPalette.primaryColor else uiPalette.outlineColor
                )
            }
            row.findViewWithTag<TextView>(TAG_ICON_TITLE)?.setTextColor(
                if (isSelected) uiPalette.onSecondaryContainerColor else uiPalette.onSurfaceColor
            )
            val previewGroup = row.findViewWithTag<LinearLayout>(TAG_ICON_PREVIEW_GROUP)
            if (previewGroup != null) {
                for (i in 0 until previewGroup.childCount) {
                    val img = previewGroup.getChildAt(i) as? ImageView ?: continue
                    val mimeIcon = img.tag as? MimeTypeIcon ?: continue
                    IconPackHelper.applyFileIcon(
                        img, mimeIcon, null, activePalette, style
                    )
                }
            }
            row.findViewWithTag<ImageView>(TAG_ICON_CHECK)?.apply {
                isVisible = isSelected
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(uiPalette.primaryColor)
                }
                imageTintList = ColorStateList.valueOf(uiPalette.onPrimaryColor)
            }
        }

        val folderPath = Settings.CUSTOM_ICON_PACK_PATH.valueCompat
        binding.iconPackFolderText.text = folderPath.ifEmpty {
            getString(R.string.icon_pack_folder_not_set)
        }
        binding.pickIconPackFolderButton.isVisible = currentIconPack == IconPackStyle.CUSTOM_FOLDER
        binding.iconPackFolderText.isVisible = currentIconPack == IconPackStyle.CUSTOM_FOLDER
    }

    private fun updatePreviewCard(palette: ActivePalette, iconPackStyle: IconPackStyle) {
        val activeForIcon = CustomThemeHelper.getActivePalette()
        val cardShape = ShapeAppearanceModel.builder()
            .setAllCorners(CornerFamily.ROUNDED, dpToDimension(22f))
            .build()
        binding.previewCard.background = MaterialShapeDrawable(cardShape).apply {
            fillColor = ColorStateList.valueOf(palette.backgroundColor)
            strokeWidth = dpToDimension(1f)
            strokeColor = ColorStateList.valueOf(palette.outlineColor)
        }
        binding.previewTopBar.setBackgroundColor(palette.surfaceColor)
        binding.previewTitleText.setTextColor(palette.onSurfaceColor)
        binding.previewMenuIcon.imageTintList = ColorStateList.valueOf(palette.onSurfaceVariantColor)
        binding.previewSearchIcon.imageTintList = ColorStateList.valueOf(palette.onSurfaceVariantColor)

        val pillShape = ShapeAppearanceModel.builder()
            .setAllCorners(CornerFamily.ROUNDED, dpToDimension(12f))
            .build()
        binding.previewBreadcrumbHome.background = MaterialShapeDrawable(pillShape).apply {
            fillColor = ColorStateList.valueOf(palette.surfaceContainerHighColor)
        }
        binding.previewBreadcrumbHome.setTextColor(palette.onSurfaceVariantColor)
        binding.previewBreadcrumbArrow.setTextColor(palette.onSurfaceVariantColor)
        binding.previewBreadcrumbCurrent.background = MaterialShapeDrawable(pillShape).apply {
            fillColor = ColorStateList.valueOf(palette.secondaryContainerColor)
        }
        binding.previewBreadcrumbCurrent.setTextColor(palette.onSecondaryContainerColor)

        // Row 1: Unselected Folder
        SegmentedCardHelper.updateListCardBackground(
            binding.previewFolderRow1,
            SegmentedCardHelper.GroupPosition.TOP,
            isSelected = false,
            palette = activeForIcon
        )
        SegmentedCardHelper.applyTonalBadge(
            binding.previewFolderBadge1,
            binding.previewFolderIcon1,
            MimeTypeIcon.DIRECTORY,
            isSelected = false,
            palette = activeForIcon,
            applyIconTint = iconPackStyle == IconPackStyle.DEFAULT
        )
        if (iconPackStyle != IconPackStyle.DEFAULT) {
            IconPackHelper.applyFileIcon(
                binding.previewFolderIcon1, MimeTypeIcon.DIRECTORY, null, activeForIcon, iconPackStyle
            )
        } else {
            binding.previewFolderIcon1.setImageResource(R.drawable.file_directory_icon)
        }
        binding.previewFolderName1.setTextColor(palette.onSurfaceColor)
        binding.previewFolderMeta1.setTextColor(palette.onSurfaceVariantColor)

        // Row 2: Selected Folder
        SegmentedCardHelper.updateListCardBackground(
            binding.previewFolderRow2,
            SegmentedCardHelper.GroupPosition.BOTTOM,
            isSelected = true,
            palette = activeForIcon
        )
        SegmentedCardHelper.applyTonalBadge(
            binding.previewFolderBadge2,
            binding.previewFolderIcon2,
            MimeTypeIcon.DIRECTORY,
            isSelected = true,
            palette = activeForIcon,
            applyIconTint = iconPackStyle == IconPackStyle.DEFAULT
        )
        if (iconPackStyle != IconPackStyle.DEFAULT) {
            IconPackHelper.applyFileIcon(
                binding.previewFolderIcon2, MimeTypeIcon.DIRECTORY, null, activeForIcon, iconPackStyle
            )
        } else {
            binding.previewFolderIcon2.setImageResource(R.drawable.file_directory_icon)
        }
        binding.previewFolderName2.setTextColor(palette.onSecondaryContainerColor)
        binding.previewFolderMeta2.setTextColor(palette.onSecondaryContainerColor)
        SegmentedCardHelper.updateSelectionCheckView(binding.previewSelectionCheck, activeForIcon)

        // Row 3: Sample PDF file
        SegmentedCardHelper.updateListCardBackground(
            binding.previewFileRow,
            SegmentedCardHelper.GroupPosition.SINGLE,
            isSelected = false,
            palette = activeForIcon
        )
        SegmentedCardHelper.applyTonalBadge(
            binding.previewFileBadge,
            binding.previewFileIcon,
            MimeTypeIcon.PDF,
            isSelected = false,
            palette = activeForIcon,
            applyIconTint = iconPackStyle == IconPackStyle.DEFAULT
        )
        if (iconPackStyle != IconPackStyle.DEFAULT) {
            IconPackHelper.applyFileIcon(
                binding.previewFileIcon, MimeTypeIcon.PDF, null, activeForIcon, iconPackStyle
            )
        } else {
            binding.previewFileIcon.setImageResource(R.drawable.file_pdf_icon)
        }
        binding.previewFileName.setTextColor(palette.onSurfaceColor)
        binding.previewFileMeta.setTextColor(palette.onSurfaceVariantColor)

        // Mini FAB
        val fabShape = ShapeAppearanceModel.builder()
            .setAllCorners(CornerFamily.ROUNDED, dpToDimension(14f))
            .build()
        binding.previewFab.background = MaterialShapeDrawable(fabShape).apply {
            fillColor = ColorStateList.valueOf(palette.primaryContainerColor)
        }
        binding.previewFabIcon.imageTintList = ColorStateList.valueOf(palette.onPrimaryContainerColor)
    }

    private fun showColorPickerDialog(
        title: String,
        @ColorInt initialColor: Int,
        onColorPicked: (Int) -> Unit
    ) {
        var selectedColor = initialColor or 0xFF000000.toInt()
        val dp8 = dpToDimensionPixelSize(8)
        val dp12 = dpToDimensionPixelSize(12)
        val dp16 = dpToDimensionPixelSize(16)
        val dp32 = dpToDimensionPixelSize(32)

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp16, dp12, dp16, dp8)
        }

        val previewBanner = TextView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dpToDimensionPixelSize(48)
            )
            gravity = Gravity.CENTER
            textSize = 14f
            typeface = android.graphics.Typeface.MONOSPACE
        }

        val hexInput = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_TEXT
            hint = getString(R.string.theme_custom_hex_hint)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp8
            }
        }

        val redBar = SeekBar(this).apply { max = 255 }
        val greenBar = SeekBar(this).apply { max = 255 }
        val blueBar = SeekBar(this).apply { max = 255 }

        var isUpdatingInternally = false

        fun refreshPreview(updateHex: Boolean, updateBars: Boolean) {
            isUpdatingInternally = true
            val hex = String.format("#%06X", 0xFFFFFF and selectedColor)
            val isLight = ColorUtils.calculateLuminance(selectedColor) > 0.45
            previewBanner.text = hex
            previewBanner.setTextColor(if (isLight) 0xFF14161B.toInt() else Color.WHITE)
            previewBanner.background = GradientDrawable().apply {
                cornerRadius = dpToDimension(14f)
                setColor(selectedColor)
            }
            if (updateHex) {
                hexInput.setText(hex)
                hexInput.setSelection(hex.length)
            }
            if (updateBars) {
                redBar.progress = Color.red(selectedColor)
                greenBar.progress = Color.green(selectedColor)
                blueBar.progress = Color.blue(selectedColor)
            }
            isUpdatingInternally = false
        }

        // Swatch grid (3 rows x 6 columns)
        val swatchPalette = intArrayOf(
            0xFF7AA2F7.toInt(), 0xFF88C0D0.toInt(), 0xFF38BDF8.toInt(),
            0xFF2AA198.toInt(), 0xFF66BB6A.toInt(), 0xFFA6E3A1.toInt(),
            0xFFBD93F9.toInt(), 0xFFCBA6F7.toInt(), 0xFFEC407A.toInt(),
            0xFFEBBCBA.toInt(), 0xFFF5B041.toInt(), 0xFFFF7043.toInt(),
            0xFF1A1B26.toInt(), 0xFF24283B.toInt(), 0xFF1E1E2E.toInt(),
            0xFF000000.toInt(), 0xFFEFF1F5.toInt(), 0xFFFFFFFF.toInt()
        )
        val swatchRows = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp12
            }
        }
        for (r in 0 until 3) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    if (r > 0) topMargin = dp8
                }
            }
            for (c in 0 until 6) {
                val swatchColor = swatchPalette[r * 6 + c]
                val swatch = View(this).apply {
                    layoutParams = LinearLayout.LayoutParams(dp32, dp32).apply {
                        marginStart = dpToDimensionPixelSize(4)
                        marginEnd = dpToDimensionPixelSize(4)
                    }
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(swatchColor)
                        setStroke(dpToDimensionPixelSize(1), 0x44888888)
                    }
                    setOnClickListener {
                        selectedColor = swatchColor
                        refreshPreview(updateHex = true, updateBars = true)
                    }
                }
                row.addView(swatch)
            }
            swatchRows.addView(row)
        }

        val sliderListener = object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser && !isUpdatingInternally) {
                    selectedColor = Color.rgb(redBar.progress, greenBar.progress, blueBar.progress)
                    refreshPreview(updateHex = true, updateBars = false)
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        }
        redBar.setOnSeekBarChangeListener(sliderListener)
        greenBar.setOnSeekBarChangeListener(sliderListener)
        blueBar.setOnSeekBarChangeListener(sliderListener)

        hexInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (isUpdatingInternally) return
                val raw = s?.toString()?.trim().orEmpty()
                val normalized = if (raw.startsWith("#")) raw else "#$raw"
                if (normalized.length == 7 || normalized.length == 9) {
                    try {
                        selectedColor = Color.parseColor(normalized) or 0xFF000000.toInt()
                        refreshPreview(updateHex = false, updateBars = true)
                    } catch (_: IllegalArgumentException) {
                    }
                }
            }
        })

        container.addView(previewBanner)
        container.addView(swatchRows)
        container.addView(createChannelRow("R", redBar))
        container.addView(createChannelRow("G", greenBar))
        container.addView(createChannelRow("B", blueBar))
        container.addView(hexInput)

        refreshPreview(updateHex = true, updateBars = true)

        MaterialAlertDialogBuilder(this)
            .setTitle(title)
            .setView(container)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                onColorPicked(selectedColor)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun createChannelRow(label: String, seekBar: SeekBar): LinearLayout {
        val dp8 = dpToDimensionPixelSize(8)
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp8
            }
            addView(
                TextView(this@ThemeCustomizationActivity).apply {
                    text = label
                    textSize = 12f
                    typeface = android.graphics.Typeface.MONOSPACE
                    layoutParams = LinearLayout.LayoutParams(
                        dpToDimensionPixelSize(20),
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    )
                }
            )
            addView(
                seekBar.apply {
                    layoutParams = LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
                    )
                }
            )
        }
    }

    private enum class CustomColorRole {
        PRIMARY,
        ACCENT,
        SURFACE,
        BACKGROUND,
        FOLDER
    }

    companion object {
        private const val TAG_SKIN_TITLE = "skin_title"
        private const val TAG_SKIN_SUBTITLE = "skin_subtitle"
        private const val TAG_SKIN_CHECK = "skin_check"
        private const val TAG_SKIN_SWATCH_STRIP = "skin_swatch_strip"
        private const val TAG_SKIN_FOLDER_BADGE = "skin_folder_badge"
        private const val TAG_SKIN_FOLDER_ICON = "skin_folder_icon"
        private const val TAG_SKIN_DOT_ROW = "skin_dot_row"
        private const val TAG_COLOR_SWATCH = "color_swatch"
        private const val TAG_COLOR_LABEL = "color_label"
        private const val TAG_COLOR_HEX = "color_hex"
        private const val TAG_ICON_TITLE = "icon_title"
        private const val TAG_ICON_PREVIEW_GROUP = "icon_preview_group"
        private const val TAG_ICON_CHECK = "icon_check"
    }
}
