/*
 * Copyright (c) 2019 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.theme.custom

import android.app.Activity
import android.app.Application
import android.content.Context
import android.graphics.Color
import android.os.Bundle
import androidx.annotation.StyleRes
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowInsetsControllerCompat
import me.zhanghai.android.files.compat.recreateCompat
import me.zhanghai.android.files.compat.setThemeCompat
import me.zhanghai.android.files.compat.themeResIdCompat
import me.zhanghai.android.files.settings.Settings
import me.zhanghai.android.files.theme.night.NightModeHelper
import me.zhanghai.android.files.util.SimpleActivityLifecycleCallbacks
import me.zhanghai.android.files.util.getColorByAttr
import me.zhanghai.android.files.util.valueCompat

object CustomThemeHelper {
    private val activityBaseThemes = mutableMapOf<Activity, Int>()

    fun initialize(application: Application) {
        application.registerActivityLifecycleCallbacks(object : SimpleActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
                check(activityBaseThemes.containsKey(activity)) {
                    "Activity must extend AppActivity: $activity"
                }
            }

            override fun onActivityDestroyed(activity: Activity) {
                activityBaseThemes.remove(activity)
            }
        })
    }

    fun apply(activity: Activity) {
        val baseThemeRes = activity.themeResIdCompat
        activityBaseThemes[activity] = baseThemeRes
        val customThemeRes = getCustomThemeRes(baseThemeRes, activity)
        activity.setThemeCompat(customThemeRes)
    }

    fun sync() {
        for ((activity, baseThemeRes) in activityBaseThemes) {
            val currentThemeRes = activity.themeResIdCompat
            val customThemeRes = getCustomThemeRes(baseThemeRes, activity)
            if (currentThemeRes != customThemeRes) {
                // Ignore ".Black" theme changes when not in night mode.
                if (!NightModeHelper.isInNightMode(activity as AppCompatActivity)
                    && isBlackThemeChange(currentThemeRes, customThemeRes, activity)) {
                    continue
                }
                if (activity is OnThemeChangedListener) {
                    (activity as OnThemeChangedListener).onThemeChanged(customThemeRes)
                } else {
                    activity.recreateCompat()
                }
            }
        }
    }

    private fun getCustomThemeRes(@StyleRes baseThemeRes: Int, context: Context): Int {
        val resources = context.resources
        val baseThemeName = resources.getResourceName(baseThemeRes)
        val customThemeName = baseThemeName + if (Settings.BLACK_NIGHT_MODE.valueCompat) ".Black" else ""
        return resources.getIdentifier(customThemeName, null, null)
    }

    private fun isBlackThemeChange(
        @StyleRes themeRes1: Int,
        @StyleRes themeRes2: Int,
        context: Context
    ): Boolean {
        val resources = context.resources
        val themeName1 = resources.getResourceName(themeRes1)
        val themeName2 = resources.getResourceName(themeRes2)
        return themeName1 == "$themeName2.Black" || themeName2 == "$themeName1.Black"
    }

    fun getActivePalette(): ActivePalette? {
        val skin = Settings.THEME_SKIN.valueCompat
        return when (skin) {
            ThemeSkin.DEFAULT -> null
            ThemeSkin.CUSTOM -> {
                val custom = Settings.CUSTOM_PALETTE.valueCompat
                val customFolder = Settings.CUSTOM_FOLDER_COLOR.valueCompat
                ActivePalette.fromColors(
                    primaryColor = custom.primaryColor,
                    accentColor = custom.accentColor,
                    surfaceColor = custom.surfaceColor,
                    backgroundColor = custom.backgroundColor,
                    folderColor = if (customFolder != 0) customFolder else custom.primaryColor
                )
            }
            else -> ActivePalette.fromColors(
                primaryColor = skin.primaryColor!!,
                accentColor = skin.accentColor!!,
                surfaceColor = skin.surfaceColor!!,
                backgroundColor = skin.backgroundColor!!,
                folderColor = skin.folderColor ?: skin.primaryColor
            )
        }
    }

    fun applySkinOverlay(activity: Activity) {
        val window = activity.window ?: return
        val palette = getActivePalette()
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        if (palette != null) {
            window.statusBarColor = palette.surfaceColor
            window.navigationBarColor = palette.backgroundColor
            window.decorView.setBackgroundColor(palette.backgroundColor)
            controller.isAppearanceLightStatusBars = !palette.isDark
            controller.isAppearanceLightNavigationBars = !palette.isDark
        } else {
            val isNight = (activity as? AppCompatActivity)?.let {
                NightModeHelper.isInNightMode(it)
            } ?: false
            window.statusBarColor = Color.TRANSPARENT
            window.navigationBarColor = Color.TRANSPARENT
            window.decorView.setBackgroundColor(
                activity.getColorByAttr(
                    com.google.android.material.R.attr.colorSurfaceContainerLowest
                )
            )
            controller.isAppearanceLightStatusBars = !isNight
            controller.isAppearanceLightNavigationBars = !isNight
        }
    }

    interface OnThemeChangedListener {
        fun onThemeChanged(@StyleRes theme: Int)
    }
}
