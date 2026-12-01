/*
 * Copyright (c) 2026 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.ui

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.dynamicanimation.animation.DynamicAnimation
import androidx.dynamicanimation.animation.FloatPropertyCompat
import androidx.dynamicanimation.animation.SpringAnimation
import androidx.dynamicanimation.animation.SpringForce

/**
 * Material 3 Expressive (M3E) spring physics tokens and haptic feedback vocabulary.
 */
object M3eMotion {
    // Spatial Fast (Selection, Checkbox, Chip toggle)
    const val SPATIAL_FAST_DAMPING = 0.75f
    const val SPATIAL_FAST_STIFFNESS = 1400f

    // Spatial Default (FAB Menu expand, Bottom Sheet, Card morph)
    const val SPATIAL_DEFAULT_DAMPING = 0.8f
    const val SPATIAL_DEFAULT_STIFFNESS = 500f

    // Effects Default (Color crossfade, Scrim alpha)
    const val EFFECTS_DEFAULT_DAMPING = 1.0f
    const val EFFECTS_DEFAULT_STIFFNESS = 1600f

    fun springScale(
        view: View,
        targetScale: Float,
        dampingRatio: Float = SPATIAL_FAST_DAMPING,
        stiffness: Float = SPATIAL_FAST_STIFFNESS
    ) {
        animateSpring(view, DynamicAnimation.SCALE_X, targetScale, dampingRatio, stiffness)
        animateSpring(view, DynamicAnimation.SCALE_Y, targetScale, dampingRatio, stiffness)
    }

    fun springTranslationY(
        view: View,
        targetTranslationY: Float,
        dampingRatio: Float = SPATIAL_DEFAULT_DAMPING,
        stiffness: Float = SPATIAL_DEFAULT_STIFFNESS,
        onEnd: (() -> Unit)? = null
    ) {
        val anim = animateSpring(
            view, DynamicAnimation.TRANSLATION_Y, targetTranslationY, dampingRatio, stiffness
        )
        if (onEnd != null) {
            anim.addEndListener(object : DynamicAnimation.OnAnimationEndListener {
                override fun onAnimationEnd(
                    animation: DynamicAnimation<*>?,
                    canceled: Boolean,
                    value: Float,
                    velocity: Float
                ) {
                    anim.removeEndListener(this)
                    if (!canceled) {
                        onEnd()
                    }
                }
            })
        }
    }

    fun animateSpring(
        view: View,
        property: FloatPropertyCompat<View>,
        finalPosition: Float,
        dampingRatio: Float = SPATIAL_DEFAULT_DAMPING,
        stiffness: Float = SPATIAL_DEFAULT_STIFFNESS
    ): SpringAnimation =
        SpringAnimation(view, property, finalPosition).apply {
            spring = SpringForce(finalPosition).apply {
                this.dampingRatio = dampingRatio
                this.stiffness = stiffness
            }
            start()
        }

    fun performLongPressHaptic(view: View) {
        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }

    fun performSegmentTickHaptic(view: View) {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            HapticFeedbackConstants.SEGMENT_TICK
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        view.performHapticFeedback(constant)
    }

    fun performConfirmHaptic(view: View) {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.VIRTUAL_KEY
        }
        view.performHapticFeedback(constant)
    }

    fun performRejectHaptic(view: View) {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.REJECT
        } else {
            HapticFeedbackConstants.LONG_PRESS
        }
        view.performHapticFeedback(constant)
    }
}
