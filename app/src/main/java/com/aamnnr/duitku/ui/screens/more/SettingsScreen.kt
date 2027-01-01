package com.aamnnr.duitku.ui.screens.more

import kotlinx.coroutines.delay
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import com.aamnnr.duitku.ui.screens.menu.MenuItem
import com.aamnnr.duitku.ui.components.systemReduceMotion
import com.aamnnr.duitku.ui.components.sharedContainer
import com.aamnnr.duitku.ui.components.AVATAR_KEY
import com.aamnnr.duitku.data.repository.Flags
import androidx.compose.material.icons.outlined.Animation
import com.aamnnr.duitku.ui.components.MorphChip
import com.aamnnr.duitku.ui.components.AppDialog
import com.aamnnr.duitku.domain.PayCycle
import com.aamnnr.duitku.ui.screens.plan.PaydayFields
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.aamnnr.duitku.AppContainer
import com.aamnnr.duitku.BuildConfig
import com.aamnnr.duitku.data.local.ProfileEntity
import com.aamnnr.duitku.data.repository.AppMood
import com.aamnnr.duitku.data.repository.ThemeMode
import com.aamnnr.duitku.domain.ProfileType
import com.aamnnr.duitku.ui.appViewModel
import com.aamnnr.duitku.ui.components.SoonBadge
import com.aamnnr.duitku.ui.components.StatusBarIcons
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.VisibilityOff
import com.aamnnr.duitku.ui.components.CircleButton
import com.aamnnr.duitku.ui.components.cardSurface
import com.aamnnr.duitku.ui.formatCompact
import com.aamnnr.duitku.ui.screens.home.LimitDialog
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MoreState(
    val profiles: List<ProfileEntity> = emptyList(),
    val activeId: String? = null,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val mood: AppMood = AppMood.CHEERFUL,
    val displayName: String = "",
    val hideBalance: Boolean = false,
    val reduceMotion: Boolean = false,
    val monthlyLimit: Long = 0,
    val cycle: PayCycle = PayCycle(),
) {
    val active: ProfileEntity? get() = profiles.firstOrNull { it.id == activeId }
}

@OptIn(ExperimentalCoroutinesApi::class)
class MoreViewModel(private val c: AppContainer) : ViewModel() {
    private val base = combine(c.profiles.profiles, c.profiles.activeProfileId, c.settings.themeMode) { p, a, t ->
        MoreState(p, a, t)
    }
    private val limit = c.profiles.activeProfileId.flatMapLatest { c.settings.monthlyLimit(it) }

    val state = combine(base, c.settings.displayName, c.settings.hideBalance, limit, c.settings.payCycle) { b, n, h, l, cy ->
        b.copy(displayName = n, hideBalance = h, monthlyLimit = l, cycle = cy)
    }.combine(c.settings.flag(Flags.REDUCE_MOTION)) { st, reduce -> st.copy(reduceMotion = reduce) }
        .combine(c.settings.appMood) { st, mood -> st.copy(mood = mood) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MoreState())

    fun setName(name: String) = viewModelScope.launch { c.settings.setDisplayName(name) }
    fun setHide(hide: Boolean) = viewModelScope.launch { c.settings.setHideBalance(hide) }
    fun setReduceMotion(on: Boolean) = viewModelScope.launch { c.settings.setFlag(Flags.REDUCE_MOTION, on) }
    fun setCycle(cycle: PayCycle) = viewModelScope.launch { c.settings.setPayCycle(cycle) }
    fun setLimit(amount: Long) = viewModelScope.launch { c.settings.setMonthlyLimit(c.profiles.activeProfileId.first(), amount) }

    fun switchTo(id: String) = viewModelScope.launch { c.profiles.switchTo(id) }
    fun create(name: String, type: ProfileType) = viewModelScope.launch { c.profiles.createProfile(name, type) }
    fun rename(profile: ProfileEntity, name: String) = viewModelScope.launch { c.profiles.rename(profile, name) }
    fun setMood(mood: AppMood) = viewModelScope.launch { c.settings.setAppMood(mood) }
    fun setTheme(mode: ThemeMode) = viewModelScope.launch { c.settings.setThemeMode(mode) }
}

private fun ProfileType.label() = if (this == ProfileType.BUSINESS) "Usaha" else "Pribadi"

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenInsight: () -> Unit,
    onOpenWallets: () -> Unit,
    onOpenCategories: () -> Unit,
) {
    val vm = appViewModel { MoreViewModel(it) }
    val s by vm.state.collectAsStateWithLifecycle()
    var profileDialog by remember { mutableStateOf(false) }
    var creating by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<ProfileEntity?>(null) }
    var themeDialog by remember { mutableStateOf(false) }
    var moodDialog by remember { mutableStateOf(false) }
    var nameDialog by remember { mutableStateOf(false) }
    var limitDialog by remember { mutableStateOf(false) }
    var paydayDialog by remember { mutableStateOf(false) }
    StatusBarIcons(lightIcons = false)
    val menuFocus = com.aamnnr.duitku.ui.appContainer().menuFocus
    var focusGroup by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        when (menuFocus.value) {
            MenuItem.MOOD.name -> moodDialog = true
            MenuItem.PROFILES.name -> profileDialog = true
            MenuItem.BACKUP.name, MenuItem.SECURITY.name -> focusGroup = "Keamanan dan data"
            MenuItem.AUTOMATION.name -> focusGroup = "Otomatis"
        }
        menuFocus.value = null
    }

    CompositionLocalProvider(LocalFocusGroup provides focusGroup) {
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircleButton(Icons.AutoMirrored.Filled.ArrowBack, "Kembali", onBack)
            Spacer(Modifier.width(12.dp))
            Text("Profil & pengaturan", style = MaterialTheme.typography.headlineSmall)
        }
        Spacer(Modifier.height(20.dp))

        // Kartu pengguna: nama tampil untuk sapaan dan kartu dompet.
        Row(
            Modifier
                .fillMaxWidth()
                .cardSurface()
                .clickable { nameDialog = true }
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.sharedContainer(AVATAR_KEY, CircleShape).size(52.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    s.displayName.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.take(1).uppercase() }.ifEmpty { "D" },
                    color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.titleMedium,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(s.displayName.ifBlank { "Atur nama kamu" }, style = MaterialTheme.typography.titleMedium)
                Text("Data tersimpan di HP ini", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Outlined.Edit, "Ubah nama", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(12.dp))
        // Profil keuangan aktif
        Row(
            Modifier
                .fillMaxWidth()
                .cardSurface()
                .clickable { profileDialog = true }
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.SwapHoriz, null, tint = MaterialTheme.colorScheme.secondary)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Profil keuangan: ${s.active?.name.orEmpty()}", style = MaterialTheme.typography.titleSmall)
                Text("${s.active?.type?.label().orEmpty()} · ketuk untuk ganti atau buat profil",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Group("Keuangan") {
            SettingRow(Icons.Outlined.AccountBalanceWallet, "Dompet", onClick = onOpenWallets)
            SettingRow(Icons.Outlined.Category, "Kategori", onClick = onOpenCategories)
            SettingRow(
                Icons.Outlined.Speed,
                "Batas pengeluaran bulanan",
                value = if (s.monthlyLimit > 0) formatCompact(s.monthlyLimit) else "Belum diatur",
                onClick = { limitDialog = true },
            )
            SettingRow(
                Icons.Outlined.CalendarMonth,
                "Tanggal gajian",
                value = when {
                    s.cycle.isCalendar -> "Tanggal 1"
                    s.cycle.startNextDay -> "Tanggal ${s.cycle.day} · periode ${s.cycle.day + 1}–${s.cycle.day}"
                    else -> "Tanggal ${s.cycle.day}"
                },
                onClick = { paydayDialog = true },
            )
        }
        AutomationAndSecurity(onOpenInsight)
        Group("Tampilan") {
            SettingRow(Icons.Outlined.EmojiEmotions, "Suasana aplikasi", value = s.mood.label, onClick = { moodDialog = true })
            SettingRow(Icons.Outlined.DarkMode, "Tema", value = s.theme.label, onClick = { themeDialog = true })
            SettingRow(
                Icons.Outlined.VisibilityOff,
                "Sembunyikan saldo",
                value = if (s.hideBalance) "Aktif" else "Mati",
                onClick = { vm.setHide(!s.hideBalance) },
            )
            // Pengaturan "Hapus animasi" di Android selalu dihormati, jadi sakelarnya ikut menyala dan terkunci.
            val systemReduced = systemReduceMotion()
            SettingRow(
                Icons.Outlined.Animation,
                "Kurangi animasi",
                value = if (systemReduced) "Aktif mengikuti pengaturan aksesibilitas HP"
                else "Gerak dan pantulan diganti pudar singkat",
                checked = s.reduceMotion || systemReduced,
                onClick = if (systemReduced) null else ({ vm.setReduceMotion(!s.reduceMotion) }),
            )
        }
        Group("Tentang") {
            SettingRow(Icons.Outlined.Info, "Duitku ${BuildConfig.VERSION_NAME}", value = "Data tersimpan di perangkat ini")
        }
        Spacer(Modifier.height(16.dp))
    }
    }

    if (profileDialog) {
        AppDialog(
            onDismissRequest = { profileDialog = false },
            title = { Text("Profil keuangan") },
            text = {
                Column {
                    s.profiles.forEach { p ->
                        Row(
                            Modifier.fillMaxWidth().clickable { vm.switchTo(p.id); profileDialog = false },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = p.id == s.activeId, onClick = { vm.switchTo(p.id); profileDialog = false })
                            Column {
                                Text(p.name, style = MaterialTheme.typography.bodyLarge)
                                Text(p.type.label(), style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { profileDialog = false; creating = true }) { Text("Profil baru") } },
            dismissButton = {
                TextButton(onClick = { profileDialog = false; renaming = s.active }) { Text("Ganti nama") }
            },
        )
    }
    if (creating) {
        ProfileDialog("Profil baru", "", showType = true, onDismiss = { creating = false }) { name, type ->
            vm.create(name, type)
            creating = false
        }
    }
    renaming?.let { p ->
        ProfileDialog("Ganti nama profil", p.name, showType = false, onDismiss = { renaming = null }) { name, _ ->
            vm.rename(p, name)
            renaming = null
        }
    }
    if (nameDialog) {
        var name by remember { mutableStateOf(s.displayName) }
        AppDialog(
            onDismissRequest = { nameDialog = false },
            title = { Text("Nama kamu") },
            text = {
                OutlinedTextField(name, { name = it.take(40) }, label = { Text("Tampil di Beranda dan kartu dompet") }, singleLine = true)
            },
            confirmButton = { TextButton(onClick = { vm.setName(name); nameDialog = false }) { Text("Simpan") } },
            dismissButton = { TextButton(onClick = { nameDialog = false }) { Text("Batal") } },
        )
    }
    if (paydayDialog) {
        var day by remember { mutableIntStateOf(s.cycle.day) }
        var shift by remember { mutableStateOf(s.cycle.shiftWeekend) }
        var nextDay by remember { mutableStateOf(s.cycle.startNextDay) }
        AppDialog(
            onDismissRequest = { paydayDialog = false },
            title = { Text("Tanggal gajian") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Periode bulanan (batas, anggaran, Insight, widget, rekap) dimulai dari tanggal ini.",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    PaydayFields(day, { day = it }, shift, { shift = it }, nextDay, { nextDay = it })
                }
            },
            confirmButton = { TextButton(onClick = { vm.setCycle(PayCycle(day, shift, nextDay)); paydayDialog = false }) { Text("Simpan") } },
            dismissButton = { TextButton(onClick = { paydayDialog = false }) { Text("Batal") } },
        )
    }
    if (limitDialog) {
        LimitDialog(current = s.monthlyLimit, onDismiss = { limitDialog = false }) {
            vm.setLimit(it)
            limitDialog = false
        }
    }
    if (themeDialog) {
        AppDialog(
            onDismissRequest = { themeDialog = false },
            title = { Text("Tema") },
            text = {
                Column {
                    ThemeMode.entries.forEach { m ->
                        Row(
                            Modifier.fillMaxWidth().clickable { vm.setTheme(m); themeDialog = false },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = s.theme == m, onClick = { vm.setTheme(m); themeDialog = false })
                            Text(m.label)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { themeDialog = false }) { Text("Tutup") } },
        )
    }
    if (moodDialog) {
        AppDialog(
            onDismissRequest = { moodDialog = false },
            title = { Text("Suasana aplikasi") },
            text = {
                Column {
                    AppMood.entries.forEach { m ->
                        Row(
                            Modifier.fillMaxWidth().clickable { vm.setMood(m); moodDialog = false }.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = s.mood == m, onClick = { vm.setMood(m); moodDialog = false })
                            Column {
                                Text(m.label, style = MaterialTheme.typography.bodyLarge)
                                Text(m.description, style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { moodDialog = false }) { Text("Tutup") } },
        )
    }
}

/** Judul kelompok yang dituju dari Semua menu. */
internal val LocalFocusGroup = staticCompositionLocalOf<String?> { null }

@Composable
internal fun Group(title: String, content: @Composable ColumnScope.() -> Unit) {
    Text(
        title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, top = 20.dp, bottom = 8.dp),
    )
    val bring = remember { BringIntoViewRequester() }
    val focused = LocalFocusGroup.current == title
    LaunchedEffect(focused) {
        if (focused) {
            delay(250) // setelah layar selesai masuk
            bring.bringIntoView()
        }
    }
    Column(
        Modifier.fillMaxWidth().bringIntoViewRequester(bring).cardSurface(),
        content = content,
    )
}

@Composable
internal fun SettingRow(
    icon: ImageVector,
    title: String,
    value: String? = null,
    soon: Boolean = false,
    onClick: (() -> Unit)? = null,
    /** Bila diisi, baris menampilkan sakelar. */
    checked: Boolean? = null,
) {
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(enabled = onClick != null) { onClick?.invoke() }
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            // Baris bersakelar: keterangan turun ke bawah judul agar judul tidak terhimpit dan patah per huruf.
            // Baris biasa: keterangan pendek di kanan, satu baris, dipotong "…" bila terlalu panjang.
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyMedium)
                if (checked != null && value != null) {
                    Text(value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            when {
                soon -> SoonBadge()
                checked == null && value != null -> Text(
                    value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 150.dp),
                )
            }
            if (checked != null) {
                androidx.compose.material3.Switch(checked = checked, onCheckedChange = { onClick?.invoke() }, enabled = onClick != null)
            } else if (onClick != null) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        HorizontalDivider(Modifier.padding(start = 52.dp), color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun ProfileDialog(
    title: String,
    initialName: String,
    showType: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, ProfileType) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var type by remember { mutableStateOf(ProfileType.PERSONAL) }
    AppDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Nama profil") }, singleLine = true)
                if (showType) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ProfileType.entries.forEach { t ->
                            MorphChip(selected = type == t, onClick = { type = t }, label = { Text(t.label()) })
                        }
                    }
                    Text("Profil baru mendapat dompet utama dan kategori bawaan sesuai jenisnya.",
                        style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name.trim(), type) }, enabled = name.isNotBlank()) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
    )
}
