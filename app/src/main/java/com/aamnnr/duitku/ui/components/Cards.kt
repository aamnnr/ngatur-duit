package com.aamnnr.duitku.ui.components

import androidx.compose.foundation.layout.Arrangement
import com.aamnnr.duitku.ui.theme.LocalDarkTheme
import com.aamnnr.duitku.ui.theme.pastel
import androidx.compose.animation.animateColorAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxHeight
import com.aamnnr.duitku.ui.theme.Tone
import androidx.compose.ui.graphics.luminance
import com.aamnnr.duitku.ui.theme.LocalCheerful
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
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

/**
 * Kartu dompet: warna muda dari warna dompet, dengan ikonnya besar di kanan.
 * Tenang: kartu putih dengan ikon garis.
 */
@Composable
fun WalletHeroCard(wallet: WalletWithBalance, ownerName: String, modifier: Modifier = Modifier) {
    val cheerful = LocalCheerful.current
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = if (cheerful) ink.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
    val shape = MaterialTheme.shapes.extraLarge
    val tint = walletTint(wallet)
    val info = listOfNotNull(
        wallet.institution?.takeIf { it.isNotBlank() },
        if (wallet.isDefault) "Utama" else null,
        wallet.accountSuffix?.let { "akhiran $it" },
    ).joinToString(", ").ifBlank { ownerName.ifBlank { "Dompet" } }
    Box(
        modifier.fillMaxWidth().height(176.dp)
            .then(if (cheerful) Modifier.clip(shape).background(tint) else Modifier.cardSurface(shape))
            .drawBehind {
                // Bukit tempat karakternya berdiri.
                if (cheerful) drawOval(
                    Color.White.copy(alpha = if (tint.luminance() > 0.4f) 0.45f else 0.08f),
                    Offset(size.width * 0.52f, size.height * 0.70f), Size(size.width * 0.62f, size.height * 0.75f),
                )
            },
    ) {
        Box(Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = if (cheerful) 24.dp else 20.dp)) {
            KeyBadge(wallet.icon, ink, if (cheerful) 116.dp else 56.dp)
        }
        Column(Modifier.padding(20.dp).fillMaxHeight()) {
            Text(wallet.name, color = ink, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(info, color = muted, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.weight(1f))
            Text("Saldo", color = muted, style = MaterialTheme.typography.bodySmall)
            AnimatedRupiah(wallet.balance, if (wallet.balance < 1_000_000_000) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge, ink, hideable = true)
        }
    }
}

private val LEGACY_DEFAULTS = setOf(0xFF2A2421L, 0xFF3B2F2AL)

/** Warna dompet yang dimudakan (digelapkan di mode gelap) supaya teksnya selalu terbaca. */
@Composable
private fun walletTint(wallet: WalletWithBalance): Color {
    val argb = wallet.color
    // Cokelat tua = warna bawaan versi lama, artinya pengguna belum memilih warna sendiri.
    if (argb == null || argb in LEGACY_DEFAULTS) return pastel(Tone.BLUE)
    // Hanya rona yang dipakai; kepekatannya tetap, jadi kartunya cerah walau warna pilihannya gelap atau kusam.
    val hsv = FloatArray(3).also { android.graphics.Color.colorToHSV(argb.toInt(), it) }
    val dark = LocalDarkTheme.current
    return if (hsv[1] < 0.08f) pastel(Tone.SOFT) else Color.hsv(hsv[0], if (dark) 0.55f else 0.26f, if (dark) 0.32f else 0.97f)
}

/** Pemilih dompet: karakter dan nama, yang aktif terisi. */
@Composable
fun WalletPicker(wallets: List<WalletWithBalance>, selected: Int, onPick: (Int) -> Unit, modifier: Modifier = Modifier) {
    val scroll = rememberLazyListState()
    LaunchedEffect(selected) { scroll.animateScrollToItem((selected - 1).coerceAtLeast(0)) }
    LazyRow(modifier, scroll, PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        itemsIndexed(wallets, key = { _, w -> w.id }) { i, w ->
            val on = i == selected
            val fill by animateColorAsState(if (on) MaterialTheme.colorScheme.primary else softFill(), label = "wallet")
            Row(
                Modifier.clip(RoundedCornerShape(50)).background(fill).selectable(on, role = Role.Tab) { onPick(i) }
                    .heightIn(min = 48.dp).padding(start = 8.dp, end = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                KeyBadge(w.icon, if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface, 32.dp, selected = on)
                Spacer(Modifier.width(8.dp))
                Text(w.name, style = MaterialTheme.typography.labelLarge, maxLines = 1,
                    color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
            }
        }
    }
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
    Column(modifier.fillMaxWidth().cardClickable(onSetLimit, tone = Tone.BLUE).padding(16.dp)) {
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
