package com.minimal.launcher

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.os.SystemClock
import android.util.AttributeSet
import android.view.View
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min

/**
 * A circle that slowly grows (breathe in) and shrinks (breathe out). Thin outline, faint fill, in the
 * theme's foreground colour. Runs while it is on screen.
 */
class BreathingView @JvmOverloads constructor(ctx: Context, attrs: AttributeSet? = null) : View(ctx, attrs) {

    var inhaleMs = 4000L
    var exhaleMs = 6000L

    /** Called when the breath turns: true as breathing in starts, false as breathing out starts. */
    var onPhase: ((inhale: Boolean) -> Unit)? = null

    private var start = 0L
    private var lastInhale: Boolean? = null

    private val density = resources.displayMetrics.density
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1.5f * density }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val core = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        start = SystemClock.uptimeMillis()
        lastInhale = null
    }

    /** 0 (smallest) to 1 (largest), eased so it slows at both ends like a real breath. */
    private fun size(now: Long): Float {
        val cycle = inhaleMs + exhaleMs
        val t = (now - start) % cycle
        val inhale = t < inhaleMs
        if (inhale != lastInhale) { lastInhale = inhale; onPhase?.invoke(inhale) }
        val k = if (inhale) t.toFloat() / inhaleMs else 1f - (t - inhaleMs).toFloat() / exhaleMs
        return (1f - cos(k * PI.toFloat())) / 2f
    }

    override fun onDraw(canvas: Canvas) {
        val s = size(SystemClock.uptimeMillis())
        val max = min(width, height) / 2f - ring.strokeWidth
        val r = max * (0.35f + 0.65f * s)
        val cx = width / 2f
        val cy = height / 2f
        val fg = Theme.fg
        fill.color = fg; fill.alpha = (14 + 22 * s).toInt()
        ring.color = fg; ring.alpha = (90 + 120 * s).toInt()
        core.color = fg; core.alpha = 200
        canvas.drawCircle(cx, cy, r, fill)
        canvas.drawCircle(cx, cy, r, ring)
        canvas.drawCircle(cx, cy, 2.5f * density, core)
        postInvalidateOnAnimation()
    }
}
