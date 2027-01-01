package com.aamnnr.duitku.ui.components

import com.aamnnr.duitku.ui.theme.Tone
import com.aamnnr.duitku.ui.theme.LocalDarkTheme
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.animation.core.spring
import android.app.Activity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.aamnnr.duitku.domain.TransactionItem
import com.aamnnr.duitku.ui.formatRupiah
import com.aamnnr.duitku.ui.theme.ExpenseRed
import com.aamnnr.duitku.ui.theme.TransferBlue
import kotlin.math.roundToInt

/** Mengatur warna ikon status bar: [lightIcons] = ikon putih (untuk header gelap). */
@Composable
fun StatusBarIcons(lightIcons: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return
    // Di tema gelap semua latar gelap, jadi ikonnya selalu putih.
    @Suppress("NAME_SHADOWING") val lightIcons = lightIcons || LocalDarkTheme.current
    DisposableEffect(lightIcons) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val previous = controller?.isAppearanceLightStatusBars
        controller?.isAppearanceLightStatusBars = !lightIcons
        onDispose { if (previous != null) controller?.isAppearanceLightStatusBars = previous }
    }
}

/**
 * Nominal rupiah yang digitnya berputar dari nilai lama ke nilai baru ([RollingNumber]). Nilai akhir selalu tepat.
 * [hideable] = ikut disembunyikan oleh tombol mata (hanya untuk saldo utama & dompet).
 */
@Composable
fun AnimatedRupiah(
    amount: Long,
    style: TextStyle,
    color: Color = Color.Unspecified,
    modifier: Modifier = Modifier,
    hideable: Boolean = false,
    prefix: String = "",
) {
    val reduce = LocalReduceMotion.current
    val hidden = hideable && LocalHideBalance.current
    // Saat disembunyikan/ditampilkan, teks bergeser dan memudar alih-alih berganti mendadak.
    AnimatedContent(
        targetState = hidden,
        transitionSpec = {
            if (reduce) fadeIn(tween(REDUCED_FADE_MS)) togetherWith fadeOut(tween(REDUCED_FADE_MS))
            else (fadeIn(tween(220)) + slideInVertically(tween(260, easing = EmphasizedEasing)) { it / 3 })
                .togetherWith(fadeOut(tween(140)) + slideOutVertically(tween(200)) { -it / 3 })
        },
        modifier = modifier,
        label = "hideBalance",
    ) { isHidden ->
        if (isHidden) Text("${prefix}Rp ••••••", style = style, color = color)
        else RollingNumber(prefix + formatRupiah(amount), amount, style, color = color)
    }
}

@Composable
fun KopiCard(
    modifier: Modifier = Modifier,
    /** Bila diisi, kartu bisa diketuk dan mengecil tipis saat ditekan. */
    onClick: (() -> Unit)? = null,
    /** Nada di Ceria; null = putih, untuk kartu di dalam kelompok berwarna. */
    tone: Tone? = Tone.SOFT,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .then(if (onClick != null) Modifier.cardClickable(onClick, tone = tone) else Modifier.cardSurface(tone = tone))
            .padding(16.dp),
        content = content,
    )
}

/** Label kecil untuk fitur yang belum dibuat. */
@Composable
fun SoonBadge(modifier: Modifier = Modifier) {
    Text(
        "Segera",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

/** Pemilih periode berbentuk pil. Bisa diketuk panahnya atau digeser kiri/kanan. */
@Composable
fun PeriodPill(
    label: String,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    canNext: Boolean,
    contentColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier,
) {
    // Arah pergeseran label mengikuti tombol/usapan terakhir.
    var forward by remember { mutableStateOf(true) }
    val goPrev by rememberUpdatedState { forward = false; onPrev() }
    val goNext by rememberUpdatedState { forward = true; onNext() }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(containerColor)
            .pointerInput(canNext) {
                var total = 0f
                detectHorizontalDragGestures(
                    onDragStart = { total = 0f },
                    onDragEnd = {
                        if (total > 80f) goPrev() else if (total < -80f && canNext) goNext()
                    },
                ) { _, delta -> total += delta }
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = { goPrev() }, modifier = Modifier.size(36.dp)) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Sebelumnya", tint = contentColor)
        }
        SwapContent(label, forward = forward) { Text(it, color = contentColor, style = MaterialTheme.typography.labelLarge) }
        IconButton(onClick = { goNext() }, enabled = canNext, modifier = Modifier.size(36.dp)) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight, "Berikutnya",
                tint = if (canNext) contentColor else contentColor.copy(alpha = 0.3f),
            )
        }
    }
}

/**
 * Grafik garis + area sederhana. Ketuk grafik untuk melihat nilai titik terdekat.
 * [labels] sejajar dengan [values]; dipakai untuk keterangan titik yang diketuk.
 */
@Composable
fun TrendChart(
    values: List<Long>,
    labels: List<String>,
    lineColor: Color,
    modifier: Modifier = Modifier,
    height: Int = 96,
) {
    var selected by remember(values) { mutableIntStateOf(-1) }
    // Morph: garis tumbuh dari dasar saat pertama tampil, lalu berubah bentuk dari data lama ke data baru.
    val reduce = LocalReduceMotion.current
    val shownOnce = rememberSaveable { booleanArrayOf(false) }
    val from = remember { arrayOf(if (shownOnce[0]) values else emptyList()) }
    val current = remember { arrayOf(values) }
    val morph = remember { Animatable(if (reduce || shownOnce[0]) 1f else 0f) }
    LaunchedEffect(values) {
        val changed = current[0] != values
        if (changed) {
            from[0] = current[0]
            current[0] = values
            morph.snapTo(if (reduce) 1f else 0f)
        }
        shownOnce[0] = true
        if (morph.value < 1f) morph.animateTo(1f, spring(1f, 120f))
    }
    val haptic = LocalHapticFeedback.current
    val dotRing = MaterialTheme.colorScheme.surfaceContainerLowest
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    Column(modifier) {
        Text(
            if (selected in values.indices) "${labels.getOrElse(selected) { "" }} · ${formatRupiah(values[selected])}"
            else "Ketuk grafik untuk melihat detail",
            style = MaterialTheme.typography.labelMedium,
            color = if (selected in values.indices) lineColor else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(height.dp)
                .padding(top = 8.dp)
                .pointerInput(values) {
                    detectTapGestures { pos ->
                        if (values.size < 2) return@detectTapGestures
                        val step = size.width / (values.size - 1).toFloat()
                        selected = (pos.x / step).roundToInt().coerceIn(0, values.lastIndex)
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val old = from[0]
                val oldMax = (old.maxOrNull() ?: 0L).coerceAtLeast(1L).toFloat()
                // Data baru sudah terbaca tetapi animasinya belum mulai: tampilkan bentuk lama satu frame.
                val p = if (current[0] != values) (if (reduce) 1f else 0f) else morph.value
                val before = if (current[0] != values) current[0] else old
                val beforeMax = if (current[0] != values) (before.maxOrNull() ?: 0L).coerceAtLeast(1L).toFloat() else oldMax
                val max = (values.maxOrNull() ?: 0L).coerceAtLeast(1L).toFloat()
                // Garis bantu tipis: dasar, tengah, dan puncak data.
                listOf(0f, 0.46f, 0.92f).forEach { level ->
                    val y = size.height * (1f - level)
                    drawLine(gridColor, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                }
                if (values.size < 2) return@Canvas
                val step = size.width / (values.size - 1)
                val pts = values.mapIndexed { i, v ->
                    // Titik lama diambil menurut posisi relatif, karena jumlah titik bisa berbeda (7 hari vs 31 hari).
                    val start = if (before.isEmpty()) 0f
                        else before[(i * before.lastIndex.toFloat() / values.lastIndex).roundToInt()] / beforeMax
                    val level = start + (v / max - start) * p
                    Offset(i * step, size.height - level * size.height * 0.92f)
                }
                val line = Path().apply {
                    moveTo(pts[0].x, pts[0].y)
                    for (i in 1 until pts.size) {
                        val mid = (pts[i - 1].x + pts[i].x) / 2
                        cubicTo(mid, pts[i - 1].y, mid, pts[i].y, pts[i].x, pts[i].y)
                    }
                }
                val area = Path().apply {
                    addPath(line)
                    lineTo(pts.last().x, size.height)
                    lineTo(pts.first().x, size.height)
                    close()
                }
                drawPath(area, Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.16f), lineColor.copy(alpha = 0f))))
                drawPath(line, lineColor, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                if (selected in pts.indices) {
                    val dot = pts[selected]
                    drawLine(lineColor.copy(alpha = 0.4f), Offset(dot.x, 0f), Offset(dot.x, size.height), 1.dp.toPx())
                    drawCircle(dotRing, 6.dp.toPx(), dot)
                    drawCircle(lineColor, 4.dp.toPx(), dot)
                }
            }
        }
    }
}

/** Baris transaksi yang bisa digeser: ke kiri = hapus, ke kanan = ubah. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeTransactionRow(
    item: TransactionItem,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    peer: String? = null,
    merged: Boolean = false,
) {
    val haptic = LocalHapticFeedback.current
    val state = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.EndToStart -> {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onDelete()
                    true
                }
                SwipeToDismissBoxValue.StartToEnd -> {
                    onClick()
                    false
                }
                SwipeToDismissBoxValue.Settled -> false
            }
        },
    )
    val deleteColor = ExpenseRed
    val editColor = TransferBlue
    val shape = RoundedCornerShape(16.dp)
    SwipeToDismissBox(
        state = state,
        modifier = modifier.padding(horizontal = 16.dp, vertical = 4.dp).clip(shape),
        backgroundContent = {
            // Jangan gambar apa pun saat diam, agar warnanya tidak mengintip di sudut kartu.
            if (state.dismissDirection == SwipeToDismissBoxValue.Settled) return@SwipeToDismissBox
            val toDelete = state.dismissDirection == SwipeToDismissBoxValue.EndToStart
            Row(
                Modifier
                    .fillMaxSize()
                    .background(if (toDelete) deleteColor else editColor)
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (toDelete) Arrangement.End else Arrangement.Start,
            ) {
                Icon(if (toDelete) Icons.Outlined.Delete else Icons.Outlined.Edit, null, tint = Color.White)
                Text(
                    if (toDelete) " Hapus" else " Ubah",
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
    ) {
        // Alas warna latar agar warna aksi geser tidak mengintip di tepi kartu.
        Box(Modifier.background(MaterialTheme.colorScheme.background, shape)) {
            TransactionRow(item, onClick = onClick, inset = false, peer = peer, merged = merged)
        }
    }
}
