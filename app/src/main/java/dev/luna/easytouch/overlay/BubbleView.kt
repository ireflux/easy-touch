package dev.luna.easytouch.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.accessibility.AccessibilityNodeInfo
import androidx.core.content.ContextCompat
import dev.luna.easytouch.R
import kotlin.math.hypot
import kotlin.math.roundToInt

class BubbleView(context: Context) : View(context) {

    private val density = resources.displayMetrics.density
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()

    /**
     * The original EasyTouch bubble asset is a 96x96 image whose visibly opaque ball
     * (white core plus soft grey rim) spans 76px. bubbleDiameter is the on-screen
     * diameter of that ball, so the drawable is scaled up by 96/76.
     */
    private val bubbleDrawable: Drawable? = ContextCompat.getDrawable(context, R.drawable.ic_bubble)

    private var downRawX = 0f
    private var downRawY = 0f
    private var lastRawX = 0f
    private var lastRawY = 0f
    private var dragging = false
    private var longPressed = false

    var bubbleDiameter: Float = 52f * density
        set(value) {
            field = value
            requestLayout()
            invalidate()
        }

    var active: Boolean = false
        set(value) {
            if (field == value) return
            field = value
            contentDescription = context.getString(
                if (value) R.string.bubble_close_description else R.string.bubble_open_description
            )
        }

    var hapticsEnabled: Boolean = true

    var onTap: (() -> Unit)? = null
    var onLongPress: (() -> Unit)? = null
    var onDragStart: (() -> Unit)? = null
    var onDrag: ((dx: Float, dy: Float) -> Unit)? = null
    var onDragEnd: (() -> Unit)? = null

    private val longPressRunnable = Runnable {
        if (!dragging) {
            longPressed = true
            if (hapticsEnabled) performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
            animateScale(0.94f)
            onLongPress?.invoke()
        }
    }

    init {
        isClickable = true
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        contentDescription = context.getString(R.string.bubble_open_description)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val size = (bubbleDiameter * DRAWABLE_SCALE).roundToInt()
        setMeasuredDimension(size, size)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val drawable = bubbleDrawable ?: return
        drawable.setBounds(0, 0, width, height)
        drawable.draw(canvas)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downRawX = event.rawX
                downRawY = event.rawY
                lastRawX = event.rawX
                lastRawY = event.rawY
                dragging = false
                longPressed = false
                animateScale(0.94f)
                postDelayed(longPressRunnable, ViewConfiguration.getLongPressTimeout().toLong())
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                if (longPressed) return true
                val totalX = event.rawX - downRawX
                val totalY = event.rawY - downRawY
                if (!dragging && hypot(totalX, totalY) > touchSlop) {
                    dragging = true
                    removeCallbacks(longPressRunnable)
                    animateScale(1f)
                    onDragStart?.invoke()
                }
                if (dragging) {
                    val stepX = event.rawX - lastRawX
                    val stepY = event.rawY - lastRawY
                    lastRawX = event.rawX
                    lastRawY = event.rawY
                    onDrag?.invoke(stepX, stepY)
                }
                return true
            }

            MotionEvent.ACTION_UP -> {
                removeCallbacks(longPressRunnable)
                if (!dragging && !longPressed) {
                    performClick()
                }
                if (dragging) onDragEnd?.invoke()
                animateScale(1f)
                dragging = false
                longPressed = false
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                removeCallbacks(longPressRunnable)
                if (dragging) onDragEnd?.invoke()
                animateScale(1f)
                dragging = false
                longPressed = false
                return true
            }
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        if (hapticsEnabled) performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
        onTap?.invoke()
        return true
    }

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        if (onLongPress != null) {
            info.isLongClickable = true
            info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_LONG_CLICK)
        }
    }

    override fun performAccessibilityAction(action: Int, arguments: Bundle?): Boolean {
        if (action == AccessibilityNodeInfo.ACTION_LONG_CLICK && onLongPress != null) {
            if (hapticsEnabled) performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            onLongPress?.invoke()
            return true
        }
        return super.performAccessibilityAction(action, arguments)
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(longPressRunnable)
        super.onDetachedFromWindow()
    }

    private fun animateScale(scale: Float) {
        animate().scaleX(scale).scaleY(scale).setDuration(120).start()
    }

    companion object {
        /** 76px of the original 96px asset is the visible ball (white core + rim). */
        const val DRAWABLE_SCALE = 96f / 76f
    }
}
