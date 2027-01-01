package com.aamnnr.duitku.ui.screens.category

import androidx.compose.material.icons.outlined.Add
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.PaddingValues
import com.aamnnr.duitku.ui.components.cardClickable
import com.aamnnr.duitku.ui.components.keyTone
import com.aamnnr.duitku.ui.components.CircleButton
import com.aamnnr.duitku.ui.components.SlidingTabs
import com.aamnnr.duitku.ui.components.TupiAct
import com.aamnnr.duitku.ui.components.HeroScaffold
import com.aamnnr.duitku.ui.components.SoftField
import com.aamnnr.duitku.ui.components.ActionButton
import com.aamnnr.duitku.ui.components.KeyBadge
import com.aamnnr.duitku.ui.components.MorphChip
import com.aamnnr.duitku.ui.components.AppDialog
import com.aamnnr.duitku.domain.Bucket
import com.aamnnr.duitku.domain.BucketMap
import kotlinx.coroutines.flow.combine
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.aamnnr.duitku.AppContainer
import com.aamnnr.duitku.data.local.CategoryEntity
import com.aamnnr.duitku.domain.TransactionType
import com.aamnnr.duitku.ui.AppIcons
import com.aamnnr.duitku.ui.appViewModel
import com.aamnnr.duitku.ui.components.ColorPicker
import com.aamnnr.duitku.ui.components.ConfirmDialog
import com.aamnnr.duitku.ui.components.IconPicker
import com.aamnnr.duitku.ui.components.toColor
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class CategoriesViewModel(private val c: AppContainer) : ViewModel() {
    val categories = c.profiles.activeProfileId.flatMapLatest { c.categories.observeAll(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Kelompok alokasi tiap kategori pengeluaran (pilihan pengguna, sisanya ditebak dari nama). */
    val buckets = c.profiles.activeProfileId.flatMapLatest { pid ->
        combine(c.categories.observeAll(pid), c.settings.bucketMap(pid)) { cats, stored ->
            BucketMap.effective(cats.filter { it.type == TransactionType.EXPENSE }.map { it.id to it.name }, stored)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    fun save(id: String?, name: String, type: TransactionType, icon: String, color: Long, bucket: Bucket?) = viewModelScope.launch {
        val pid = c.profiles.activeProfileId.first()
        val savedId = c.categories.save(pid, id, name, type, icon, color)
        if (type == TransactionType.EXPENSE && bucket != null) {
            c.settings.setBucketMap(pid, c.settings.bucketMap(pid).first() + (savedId to bucket))
        }
    }

    suspend fun usageCount(id: String) = c.categories.usageCount(id)

    fun delete(id: String) = viewModelScope.launch { c.categories.delete(id) }
}

@Composable
fun CategoriesScreen(onBack: () -> Unit) {
    val vm = appViewModel { CategoriesViewModel(it) }
    val all by vm.categories.collectAsStateWithLifecycle()
    val buckets by vm.buckets.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<CategoryEntity?>(null) }
    var creating by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Pair<CategoryEntity, Int>?>(null) }
    val scope = rememberCoroutineScope()

    val pager = rememberPagerState { 2 }
    val types = listOf(TransactionType.EXPENSE, TransactionType.INCOME)
    HeroScaffold(
        "Kategori", onBack, TupiAct.IDLE, "Ketuk untuk mengubah", "Ikon dan warnanya dipakai di semua catatan.", size = 92.dp, hold = "tag",
        actions = { CircleButton(Icons.Outlined.Add, "Tambah kategori", { creating = true }) },
        controls = { SlidingTabs(listOf("Pengeluaran", "Pemasukan"), pager, Modifier.fillMaxWidth()) },
    ) {
        HorizontalPager(pager, Modifier.fillMaxSize()) { page ->
            LazyVerticalGrid(
                GridCells.Adaptive(104.dp), Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp, 20.dp, 16.dp, 24.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(all.filter { it.type == types[page] }, key = { it.id }) { cat ->
                    Column(
                        Modifier.animateItem().fillMaxWidth().heightIn(min = 124.dp).cardClickable({ editing = cat }, MaterialTheme.shapes.large, tone = keyTone(cat.icon))
                            .padding(horizontal = 6.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        KeyBadge(cat.icon, cat.color.toColor(MaterialTheme.colorScheme.primary), 48.dp)
                        Spacer(Modifier.height(6.dp))
                        Text(cat.name, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        buckets[cat.id]?.let {
                            Text(it.short, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    if (creating || editing != null) {
        val type = editing?.type ?: types[pager.currentPage]
        CategoryEditDialog(
            category = editing,
            bucket = if (type == TransactionType.EXPENSE) (editing?.let { buckets[it.id] } ?: Bucket.NEEDS) else null,
            onDismiss = { creating = false; editing = null },
            onDelete = editing?.let { cat -> { editing = null; scope.launch { deleting = cat to vm.usageCount(cat.id) } } },
        ) { name, icon, color, bucket ->
            vm.save(editing?.id, name, type, icon, color, bucket)
            creating = false
            editing = null
        }
    }
    deleting?.let { (cat, count) ->
        ConfirmDialog(
            title = "Hapus kategori ${cat.name}?",
            message = if (count > 0) "$count transaksi memakai kategori ini. Transaksinya tetap ada dan masih menampilkan nama kategori ini."
            else "Kategori ini belum dipakai. Aman untuk dihapus.",
            confirmLabel = "Hapus",
            onConfirm = { vm.delete(cat.id) },
            onDismiss = { deleting = null },
        )
    }
}

@Composable
private fun CategoryEditDialog(
    category: CategoryEntity?,
    /** Kelompok alokasi; null untuk kategori pemasukan. */
    bucket: Bucket?,
    onDismiss: () -> Unit,
    /** Null untuk kategori baru. */
    onDelete: (() -> Unit)?,
    onSave: (name: String, icon: String, color: Long, bucket: Bucket?) -> Unit,
) {
    var group by remember { mutableStateOf(bucket) }
    var name by remember { mutableStateOf(category?.name.orEmpty()) }
    var icon by remember { mutableStateOf(category?.icon ?: "more") }
    var color by remember { mutableStateOf(category?.color ?: 0xFF3B2F2A) }
    AppDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (category == null) "Kategori baru" else "Ubah kategori") },
        icon = icon,
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SoftField(name, { name = it }, label = { Text("Nama kategori") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth())
                if (group != null) {
                    Text("Kelompok alokasi", style = MaterialTheme.typography.labelLarge)
                    Text("Pengeluaran kategori ini dihitung ke kelompok yang dipilih di halaman Rencana.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Bucket.entries.forEach { b ->
                            MorphChip(selected = group == b, onClick = { group = b }, label = { Text(b.short) })
                        }
                    }
                }
                Text("Ikon", style = MaterialTheme.typography.labelLarge)
                IconPicker(AppIcons.categoryKeys, icon, Color(color)) { icon = it }
                Text("Warna", style = MaterialTheme.typography.labelLarge)
                ColorPicker(color) { color = it }
                onDelete?.let { ActionButton(it) { Text("Hapus kategori", color = MaterialTheme.colorScheme.error) } }
            }
        },
        confirmButton = {
            ActionButton(onClick = { onSave(name.trim(), icon, color, group) }, enabled = name.isNotBlank()) { Text("Simpan") }
        },
        dismissButton = { ActionButton(onClick = onDismiss) { Text("Batal") } },
    )
}
