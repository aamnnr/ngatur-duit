package com.aamnnr.duitku.ui.components

import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.lerp
import com.aamnnr.duitku.ui.theme.Dongker
import com.aamnnr.duitku.ui.theme.LocalCheerful
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aamnnr.duitku.domain.WalletWithBalance
import com.aamnnr.duitku.ui.formatRupiah
import com.aamnnr.duitku.ui.theme.ExpenseRed
import com.aamnnr.duitku.ui.theme.IncomeGreen

/**
 * True bila pengguna memilih menyembunyikan saldo (tombol mata di Beranda & Dompet).
 * Hanya total saldo dan saldo kartu dompet yang disembunyikan; nominal lain tetap tampil.
 */
val LocalHideBalance = compositionLocalOf { false }

/** Nominal rupiah biasa. [hideable] = ikut disembunyikan bila tombol mata aktif (khusus saldo). */
@Composable
fun money(amount: Long, prefix: String = "", hideable: Boolean = false): String =
    if (hideable && LocalHideBalance.current) "${prefix}Rp ••••••" else prefix + formatRupiah(amount)

/** Tombol bulat (lonceng, mata, aksi dompet). [badge] = titik merah. */
@Composable
fun CircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    badge: Boolean = false,
    tint: Color = MaterialTheme.colorScheme.onSurface,
) {
    Box(modifier.size(size)) {
        Box(
            Modifier
                .size(size)
                .cardClickable(onClick, CircleShape, pressedScale = 0.96f),
            contentAlignment = Alignment.Center,
        ) { MorphIcon(icon, contentDescription, Modifier.size(size * 0.46f), tint) }
        // Titik merah muncul dan hilang halus.
        val dot by animateFloatAsState(if (badge) 1f else 0f, softSpring(), label = "badge")
        if (dot > 0.01f) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = size * 0.18f, end = size * 0.18f)
                    .graphicsLayer { scaleX = dot; scaleY = dot }
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                    .padding(1.5.dp)
                    .clip(CircleShape)
                    .background(ExpenseRed),
            )
        }
    }
}

/** Status penyimpanan di Beranda: backup otomatis berjalan, gagal, atau data hanya di HP. */
enum class BackupStatus { SAVED, FAILED, LOCAL }

/** Kartu dompet: grafit pejal dengan koin Koko timbul di sisi kanan, seperti cetakan pada buku tabungan. */
@Composable
fun WalletHeroCard(
    wallet: WalletWithBalance,
    ownerName: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val ink = Color(0xFFF5F5F7)
    val muted = ink.copy(alpha = 0.68f)
    val shape = RoundedCornerShape(20.dp)
    val source = remember { MutableInteractionSource() }
    val info = listOfNotNull(wallet.institution?.takeIf { it.isNotBlank() }, if (wallet.isDefault) "Utama" else null)
        .joinToString(" · ").ifBlank { "Dompet" }
    Column(
        modifier
            .fillMaxWidth()
            .height(200.dp)
            .then(if (onClick != null) Modifier.pressScale(source) else Modifier)
            .clip(shape)
            .background(Brush.verticalGradient(walletGradient(wallet.color)))
            .drawBehind { embossedCoin() }
            .border(1.dp, Color.White.copy(alpha = 0.10f), shape)
            .then(if (onClick != null) Modifier.clickable(source, LocalIndication.current, onClick = onClick) else Modifier)
            .padding(20.dp),
    ) {
        Text(wallet.name, color = ink, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(info, color = muted, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.weight(1f))
        Text("Saldo tersedia", color = muted, style = MaterialTheme.typography.bodySmall)
        AnimatedRupiah(wallet.balance, MaterialTheme.typography.headlineMedium, ink, hideable = true)
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(ownerName.ifBlank { "Pemilik" }, color = muted, style = MaterialTheme.typography.bodySmall,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            wallet.accountSuffix?.let {
                Spacer(Modifier.width(12.dp))
                Text("•••• $it", color = muted, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

private val LEGACY_DEFAULTS = setOf(0xFF2A2421L, 0xFF3B2F2AL)

/** Tenang: grafit untuk semua dompet. Ceria: warna dompet, digelapkan sampai teks putihnya terbaca jelas. */
@Composable
private fun walletGradient(argb: Long?): List<Color> {
    // Cokelat tua = warna bawaan versi lama, artinya pengguna belum memilih warna sendiri.
    if (!LocalCheerful.current || argb == null || argb in LEGACY_DEFAULTS) {
        return if (LocalCheerful.current) listOf(Color(0xFF1C4570), Dongker) else listOf(Color(0xFF2E2E31), Color(0xFF1C1C1E))
    }
    return remember(argb) {
        var top = Color(argb).copy(alpha = 1f)
        while (1.05f / (top.luminance() + 0.05f) < 6.5f) top = lerp(top, Color.Black, 0.06f)
        listOf(top, lerp(top, Color.Black, 0.22f))
    }
}

/** Koin Koko yang ditekan ke permukaan kartu: gerigi tepi, cincin dalam, mata dan senyum. Terang dari kiri atas. */
private fun DrawScope.embossedCoin() {
    val r = size.height * 0.54f
    val c = Offset(size.width - r * 0.60f, size.height * 0.34f)
    val light = Color.White
    val box = Offset(c.x - r, c.y - r)
    val relief = Brush.linearGradient(
        listOf(light.copy(alpha = 0.13f), light.copy(alpha = 0.02f)), box, Offset(c.x + r, c.y + r),
    )
    drawCircle(relief, r, c)
    // Gerigi tepi koin.
    val teeth = 96
    repeat(teeth) { i ->
        val a = (2 * PI * i / teeth).toFloat()
        val dir = Offset(cos(a), sin(a))
        // Sisi yang menghadap cahaya lebih terang.
        val lit = ((-dir.x - dir.y) / 2f + 0.7f).coerceIn(0.2f, 1f)
        drawLine(light.copy(alpha = 0.20f * lit), c + dir * (r * 0.94f), c + dir * (r * 0.99f), 1.2.dp.toPx())
    }
    val ring = Brush.linearGradient(listOf(light.copy(alpha = 0.30f), light.copy(alpha = 0.05f)), box, Offset(c.x + r, c.y + r))
    drawCircle(ring, r, c, style = Stroke(1.dp.toPx()))
    drawCircle(ring, r * 0.86f, c, style = Stroke(1.5.dp.toPx()))
    // Wajah: bayangan digeser sedikit agar tampak menjorok ke dalam.
    fun face(shift: Offset, color: Color) {
        val o = c + shift
        listOf(-1f, 1f).forEach { s ->
            drawOval(color, Offset(o.x + s * r * 0.30f - r * 0.055f, o.y - r * 0.16f), Size(r * 0.11f, r * 0.18f))
        }
        drawArc(color, 25f, 130f, false, Offset(o.x - r * 0.26f, o.y - r * 0.16f), Size(r * 0.52f, r * 0.48f),
            style = Stroke(r * 0.05f, cap = StrokeCap.Round))
    }
    face(Offset(1.dp.toPx(), 1.dp.toPx()), light.copy(alpha = 0.16f))
    face(Offset.Zero, Color.Black.copy(alpha = 0.72f))
}

/** Kartu progres pengeluaran terhadap batas bulanan. */
@Composable
fun MonthlyProgressCard(
    title: String,
    spent: Long,
    limit: Long,
    onSetLimit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ratio = if (limit > 0) spent.toFloat() / limit else 0f
    val (status, color) = when {
        limit <= 0 -> "Ketuk untuk mengatur batas bulanan" to MaterialTheme.colorScheme.onSurfaceVariant
        ratio >= 1f -> "Melewati batas" to ExpenseRed
        ratio >= 0.75f -> "Mulai waspada" to WarnAmber
        else -> "Terkontrol rapi" to IncomeGreen
    }
    Column(modifier.fillMaxWidth().cardClickable(onSetLimit).padding(16.dp)) {
        Text(title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
        Row {
            RollingNumber(money(spent), spent, MaterialTheme.typography.titleLarge, Modifier.alignByBaseline())
            if (limit > 0) {
                Spacer(Modifier.width(8.dp))
                Text("dari ${money(limit)}", style = MaterialTheme.typography.bodyMedium, maxLines = 1,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.alignByBaseline())
            }
        }
        Spacer(Modifier.height(12.dp))
        ProgressTrack(if (limit > 0) ratio else 0f, color, height = 8.dp)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(status, style = MaterialTheme.typography.bodySmall, color = color, modifier = Modifier.weight(1f))
            if (limit > 0) {
                Text("${(ratio * 100).toInt()}% dari batas", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** Kartu aksi cepat: ikon dalam kotak lembut + judul + subjudul. */
@Composable
fun QuickActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.cardClickable(onClick).padding(16.dp)) {
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(tint.copy(alpha = 0.06f)),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = tint, modifier = Modifier.size(24.dp)) }
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.titleSmall)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

/** Ilustrasi garis sederhana (struk + koin) untuk status kosong. */
@Composable
fun LineArtReceipt(modifier: Modifier = Modifier, size: Dp = 88.dp) {
    val line = MaterialTheme.colorScheme.outline
    val accent = MaterialTheme.colorScheme.secondary
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val stroke = Stroke(width = w * 0.025f, cap = StrokeCap.Round)
        // Struk dengan tepi bawah bergerigi.
        val left = w * 0.18f
        val right = w * 0.62f
        val topY = w * 0.12f
        val bottomY = w * 0.82f
        drawRoundRect(line, Offset(left, topY), Size(right - left, bottomY - topY), CornerRadius(w * 0.04f), style = stroke)
        listOf(0.28f, 0.38f, 0.48f).forEach { y ->
            drawLine(line, Offset(left + w * 0.08f, w * y), Offset(right - w * 0.08f, w * y), stroke.width, StrokeCap.Round)
        }
        drawLine(line, Offset(left + w * 0.08f, w * 0.62f), Offset(left + w * 0.22f, w * 0.62f), stroke.width, StrokeCap.Round)
        // Koin.
        drawCircle(accent, radius = w * 0.17f, center = Offset(w * 0.7f, w * 0.68f), style = stroke)
        drawLine(accent, Offset(w * 0.7f, w * 0.6f), Offset(w * 0.7f, w * 0.76f), stroke.width, StrokeCap.Round)
    }
}
