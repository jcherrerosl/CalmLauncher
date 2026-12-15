package com.minimal.launcher

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.util.AttributeSet
import android.util.TypedValue
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator
import kotlin.math.abs
import kotlin.math.exp

/**
 * A-Z strip on the right of all apps: put a finger on the right edge and slide up or down to jump to
 * the first app starting with that letter. While touching, the letters near the finger bend away from
 * it in a wave, grow and brighten, and a bubble shows the current letter. Only letters that have apps
 * are drawn, so every one of them goes somewhere.
 *
 * The view covers the whole list so the wave can be drawn over it, but only touches that start in the
 * strip on the right edge are taken; everything else goes through to the list.
 */
class AlphabetScrubber @JvmOverloads constructor(ctx: Context, attrs: AttributeSet? = null) : View(ctx, attrs) {

    /** Called with the adapter position of the first app under the touched letter. */
    var onJump: ((Int) -> Unit)? = null

    private var letters: List<Char> = emptyList()
    private var positions: List<Int> = emptyList()
    private var active = -1

    private fun dp(v: Float) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, resources.displayMetrics)
    private fun sp(v: Float) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, resources.displayMetrics)

    /** Width of the strip on the right that takes touches. */
    private val touchZone = dp(36f)
    /** Letter centres sit this far in from the right edge at rest. */
    private val restInset = dp(12f)
    /** How far the letter under the finger moves left at full wave. */
    private val waveReach = dp(64f)
    /** Spread of the wave along the strip. */
    private val waveSpread = dp(52f)
    private val bubbleRadius = dp(30f)
    /** Gap between the peak of the wave and the bubble. */
    private val bubbleGap = dp(28f)

    private val baseTextSize = sp(10f)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; textSize = baseTextSize }
    private val bubblePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bubbleText = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; textSize = sp(26f); isFakeBoldText = true }

    private val idle get() = if (Theme.light) Color.parseColor("#FF707070") else Color.parseColor("#FF808080")

    /** 0 at rest, 1 while a finger is on the strip; animated in and out. */
    private var wave = 0f
    private var fingerY = 0f
    private var animator: ValueAnimator? = null

    init { contentDescription = "jump to letter" }

    fun setTypeface(tf: Typeface) {
        paint.typeface = tf
        bubbleText.typeface = Typeface.create(tf, Typeface.BOLD)
        invalidate()
    }

    /** [labels] in list order; a section starts wherever the first letter changes. Digits and symbols share "#". */
    fun setLabels(labels: List<String>) {
        val l = mutableListOf<Char>(); val p = mutableListOf<Int>()
        labels.forEachIndexed { i, label ->
            val c = label.firstOrNull()?.uppercaseChar()?.takeIf { it in 'A'..'Z' } ?: '#'
            if (c !in l) { l += c; p += i }
        }
        letters = l; positions = p; active = -1
        invalidate()
    }

    val hasLetters get() = letters.size > 1

    /** Letters are at most 22dp apart and squeeze together on short screens. */
    private fun rowHeight(): Float {
        val usable = (height - paddingTop - paddingBottom).toFloat()
        return minOf(dp(22f), usable / letters.size.coerceAtLeast(1))
    }

    private fun top(step: Float) = paddingTop + ((height - paddingTop - paddingBottom) - step * letters.size) / 2f

    /** How strongly the wave lifts a letter whose centre is at [y]: 1 under the finger, fading to 0. */
    private fun bell(y: Float): Float {
        val d = (y - fingerY) / waveSpread
        return exp(-d * d / 2f) * wave
    }

    override fun onDraw(canvas: Canvas) {
        if (letters.isEmpty()) return
        val step = rowHeight()
        val top = top(step)
        val restX = width - restInset
        val fg = Theme.fg
        letters.forEachIndexed { i, c ->
            val y = top + step * i + step / 2f
            val b = bell(y)
            paint.textSize = baseTextSize * (1f + 0.9f * b)
            paint.color = blend(idle, fg, if (i == active) maxOf(b, wave) else b)
            paint.isFakeBoldText = i == active && wave > 0f
            val x = restX - waveReach * b
            canvas.drawText(c.toString(), x, y - (paint.descent() + paint.ascent()) / 2f, paint)
        }

        // The bubble with the current letter, left of the wave's peak
        if (active >= 0 && wave > 0.01f) {
            val r = bubbleRadius * (0.6f + 0.4f * wave)
            val cx = restX - waveReach * wave - bubbleGap - r
            val cy = fingerY.coerceIn(r + paddingTop, height - r - paddingBottom)
            bubblePaint.color = fg
            bubblePaint.alpha = (255 * wave).toInt()
            canvas.drawCircle(cx, cy, r, bubblePaint)
            bubbleText.color = Theme.bg
            bubbleText.alpha = (255 * wave).toInt()
            bubbleText.textSize = sp(26f) * (0.6f + 0.4f * wave)
            canvas.drawText(letters[active].toString(), cx, cy - (bubbleText.descent() + bubbleText.ascent()) / 2f, bubbleText)
        }
    }

    private fun blend(from: Int, to: Int, t: Float): Int {
        val k = t.coerceIn(0f, 1f)
        fun ch(shift: Int) = (((from shr shift) and 0xFF) + (((to shr shift) and 0xFF) - ((from shr shift) and 0xFF)) * k).toInt()
        return Color.argb(ch(24), ch(16), ch(8), ch(0))
    }

    private fun animateWave(to: Float, after: (() -> Unit)? = null) {
        animator?.cancel()
        animator = ValueAnimator.ofFloat(wave, to).apply {
            duration = (180 * abs(to - wave)).toLong().coerceAtLeast(1)
            interpolator = DecelerateInterpolator()
            addUpdateListener { wave = it.animatedValue as Float; invalidate() }
            if (after != null) addListener(object : android.animation.AnimatorListenerAdapter() {
                override fun onAnimationEnd(a: android.animation.Animator) { if (wave == to) after() }
            })
            start()
        }
    }

    private fun track(y: Float) {
        fingerY = y
        val step = rowHeight()
        val i = ((y - top(step)) / step).toInt().coerceIn(0, letters.size - 1)
        if (i != active) {
            active = i
            performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            onJump?.invoke(positions[i])
        }
        invalidate()
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (letters.isEmpty()) return false
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                // Only the strip on the right edge; the rest of the list scrolls and taps as usual
                if (e.x < width - touchZone) return false
                parent?.requestDisallowInterceptTouchEvent(true)
                track(e.y)
                animateWave(1f)
            }
            MotionEvent.ACTION_MOVE -> track(e.y)
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> animateWave(0f) { active = -1; invalidate() }
        }
        return true
    }

    override fun onDetachedFromWindow() {
        animator?.cancel()
        super.onDetachedFromWindow()
    }
}
