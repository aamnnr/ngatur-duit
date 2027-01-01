package com.aamnnr.duitku.ui.screens.add

import com.aamnnr.duitku.ui.theme.Tone
import com.aamnnr.duitku.ui.components.TupiAct
import com.aamnnr.duitku.ui.components.Tupi
import com.aamnnr.duitku.ui.components.LinkRow
import com.aamnnr.duitku.ui.components.ActionTile
import com.aamnnr.duitku.ui.components.SoftField
import com.aamnnr.duitku.ui.components.staggerIn
import com.aamnnr.duitku.ui.components.rememberStagger
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aamnnr.duitku.ui.screens.transaction.FormMode

/** Lembar yang muncul saat tombol + diketuk: semua cara mencatat di satu tempat. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddSheet(
    onDismiss: () -> Unit,
    onPick: (FormMode) -> Unit,
    onScan: () -> Unit,
    onAssistant: () -> Unit,
    onVoice: () -> Unit,
    /** Kalimat bebas, mis. "bakso 25rb gopay": dibaca di HP (tanpa internet) lalu membuka form terisi. */
    onQuickText: (String) -> Unit,
) {
    var quick by remember { mutableStateOf("") }
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val stagger = rememberStagger()
    // Layar tujuan langsung dibuka, sementara lembar turun dengan animasi keluar lalu dilepas.
    var leaving by remember { mutableStateOf(false) } // ketukan kedua selama lembar turun diabaikan
    val leave: (() -> Unit) -> Unit = { action ->
        if (!leaving) {
            leaving = true
            action()
            scope.launch { sheet.hide() }.invokeOnCompletion { onDismiss() }
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheet,
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        Column(Modifier.padding(horizontal = 16.dp).navigationBarsPadding().padding(bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Mau catat apa?", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                Tupi(TupiAct.GREET, size = 88.dp)
            }
            // Pengganti bot Telegram: ketik satu kalimat, nominal & kategori terbaca tanpa internet.
            SoftField(
                value = quick,
                onValueChange = { quick = it.take(120) },
                placeholder = { Text("Ketik cepat: bakso 25rb gopay") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { if (quick.isNotBlank()) leave { onQuickText(quick.trim()) } }),
                trailingIcon = {
                    IconButton(onClick = { leave { onQuickText(quick.trim()) } }, enabled = quick.isNotBlank()) {
                        Icon(Icons.AutoMirrored.Filled.Send, "Catat")
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionTile("shopping_cart", "Pengeluaran", Tone.PEACH, Modifier.weight(1f).staggerIn(stagger)) {
                    leave { onPick(FormMode.EXPENSE) }
                }
                ActionTile("payments", "Pemasukan", Tone.MINT, Modifier.weight(1f).staggerIn(stagger)) {
                    leave { onPick(FormMode.INCOME) }
                }
                ActionTile("transfer", "Transfer", Tone.BLUE, Modifier.weight(1f).staggerIn(stagger)) {
                    leave { onPick(FormMode.TRANSFER) }
                }
            }
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LinkRow("receipt", "Scan struk", "Foto nota, nominal terisi otomatis", Tone.SOFT, Modifier.staggerIn(stagger)) { leave(onScan) }
                LinkRow("mic", "Catat dengan suara", "Beli kopi 25 ribu pakai GoPay", Tone.SOFT, Modifier.staggerIn(stagger)) { leave(onVoice) }
                LinkRow("chat", "Tanya asisten", "Catat banyak sekaligus atau minta analisa", Tone.SOFT, Modifier.staggerIn(stagger)) { leave(onAssistant) }
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.TouchApp, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    " Tahan tombol + untuk langsung catat pengeluaran",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
