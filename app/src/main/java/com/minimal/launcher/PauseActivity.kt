package com.minimal.launcher

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.content.pm.LauncherApps
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity

/**
 * Shown instead of opening an app marked as distracting: a breathing circle and a short wait before
 * "open" can be pressed. "back", or leaving, goes home without opening it.
 */
class PauseActivity : AppCompatActivity() {

    companion object {
        private const val EXTRA_COMPONENT = "component"
        private const val EXTRA_USER = "user"
        private const val EXTRA_KEY = "key"
        private const val EXTRA_LABEL = "label"

        @Suppress("DEPRECATION")
        fun start(from: Activity, app: AppInfo) {
            from.startActivity(Intent(from, PauseActivity::class.java)
                .putExtra(EXTRA_COMPONENT, app.component)
                .putExtra(EXTRA_USER, app.user)
                .putExtra(EXTRA_KEY, app.key)
                .putExtra(EXTRA_LABEL, app.label))
            from.overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private var left = 0
    private lateinit var waitText: TextView
    private lateinit var openBtn: TextView
    private var opened = false

    private val tick = object : Runnable {
        override fun run() {
            if (left <= 0) {
                waitText.text = str(R.string.pause_still_want)
                openBtn.isEnabled = true
                openBtn.animate().alpha(1f).setDuration(300).start()
                return
            }
            waitText.text = str(R.string.pause_breathe_n, left)
            left--
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        Theme.init(this)
        super.onCreate(savedInstanceState)
        Theme.update(this)

        val component = intentParcel<ComponentName>(EXTRA_COMPONENT)
        val user = intentParcel<UserHandle>(EXTRA_USER)
        val key = intent.getStringExtra(EXTRA_KEY)
        val label = intent.getStringExtra(EXTRA_LABEL) ?: ""
        if (component == null || user == null || key == null) { finish(); return }

        val d = resources.displayMetrics.density
        fun dp(v: Int) = (v * d).toInt()
        fun text(size: Float, color: Int) = TextView(this).apply {
            textSize = size; setTextColor(color); gravity = Gravity.CENTER; typeface = android.graphics.Typeface.MONOSPACE
        }

        val opens = Calm.opensToday(this, key)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(getColor(R.color.bg))
            setPadding(dp(32), dp(32), dp(32), dp(32))
        }
        root.addView(BreathingView(this), LinearLayout.LayoutParams(dp(220), dp(220)).apply { bottomMargin = dp(36) })
        root.addView(text(18f, getColor(R.color.fg)).apply { text = str(R.string.pause_open_app, label.lowercase()) })
        waitText = text(13f, getColor(R.color.grey_dim))
        root.addView(waitText, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) })
        if (opens > 0) root.addView(text(11f, getColor(R.color.grey_mid)).apply {
            text = resources.getQuantityString(R.plurals.pause_opened_today, opens, opens)
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(6) })

        val buttons = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        fun button(t: String, color: Int, onClick: () -> Unit) = text(15f, color).apply {
            text = t
            setPadding(dp(20), dp(12), dp(20), dp(12))
            setBackgroundResource(R.drawable.ripple_borderless)
            isClickable = true; isFocusable = true
            setOnClickListener { onClick() }
        }
        buttons.addView(button(str(R.string.pause_back), getColor(R.color.fg)) { finish() })
        openBtn = button(str(R.string.pause_open), getColor(R.color.grey_dim)) { open(component, user, key, label) }.apply {
            isEnabled = false; alpha = 0.25f
        }
        buttons.addView(openBtn)
        root.addView(buttons, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(40) })

        setContentView(root)
        FontManager.applyTo(root, FontManager.getTypeface(this), FontManager.sizeMultiplier(this))

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = finish()
        })

        left = Calm.pauseFor(this, key)
        tick.run()
    }

    private inline fun <reified T : android.os.Parcelable> intentParcel(name: String): T? =
        if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(name, T::class.java)
        else @Suppress("DEPRECATION") intent.getParcelableExtra(name)

    private fun open(component: ComponentName, user: UserHandle, key: String, label: String) {
        if (opened) return
        opened = true
        Calm.recordOpen(this, key)
        try { getSystemService(LauncherApps::class.java).startMainActivity(component, user, null, null) }
        catch (_: Exception) { Toast.makeText(this, str(R.string.can_t_open, label), Toast.LENGTH_SHORT).show() }
        finish()
    }

    // Leaving (home, another app) cancels: nothing opens later on its own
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
