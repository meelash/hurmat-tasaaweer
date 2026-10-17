package org.hurmat.tasaaweer

import android.content.ComponentName
import android.content.Context
import android.content.SharedPreferences
import android.provider.Settings

/** The user's settings, shared by the settings screen, the quick settings tile and the service. */
class Prefs(context: Context) {
    val prefs: SharedPreferences = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /** Off = paused: the service stays on but checks and blurs nothing. */
    var enabled: Boolean
        get() = prefs.getBoolean(ENABLED, true)
        set(v) = prefs.edit().putBoolean(ENABLED, v).apply()

    var mode: People.Mode
        get() = runCatching { People.Mode.valueOf(prefs.getString(MODE, null)!!) }.getOrDefault(People.Mode.FIGURE)
        set(v) = prefs.edit().putString(MODE, v.name).apply()

    var minSize: MinSize
        get() = runCatching { MinSize.valueOf(prefs.getString(MIN_SIZE, null)!!) }.getOrDefault(MinSize.SMALL)
        set(v) = prefs.edit().putString(MIN_SIZE, v.name).apply()

    /** Check the window in two halves: finds smaller figures, at about twice the cost. */
    var closer: Boolean
        get() = prefs.getBoolean(CLOSER, false)
        set(v) = prefs.edit().putBoolean(CLOSER, v).apply()

    var disclosureAccepted: Boolean
        get() = prefs.getBoolean(DISCLOSURE, false)
        set(v) = prefs.edit().putBoolean(DISCLOSURE, v).apply()

    /** Figures smaller than this on screen are left alone. */
    enum class MinSize(val dp: Float) { TINY(40f), SMALL(64f), MEDIUM(96f) }

    companion object {
        const val ENABLED = "enabled"
        const val MODE = "mode"
        const val MIN_SIZE = "minSize"
        const val CLOSER = "closer"
        const val DISCLOSURE = "disclosureAccepted"

        /** Is the blurring service turned on in the accessibility settings? */
        fun serviceOn(context: Context): Boolean {
            val me = ComponentName(context, HurmatService::class.java).flattenToString()
            val on = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            return on?.split(':')?.any { it.equals(me, ignoreCase = true) } == true
        }
    }
}
