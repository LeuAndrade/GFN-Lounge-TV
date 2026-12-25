package br.tv.prisma.cloud

import android.os.SystemClock
import android.view.MotionEvent
import android.view.PointerIcon
import android.view.View

/** Native focus target above both video paths. WebView never owns relative mouse input. */
class GameMouse(private val host: Main): View(host) {
    private val hiddenIcon = PointerIcon.getSystemIcon(host, PointerIcon.TYPE_NULL)
    private var wantCapture = false
    private var lastRequest = -1000L
    private val retry = Runnable { tryCapture() }

    init {
        visibility = GONE
        isFocusableInTouchMode = true
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        pointerIcon = hiddenIcon
    }

    override fun onResolvePointerIcon(event: MotionEvent, pointerIndex: Int) = hiddenIcon

    fun update(inGame: Boolean, relative: Boolean) {
        val changed = inGame != (visibility == VISIBLE)
        wantCapture = inGame && relative
        removeCallbacks(retry)
        if (changed) {
            visibility = if (inGame) VISIBLE else GONE
            host.root.gameCursorOnly = inGame
            host.emit("gameCursorOnly", inGame)
        }
        if (inGame && !hasFocus()) requestFocus()
        if (wantCapture) {
            if (changed) lastRequest = -1000L
            tryCapture()
            // Focus changes and Android's capture grant are asynchronous.
            if (!hasPointerCapture()) postDelayed(retry, 450)
        } else {
            if (changed || hasPointerCapture()) runCatching { releasePointerCapture() }
            if (changed && !inGame && host.hasWindowFocus()) host.ui.requestFocus()
        }
    }

    // An absolute mouse event after a dropped grant or a USB reconnect is
    // another opportunity. Don't continuously request capture on unsupported TVs.
    fun tryCapture() {
        if (!wantCapture || !isShown || !hasWindowFocus() || hasPointerCapture()) return
        val now = SystemClock.uptimeMillis()
        if (now - lastRequest < 400) return
        lastRequest = now
        if (hasFocus() || requestFocus()) runCatching { requestPointerCapture() }
    }

    override fun onPointerCaptureChange(hasCapture: Boolean) {
        super.onPointerCaptureChange(hasCapture)
        host.player?.lastX = Float.NaN
        if (hasCapture && !wantCapture) runCatching { releasePointerCapture() }
    }

    override fun onCapturedPointerEvent(event: MotionEvent): Boolean =
        wantCapture && host.player?.motion(event) == true
}
