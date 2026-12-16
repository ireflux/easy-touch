package dev.luna.easytouch.overlay

import android.content.Context
import android.graphics.Rect
import android.os.Build
import android.view.WindowInsets
import android.view.WindowManager

data class ScreenGeometry(
    val width: Int,
    val height: Int,
    val leftInset: Int,
    val topInset: Int,
    val rightInset: Int,
    val bottomInset: Int,
) {
    companion object {
        fun read(context: Context, windowManager: WindowManager): ScreenGeometry {
            val fallback = ScreenGeometry(
                width = context.resources.displayMetrics.widthPixels,
                height = context.resources.displayMetrics.heightPixels,
                leftInset = 0,
                topInset = dimension(context, "status_bar_height"),
                rightInset = 0,
                bottomInset = dimension(context, "navigation_bar_height"),
            )
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return fallback

            return try {
                val metrics = windowManager.currentWindowMetrics
                val bounds: Rect = metrics.bounds
                val insets = metrics.windowInsets.getInsetsIgnoringVisibility(
                    WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
                )
                ScreenGeometry(
                    width = bounds.width().takeIf { it > 0 } ?: fallback.width,
                    height = bounds.height().takeIf { it > 0 } ?: fallback.height,
                    leftInset = insets.left,
                    topInset = if (insets.top > 0) insets.top else fallback.topInset,
                    rightInset = insets.right,
                    bottomInset = if (insets.bottom > 0) insets.bottom else fallback.bottomInset,
                )
            } catch (_: Exception) {
                fallback
            }
        }

        // Fallback for API < 30 where real WindowMetrics/insets are unavailable.
        @Suppress("DiscouragedApi")
        private fun dimension(context: Context, name: String): Int {
            val id = context.resources.getIdentifier(name, "dimen", "android")
            return if (id > 0) context.resources.getDimensionPixelSize(id) else 0
        }
    }
}
