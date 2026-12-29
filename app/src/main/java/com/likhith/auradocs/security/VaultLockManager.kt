package com.likhith.auradocs.security

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

/**
 * Lightweight biometric/PIN gate for AuraDocs' private offline vault.
 * Stores only the toggle preference locally (zero cloud, zero custom PIN storage).
 */
class VaultLockManager(context: Context) {
    private val prefs = context.getSharedPreferences("auradocs_security", Context.MODE_PRIVATE)

    fun isVaultLockEnabled(): Boolean = prefs.getBoolean(KEY_VAULT_LOCK, false)

    fun setVaultLockEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_VAULT_LOCK, enabled).apply()
    }

    fun getAppLanguage(): String = prefs.getString(KEY_APP_LANG, "system") ?: "system"

    fun setAppLanguage(tag: String) {
        prefs.edit().putString(KEY_APP_LANG, tag).apply()
    }

    fun canAuthenticate(context: Context): Boolean {
        val mgr = BiometricManager.from(context)
        val res = mgr.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL,
        )
        return res == BiometricManager.BIOMETRIC_SUCCESS
    }

    fun authenticate(
        activity: FragmentActivity,
        title: String = "Unlock OwnDocs Vault",
        subtitle: String = "Verify with fingerprint, face, or device lock",
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) {
        if (!canAuthenticate(activity)) {
            onError("No fingerprint or screen lock configured on this device.")
            return
        }
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    if (errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
                        errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON
                    ) {
                        onError(errString.toString())
                    }
                }
            },
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_WEAK or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL,
            )
            .build()
        prompt.authenticate(info)
    }

    companion object {
        private const val KEY_VAULT_LOCK = "vault_lock_enabled"
        private const val KEY_APP_LANG = "app_language_tag"
    }
}
