package com.minimal.launcher

import android.annotation.SuppressLint
import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * The widgets panel: a scrolling column of the user's widgets, opened with a gesture
 * (swipe left by default). Swipe right or back to go home. Long press a widget to resize,
 * move or remove it.
 */
class WidgetsActivity : AppCompatActivity() {

    companion object {
        private const val HOST_ID = 0x4D53 // "MS"
        private const val REQ_BIND = 1
        private const val REQ_CONFIGURE = 2
        private const val STEP_DP = 40
        private const val MIN_DP = 60
        private const val MAX_DP = 640

        /** Opens the panel from the home screen, sliding in from the right. */
        @Suppress("DEPRECATION")
        fun open(from: Activity) {
            from.startActivity(Intent(from, WidgetsActivity::class.java))
            from.overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
        }
    }

    private lateinit var awm: AppWidgetManager
    private lateinit var host: AppWidgetHost
    private lateinit var list: LinearLayout
    private lateinit var empty: TextView
    private lateinit var root: View

    /** The widget being bound or configured right now. */
    private var pendingId = AppWidgetManager.INVALID_APPWIDGET_ID

    // Swipe right to go home
    private var startX = 0f
    private var startY = 0f
    private var swiping = false
    private val swipeThreshold by lazy { 64 * resources.displayMetrics.density }

    override fun onCreate(savedInstanceState: Bundle?) {
        Theme.init(this)
        super.onCreate(savedInstanceState)
        Theme.update(this)
        setContentView(R.layout.activity_widgets)

        awm = AppWidgetManager.getInstance(this)
        host = object : AppWidgetHost(applicationContext, HOST_ID) {
            override fun onCreateView(context: Context, appWidgetId: Int, appWidget: AppWidgetProviderInfo?): AppWidgetHostView =
                LongPressHostView(context)
        }
        root = findViewById(R.id.widgetsRoot)
        list = findViewById(R.id.widgetsList)
        empty = findViewById(R.id.widgetsEmpty)
        findViewById<View>(R.id.backBtn).setOnClickListener { finish() }
        findViewById<View>(R.id.addWidgetBtn).setOnClickListener { pickProvider() }

        pendingId = savedInstanceState?.getInt("pending", AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        FontManager.applyTo(root, FontManager.getTypeface(this), FontManager.sizeMultiplier(this))
        render()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("pending", pendingId)
    }

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        Theme.update(this)
        render() // New width: widgets re-measure and get their new size
    }

    override fun onStart() {
        super.onStart()
        try { host.startListening() } catch (_: Exception) {}
    }

    override fun onStop() {
        super.onStop()
        try { host.stopListening() } catch (_: Exception) {}
    }

    @Suppress("DEPRECATION")
    override fun finish() {
        super.finish()
        overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right)
    }

    // --- Swipe right → home. Watches every touch, takes over only a clear horizontal swipe ---

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> { startX = ev.rawX; startY = ev.rawY; swiping = false }
            MotionEvent.ACTION_MOVE -> if (!swiping) {
                val dx = ev.rawX - startX
                val dy = ev.rawY - startY
                if (dx > swipeThreshold && dx > abs(dy) * 2) {
                    swiping = true
                    val cancel = MotionEvent.obtain(ev).apply { action = MotionEvent.ACTION_CANCEL }
                    super.dispatchTouchEvent(cancel)
                    cancel.recycle()
                    finish()
                    return true
                }
            }
        }
        if (swiping) return true
        return super.dispatchTouchEvent(ev)
    }

    // --- Showing the widgets ---

    private fun dp(v: Int) = (v * resources.displayMetrics.density).roundToInt()

    private fun render() {
        list.removeAllViews()
        val ids = Prefs.widgetIds(this).filter { id ->
            // A widget whose app was uninstalled has no info any more: drop it
            (awm.getAppWidgetInfo(id) != null).also { if (!it) { Prefs.removeWidget(this, id); host.deleteAppWidgetId(id) } }
        }
        empty.visibility = if (ids.isEmpty()) View.VISIBLE else View.GONE
        findViewById<View>(R.id.widgetsScroll).visibility = if (ids.isEmpty()) View.GONE else View.VISIBLE
        ids.forEach { addWidgetView(it) }
    }

    private fun defaultHeightDp(info: AppWidgetProviderInfo): Int {
        val d = resources.displayMetrics.density
        return (info.minHeight / d).roundToInt().coerceIn(MIN_DP + STEP_DP, MAX_DP)
    }

    private fun heightDp(id: Int, info: AppWidgetProviderInfo) =
        Prefs.widgetHeight(this, id).takeIf { it > 0 } ?: defaultHeightDp(info)

    private fun addWidgetView(id: Int) {
        val info = awm.getAppWidgetInfo(id) ?: return
        val view = try { host.createView(applicationContext, id, info) } catch (_: Exception) { return }
        view.setAppWidget(id, info)
        (view as? LongPressHostView)?.onLongPress = { showWidgetMenu(id) }
        val h = heightDp(id, info)
        val frame = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(h)).apply {
                topMargin = dp(8); bottomMargin = dp(8)
            }
            addView(view, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        }
        list.addView(frame)
        reportSize(id, h)
    }

    /** Tells the widget how much space it has, so it can pick a matching layout. */
    private fun reportSize(id: Int, heightDp: Int) {
        val widthDp = ((resources.displayMetrics.widthPixels / resources.displayMetrics.density) - 24).roundToInt()
        try {
            awm.updateAppWidgetOptions(id, Bundle().apply {
                putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, widthDp)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, widthDp)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, heightDp)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, heightDp)
            })
        } catch (_: Exception) {}
    }

    // --- Long press menu ---

    private fun showWidgetMenu(id: Int) {
        val info = awm.getAppWidgetInfo(id) ?: return
        val ids = Prefs.widgetIds(this)
        val pos = ids.indexOf(id)
        val actions = mutableListOf<Pair<String, () -> Unit>>()
        val h = heightDp(id, info)
        if (h < MAX_DP) actions += str(R.string.widget_taller) to { setHeight(id, h + STEP_DP) }
        if (h > MIN_DP) actions += str(R.string.widget_shorter) to { setHeight(id, h - STEP_DP) }
        if (pos > 0) actions += str(R.string.widget_move_up) to { Prefs.moveWidget(this, id, -1); render() }
        if (pos in 0 until ids.size - 1) actions += str(R.string.widget_move_down) to { Prefs.moveWidget(this, id, 1); render() }
        actions += str(R.string.widget_remove) to {
            Prefs.removeWidget(this, id)
            host.deleteAppWidgetId(id)
            render()
        }
        MinimalDialog.options(this, title = info.loadLabel(packageManager).lowercase(),
            subtitle = AppRepository.labelFor(this, info.provider.packageName).lowercase(),
            items = actions.map { it.first }.toTypedArray()) { i -> actions[i].second() }
    }

    private fun setHeight(id: Int, h: Int) {
        Prefs.setWidgetHeight(this, id, h.coerceIn(MIN_DP, MAX_DP))
        render()
    }

    // --- Adding a widget: pick an app, then one of its widgets ---

    private fun pickProvider() {
        val providers = try { awm.installedProviders } catch (_: Exception) { emptyList() }
            .filter { it.widgetCategory and AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN != 0 }
        if (providers.isEmpty()) { toast(str(R.string.no_widgets_installed)); return }
        val byApp = providers.groupBy { it.provider.packageName }
            .toList()
            .sortedBy { AppRepository.labelFor(this, it.first).lowercase() }
        val icons = byApp.map { (pkg, _) -> try { packageManager.getApplicationIcon(pkg) } catch (_: Exception) { null } }
        MinimalDialog.options(this, title = str(R.string.add_widget).removePrefix("+ "),
            subtitle = str(R.string.pick_app_widgets),
            items = byApp.map { AppRepository.labelFor(this, it.first).lowercase() }.toTypedArray(),
            trailing = byApp.map { it.second.size.toString() }.toTypedArray(),
            iconDrawables = icons) { i ->
            val (pkg, list) = byApp[i]
            if (list.size == 1) bind(list[0]) else pickWidget(pkg, list)
        }
    }

    private fun pickWidget(pkg: String, providers: List<AppWidgetProviderInfo>) {
        val sorted = providers.sortedBy { it.loadLabel(packageManager).lowercase() }
        val d = resources.displayMetrics.density
        MinimalDialog.options(this, title = AppRepository.labelFor(this, pkg).lowercase(),
            subtitle = str(R.string.n_widgets, sorted.size),
            items = sorted.map { it.loadLabel(packageManager).lowercase() }.toTypedArray(),
            trailing = sorted.map { p ->
                // Rough home screen cells (about 70dp each), like other launchers show
                val w = if (Build.VERSION.SDK_INT >= 31 && p.targetCellWidth > 0) p.targetCellWidth
                    else ((p.minWidth / d + 30) / 70).roundToInt().coerceAtLeast(1)
                val h = if (Build.VERSION.SDK_INT >= 31 && p.targetCellHeight > 0) p.targetCellHeight
                    else ((p.minHeight / d + 30) / 70).roundToInt().coerceAtLeast(1)
                "${w}×$h"
            }.toTypedArray()) { i -> bind(sorted[i]) }
    }

    private fun bind(info: AppWidgetProviderInfo) {
        val id = host.allocateAppWidgetId()
        pendingId = id
        val allowed = try { awm.bindAppWidgetIdIfAllowed(id, info.profile, info.provider, null) } catch (_: Exception) { false }
        if (allowed) { configure(id); return }
        // First time for this app: Android asks the user to allow the launcher to add widgets
        val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, info.profile)
        try {
            @Suppress("DEPRECATION")
            startActivityForResult(intent, REQ_BIND)
        } catch (_: Exception) { cancelPending(); toast(str(R.string.widget_couldnt_add)) }
    }

    /** Opens the widget's own setup screen when it has one, otherwise adds it straight away. */
    private fun configure(id: Int) {
        val info = awm.getAppWidgetInfo(id) ?: run { cancelPending(); toast(str(R.string.widget_couldnt_add)); return }
        val needsSetup = info.configure != null && (Build.VERSION.SDK_INT < 28 ||
            info.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_CONFIGURATION_OPTIONAL == 0)
        if (!needsSetup) { finishAdding(id); return }
        try { host.startAppWidgetConfigureActivityForResult(this, id, 0, REQ_CONFIGURE, null) }
        catch (_: Exception) { finishAdding(id) } // Some setup screens can't be opened by launchers; add it as is
    }

    private fun finishAdding(id: Int) {
        pendingId = AppWidgetManager.INVALID_APPWIDGET_ID
        Prefs.addWidget(this, id)
        render()
        findViewById<View>(R.id.widgetsScroll).post {
            (findViewById<View>(R.id.widgetsScroll) as android.widget.ScrollView).fullScroll(View.FOCUS_DOWN)
        }
    }

    private fun cancelPending() {
        if (pendingId != AppWidgetManager.INVALID_APPWIDGET_ID) host.deleteAppWidgetId(pendingId)
        pendingId = AppWidgetManager.INVALID_APPWIDGET_ID
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQ_BIND && requestCode != REQ_CONFIGURE) return
        val id = data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pendingId) ?: pendingId
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return
        if (resultCode != RESULT_OK) { pendingId = id; cancelPending(); return }
        if (requestCode == REQ_BIND) configure(id) else finishAdding(id)
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()

    /**
     * A widget view that reports a long press anywhere on it, even over buttons inside the widget,
     * without breaking taps and scrolls.
     */
    @SuppressLint("ViewConstructor")
    private class LongPressHostView(context: Context) : AppWidgetHostView(context) {
        var onLongPress: (() -> Unit)? = null
        private var downX = 0f
        private var downY = 0f
        private var fired = false
        private val slop = ViewConfiguration.get(context).scaledTouchSlop
        private val longPress = Runnable {
            fired = true
            performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
            onLongPress?.invoke()
        }

        override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = ev.x; downY = ev.y; fired = false
                    postDelayed(longPress, ViewConfiguration.getLongPressTimeout().toLong())
                }
                MotionEvent.ACTION_MOVE ->
                    if (abs(ev.x - downX) > slop || abs(ev.y - downY) > slop) removeCallbacks(longPress)
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> removeCallbacks(longPress)
            }
            if (fired) {
                // The menu opened: the rest of this touch must not tap the widget
                if (ev.actionMasked == MotionEvent.ACTION_MOVE) {
                    val cancel = MotionEvent.obtain(ev).apply { action = MotionEvent.ACTION_CANCEL }
                    super.dispatchTouchEvent(cancel)
                    cancel.recycle()
                }
                return true
            }
            return super.dispatchTouchEvent(ev)
        }

        // Keep receiving this touch even over parts of the widget that don't take touches,
        // so lifting the finger early cancels the long press
        @SuppressLint("ClickableViewAccessibility")
        override fun onTouchEvent(ev: MotionEvent): Boolean = super.onTouchEvent(ev) || ev.actionMasked == MotionEvent.ACTION_DOWN
    }
}
