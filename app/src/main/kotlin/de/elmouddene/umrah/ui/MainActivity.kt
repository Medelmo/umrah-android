package de.elmouddene.umrah.ui

import android.app.KeyguardManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.content.IntentCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.elmouddene.umrah.R

class MainActivity : AppCompatActivity() {
    private val vm: AppViewModel by viewModels()

    private val pickFiles = registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { vm.enqueue(it) }
    private val takePhoto = registerForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) vm.enqueue(listOf(cameraUri())) else vm.cameraFile.delete()
    }
    private val prompt by lazy {
        BiometricPrompt(
            this, ContextCompat.getMainExecutor(this),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = vm.onUnlocked()
            },
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Keine Bildschirmfotos und kein Vorschaubild in der App-Uebersicht.
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        prompt // muss vor dem Start der Activity registriert sein
        if (savedInstanceState == null) takeShared(intent)
        setContent {
            val s by vm.state.collectAsStateWithLifecycle()
            UmrahTheme(s.design) {
                AppRoot(
                    s, vm,
                    onUnlock = ::unlock,
                    onOpenSecuritySettings = { startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS)) },
                    onPickFiles = { pickFiles.launch(arrayOf("application/pdf", "image/jpeg", "image/png", "image/webp")) },
                    onTakePhoto = {
                        vm.cameraFile.parentFile?.mkdirs()
                        runCatching { takePhoto.launch(cameraUri()) }
                    },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        takeShared(intent)
    }

    override fun onStart() { super.onStart(); vm.onVisible() }
    override fun onStop() { if (!isChangingConfigurations) vm.onHidden(); super.onStop() }

    private fun cameraUri(): Uri = FileProvider.getUriForFile(this, "$packageName.files", vm.cameraFile)

    private fun takeShared(i: Intent) {
        val uris = when (i.action) {
            Intent.ACTION_SEND -> listOfNotNull(IntentCompat.getParcelableExtra(i, Intent.EXTRA_STREAM, Uri::class.java))
            Intent.ACTION_SEND_MULTIPLE -> IntentCompat.getParcelableArrayListExtra(i, Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
            else -> return
        }
        // Nur Inhalte anderer Apps annehmen, keine Pfade in den eigenen Speicher.
        vm.enqueue(uris.filter { it.scheme == "content" && it.authority != "$packageName.files" })
    }

    private fun unlock() {
        if (!getSystemService(KeyguardManager::class.java).isDeviceSecure) return vm.onVisible()
        prompt.authenticate(
            BiometricPrompt.PromptInfo.Builder()
                .setTitle(getString(R.string.unlock_title))
                .setAllowedAuthenticators(BIOMETRIC_WEAK or DEVICE_CREDENTIAL)
                .build(),
        )
    }
}
