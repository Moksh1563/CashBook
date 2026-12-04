package app.cashbook.lock

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

/**
 * The phone's own unlock prompt: fingerprint, face, or PIN/pattern/password as fallback.
 * BIOMETRIC_WEAK (which includes STRONG) is needed for face unlock on most Samsung phones.
 */
object AppLock {
    private const val AUTHENTICATORS = BIOMETRIC_WEAK or DEVICE_CREDENTIAL

    /** True when the phone has a fingerprint, face or screen lock set up. */
    fun isAvailable(context: Context): Boolean = status(context) == BiometricManager.BIOMETRIC_SUCCESS

    /**
     * True only when the phone has no unlock method at all (none set up, or no hardware). Other
     * failures, such as a busy sensor, are temporary and must not open the app without a prompt.
     */
    fun isPermanentlyUnavailable(context: Context): Boolean = status(context) in setOf(
        BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED,
        BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE,
    )

    private fun status(context: Context): Int = BiometricManager.from(context).canAuthenticate(AUTHENTICATORS)

    fun authenticate(
        activity: FragmentActivity,
        title: String,
        onSuccess: () -> Unit,
        onFailure: (message: String) -> Unit,
    ) {
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onSuccess()

            // Called for cancel, lockout and errors. A single failed scan only retries in the prompt.
            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) =
                onFailure(errString.toString())
        }
        val prompt = BiometricPrompt(activity, ContextCompat.getMainExecutor(activity), callback)
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle("Use fingerprint, face or screen lock")
            .setAllowedAuthenticators(AUTHENTICATORS)
            .build()
        prompt.authenticate(info)
    }
}
