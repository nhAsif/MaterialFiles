/*
 * Copyright (c) 2018 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.settings

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import me.zhanghai.android.files.R
import me.zhanghai.android.files.databinding.SettingsFragmentBinding
import me.zhanghai.android.files.theme.custom.CustomThemeHelper
import me.zhanghai.android.files.theme.night.NightModeHelper
import me.zhanghai.android.files.util.getColorByAttr

class SettingsFragment : Fragment() {
    private lateinit var binding: SettingsFragmentBinding

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View =
        SettingsFragmentBinding.inflate(inflater, container, false)
            .also { binding = it }
            .root

    override fun onActivityCreated(savedInstanceState: Bundle?) {
        super.onActivityCreated(savedInstanceState)

        val activity = requireActivity() as AppCompatActivity
        activity.setSupportActionBar(binding.toolbar)
        activity.supportActionBar!!.setDisplayHomeAsUpEnabled(true)

        Settings.THEME_SKIN.observe(viewLifecycleOwner) { applyActiveSkin() }
        Settings.CUSTOM_PALETTE.observe(viewLifecycleOwner) { applyActiveSkin() }
        Settings.CUSTOM_FOLDER_COLOR.observe(viewLifecycleOwner) { applyActiveSkin() }
        applyActiveSkin()
    }

    private fun applyActiveSkin() {
        val activity = activity ?: return
        val context = requireContext()
        CustomThemeHelper.applySkinOverlay(activity)
        val palette = CustomThemeHelper.getActivePalette()
        val appBarColor = palette?.surfaceColor ?: context.getColorByAttr(R.attr.colorAppBarSurface)
        val titleColor = palette?.onSurfaceColor
            ?: context.getColorByAttr(android.R.attr.textColorPrimary)
        val iconTint = ColorStateList.valueOf(
            palette?.onSurfaceVariantColor
                ?: context.getColorByAttr(androidx.appcompat.R.attr.colorControlNormal)
        )
        binding.toolbar.setBackgroundColor(appBarColor)
        (binding.toolbar.parent as? View)?.setBackgroundColor(appBarColor)
        binding.toolbar.setTitleTextColor(titleColor)
        binding.toolbar.navigationIcon?.setTintList(iconTint)
        val isNight = NightModeHelper.isInNightMode(activity as AppCompatActivity)
        val canSkinContent = palette != null && palette.isDark == isNight
        val bgColor = if (canSkinContent) {
            palette.backgroundColor
        } else {
            context.getColorByAttr(com.google.android.material.R.attr.colorSurfaceContainerLowest)
        }
        binding.root.setBackgroundColor(bgColor)
        if (palette != null && !canSkinContent) {
            activity.window?.decorView?.setBackgroundColor(bgColor)
        }
    }
}
