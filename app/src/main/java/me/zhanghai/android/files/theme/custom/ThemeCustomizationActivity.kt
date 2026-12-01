/*
 * Copyright (c) 2026 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.theme.custom

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.TextView
import androidx.core.view.isVisible
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import me.zhanghai.android.files.R
import me.zhanghai.android.files.app.AppActivity
import me.zhanghai.android.files.databinding.ThemeCustomizationActivityBinding
import me.zhanghai.android.files.filelist.FileListActivity
import me.zhanghai.android.files.settings.Settings
import me.zhanghai.android.files.util.dpToDimensionPixelSize
import me.zhanghai.android.files.util.valueCompat

class ThemeCustomizationActivity : AppActivity() {
    private lateinit var binding: ThemeCustomizationActivityBinding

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

        buildSkinList()
        buildIconPackList()

        binding.pickPrimaryButton.setOnClickListener {
            val palette = Settings.CUSTOM_PALETTE.valueCompat
            showHexColorDialog(getString(R.string.theme_custom_primary), palette.primaryColor) {
                Settings.CUSTOM_PALETTE.putValue(palette.copy(primaryColor = it))
                Settings.THEME_SKIN.putValue(ThemeSkin.CUSTOM)
                updateUi()
            }
        }
        binding.pickAccentButton.setOnClickListener {
            val palette = Settings.CUSTOM_PALETTE.valueCompat
            showHexColorDialog(getString(R.string.theme_custom_accent), palette.accentColor) {
                Settings.CUSTOM_PALETTE.putValue(palette.copy(accentColor = it))
                Settings.THEME_SKIN.putValue(ThemeSkin.CUSTOM)
                updateUi()
            }
        }
        binding.pickSurfaceButton.setOnClickListener {
            val palette = Settings.CUSTOM_PALETTE.valueCompat
            showHexColorDialog(getString(R.string.theme_custom_surface), palette.surfaceColor) {
                Settings.CUSTOM_PALETTE.putValue(palette.copy(surfaceColor = it))
                Settings.THEME_SKIN.putValue(ThemeSkin.CUSTOM)
                updateUi()
            }
        }
        binding.pickBackgroundButton.setOnClickListener {
            val palette = Settings.CUSTOM_PALETTE.valueCompat
            showHexColorDialog(
                getString(R.string.theme_custom_background), palette.backgroundColor
            ) {
                Settings.CUSTOM_PALETTE.putValue(palette.copy(backgroundColor = it))
                Settings.THEME_SKIN.putValue(ThemeSkin.CUSTOM)
                updateUi()
            }
        }
        binding.pickIconPackFolderButton.setOnClickListener {
            pickIconFolderLauncher.launch(null)
        }

        updateUi()
    }

    private fun buildSkinList() {
        binding.skinListContainer.removeAllViews()
        val dp8 = dpToDimensionPixelSize(8)
        val dp24 = dpToDimensionPixelSize(24)
        for (skin in ThemeSkin.entries) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp8, dp8, dp8, dp8)
                setOnClickListener {
                    Settings.THEME_SKIN.putValue(skin)
                    CustomThemeHelper.applySkinOverlay(this@ThemeCustomizationActivity)
                    updateUi()
                }
            }
            val radio = RadioButton(this).apply {
                isClickable = false
                isFocusable = false
                tag = skin
            }
            val title = TextView(this).apply {
                text = getString(skin.titleRes)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            row.addView(radio)
            row.addView(title)
            if (skin.primaryColor != null && skin.accentColor != null) {
                for (color in listOf(skin.primaryColor, skin.accentColor, skin.backgroundColor!!)) {
                    val swatch = View(this).apply {
                        layoutParams = LinearLayout.LayoutParams(dp24, dp24).apply {
                            marginStart = dp8 / 2
                        }
                        background = GradientDrawable().apply {
                            shape = GradientDrawable.OVAL
                            setColor(color)
                        }
                    }
                    row.addView(swatch)
                }
            }
            binding.skinListContainer.addView(row)
        }
    }

    private fun buildIconPackList() {
        binding.iconPackRadioGroup.removeAllViews()
        for (style in IconPackStyle.entries) {
            val radio = RadioButton(this).apply {
                id = View.generateViewId()
                text = getString(style.titleRes)
                tag = style
                setOnClickListener {
                    Settings.ICON_PACK_STYLE.putValue(style)
                    updateUi()
                }
            }
            binding.iconPackRadioGroup.addView(radio)
        }
    }

    private fun updateUi() {
        val currentSkin = Settings.THEME_SKIN.valueCompat
        for (i in 0 until binding.skinListContainer.childCount) {
            val row = binding.skinListContainer.getChildAt(i) as LinearLayout
            val radio = row.getChildAt(0) as RadioButton
            radio.isChecked = radio.tag == currentSkin
        }
        binding.customPaletteContainer.isVisible = currentSkin == ThemeSkin.CUSTOM

        val currentIconPack = Settings.ICON_PACK_STYLE.valueCompat
        for (i in 0 until binding.iconPackRadioGroup.childCount) {
            val radio = binding.iconPackRadioGroup.getChildAt(i) as RadioButton
            radio.isChecked = radio.tag == currentIconPack
        }
        val folderPath = Settings.CUSTOM_ICON_PACK_PATH.valueCompat
        binding.iconPackFolderText.text = folderPath.ifEmpty {
            getString(R.string.icon_pack_folder_not_set)
        }
        binding.pickIconPackFolderButton.isVisible = currentIconPack == IconPackStyle.CUSTOM_FOLDER
        binding.iconPackFolderText.isVisible = currentIconPack == IconPackStyle.CUSTOM_FOLDER
    }

    private fun showHexColorDialog(title: String, initialColor: Int, onColorPicked: (Int) -> Unit) {
        val editText = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_TEXT
            setText(String.format("#%08X", initialColor))
        }
        MaterialAlertDialogBuilder(this)
            .setTitle(title)
            .setView(editText)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                try {
                    val parsed = Color.parseColor(editText.text.toString().trim())
                    onColorPicked(parsed)
                } catch (_: IllegalArgumentException) {
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }
}
