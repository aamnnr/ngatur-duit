package com.aamnnr.duitku.ui.screens.inbox

import com.aamnnr.duitku.ui.components.staggerIn
import com.aamnnr.duitku.ui.components.sharedContainer
import com.aamnnr.duitku.ui.components.revealExit
import com.aamnnr.duitku.ui.components.revealEnter
import com.aamnnr.duitku.ui.components.rememberStagger
import com.aamnnr.duitku.ui.components.motionItem
import com.aamnnr.duitku.ui.components.draftKey
import androidx.compose.animation.core.tween
import androidx.compose.animation.Crossfade
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.aamnnr.duitku.AppContainer
import com.aamnnr.duitku.data.local.CategoryEntity
import com.aamnnr.duitku.data.remote.DraftPayload
import com.aamnnr.duitku.data.remote.InboxDraft
import com.aamnnr.duitku.domain.WalletWithBalance
import com.aamnnr.duitku.ui.LocalUndo
import com.aamnnr.duitku.ui.appContainer
import com.aamnnr.duitku.ui.appViewModel
import com.aamnnr.duitku.ui.components.EmptyState
import com.aamnnr.duitku.ui.components.IconBadge
import com.aamnnr.duitku.ui.components.KopiCard
import com.aamnnr.duitku.ui.components.StatusBarIcons
import com.aamnnr.duitku.ui.formatRupiah
import com.aamnnr.duitku.ui.theme.IncomeGreen
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.map

@OptIn(ExperimentalCoroutinesApi::class)
class InboxViewModel(private val c: AppContainer) : ViewModel() {
    val categories = c.profiles.activeProfileId.flatMapLatest { c.categories.observeAll(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val wallets = c.profiles.activeProfileId.flatMapLatest { c.wallets.observeWithBalance(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Draf dari notifikasi bank/e-wallet di HP ini. */
    val local = c.notificationDrafts.pending.map { list ->
        list.map { d ->
            InboxDraft(
                id = LOCAL_PREFIX + d.fingerprint,
                source = "notification",
                rawText = "${d.sourceName}: ${d.rawText}",
                parsed = DraftPayload(
                    type = d.type, amount = d.amount, categoryId = d.categoryId, walletId = d.walletId, note = d.note,
                    date = java.time.Instant.ofEpochMilli(d.receivedAt).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toString(),
                    confidence = d.confidence,
                ),
                status = d.status,
                createdAt = d.receivedAt.toString(),
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    suspend fun markImported(d: InboxDraft) = c.notificationDrafts.markImported(d.id.removePrefix(LOCAL_PREFIX))

    suspend fun markDiscarded(d: InboxDraft, discarded: Boolean) {
        val fp = d.id.removePrefix(LOCAL_PREFIX)
        if (discarded) c.notificationDrafts.markDiscarded(fp) else c.notificationDrafts.markPending(fp)
    }

    /** Simpan draf yang lengkap. Mengembalikan jumlah yang berhasil. */
    suspend fun importAll(list: List<InboxDraft>): Int {
        var ok = 0
        for (d in list) {
            if (c.drafts.import(d.parsed)) {
                markImported(d)
                ok++
            }
        }
        return ok
    }

    fun isComplete(d: InboxDraft) = c.drafts.isComplete(d.parsed)
    fun isConfident(d: InboxDraft) = isComplete(d) && d.parsed.confidence >= 0.6
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InboxScreen(onBack: () -> Unit, onEdit: (InboxDraft) -> Unit) {
    val vm = appViewModel { InboxViewModel(it) }
    val categories by vm.categories.collectAsStateWithLifecycle()
    val wallets by vm.wallets.collectAsStateWithLifecycle()
    val undo = LocalUndo.current
    val container = appContainer()
    val localDrafts by vm.local.collectAsStateWithLifecycle()
    val all = localDrafts
    val confident = all.filter(vm::isConfident)
    StatusBarIcons(lightIcons = false)

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("Inbox") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Kembali") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
        bottomBar = {
            AnimatedVisibility(confident.size > 1, enter = revealEnter(), exit = revealExit()) {
                Button(
                    onClick = {
                        val list = confident
                        undo.run("${list.size} draf disimpan") { vm.importAll(list) }
                    },
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp).height(52.dp),
                ) { Text("Simpan ${confident.size} draf yang yakin") }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            Crossfade(all.isEmpty(), animationSpec = tween(260), label = "inbox") { empty ->
                val stagger = rememberStagger()
                if (empty) EmptyState(
                    "Inbox kosong",
                    "Draf dari notifikasi bank/e-wallet muncul di sini untuk kamu setujui. Nyalakan auto-import di Profil & Pengaturan.",
                )
                else LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        Text("${all.size} draf menunggu", style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    items(all, key = { it.id }) { d ->
                        DraftCard(
                            draft = d,
                            categories = categories,
                            wallets = wallets,
                            complete = vm.isComplete(d),
                            confident = vm.isConfident(d),
                            onSave = {
                                undo.run("Draf disimpan") {
                                    if (container.drafts.import(d.parsed)) vm.markImported(d)
                                }
                            },
                            onEdit = { onEdit(d) },
                            onDiscard = {
                                undo.perform(
                                    message = "Draf dibuang",
                                    action = { vm.markDiscarded(d, true) },
                                    undo = { vm.markDiscarded(d, false) },
                                )
                            },
                            modifier = motionItem().staggerIn(stagger).sharedContainer(draftKey(d.id)),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DraftCard(
    draft: InboxDraft,
    categories: List<CategoryEntity>,
    wallets: List<WalletWithBalance>,
    complete: Boolean,
    confident: Boolean,
    onSave: () -> Unit,
    onEdit: () -> Unit,
    onDiscard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p: DraftPayload = draft.parsed
    val income = p.type == "INCOME"
    KopiCard(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "HP",
                color = Color.White,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clip(RoundedCornerShape(50)).background(Color(0xFF4E6E8E))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(draft.rawText ?: p.note.orEmpty(), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text((if (income) "+" else "-") + formatRupiah(p.amount), style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold, color = if (income) IncomeGreen else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f))
            Pill(
                if (confident) "Yakin" else "Perlu cek",
                if (confident) IncomeGreen else MaterialTheme.colorScheme.secondary,
            )
        }
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill(categories.firstOrNull { it.id == p.categoryId }?.name ?: "Pilih kategori", MaterialTheme.colorScheme.primary)
            Pill(wallets.firstOrNull { it.id == p.walletId }?.name ?: "Dompet terakhir", MaterialTheme.colorScheme.primary)
            p.note?.let { Pill(it, MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onDiscard, modifier = Modifier.weight(1f)) { Text("Buang") }
            OutlinedButton(onClick = onEdit, modifier = Modifier.weight(1f)) { Text("Ubah") }
            Button(onClick = onSave, enabled = complete, modifier = Modifier.weight(1f)) { Text("Simpan") }
        }
    }
}

@Composable
private fun Pill(text: String, color: Color) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(color.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
    )
}

/** Awalan id untuk draf lokal dari notifikasi HP (bukan draf cloud). */
const val LOCAL_PREFIX = "local:"
