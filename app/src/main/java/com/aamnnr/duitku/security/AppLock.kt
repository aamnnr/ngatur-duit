package com.aamnnr.duitku.security

import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalConfiguration
import com.aamnnr.duitku.ui.theme.ExpenseRed
import com.aamnnr.duitku.ui.theme.OnHeroMuted
import com.aamnnr.duitku.ui.theme.OnHero
import com.aamnnr.duitku.ui.theme.HeroBg
import com.aamnnr.duitku.ui.components.TupiAct
import com.aamnnr.duitku.ui.components.Tupi
import com.aamnnr.duitku.ui.components.softSpring
import com.aamnnr.duitku.ui.components.LocalReduceMotion
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Animatable
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.aamnnr.duitku.ui.components.cardSurface
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.aamnnr.duitku.data.repository.Flags
import com.aamnnr.duitku.data.repository.SettingsRepository
import android.os.SystemClock
import androidx.compose.runtime.rememberCoroutineScope

fun biometricAvailable(activity: FragmentActivity): Boolean =
    BiometricManager.from(activity).canAuthenticate(
        BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK,
    ) == BiometricManager.BIOMETRIC_SUCCESS

fun showBiometricPrompt(activity: FragmentActivity, onSuccess: () -> Unit) {
    val prompt = BiometricPrompt(
        activity,
        ContextCompat.getMainExecutor(activity),
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onSuccess()
        },
    )
    prompt.authenticate(
        BiometricPrompt.PromptInfo.Builder()
            .setTitle("Buka Duitku")
            .setSubtitle("Gunakan sidik jari atau wajah")
            .setNegativeButtonText("Pakai PIN")
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK)
            .build(),
    )
}

/**
 * Papan PIN 6 digit. [onComplete] dipanggil saat 6 digit terisi; kembalikan false untuk menandai salah
 * (titik bergetar dan dikosongkan).
 */
@Composable
fun PinPad(
    title: String,
    subtitle: String,
    onComplete: suspend (String) -> Boolean,
    biometric: (() -> Unit)? = null,
    error: String? = null,
    /** false = tombol angka mati (sedang jeda karena salah berulang); biometrik tetap bisa dipakai. */
    enabled: Boolean = true,
) {
    var pin by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val reduce = LocalReduceMotion.current
    val shake = remember { Animatable(0f) }
    LaunchedEffect(pin) {
        if (pin.length == 6) {
            if (!onComplete(pin)) {
                wrong = true
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                if (!reduce) shake.animateTo(0f, keyframes { durationMillis = 400; -14f at 60; 12f at 130; -9f at 200; 6f at 270; -3f at 340 })
                else delay(400)
                pin = ""
                wrong = false
            } else {
                pin = ""
            }
        }
    }
    val roomy = LocalConfiguration.current.screenHeightDp >= 720
    Column(
        Modifier.fillMaxSize().background(HeroBg).systemBarsPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        // Tupi menutup mata selama PIN diketik.
        Tupi(if (wrong || error != null) TupiAct.WORRY else if (pin.isNotEmpty()) TupiAct.HIDE else TupiAct.IDLE, size = if (roomy) 136.dp else 88.dp)
        Spacer(Modifier.height(8.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = OnHero)
        Text(error ?: subtitle, style = MaterialTheme.typography.bodyMedium,
            color = if (error != null || wrong) ExpenseRed else OnHeroMuted, textAlign = TextAlign.Center)
        Spacer(Modifier.height(24.dp))
        Row(
            Modifier.graphicsLayer { translationX = shake.value.dp.toPx() },
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            repeat(6) { i ->
                // Titik membesar dengan pegas saat terisi.
                val scale by animateFloatAsState(if (i < pin.length) 1.25f else 1f, softSpring(damping = 0.4f), label = "pin")
                Box(
                    Modifier.graphicsLayer { scaleX = scale; scaleY = scale }.size(14.dp).clip(CircleShape).background(
                        when {
                            wrong -> MaterialTheme.colorScheme.error
                            i < pin.length -> MaterialTheme.colorScheme.primary
                            else -> OnHero.copy(alpha = 0.18f)
                        },
                    ),
                )
            }
        }
        Spacer(Modifier.height(if (roomy) 32.dp else 20.dp))
        val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "bio", "0", "del")
        keys.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                row.forEach { k ->
                    Box(
                        Modifier
                            .size(if (roomy) 72.dp else 60.dp)
                            .then(if (k == "bio" && biometric == null) Modifier else Modifier.cardSurface(CircleShape))
                            .clickable(enabled = !(k == "bio" && biometric == null)) {
                                when (k) {
                                    "bio" -> biometric?.invoke()
                                    // 6 digit = sedang diperiksa, abaikan ketukan.
                                    "del" -> if (pin.length < 6) pin = pin.dropLast(1)
                                    else -> if (enabled && pin.length < 6) pin += k
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        when (k) {
                            "del" -> Icon(Icons.AutoMirrored.Outlined.Backspace, "Hapus")
                            "bio" -> if (biometric != null) Icon(Icons.Outlined.Fingerprint, "Sidik jari")
                            else -> Text(k, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

/** Layar kunci saat aplikasi dibuka. Menawarkan biometrik otomatis bila diaktifkan. */
@Composable
fun LockScreen(pinHash: String?, useBiometric: Boolean, settings: SettingsRepository, onUnlock: () -> Unit) {
    val activity = LocalContext.current as? FragmentActivity
    val scope = rememberCoroutineScope()
    var lockout by remember { mutableStateOf<PinLockout?>(null) } // null = belum terbaca, PIN belum bisa dicoba
    var remaining by remember { mutableStateOf(0L) }

    suspend fun store(next: PinLockout) {
        settings.setText(Flags.PIN_LOCKOUT, next.encode())
        lockout = next
    }
    val unlockByBiometric: () -> Unit = {
        scope.launch {
            store(PinLockout())
            onUnlock()
        }
    }
    val bio = activity?.takeIf { useBiometric && biometricAvailable(it) }
    LaunchedEffect(Unit) {
        store(PinLockout.decode(settings.text(Flags.PIN_LOCKOUT)).afterReboot(SystemClock.elapsedRealtime()))
    }
    LaunchedEffect(Unit) { bio?.let { showBiometricPrompt(it, unlockByBiometric) } }
    LaunchedEffect(lockout) {
        val l = lockout ?: return@LaunchedEffect
        do {
            remaining = l.remaining(SystemClock.elapsedRealtime())
            if (remaining > 0) delay(500)
        } while (remaining > 0)
    }
    val seconds = (remaining + 999) / 1000
    PinPad(
        title = "Duitku terkunci",
        subtitle = "Masukkan PIN 6 digit",
        error = if (remaining > 0) "Terlalu banyak percobaan. Coba lagi dalam %d:%02d".format(seconds / 60, seconds % 60) else null,
        enabled = lockout != null && remaining == 0L,
        onComplete = { pin ->
            // Dicatat salah dulu, supaya menutup paksa aplikasi saat diperiksa tidak memberi percobaan gratis.
            val before = lockout ?: PinLockout()
            val attempt = before.failed(SystemClock.elapsedRealtime())
            settings.setText(Flags.PIN_LOCKOUT, attempt.encode())
            val ok = withContext(Dispatchers.Default) { PinHasher.verify(pin, pinHash) }
            if (ok) {
                if (PinHasher.needsUpgrade(pinHash)) {
                    settings.setText(Flags.PIN_HASH, withContext(Dispatchers.Default) { PinHasher.hash(pin) })
                }
                store(PinLockout())
                onUnlock()
            } else {
                lockout = attempt
            }
            ok
        },
        biometric = bio?.let { a -> { showBiometricPrompt(a, unlockByBiometric) } },
    )
}

/** Membuat PIN baru: masukkan dua kali. */
@Composable
fun PinSetup(onDone: (String) -> Unit, onCancel: () -> Unit) {
    var first by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    Box(Modifier.fillMaxSize()) {
        PinPad(
            title = if (first == null) "Buat PIN" else "Ulangi PIN",
            subtitle = if (first == null) "6 digit untuk membuka Duitku" else "Masukkan PIN yang sama",
            error = error,
            onComplete = { pin ->
                val f = first
                when {
                    f == null && isEasyPin(pin) -> { error = "PIN ini mudah ditebak, pilih yang lain"; false }
                    f == null -> { first = pin; error = null; true }
                    f == pin -> { onDone(withContext(Dispatchers.Default) { PinHasher.hash(pin) }); true }
                    else -> { first = null; error = "PIN tidak sama, ulangi dari awal"; false }
                }
            },
        )
        Text(
            "Batal",
            color = MaterialTheme.colorScheme.secondary,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.align(Alignment.TopEnd).systemBarsPadding().padding(20.dp).clickable(onClick = onCancel),
        )
    }
}
