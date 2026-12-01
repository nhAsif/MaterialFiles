/*
 * Copyright (c) 2026 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.theme.custom

import android.os.Parcelable
import androidx.annotation.StringRes
import kotlinx.parcelize.Parcelize
import me.zhanghai.android.files.R

enum class ThemeSkin(
    @StringRes val titleRes: Int,
    val primaryColor: Int?,
    val accentColor: Int?,
    val surfaceColor: Int?,
    val backgroundColor: Int?
) {
    DEFAULT(R.string.theme_skin_default, null, null, null, null),
    NORD(
        R.string.theme_skin_nord,
        0xFF5E81AC.toInt(),
        0xFF88C0D0.toInt(),
        0xFF3B4252.toInt(),
        0xFF2E3440.toInt()
    ),
    DRACULA(
        R.string.theme_skin_dracula,
        0xFFBD93F9.toInt(),
        0xFFFF79C6.toInt(),
        0xFF44475A.toInt(),
        0xFF282A36.toInt()
    ),
    CATPPUCCIN_MOCHA(
        R.string.theme_skin_catppuccin,
        0xFFCBA6F7.toInt(),
        0xFFF5C2E7.toInt(),
        0xFF313244.toInt(),
        0xFF1E1E2E.toInt()
    ),
    SOLARIZED_DARK(
        R.string.theme_skin_solarized,
        0xFF268BD2.toInt(),
        0xFF2AA198.toInt(),
        0xFF073642.toInt(),
        0xFF002B36.toInt()
    ),
    FOREST(
        R.string.theme_skin_forest,
        0xFF2E7D32.toInt(),
        0xFF81C784.toInt(),
        0xFF1B2E1E.toInt(),
        0xFF121F14.toInt()
    ),
    OCEAN(
        R.string.theme_skin_ocean,
        0xFF0277BD.toInt(),
        0xFF4FC3F7.toInt(),
        0xFF102A43.toInt(),
        0xFF0A1929.toInt()
    ),
    ROSE_PINE(
        R.string.theme_skin_rose_pine,
        0xFFEBBCBA.toInt(),
        0xFFC4A7E7.toInt(),
        0xFF26233A.toInt(),
        0xFF191724.toInt()
    ),
    CUSTOM(R.string.theme_skin_custom, null, null, null, null)
}

@Parcelize
data class CustomPalette(
    val primaryColor: Int = 0xFF3F51B5.toInt(),
    val accentColor: Int = 0xFFFF4081.toInt(),
    val surfaceColor: Int = 0xFF1E1E1E.toInt(),
    val backgroundColor: Int = 0xFF121212.toInt()
) : Parcelable

data class ActivePalette(
    val primaryColor: Int,
    val accentColor: Int,
    val surfaceColor: Int,
    val backgroundColor: Int
)
