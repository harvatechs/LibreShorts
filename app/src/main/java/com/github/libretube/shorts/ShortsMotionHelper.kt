package com.github.libretube.shorts

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.ImageView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible

/**
 * Motion, press feedback, safe-zone inset, and haptic helpers for LibreShorts.
 * Respects system Reduce Motion (ANIMATOR_DURATION_SCALE == 0).
 */
object ShortsMotionHelper {
    private val EASE_OUT = DecelerateInterpolator(1.8f)

    fun applySafeTopPadding(view: View, extraTopDp: Int = 8) {
        val extraPx = (extraTopDp * view.resources.displayMetrics.density).toInt()
        fun apply(topInset: Int) {
            val target = topInset + extraPx
            if (view.paddingTop != target) {
                view.setPadding(view.paddingLeft, target, view.paddingRight, view.paddingBottom)
            }
        }
        ViewCompat.getRootWindowInsets(view)?.let { rootInsets ->
            val top = rootInsets.getInsets(
                WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.displayCutout()
            ).top
            if (top > 0) apply(top)
        }
        ViewCompat.setOnApplyWindowInsetsListener(view) { _, insets ->
            val top = insets.getInsets(
                WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.displayCutout()
            ).top
            apply(top)
            insets
        }
        ViewCompat.requestApplyInsets(view)
    }

    fun applySafeBottomPadding(view: View, extraBottomDp: Int = 96) {
        val extraPx = (extraBottomDp * view.resources.displayMetrics.density).toInt()
        fun apply(bottomInset: Int) {
            val target = bottomInset + extraPx
            if (view.paddingBottom != target) {
                view.setPadding(view.paddingLeft, view.paddingTop, view.paddingRight, target)
            }
        }
        ViewCompat.getRootWindowInsets(view)?.let { rootInsets ->
            val bottom = rootInsets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            ).bottom
            apply(bottom)
        }
        ViewCompat.setOnApplyWindowInsetsListener(view) { _, insets ->
            val bottom = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            ).bottom
            apply(bottom)
            insets
        }
        ViewCompat.requestApplyInsets(view)
    }

    fun isReduceMotionEnabled(context: Context): Boolean {
        return runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }

    @SuppressLint("ClickableViewAccessibility")
    fun attachPressFeedback(view: View) {
        view.setOnTouchListener { v, event ->
            if (!isReduceMotionEnabled(v.context)) {
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        v.animate().cancel()
                        v.animate()
                            .scaleX(0.94f)
                            .scaleY(0.94f)
                            .setDuration(100L)
                            .setInterpolator(EASE_OUT)
                            .start()
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        v.animate().cancel()
                        v.animate()
                            .scaleX(1f)
                            .scaleY(1f)
                            .setDuration(130L)
                            .setInterpolator(EASE_OUT)
                            .start()
                    }
                }
            }
            false
        }
    }

    fun performLightHaptic(view: View) {
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
    }

    fun performConfirmHaptic(view: View) {
        val flag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.LONG_PRESS
        }
        view.performHapticFeedback(flag)
    }

    fun animateSwirlHeart(heartView: ImageView, x: Float, y: Float) {
        val reduceMotion = isReduceMotionEnabled(heartView.context)
        heartView.animate().cancel()
        heartView.x = x - heartView.width / 2f
        heartView.y = y - heartView.height / 2f
        heartView.isVisible = true

        if (reduceMotion) {
            heartView.scaleX = 1f
            heartView.scaleY = 1f
            heartView.alpha = 1f
            heartView.postDelayed({ heartView.isVisible = false }, 350L)
            return
        }

        heartView.scaleX = 0.85f
        heartView.scaleY = 0.85f
        heartView.alpha = 0f
        heartView.animate()
            .scaleX(1.15f)
            .scaleY(1.15f)
            .alpha(1f)
            .setDuration(140L)
            .setInterpolator(EASE_OUT)
            .withEndAction {
                heartView.animate()
                    .scaleX(1.3f)
                    .scaleY(1.3f)
                    .alpha(0f)
                    .setStartDelay(120L)
                    .setDuration(180L)
                    .withEndAction { heartView.isVisible = false }
                    .start()
            }
            .start()
    }
}
