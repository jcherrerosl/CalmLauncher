package com.minimal.launcher

import android.app.Activity
import android.content.Context
import android.content.Intent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Calm settings: the apps the user marked as distracting, the pause shown before opening one, and
 * whether their icons stay grey. Kept in their own preferences file.
 */
object Calm {

    private fun p(c: Context) = c.getSharedPreferences("calm", Context.MODE_PRIVATE)

    /** Choices for the pause, in seconds. */
    val PAUSE_STEPS = intArrayOf(3, 5, 10, 15, 30)
    /** The longest a growing pause gets. */
    private const val MAX_PAUSE = 60

    // --- Distracting apps (AppInfo.key) ---

    fun distracting(c: Context): Set<String> = p(c).getStringSet("distracting", emptySet())!!.toSet()

    fun isDistracting(c: Context, key: String) = key in distracting(c)

    fun setDistracting(c: Context, key: String, on: Boolean) {
        val s = distracting(c).toMutableSet()
        if (on) s += key else s -= key
        p(c).edit().putStringSet("distracting", s).apply()
    }

    // --- Pause ---

    fun pauseSeconds(c: Context) = p(c).getInt("pause_seconds", 5)
    fun setPauseSeconds(c: Context, v: Int) { p(c).edit().putInt("pause_seconds", v).apply() }

    /** Each opening of the same app today doubles the pause, up to a minute. */
    fun pauseGrows(c: Context) = p(c).getBoolean("pause_grows", true)
    fun setPauseGrows(c: Context, v: Boolean) { p(c).edit().putBoolean("pause_grows", v).apply() }

    /** Distracting apps' icons stay black and white, even with coloured icons on. */
    fun greyDistracting(c: Context) = p(c).getBoolean("grey_distracting", true)
    fun setGreyDistracting(c: Context, v: Boolean) { p(c).edit().putBoolean("grey_distracting", v).apply() }

    private fun today() = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())

    /** How many times [key] was opened through the pause today. */
    fun opensToday(c: Context, key: String): Int =
        if (p(c).getString("opens_day", "") != today()) 0 else p(c).getInt("opens_$key", 0)

    fun recordOpen(c: Context, key: String) {
        val prefs = p(c)
        val e = prefs.edit()
        if (prefs.getString("opens_day", "") != today()) {
            // A new day: forget yesterday's counts
            prefs.all.keys.filter { it.startsWith("opens_") }.forEach { e.remove(it) }
            e.putString("opens_day", today())
        }
        e.putInt("opens_$key", opensToday(c, key) + 1).apply()
    }

    /** The pause before opening [key] now, in seconds. */
    fun pauseFor(c: Context, key: String): Int {
        val base = pauseSeconds(c)
        if (!pauseGrows(c)) return base
        val n = opensToday(c, key).coerceAtMost(5)
        return (base shl n).coerceAtMost(maxOf(base, MAX_PAUSE))
    }

    @Suppress("DEPRECATION")
    fun openBreathe(from: Activity) {
        from.startActivity(Intent(from, BreatheActivity::class.java))
        from.overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
    }
}
