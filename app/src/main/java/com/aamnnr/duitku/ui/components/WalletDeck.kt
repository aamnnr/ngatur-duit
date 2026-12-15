package com.aamnnr.duitku.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.aamnnr.duitku.domain.WalletWithBalance
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.min

/**
 * Kartu dompet bertumpuk. Kartu depan digeser ke kiri/kanan lalu pindah ke paling belakang,
 * dan kartu di bawahnya maju. Berputar tanpa ujung: setelah kartu terakhir, kartu pertama muncul lagi.
 * Kartu di belakang mengintip di atas, mengecil, dan ikut maju sedikit demi sedikit selama digeser.
 */
@Composable
fun WalletDeck(
    wallets: List<WalletWithBalance>,
    ownerName: String,
    onOpen: (WalletWithBalance) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (wallets.isEmpty()) return
    val n = wallets.size
    var front by rememberSaveable { mutableIntStateOf(0) }
    if (front >= n) front = 0
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val visibleBehind = min(2, n - 1)
    val peek = 14.dp
    // Ruang di atas tumpukan menyesuaikan jumlah kartu yang mengintip.
    val topSpace by animateDpAsState(peek * visibleBehind, softSpring(0.8f), label = "deckTop")
    val reduce = LocalReduceMotion.current

    Column(modifier) {
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 10.dp + topSpace, bottom = 10.dp),
        ) {
            val width = with(density) { maxWidth.toPx() }
            val threshold = width * 0.28f
            // 0 → 1 selama kartu depan digeser keluar; dipakai untuk memajukan kartu belakang.
            val progress = (abs(offset.value) / width).coerceIn(0f, 1f)

            fun advance(direction: Float) = scope.launch {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                if (!reduce) offset.animateTo(direction * width * 1.1f, tween(200))
                front = (front + 1) % n
                offset.snapTo(0f)
            }

            val drag = rememberDraggableState { delta -> scope.launch { offset.snapTo(offset.value + delta) } }

            // Gambar dari belakang ke depan.
            for (depth in visibleBehind downTo 0) {
                val index = (front + depth) % n
                val wallet = wallets[index]
                // Kedalaman efektif: kartu belakang bergerak maju mengikuti progres geseran.
                val d = if (depth == 0) 0f else depth - progress
                val scale = 1f - 0.06f * d
                val lift = with(density) { (peek * d).toPx() }
                // Identitas ikut dompetnya, agar angka saldo tidak berputar dari dompet sebelumnya saat kartu maju.
                key(wallet.id) {
                Box(
                    Modifier
                        .zIndex((visibleBehind - depth).toFloat())
                        .graphicsLayer {
                            if (depth == 0) {
                                translationX = offset.value
                                rotationZ = offset.value / width * 8f
                            } else {
                                translationY = -lift
                                scaleX = scale
                                scaleY = scale
                                alpha = 1f - 0.18f * d
                            }
                            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0f)
                        }
                        .then(
                            if (depth == 0 && n > 1) {
                                Modifier.draggable(
                                    drag,
                                    Orientation.Horizontal,
                                    onDragStopped = { velocity ->
                                        val fling = abs(velocity) > 1800f
                                        if (abs(offset.value) > threshold || fling) {
                                            val dir = if (offset.value != 0f) Math.signum(offset.value) else Math.signum(velocity)
                                            advance(dir)
                                        } else {
                                            offset.animateTo(0f, spring(dampingRatio = 0.6f, stiffness = 500f))
                                        }
                                    },
                                )
                            } else Modifier,
                        ),
                ) {
                    // Kartu depan terbang ke tab Dompet saat dibuka (shared element).
                    WalletHeroCard(
                        wallet, ownerName,
                        Modifier.sharedContainer(if (depth == 0) walletKey(wallet.id) else null, RoundedCornerShape(26.dp), sameContent = true),
                        onClick = if (depth == 0) ({ onOpen(wallet) }) else null,
                    )
                }
                }
            }
        }
        if (n > 1) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                repeat(n) { i ->
                    val active = i == front
                    val w by animateDpAsState(if (active) 18.dp else 6.dp, softSpring(), label = "dot")
                    Box(
                        Modifier
                            .padding(horizontal = 3.dp)
                            .size(width = w, height = 6.dp)
                            .clip(CircleShape)
                            .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                    )
                }
            }
        }
    }
}
