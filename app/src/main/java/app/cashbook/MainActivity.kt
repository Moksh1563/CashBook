package app.cashbook

import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import app.cashbook.data.SettingsStore
import app.cashbook.lock.AppLock
import app.cashbook.lock.RelockPolicy
import app.cashbook.ui.CashBookApp
import app.cashbook.ui.CashBookViewModel
import app.cashbook.ui.CashBookTheme
import app.cashbook.ui.LockScreen

/**
 * Hosts the app. When the app lock is on, the content stays hidden behind [LockScreen] until the
 * phone's own fingerprint / face / screen-lock prompt succeeds, and locks again after 30 s away.
 */
class MainActivity : FragmentActivity() {
    private lateinit var settings: SettingsStore
    private val vm: CashBookViewModel by viewModels { CashBookViewModel.Factory }
    private var lockEnabled by mutableStateOf(false)
    private var locked by mutableStateOf(false)
    private var prompting = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        settings = SettingsStore(this)
        lockEnabled = settings.appLockEnabled
        // Unlock state lives in process memory: survives rotation, but a new process always starts locked.
        locked = lockEnabled && !LockSession.unlocked
        applySecureFlag()

        setContent {
            CashBookTheme {
                if (locked) {
                    LockScreen(onUnlock = ::promptUnlock)
                } else {
                    CashBookApp(appLockEnabled = lockEnabled, onAppLockChange = ::changeAppLock, vm = vm)
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (lockEnabled && RelockPolicy.shouldRelock(LockSession.backgroundedAtMs, SystemClock.elapsedRealtime())) {
            lock()
        }
        LockSession.backgroundedAtMs = null
    }

    override fun onResume() {
        super.onResume()
        if (locked) promptUnlock()
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) LockSession.backgroundedAtMs = SystemClock.elapsedRealtime()
    }

    private fun lock() {
        locked = true
        LockSession.unlocked = false
        vm.setQuery("") // don't show the last search again without unlocking
    }

    private fun unlock() {
        locked = false
        LockSession.unlocked = true
    }

    private fun promptUnlock() {
        if (prompting) return
        // If the phone's fingerprint/face/screen lock was removed, don't trap the user outside their data.
        if (AppLock.isPermanentlyUnavailable(this)) {
            unlock()
            return
        }
        if (!AppLock.isAvailable(this)) {
            Toast.makeText(this, R.string.lock_try_again, Toast.LENGTH_LONG).show()
            return
        }
        prompting = true
        AppLock.authenticate(
            activity = this,
            title = "Unlock Cash Book",
            onSuccess = {
                prompting = false
                unlock()
            },
            onFailure = { prompting = false },
        )
    }

    private fun changeAppLock(enable: Boolean) {
        if (enable == lockEnabled || prompting) return
        if (!AppLock.isAvailable(this)) {
            if (enable) {
                Toast.makeText(this, R.string.lock_unavailable, Toast.LENGTH_LONG).show()
            } else {
                saveLockSetting(false)
            }
            return
        }
        prompting = true
        AppLock.authenticate(
            activity = this,
            title = if (enable) "Turn on app lock" else "Turn off app lock",
            onSuccess = {
                prompting = false
                saveLockSetting(enable)
            },
            onFailure = { prompting = false },
        )
    }

    private fun saveLockSetting(enable: Boolean) {
        settings.appLockEnabled = enable
        LockSession.unlocked = true
        lockEnabled = enable
        applySecureFlag()
    }

    /** Keeps entries out of the recent-apps preview and screenshots while the lock is on. */
    private fun applySecureFlag() {
        if (lockEnabled) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }
}

/** Process-wide lock state, so recreating the activity doesn't re-prompt but a killed process does. */
private object LockSession {
    var unlocked = false
    var backgroundedAtMs: Long? = null
}
