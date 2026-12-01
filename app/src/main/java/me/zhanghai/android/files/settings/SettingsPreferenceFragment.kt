/*
 * Copyright (c) 2018 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.settings

import android.os.Build
import android.os.Bundle
import androidx.preference.Preference
import me.zhanghai.android.files.R
import me.zhanghai.android.files.theme.custom.CustomThemeHelper
import me.zhanghai.android.files.theme.custom.IconPackStyle
import me.zhanghai.android.files.theme.custom.ThemeCustomizationActivity
import me.zhanghai.android.files.theme.custom.ThemeSkin
import me.zhanghai.android.files.theme.night.NightMode
import me.zhanghai.android.files.theme.night.NightModeHelper
import me.zhanghai.android.files.ui.PreferenceFragmentCompat
import me.zhanghai.android.files.util.createIntent
import me.zhanghai.android.files.util.startActivitySafe
import me.zhanghai.android.files.util.valueCompat

class SettingsPreferenceFragment : PreferenceFragmentCompat() {
    private lateinit var localePreference: LocalePreference
    private var themeStudioPreference: Preference? = null

    override fun onCreatePreferencesFix(savedInstanceState: Bundle?, rootKey: String?) {
        addPreferencesFromResource(R.xml.settings)

        localePreference = preferenceScreen.findPreference(getString(R.string.pref_key_locale))!!
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            localePreference.setApplicationLocalesPre33 = { locales ->
                val activity = requireActivity() as SettingsActivity
                activity.setApplicationLocalesPre33(locales)
            }
        }
        themeStudioPreference = findPreference<Preference>(getString(R.string.pref_key_theme_studio))
            ?.apply {
                setOnPreferenceClickListener {
                    startActivitySafe(ThemeCustomizationActivity::class.createIntent())
                    true
                }
            }
        updateThemeSummaries()
    }

    override fun onActivityCreated(savedInstanceState: Bundle?) {
        super.onActivityCreated(savedInstanceState)

        val viewLifecycleOwner = viewLifecycleOwner
        Settings.NIGHT_MODE.observe(viewLifecycleOwner, this::onNightModeChanged)
        Settings.BLACK_NIGHT_MODE.observe(viewLifecycleOwner, this::onBlackNightModeChanged)
        Settings.THEME_SKIN.observe(viewLifecycleOwner, this::onThemeSkinChanged)
        Settings.ICON_PACK_STYLE.observe(viewLifecycleOwner, this::onIconPackChanged)
    }

    private fun onNightModeChanged(nightMode: NightMode) {
        NightModeHelper.sync()
    }

    private fun onBlackNightModeChanged(blackNightMode: Boolean) {
        CustomThemeHelper.sync()
    }

    private fun onThemeSkinChanged(themeSkin: ThemeSkin) {
        updateThemeSummaries()
    }

    private fun onIconPackChanged(iconPackStyle: IconPackStyle) {
        updateThemeSummaries()
    }

    private fun updateThemeSummaries() {
        val skinTitle = getString(Settings.THEME_SKIN.valueCompat.titleRes)
        val iconPackTitle = getString(Settings.ICON_PACK_STYLE.valueCompat.titleRes)
        themeStudioPreference?.summary = "$skinTitle · $iconPackTitle"
    }

    override fun onResume() {
        super.onResume()

        updateThemeSummaries()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Refresh locale preference summary because we aren't notified for an external change
            // between system default and the locale that's the current system default.
            localePreference.notifyChanged()
        }
    }
}
