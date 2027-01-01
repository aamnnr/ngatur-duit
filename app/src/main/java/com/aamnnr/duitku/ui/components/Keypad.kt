package com.aamnnr.duitku.ui.components

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.aamnnr.duitku.domain.AmountExpr
import com.aamnnr.duitku.ui.theme.LocalCheerful
import com.aamnnr.duitku.ui.theme.Tone
import com.aamnnr.duitku.ui.theme.pastel
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val keyRows = listOf(
    listOf("7", "8", "9", "⌫"), listOf("4", "5", "6", "+"), listOf("1", "2", "3", "-"), listOf("C", "0", "000", "="),
)
private val keyNames = mapOf("⌫" to "Hapus satu angka", "C" to "Kosongkan", "+" to "Tambah", "-" to "Kurang", "=" to "Hitung")

/** Papan angka besar untuk mencatat, lengkap dengan `000` dan hitungan sederhana. */
@Composable
fun Keypad(expr: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, keyHeight: Dp = 48.dp) {
    val haptic = LocalHapticFeedback.current
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        keyRows.forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { key ->
                    val number = key[0].isDigit()
                    val source = remember { MutableInteractionSource() }
                    Box(
                        Modifier.weight(1f).height(keyHeight)
                            .pressScale(source, 0.94f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                when {
                                    !number && LocalCheerful.current -> pastel(Tone.BLUE)
                                    !number -> MaterialTheme.colorScheme.surfaceContainerHighest
                                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                            )
                            .clickable(source, LocalIndication.current, role = Role.Button) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onChange(AmountExpr.press(expr, key))
                            }
                            .then(keyNames[key]?.let { name -> Modifier.clearAndSetSemantics {
                                contentDescription = name
                                role = Role.Button
                                onClick { onChange(AmountExpr.press(expr, key)); true }
                            } } ?: Modifier),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (key == "⌫") Icon(Icons.AutoMirrored.Outlined.Backspace, null, tint = MaterialTheme.colorScheme.onSurface)
                        else Text(if (key == "-") "−" else key, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
    }
}

private val KNOB = 48.dp

/**
 * Geser untuk konfirmasi, hanya untuk tindakan yang jarang dan penting (melunasi utang, memakai dana cadangan).
 * Dilepas sebelum ujung = kembali. Pembaca layar cukup mengetuk dua kali.
 */
@Composable
fun SlideToConfirm(label: String, onConfirm: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    // Posisi gagang disimpan langsung (bukan lewat coroutine) supaya tidak ada gerakan jari yang terlewat.
    var x by remember { mutableFloatStateOf(0f) }
    var done by remember { mutableStateOf(false) }
    val reduce = LocalReduceMotion.current
    val cheerful = LocalCheerful.current
    val back = softSpring<Float>()
    suspend fun glide(to: Float, spec: AnimationSpec<Float>) = if (reduce) x = to else animate(x, to, animationSpec = spec) { v, _ -> x = v }
    val primary = MaterialTheme.colorScheme.primary
    BoxWithConstraints(
        modifier.fillMaxWidth().height(KNOB + 8.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.45f }
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .clearAndSetSemantics {
                contentDescription = label
                role = Role.Button
                if (enabled) onClick(label) { if (!done) { done = true; onConfirm() }; true }
            },
    ) {
        val density = LocalDensity.current
        val max = with(density) { (maxWidth - KNOB - 8.dp).toPx() }
        val finish: () -> Unit = {
            done = true
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            scope.launch {
                glide(max, tween(120))
                onConfirm()
            }
        }
        Box(Modifier.width(with(density) { x.toDp() } + KNOB + 8.dp).height(KNOB + 8.dp).clip(CircleShape).background(primary))
        Text(
            label, textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.align(Alignment.Center).padding(start = KNOB, end = 12.dp)
                .graphicsLayer { alpha = (1f - x / (max * 0.5f)).coerceIn(0f, 1f) },
        )
        Box(
            Modifier.padding(4.dp)
                .offset { IntOffset(x.roundToInt(), 0) }
                .size(KNOB),
            contentAlignment = Alignment.Center,
        ) {
            // Koin Koko menggelinding mengikuti jari.
            if (cheerful) KeyBadge("more", primary, KNOB, Mood.HAPPY, Modifier.graphicsLayer { if (!reduce) rotationZ = x / (KNOB.toPx() / 2) * 57.3f })
            else Box(Modifier.size(KNOB).clip(CircleShape).background(MaterialTheme.colorScheme.onPrimary), contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = primary)
            }
        }
        // Area sentuh ada di jalur yang diam. Kalau ikut bergeser bersama gagang, gagangnya tertinggal dari jari.
        Box(
            Modifier.matchParentSize()
                .draggable(
                    rememberDraggableState { d -> x = (x + d).coerceIn(0f, max) },
                    Orientation.Horizontal,
                    enabled = enabled && !done,
                    onDragStopped = {
                        if (x >= max * 0.8f) finish() else glide(0f, back)
                    },
                ),
        )
    }
}
