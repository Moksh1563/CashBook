package app.cashbook.data

import android.content.Context

/** Small app preferences that don't belong in the entries database. */
class SettingsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    var appLockEnabled: Boolean
        get() = prefs.getBoolean(KEY_APP_LOCK, false)
        set(value) = prefs.edit().putBoolean(KEY_APP_LOCK, value).apply()

    private companion object {
        const val FILE = "settings"
        const val KEY_APP_LOCK = "appLockEnabled"
    }
}
