package dev.luna.easytouch.util

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

@Composable
fun rememberHaptics(enabled: Boolean): () -> Unit {
    val view = LocalView.current
    return remember(enabled, view) {
        {
            if (enabled) {
                view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
            }
        }
    }
}

fun View.hapticIf(enabled: Boolean) {
    if (enabled) performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
}
