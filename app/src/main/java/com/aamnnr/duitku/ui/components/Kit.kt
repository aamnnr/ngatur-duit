package com.aamnnr.duitku.ui.components

import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aamnnr.duitku.ui.theme.LocalCheerful
import com.aamnnr.duitku.ui.theme.Tone
import com.aamnnr.duitku.ui.theme.pastel
import kotlinx.coroutines.launch

// Komponen dasar v7: lembar bawah, tombol, isian, baris pilihan, dan ikon berlatar pastel.

private enum class ActionRole { PRIMARY, SECONDARY, INLINE }

private val LocalActionRole = staticCompositionLocalOf { ActionRole.INLINE }
private val LocalDanger = staticCompositionLocalOf { false }

/** Menurunkan lembar dengan animasi, baru menjalankan aksinya. Null = tidak sedang di dalam lembar. */
private val LocalSheetLeave = staticCompositionLocalOf<((() -> Unit) -> Unit)?> { null }

/**
 * Tombol teks seluruh aplikasi. Di kaki [AppDialog] tampil selebar lembar; di tempat lain berupa pil lembut.
 * [stay] = lembarnya tetap terbuka setelah diketuk.
 */
@Composable
fun ActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    stay: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    val role = LocalActionRole.current
    val leave = LocalSheetLeave.current
    val scheme = MaterialTheme.colorScheme
    val soft = ButtonDefaults.buttonColors(
        containerColor = scheme.primary.copy(alpha = 0.09f), contentColor = scheme.primary,
        disabledContainerColor = scheme.onSurface.copy(alpha = 0.05f),
    )
    if (role == ActionRole.INLINE) {
        Button(onClick, modifier, enabled, colors = soft, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp), content = content)
        return
    }
    val colors = when {
        role == ActionRole.SECONDARY -> soft
        LocalDanger.current -> ButtonDefaults.buttonColors(containerColor = scheme.error, contentColor = scheme.surfaceContainerLowest)
        else -> ButtonDefaults.buttonColors()
    }
    Button(
        onClick = { if (stay || leave == null) onClick() else leave(onClick) },
        modifier = modifier.fillMaxWidth().heightIn(min = 52.dp), enabled = enabled,
        shape = MaterialTheme.shapes.medium, colors = colors, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        content = content,
    )
}

/** Tombol kaki lembar dibagi rata; yang tidak dipakai tidak menyisakan ruang. */
@Composable
private fun SheetActions(content: @Composable () -> Unit) {
    Layout(content, Modifier.fillMaxWidth().padding(top = 20.dp)) { items, c ->
        if (items.isEmpty()) return@Layout layout(c.maxWidth, 0) {}
        val gap = 12.dp.roundToPx()
        val each = (c.maxWidth - gap * (items.size - 1)) / items.size
        val placed = items.map { it.measure(c.copy(minWidth = each, maxWidth = each, minHeight = 0)) }
        layout(c.maxWidth, placed.maxOf { it.height }) { placed.forEachIndexed { i, p -> p.place(i * (each + gap), 0) } }
    }
}

/** Lembar bawah untuk semua isian dan konfirmasi. [icon] = karakter di samping judul, [danger] = aksi utamanya menghapus. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDialog(
    onDismissRequest: () -> Unit,
    confirmButton: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    icon: String? = null,
    danger: Boolean = false,
    text: (@Composable () -> Unit)? = null,
) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val leaving = remember { booleanArrayOf(false) }
    val leave: (() -> Unit) -> Unit = { action ->
        if (!leaving[0]) {
            leaving[0] = true
            scope.launch {
                runCatching { sheet.hide() }
                leaving[0] = false
                action()
                // Masih terpasang dua bingkai kemudian berarti pemanggil tidak menutupnya: naikkan lagi.
                repeat(2) { withFrameNanos { } }
                sheet.show()
            }
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheet,
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
        CompositionLocalProvider(LocalSheetLeave provides leave, LocalDanger provides danger) {
            Column(modifier.fillMaxWidth().imePadding().navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 20.dp)) {
                if (title != null) Row(Modifier.padding(bottom = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (danger) Tupi(TupiAct.WORRY, size = 72.dp) else icon?.let { ToneBadge(it, 52.dp) }
                    if (danger || icon != null) Spacer(Modifier.width(12.dp))
                    ProvideTextStyle(MaterialTheme.typography.titleLarge) { title() }
                }
                CompositionLocalProvider(LocalActionRole provides ActionRole.INLINE) {
                    text?.let { body ->
                        Box(Modifier.weight(1f, fill = false)) {
                            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
                                ProvideTextStyle(MaterialTheme.typography.bodyMedium) { body() }
                            }
                        }
                    }
                }
                if (confirmButton != null || dismissButton != null) SheetActions {
                    dismissButton?.let { CompositionLocalProvider(LocalActionRole provides ActionRole.SECONDARY) { it() } }
                    confirmButton?.let { CompositionLocalProvider(LocalActionRole provides ActionRole.PRIMARY) { it() } }
                }
            }
        }
    }
}

/** Satu pilihan di lembar: kartu lembut yang terisi dan bercentang saat dipilih. */
@Composable
fun ChoiceRow(selected: Boolean, title: String, onClick: () -> Unit, detail: String? = null, icon: String? = null) {
    val leave = LocalSheetLeave.current
    Row(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium)
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else softFill())
            .selectable(selected, role = Role.RadioButton) { if (leave != null) leave(onClick) else onClick() }
            .heightIn(min = 60.dp).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon?.let {
            KeyBadge(it, MaterialTheme.colorScheme.onSurface, 40.dp, selected)
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            detail?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        if (selected) {
            Spacer(Modifier.width(8.dp))
            Box(Modifier.size(24.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Check, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
            }
        }
    }
}

data class PickOption(val id: String?, val label: String, val detail: String? = null, val icon: String? = null)

/** Pengganti menu turun: daftar pilihan dalam lembar bawah. */
@Composable
fun PickSheet(title: String, options: List<PickOption>, selected: String?, onDismiss: () -> Unit, onPick: (String?) -> Unit) {
    AppDialog(onDismissRequest = onDismiss, title = { Text(title) }) {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { o -> ChoiceRow(o.id == selected, o.label, { onPick(o.id); onDismiss() }, o.detail, o.icon) }
        }
    }
}

/** Isian netral di atas latar lembar: abu kebiruan di Ceria, putih di Tenang. */
@Composable
fun softFill(): Color = if (LocalCheerful.current) pastel(Tone.SOFT) else MaterialTheme.colorScheme.surfaceContainerLowest

@Composable
private fun fieldColors(fill: Color): TextFieldColors = TextFieldDefaults.colors(
    focusedContainerColor = fill, unfocusedContainerColor = fill, disabledContainerColor = fill,
    errorContainerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.10f),
    focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
    disabledIndicatorColor = Color.Transparent, errorIndicatorColor = Color.Transparent,
)

/** Isian teks tanpa garis tepi, dengan label di dalam kotaknya. */
@Composable
fun SoftField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: (@Composable () -> Unit)? = null,
    placeholder: (@Composable () -> Unit)? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    prefix: (@Composable () -> Unit)? = null,
    suffix: (@Composable () -> Unit)? = null,
    isError: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    shape: Shape = MaterialTheme.shapes.medium,
    fill: Color = softFill(),
) = TextField(
    value, onValueChange, modifier, label = label, placeholder = placeholder, leadingIcon = leadingIcon, trailingIcon = trailingIcon,
    prefix = prefix, suffix = suffix, isError = isError, keyboardOptions = keyboardOptions, keyboardActions = keyboardActions,
    singleLine = singleLine, maxLines = maxLines, shape = shape, colors = fieldColors(fill),
)

@Composable
fun SoftField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
    label: (@Composable () -> Unit)? = null,
    prefix: (@Composable () -> Unit)? = null,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) = TextField(
    value, onValueChange, modifier, label = label, prefix = prefix, keyboardOptions = keyboardOptions,
    singleLine = singleLine, shape = MaterialTheme.shapes.medium, colors = fieldColors(softFill()),
)

/** Nada pastel tetap untuk tiap ikon, supaya kategori yang sama selalu berwarna sama. */
fun keyTone(key: String?): Tone = when (key) {
    "restaurant", "gift", "clock", "tag", "movie", "home" -> Tone.PEACH
    "car", "wifi", "transfer", "cloud", "mic", "clothes", "calculator", "flight" -> Tone.BLUE
    "grocery", "savings", "trending_up", "toggle", "shield", "spa", "payments" -> Tone.MINT
    "bell", "bolt", "star", "gauge", "moon", "school", "receipt" -> Tone.LEMON
    "chat", "game", "pie", "shopping_cart", "pets", "lock", "health" -> Tone.LAVENDER
    "calendar", "card", "bank", "phone", "file", "eye", "handshake" -> Tone.AQUA
    else -> Tone.entries[((key ?: "more").sumOf { it.code }) % 6]
}

/** Karakter di atas bulatan pastel; di Tenang kembali menjadi ikon garis. */
@Composable
fun ToneBadge(key: String?, size: Dp = 48.dp, tone: Tone = keyTone(key)) {
    if (!LocalCheerful.current) {
        KeyBadge(key, MaterialTheme.colorScheme.onSurface, size)
        return
    }
    Box(Modifier.size(size).clip(RoundedCornerShape(size * 0.34f)).background(pastel(tone)), contentAlignment = Alignment.Center) {
        KeyBadge(key, MaterialTheme.colorScheme.onSurface, size * 0.74f)
    }
}

/** Ubin aksi: karakter besar dan satu dua kata di atas warna pastel. */
@Composable
fun ActionTile(icon: String, label: String, tone: Tone, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier.cardClickable(onClick, MaterialTheme.shapes.large, tone = tone).padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        KeyBadge(icon, MaterialTheme.colorScheme.onSurface, 44.dp)
        Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}

/** Panah yang berputar saat bagian di bawahnya dibuka. */
@Composable
fun ExpandArrow(open: Boolean, label: String = "rincian") {
    val rotation by animateFloatAsState(if (open) 180f else 0f, softSpring(), label = "arrow")
    Icon(Icons.Outlined.KeyboardArrowDown, if (open) "Tutup $label" else "Buka $label", tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.graphicsLayer { rotationZ = rotation })
}

/** Judul bagian di dalam daftar, dengan satu aksi di kanan bila ada. */
@Composable
fun GroupTitle(title: String, modifier: Modifier = Modifier, action: String? = null, onAction: () -> Unit = {}) {
    Row(modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        action?.let { ActionButton(onAction) { Text(it) } }
    }
}

/** Baris berkarakter yang membuka layar atau lembar lain. */
@Composable
fun LinkRow(icon: String, title: String, subtitle: String, tone: Tone, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(modifier.fillMaxWidth().cardClickable(onClick, tone = tone).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        KeyBadge(icon, MaterialTheme.colorScheme.onSurface, 48.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
