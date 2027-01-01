package com.aamnnr.duitku

import com.aamnnr.duitku.ui.screens.onboarding.OnboardingScreen
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.produceState
import com.aamnnr.duitku.ui.components.systemReduceMotion
import com.aamnnr.duitku.ui.components.LocalReduceMotion
import androidx.compose.runtime.CompositionLocalProvider
import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.result.contract.ActivityResultContracts
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aamnnr.duitku.data.repository.Flags
import com.aamnnr.duitku.data.repository.AppMood
import com.aamnnr.duitku.data.repository.ThemeMode
import com.aamnnr.duitku.notif.Notifications
import com.aamnnr.duitku.security.LockScreen
import com.aamnnr.duitku.ui.DuitkuNavHost
import com.aamnnr.duitku.ui.theme.DuitkuTheme

/** FragmentActivity (bukan ComponentActivity) karena BiometricPrompt membutuhkannya. */
class MainActivity : FragmentActivity() {
    /** Tujuan dari notifikasi/widget ("inbox", "add", "plan", "scan"), diproses sekali oleh navigasi. */
    private var openTarget by mutableStateOf<String?>(null)
    private var unlocked by mutableStateOf(false)
    private var stoppedAt = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        openTarget = targetOf(intent)
        unlocked = savedInstanceState?.getBoolean(KEY_UNLOCKED) ?: false
        val settings = (application as DuitkuApp).container.settings
        setContent {
            val mode by settings.themeMode.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
            val mood by settings.appMood.collectAsStateWithLifecycle(initialValue = null)
            val lockOn by settings.flag(Flags.APP_LOCK).collectAsStateWithLifecycle(initialValue = null)
            val bioOn by settings.flag(Flags.BIOMETRIC).collectAsStateWithLifecycle(initialValue = false)
            val pinHash by settings.observeText(Flags.PIN_HASH).collectAsStateWithLifecycle(initialValue = null)
            val onboardedText by settings.observeText(Flags.ONBOARDED).collectAsStateWithLifecycle(initialValue = "")
            val fresh by produceState<Boolean?>(null) { value = (application as DuitkuApp).container.needsOnboarding() }
            val reducePref by settings.flag(Flags.REDUCE_MOTION).collectAsStateWithLifecycle(initialValue = false)
            val reduceMotion = reducePref || systemReduceMotion()
            val dark = when (mode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            DuitkuTheme(darkTheme = dark, cheerful = mood != AppMood.CALM) {
                CompositionLocalProvider(LocalReduceMotion provides reduceMotion) {
                    when {
                        lockOn == null || mood == null || fresh == null || onboardedText == "" -> Unit // pengaturan belum terbaca: jangan tampilkan data atau warna yang salah sekejap
                        lockOn == true && pinHash != null && !unlocked -> LockScreen(pinHash, bioOn, settings) { unlocked = true }
                        fresh == true && onboardedText == null -> OnboardingScreen((application as DuitkuApp).container, mood ?: AppMood.CHEERFUL)
                        else -> {
                            LaunchedEffect(Unit) { askNotificationPermissionOnce() }
                            DuitkuNavHost(openTarget = openTarget, onTargetHandled = { openTarget = null })
                        }
                    }
                }
            }
        }
    }

    private val notifPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    /** Tujuan dari notifikasi/widget, atau gambar yang dibagikan dari aplikasi lain (galeri, chat). */
    private fun targetOf(intent: Intent?): String? {
        if (intent?.action == Intent.ACTION_SEND && intent.type?.startsWith("image/") == true) {
            @Suppress("DEPRECATION")
            val uri = (intent.getParcelableExtra<android.net.Uri>(Intent.EXTRA_STREAM)) ?: return null
            return Notifications.OPEN_SHARED_IMAGE + uri
        }
        return intent?.getStringExtra(Notifications.EXTRA_OPEN)
    }

    /** Android 13+: minta izin notifikasi sekali, agar pengingat & ringkasan bawaan bisa tampil. */
    private fun askNotificationPermissionOnce() {
        if (Build.VERSION.SDK_INT < 33 || Notifications.canPost(this)) return
        val prefs = getSharedPreferences("onboarding", MODE_PRIVATE)
        if (prefs.getBoolean(KEY_ASKED_NOTIF, false)) return
        prefs.edit().putBoolean(KEY_ASKED_NOTIF, true).apply()
        notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        targetOf(intent)?.let { openTarget = it }
    }

    override fun onStop() {
        super.onStop()
        stoppedAt = SystemClock.elapsedRealtime()
    }

    override fun onStart() {
        super.onStart()
        // Kunci lagi bila aplikasi ditinggal lebih dari 30 detik.
        if (stoppedAt > 0 && SystemClock.elapsedRealtime() - stoppedAt > LOCK_AFTER_MS) unlocked = false
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_UNLOCKED, unlocked)
    }

    private companion object {
        const val KEY_UNLOCKED = "unlocked"
        const val KEY_ASKED_NOTIF = "asked_notification_permission"
        const val LOCK_AFTER_MS = 30_000L
    }
}
