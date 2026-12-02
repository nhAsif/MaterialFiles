/*
 * Copyright (c) 2026 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.theme.custom

import android.graphics.Color
import android.os.Parcelable
import androidx.annotation.ColorInt
import androidx.annotation.StringRes
import androidx.core.graphics.ColorUtils
import kotlinx.parcelize.Parcelize
import me.zhanghai.android.files.R

// Preserve enum declaration order (0..8) because EnumSettingLiveData persists ordinal indices.
enum class ThemeSkin(
    @StringRes val titleRes: Int,
    val primaryColor: Int?,
    val accentColor: Int?,
    val surfaceColor: Int?,
    val backgroundColor: Int?,
    val folderColor: Int? = primaryColor
) {
    DEFAULT(R.string.theme_skin_default, null, null, null, null, null),
    NORD(
        R.string.theme_skin_nord,
        0xFF81A1C1.toInt(),
        0xFF88C0D0.toInt(),
        0xFF3B4252.toInt(),
        0xFF2E3440.toInt(),
        0xFF88C0D0.toInt()
    ),
    DRACULA(
        R.string.theme_skin_dracula,
        0xFFBD93F9.toInt(),
        0xFFFF79C6.toInt(),
        0xFF343746.toInt(),
        0xFF282A36.toInt(),
        0xFFBD93F9.toInt()
    ),
    CATPPUCCIN_MOCHA(
        R.string.theme_skin_catppuccin,
        0xFFCBA6F7.toInt(),
        0xFFF5C2E7.toInt(),
        0xFF2A2B3D.toInt(),
        0xFF1E1E2E.toInt(),
        0xFFB4BEFE.toInt()
    ),
    SOLARIZED_DARK(
        R.string.theme_skin_solarized,
        0xFF268BD2.toInt(),
        0xFF2AA198.toInt(),
        0xFF073642.toInt(),
        0xFF002B36.toInt(),
        0xFF2AA198.toInt()
    ),
    FOREST(
        R.string.theme_skin_forest,
        0xFF4CAF50.toInt(),
        0xFF81C784.toInt(),
        0xFF18291D.toInt(),
        0xFF0F1A12.toInt(),
        0xFF66BB6A.toInt()
    ),
    OCEAN(
        R.string.theme_skin_ocean,
        0xFF38BDF8.toInt(),
        0xFF22D3EE.toInt(),
        0xFF132F4C.toInt(),
        0xFF0A1929.toInt(),
        0xFF38BDF8.toInt()
    ),
    ROSE_PINE(
        R.string.theme_skin_rose_pine,
        0xFFEBBCBA.toInt(),
        0xFFC4A7E7.toInt(),
        0xFF26233A.toInt(),
        0xFF191724.toInt(),
        0xFFEBBCBA.toInt()
    ),
    CUSTOM(R.string.theme_skin_custom, null, null, null, null, null),
    TOKYO_NIGHT(
        R.string.theme_skin_tokyo_night,
        0xFF7AA2F7.toInt(),
        0xFFBB9AF7.toInt(),
        0xFF24283B.toInt(),
        0xFF1A1B26.toInt(),
        0xFF7AA2F7.toInt()
    ),
    AMOLED_GOLD(
        R.string.theme_skin_amoled_gold,
        0xFFF5B041.toInt(),
        0xFFFAD7A0.toInt(),
        0xFF141418.toInt(),
        0xFF000000.toInt(),
        0xFFF5B041.toInt()
    ),
    CATPPUCCIN_LATTE(
        R.string.theme_skin_catppuccin_latte,
        0xFF7287FD.toInt(),
        0xFF8839EF.toInt(),
        0xFFE6E9EF.toInt(),
        0xFFEFF1F5.toInt(),
        0xFF7287FD.toInt()
    ),
    SAKURA_LIGHT(
        R.string.theme_skin_sakura_light,
        0xFFD81B60.toInt(),
        0xFFEC407A.toInt(),
        0xFFFCEEF3.toInt(),
        0xFFFFF8FA.toInt(),
        0xFFE91E63.toInt()
    ),
    NORD_LIGHT(
        R.string.theme_skin_nord_light,
        0xFF5E81AC.toInt(),
        0xFF81A1C1.toInt(),
        0xFFE5E9F0.toInt(),
        0xFFECEFF4.toInt(),
        0xFF5E81AC.toInt()
    );

    val isDark: Boolean?
        get() = backgroundColor?.let { ColorUtils.calculateLuminance(it) < 0.35 }

    companion object {
        val displayOrder: List<ThemeSkin> = listOf(
            DEFAULT,
            CATPPUCCIN_MOCHA,
            TOKYO_NIGHT,
            DRACULA,
            NORD,
            ROSE_PINE,
            OCEAN,
            FOREST,
            SOLARIZED_DARK,
            AMOLED_GOLD,
            CATPPUCCIN_LATTE,
            SAKURA_LIGHT,
            NORD_LIGHT,
            CUSTOM
        )
    }
}

@Parcelize
data class CustomPalette(
    val primaryColor: Int = 0xFF7AA2F7.toInt(),
    val accentColor: Int = 0xFFBB9AF7.toInt(),
    val surfaceColor: Int = 0xFF24283B.toInt(),
    val backgroundColor: Int = 0xFF1A1B26.toInt()
) : Parcelable

data class ActivePalette(
    @ColorInt val primaryColor: Int,
    @ColorInt val onPrimaryColor: Int,
    @ColorInt val primaryContainerColor: Int,
    @ColorInt val onPrimaryContainerColor: Int,
    @ColorInt val accentColor: Int,
    @ColorInt val onAccentColor: Int,
    @ColorInt val secondaryContainerColor: Int,
    @ColorInt val onSecondaryContainerColor: Int,
    @ColorInt val tertiaryContainerColor: Int,
    @ColorInt val onTertiaryContainerColor: Int,
    @ColorInt val surfaceColor: Int,
    @ColorInt val surfaceContainerLowColor: Int,
    @ColorInt val surfaceContainerColor: Int,
    @ColorInt val surfaceContainerHighColor: Int,
    @ColorInt val surfaceContainerHighestColor: Int,
    @ColorInt val backgroundColor: Int,
    @ColorInt val onSurfaceColor: Int,
    @ColorInt val onSurfaceVariantColor: Int,
    @ColorInt val folderColor: Int,
    @ColorInt val folderBadgeIconColor: Int,
    @ColorInt val dividerColor: Int,
    @ColorInt val outlineColor: Int,
    @ColorInt val rippleColor: Int,
    val isDark: Boolean
) {
    companion object {
        fun fromColors(
            @ColorInt primaryColor: Int,
            @ColorInt accentColor: Int,
            @ColorInt surfaceColor: Int,
            @ColorInt backgroundColor: Int,
            @ColorInt folderColor: Int = primaryColor
        ): ActivePalette {
            val isDark = ColorUtils.calculateLuminance(backgroundColor) < 0.35
            val baseInk = if (isDark) 0xFFF3F5FA.toInt() else 0xFF191C22.toInt()
            val rawOnSurface = if (isDark) {
                ColorUtils.blendARGB(baseInk, primaryColor, 0.08f)
            } else {
                ColorUtils.blendARGB(baseInk, primaryColor, 0.06f)
            }
            val onSurfaceColor = ensureContrast(rawOnSurface, surfaceColor, 7.0, isDark)
            val rawOnSurfaceVariant = ColorUtils.blendARGB(onSurfaceColor, surfaceColor, 0.34f)
            val onSurfaceVariantColor = ensureContrast(rawOnSurfaceVariant, surfaceColor, 4.5, isDark)

            val surfaceContainerLowColor = if (backgroundColor == surfaceColor) {
                ColorUtils.blendARGB(surfaceColor, onSurfaceColor, if (isDark) 0.04f else 0.03f)
            } else {
                ColorUtils.blendARGB(backgroundColor, surfaceColor, 0.58f)
            }
            val surfaceContainerColor = ColorUtils.blendARGB(
                surfaceContainerLowColor, surfaceColor, 0.55f
            )
            val surfaceContainerHighColor = ColorUtils.blendARGB(
                ColorUtils.blendARGB(surfaceColor, if (isDark) Color.WHITE else Color.BLACK, if (isDark) 0.06f else 0.04f),
                primaryColor,
                0.05f
            )
            val surfaceContainerHighestColor = ColorUtils.blendARGB(
                ColorUtils.blendARGB(surfaceColor, if (isDark) Color.WHITE else Color.BLACK, if (isDark) 0.11f else 0.07f),
                primaryColor,
                0.07f
            )

            val primaryContainerColor = ColorUtils.blendARGB(
                surfaceColor, folderColor, if (isDark) 0.24f else 0.17f
            )
            val rawOnPrimaryContainer = if (isDark) {
                ColorUtils.blendARGB(folderColor, Color.WHITE, 0.32f)
            } else {
                ColorUtils.blendARGB(folderColor, Color.BLACK, 0.36f)
            }
            val onPrimaryContainerColor = ensureContrast(
                rawOnPrimaryContainer, primaryContainerColor, 4.5, isDark
            )
            val folderBadgeIconColor = if (
                ColorUtils.calculateContrast(folderColor, primaryContainerColor) >= 3.2
            ) {
                folderColor
            } else {
                onPrimaryContainerColor
            }

            val secondaryContainerColor = ColorUtils.blendARGB(
                surfaceColor, accentColor, if (isDark) 0.23f else 0.16f
            )
            val rawOnSecondaryContainer = if (isDark) {
                ColorUtils.blendARGB(accentColor, Color.WHITE, 0.45f)
            } else {
                ColorUtils.blendARGB(accentColor, Color.BLACK, 0.38f)
            }
            val onSecondaryContainerColor = ensureContrast(
                rawOnSecondaryContainer, secondaryContainerColor, 4.5, isDark
            )

            val tertiarySeed = ColorUtils.blendARGB(primaryColor, accentColor, 0.5f)
            val tertiaryContainerColor = ColorUtils.blendARGB(
                surfaceColor, tertiarySeed, if (isDark) 0.22f else 0.16f
            )
            val onTertiaryContainerColor = ensureContrast(
                if (isDark) ColorUtils.blendARGB(tertiarySeed, Color.WHITE, 0.42f)
                else ColorUtils.blendARGB(tertiarySeed, Color.BLACK, 0.38f),
                tertiaryContainerColor,
                4.5,
                isDark
            )

            val onPrimaryColor = bestForeground(primaryColor)
            val onAccentColor = bestForeground(accentColor)
            val dividerColor = ColorUtils.setAlphaComponent(onSurfaceColor, 0x22)
            val outlineColor = ColorUtils.setAlphaComponent(onSurfaceColor, 0x33)
            val rippleColor = ColorUtils.setAlphaComponent(primaryColor, 0x29)

            return ActivePalette(
                primaryColor = primaryColor,
                onPrimaryColor = onPrimaryColor,
                primaryContainerColor = primaryContainerColor,
                onPrimaryContainerColor = onPrimaryContainerColor,
                accentColor = accentColor,
                onAccentColor = onAccentColor,
                secondaryContainerColor = secondaryContainerColor,
                onSecondaryContainerColor = onSecondaryContainerColor,
                tertiaryContainerColor = tertiaryContainerColor,
                onTertiaryContainerColor = onTertiaryContainerColor,
                surfaceColor = surfaceColor,
                surfaceContainerLowColor = surfaceContainerLowColor,
                surfaceContainerColor = surfaceContainerColor,
                surfaceContainerHighColor = surfaceContainerHighColor,
                surfaceContainerHighestColor = surfaceContainerHighestColor,
                backgroundColor = backgroundColor,
                onSurfaceColor = onSurfaceColor,
                onSurfaceVariantColor = onSurfaceVariantColor,
                folderColor = folderColor,
                folderBadgeIconColor = folderBadgeIconColor,
                dividerColor = dividerColor,
                outlineColor = outlineColor,
                rippleColor = rippleColor,
                isDark = isDark
            )
        }

        private fun bestForeground(@ColorInt background: Int): Int =
            if (ColorUtils.calculateContrast(Color.WHITE, background) >= 3.2) {
                Color.WHITE
            } else {
                0xFF14161B.toInt()
            }

        private fun ensureContrast(
            @ColorInt foreground: Int,
            @ColorInt background: Int,
            minRatio: Double,
            isDarkBackground: Boolean
        ): Int {
            if (ColorUtils.calculateContrast(foreground, background) >= minRatio) {
                return foreground
            }
            val target = if (isDarkBackground) Color.WHITE else 0xFF111318.toInt()
            var candidate = foreground
            for (step in 1..10) {
                candidate = ColorUtils.blendARGB(foreground, target, step / 10f)
                if (ColorUtils.calculateContrast(candidate, background) >= minRatio) {
                    return candidate
                }
            }
            return target
        }
    }
}
