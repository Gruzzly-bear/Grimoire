package com.grimoire.app.reader

import android.content.Context
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.ViewConfiguration
import android.widget.FrameLayout
import kotlin.math.abs

/** Waits for horizontal intent, then takes the gesture before the EPUB WebView can turn it. */
internal class ReaderGestureContainer(context: Context) : FrameLayout(context) {
    var canCapturePageDrag: (() -> Boolean)? = null
    var capturePageEdgesOnDown: (() -> Boolean)? = null
    var onPointerDown: ((x: Float, y: Float) -> Unit)? = null
    var onPointerFinished: (() -> Unit)? = null
    var onPageDragStarted: ((startX: Float, startY: Float, dx: Float, dy: Float) -> Unit)? = null
    var onPageDragMoved: ((x: Float, y: Float, dx: Float, dy: Float) -> Unit)? = null
    var onPageDragEnded: ((dx: Float, dy: Float, velocityX: Float, cancelled: Boolean) -> Unit)? = null
    var onPageEdgeTapped: ((x: Float) -> Unit)? = null

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private var startX = 0f
    private var startY = 0f
    private var downTime = 0L
    private var captured = false
    private var edgeTapPending = false
    private var edgeTapEligible = false
    private var pageDragStarted = false
    private var velocityTracker: VelocityTracker? = null

    override fun onInterceptTouchEvent(event: MotionEvent): Boolean {
        if (canCapturePageDrag?.invoke() != true) return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                startX = event.x
                startY = event.y
                onPointerDown?.invoke(startX, startY)
                downTime = event.eventTime
                captured = false
                edgeTapPending = false
                edgeTapEligible = false
                pageDragStarted = false
                velocityTracker?.recycle()
                velocityTracker = VelocityTracker.obtain().also { it.addMovement(event) }
                // Keep the capture zone aligned with the reader's 15% edge
                // tap zone so Readium never also sees the same edge gesture.
                val edgeWidth = width * 0.15f
                if (capturePageEdgesOnDown?.invoke() == true && (event.x <= edgeWidth || event.x >= width - edgeWidth)) {
                    captured = true
                    edgeTapPending = true
                    edgeTapEligible = true
                    return true
                }
                return false
            }
            MotionEvent.ACTION_MOVE -> {
                velocityTracker?.addMovement(event)
                val dx = event.x - startX
                val dy = event.y - startY
                if (event.eventTime - downTime < ViewConfiguration.getLongPressTimeout() &&
                    abs(dx) > touchSlop && abs(dx) > abs(dy)
                ) {
                    captured = true
                    pageDragStarted = true
                    onPageDragStarted?.invoke(startX, startY, dx, dy)
                    return true
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                onPointerFinished?.invoke()
                velocityTracker?.recycle()
                velocityTracker = null
            }
        }
        return false
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!captured) return super.onTouchEvent(event)
        velocityTracker?.addMovement(event)
        val dx = event.x - startX
        val dy = event.y - startY
        when (event.actionMasked) {
            MotionEvent.ACTION_MOVE -> {
                if (edgeTapPending && abs(dx) > touchSlop && abs(dx) > abs(dy)) {
                    edgeTapPending = false
                    edgeTapEligible = false
                    pageDragStarted = true
                    onPageDragStarted?.invoke(startX, startY, dx, dy)
                } else if (edgeTapPending && (abs(dx) > touchSlop || abs(dy) > touchSlop ||
                        event.eventTime - downTime >= ViewConfiguration.getLongPressTimeout())
                ) {
                    // A held edge press is not a tap. Leave it inert until a
                    // horizontal swipe claims it, so long-pressing cannot turn.
                    edgeTapEligible = false
                }
                if (pageDragStarted) onPageDragMoved?.invoke(event.x, event.y, dx, dy)
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                velocityTracker?.computeCurrentVelocity(1000)
                val velocityX = velocityTracker?.xVelocity ?: 0f
                val wasQuickStationaryTap = edgeTapPending && edgeTapEligible &&
                    event.actionMasked == MotionEvent.ACTION_UP &&
                    event.eventTime - downTime < ViewConfiguration.getLongPressTimeout() &&
                    abs(dx) <= touchSlop && abs(dy) <= touchSlop
                if (wasQuickStationaryTap) {
                    performClick()
                    onPageEdgeTapped?.invoke(startX)
                }
                else if (pageDragStarted) onPageDragEnded?.invoke(dx, dy, velocityX, event.actionMasked == MotionEvent.ACTION_CANCEL)
                captured = false
                edgeTapPending = false
                edgeTapEligible = false
                pageDragStarted = false
                velocityTracker?.recycle()
                velocityTracker = null
            }
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }
}
