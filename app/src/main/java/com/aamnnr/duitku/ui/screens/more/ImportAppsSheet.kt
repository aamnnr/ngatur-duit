package com.aamnnr.duitku.ui.screens.more

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.aamnnr.duitku.notif.FinanceApps
import com.aamnnr.duitku.ui.components.ActionButton
import com.aamnnr.duitku.ui.components.AppDialog
import com.aamnnr.duitku.ui.components.SoftField
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private class InstalledApp(val pkg: String, val label: String)

private fun installedApps(context: Context): List<InstalledApp> {
    val pm = context.packageManager
    return pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
        .filter { it.activityInfo.packageName != context.packageName }
        .distinctBy { it.activityInfo.packageName }
        .map { InstalledApp(it.activityInfo.packageName, it.activityInfo.applicationInfo.loadLabel(pm).toString()) }
}

/** Memilih aplikasi yang notifikasinya dibaca. Bank dan e-wallet yang dikenal sudah menyala dan tampil paling atas. */
@Composable
internal fun ImportAppsSheet(choices: Map<String, Boolean>, onChange: (Map<String, Boolean>) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    fun isOn(a: InstalledApp) = FinanceApps.sourceFor(a.pkg, a.label, choices) != null
    // Urutan dihitung sekali saat dibuka supaya baris tidak berpindah ketika dinyalakan.
    val apps by produceState<List<InstalledApp>?>(null) {
        value = withContext(Dispatchers.IO) { installedApps(context) }
            .sortedWith(compareBy({ !(isOn(it) || FinanceApps.knownName(it.pkg, it.label) != null) }, { it.label.lowercase() }))
    }
    AppDialog(
        onDismissRequest = onDismiss,
        title = { Text("Aplikasi yang dibaca") },
        icon = "bank",
        confirmButton = { ActionButton(onClick = onDismiss) { Text("Selesai") } },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Nyalakan bank atau e-wallet yang belum dikenali. Aplikasi lain tidak dibaca, dan semuanya diproses di HP ini.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                SoftField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
                    placeholder = { Text("Cari nama aplikasi") }, leadingIcon = { Icon(Icons.Outlined.Search, null) })
                val shown = apps?.filter { query.isBlank() || it.label.contains(query.trim(), ignoreCase = true) }
                when {
                    shown == null -> Text("Memuat daftar aplikasi", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    shown.isEmpty() -> Text("Tidak ada aplikasi dengan nama itu", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    else -> LazyColumn(Modifier.heightIn(max = 420.dp)) {
                        items(shown, key = { it.pkg }) { app ->
                            AppRow(app, isOn(app)) { on -> onChange(choices + (app.pkg to on)) }
                        }
                    }
                }
            }
        },
    )
}

@Composable
private fun AppRow(app: InstalledApp, on: Boolean, onToggle: (Boolean) -> Unit) {
    val pm = LocalContext.current.packageManager
    val icon by produceState<ImageBitmap?>(null, app.pkg) { value = withContext(Dispatchers.IO) { loadIcon(pm, app.pkg) } }
    Row(
        Modifier.fillMaxWidth().toggleable(on, role = Role.Switch, onValueChange = onToggle).heightIn(min = 60.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(40.dp)) { icon?.let { Image(it, null, Modifier.size(40.dp)) } }
        Text(app.label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f).padding(vertical = 8.dp))
        Switch(on, onCheckedChange = null)
    }
}

private fun loadIcon(pm: PackageManager, pkg: String): ImageBitmap? =
    runCatching { pm.getApplicationIcon(pkg).toBitmap(96, 96).asImageBitmap() }.getOrNull()
