package com.minimal.launcher

import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/**
 * A minute of guided breathing: a circle that grows as you breathe in (4s) and shrinks as you
 * breathe out (6s), six times. No sound. Tap anywhere or press back to stop early.
 */
class BreatheActivity : AppCompatActivity() {

    private val handler = Handler(Looper.getMainLooper())
    private var breaths = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        Theme.init(this)
        super.onCreate(savedInstanceState)
        Theme.update(this)

        val d = resources.displayMetrics.density
        fun dp(v: Int) = (v * d).toInt()
        fun text(size: Float, color: Int) = TextView(this).apply {
            textSize = size; setTextColor(color); gravity = Gravity.CENTER; typeface = Typeface.MONOSPACE
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(getColor(R.color.bg))
            setOnClickListener { finish() }
        }
        val circle = BreathingView(this)
        val phase = text(14f, getColor(R.color.grey_text))
        val hint = text(11f, getColor(R.color.grey_mid)).apply { text = str(R.string.breathe_tap_to_stop) }
        circle.onPhase = { inhale ->
            if (inhale) breaths++
            if (breaths > 6) {
                // The minute is up
                phase.text = ""
                handler.postDelayed({ finish() }, 600)
            } else {
                phase.animate().alpha(0f).setDuration(250).withEndAction {
                    phase.text = str(if (inhale) R.string.breathe_in else R.string.breathe_out)
                    phase.animate().alpha(1f).setDuration(400).start()
                }.start()
            }
        }
        root.addView(circle, LinearLayout.LayoutParams(dp(260), dp(260)).apply { bottomMargin = dp(40) })
        root.addView(phase)
        root.addView(hint, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(48) })
        setContentView(root)
        FontManager.applyTo(root, FontManager.getTypeface(this), FontManager.sizeMultiplier(this))
    }

    override fun onStop() {
        super.onStop()
        if (!isFinishing) finish()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    @Suppress("DEPRECATION")
    override fun finish() {
        super.finish()
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
    }
}
