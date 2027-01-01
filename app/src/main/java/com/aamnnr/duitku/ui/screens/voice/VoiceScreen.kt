package com.aamnnr.duitku.ui.screens.voice

import androidx.compose.material3.FilledTonalButton
import com.aamnnr.duitku.ui.components.ActionButton
import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.aamnnr.duitku.AppContainer
import com.aamnnr.duitku.data.remote.DraftPayload
import com.aamnnr.duitku.domain.AmountExpr
import com.aamnnr.duitku.domain.TransactionType
import com.aamnnr.duitku.domain.VoiceParser
import com.aamnnr.duitku.notif.NotificationParser
import com.aamnnr.duitku.ui.appViewModel
import com.aamnnr.duitku.ui.components.AppDialog
import com.aamnnr.duitku.ui.components.CircleButton
import com.aamnnr.duitku.ui.components.KeyBadge
import com.aamnnr.duitku.ui.components.Keypad
import com.aamnnr.duitku.ui.components.KopiCard
import com.aamnnr.duitku.ui.components.LocalCelebration
import com.aamnnr.duitku.ui.components.LocalReduceMotion
import com.aamnnr.duitku.ui.components.MorphChip
import com.aamnnr.duitku.ui.components.Reveal
import com.aamnnr.duitku.ui.components.StatusBarIcons
import com.aamnnr.duitku.ui.components.Tupi
import com.aamnnr.duitku.ui.components.TupiAct
import com.aamnnr.duitku.ui.components.pressScale
import com.aamnnr.duitku.ui.formatRupiah
import com.aamnnr.duitku.ui.theme.ExpenseRed
import com.aamnnr.duitku.ui.theme.HeroBg
import com.aamnnr.duitku.ui.theme.IncomeGreen
import com.aamnnr.duitku.ui.theme.OnHero
import com.aamnnr.duitku.ui.theme.OnHeroMuted
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Satu transaksi hasil dengar yang menunggu dicek. */
data class VoiceRow(val id: Int, val type: TransactionType, val amount: Long, val note: String?, val categoryId: String?, val walletId: String?)

@OptIn(ExperimentalCoroutinesApi::class)
class VoiceViewModel(private val c: AppContainer) : ViewModel() {
    val categories = c.profiles.activeProfileId.flatMapLatest { c.categories.observeAll(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val wallets = c.profiles.activeProfileId.flatMapLatest { c.wallets.observeWithBalance(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    var rows by mutableStateOf<List<VoiceRow>>(emptyList())
        private set
    var message by mutableStateOf<String?>(null)
    var saving by mutableStateOf(false)
        private set

    /** Kalimat → daftar transaksi. Semuanya dibaca di HP. */
    fun read(text: String) = viewModelScope.launch {
        val drafts = VoiceParser.parseMany(text)
        if (drafts.isEmpty()) {
            message = "Nominalnya tidak terbaca dari \"$text\". Coba sebutkan lagi, misalnya kopi 25 ribu."
            return@launch
        }
        val pid = c.profiles.activeProfileId.first()
        val cats = c.categories.observeAll(pid).first()
        val wallets = c.wallets.observeWithBalance(pid).first()
        val last = c.settings.lastWalletId()
        message = null
        rows = drafts.mapIndexed { i, (sentence, d) ->
            val wallet = wallets.firstOrNull { sentence.contains(it.name, ignoreCase = true) }
            VoiceRow(
                i, d.type, d.amount,
                // Nama dompet sudah tampil sendiri, jadi tidak perlu diulang di catatan.
                note = d.note?.let { n -> if (wallet == null) n else n.replace(wallet.name, "", ignoreCase = true).trim().ifEmpty { null } },
                categoryId = NotificationParser.suggestCategory(sentence, cats.filter { it.type == d.type }.map { it.id to it.name }),
                walletId = (wallet ?: wallets.firstOrNull { it.id == last } ?: wallets.firstOrNull())?.id,
            )
        }
    }

    fun update(row: VoiceRow) { rows = rows.map { if (it.id == row.id) row else it } }
    fun remove(row: VoiceRow) { rows = rows.filterNot { it.id == row.id } }
    fun reset() { rows = emptyList(); message = null }

    fun save(onDone: (count: Int, total: Long) -> Unit) = viewModelScope.launch {
        if (saving) return@launch
        saving = true
        val today = LocalDate.now().toString()
        val saved = rows.filter { c.drafts.import(DraftPayload(it.type.name, it.amount, it.categoryId, it.walletId, it.note, today, 1.0)) }
        rows = rows - saved.toSet()
        saving = false
        if (rows.isEmpty()) onDone(saved.size, saved.sumOf { it.amount })
        else message = "${rows.size} transaksi belum tersimpan. Cek lagi kategorinya."
    }
}

private fun recognizerIntent() = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
    .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
    .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
    .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
    .putExtra(RecognizerIntent.EXTRA_PROMPT, "Sebutkan transaksi, misalnya kopi 25 ribu")

/** Pembungkus [SpeechRecognizer]: teks sementara, keras suara, dan hasil akhirnya. */
private class Listener(private val context: Context, private val onResult: (String) -> Unit, private val onFail: (String) -> Unit) : RecognitionListener {
    var listening by mutableStateOf(false)
        private set
    var partial by mutableStateOf("")
        private set
    var level by mutableFloatStateOf(0f)
        private set
    private var recognizer: SpeechRecognizer? = null

    fun start() {
        partial = ""
        level = 0f
        listening = true
        val r = recognizer ?: SpeechRecognizer.createSpeechRecognizer(context).also { it.setRecognitionListener(this); recognizer = it }
        r.startListening(recognizerIntent())
    }

    fun stop() { recognizer?.stopListening() }

    fun release() { recognizer?.destroy(); recognizer = null; listening = false }

    private fun finish() { listening = false; level = 0f }

    override fun onResults(results: Bundle?) {
        finish()
        val text = results.best() ?: partial
        if (text.isBlank()) onFail(UNCLEAR) else onResult(text)
    }

    override fun onPartialResults(partialResults: Bundle?) { partialResults.best()?.takeIf { it.isNotBlank() }?.let { partial = it } }
    override fun onRmsChanged(rmsdB: Float) { level = level * 0.5f + ((rmsdB + 2f) / 12f).coerceIn(0f, 1f) * 0.5f }

    override fun onError(error: Int) {
        if (!listening) return
        finish()
        onFail(
            when (error) {
                SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> UNCLEAR
                SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT, SpeechRecognizer.ERROR_SERVER ->
                    "Pengenal suara di HP ini butuh internet. Sambungkan dulu, atau catat manual."
                else -> "Mikrofon belum bisa dipakai. Tunggu sebentar, lalu coba lagi."
            },
        )
    }

    private fun Bundle?.best() = this?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()

    override fun onReadyForSpeech(params: Bundle?) = Unit
    override fun onBeginningOfSpeech() = Unit
    override fun onBufferReceived(buffer: ByteArray?) = Unit
    override fun onEndOfSpeech() = Unit
    override fun onEvent(eventType: Int, params: Bundle?) = Unit

    private companion object { const val UNCLEAR = "Suaranya kurang jelas. Dekatkan HP, lalu coba lagi." }
}

/** Catat dengan bicara: Tupi mendengarkan, lalu satu atau beberapa transaksi ditampilkan untuk dicek dulu. */
@Composable
fun VoiceScreen(onBack: () -> Unit) {
    val vm = appViewModel { VoiceViewModel(it) }
    val context = LocalContext.current
    val celebration = LocalCelebration.current
    val undo = com.aamnnr.duitku.ui.LocalUndo.current
    val cheerful = com.aamnnr.duitku.ui.theme.LocalCheerful.current
    val listener = remember { Listener(context.applicationContext, { vm.read(it) }, { vm.message = it }) }
    DisposableEffect(Unit) { onDispose { listener.release() } }
    StatusBarIcons(lightIcons = false)

    // Cadangan bila mikrofon tidak diizinkan atau HP tidak punya pengenal suara bawaan: jendela suara milik sistem.
    val system = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { vm.read(it) }
    }
    val startSystem = {
        runCatching { system.launch(recognizerIntent()) }.onFailure { vm.message = "Pengenal suara tidak tersedia di HP ini. Catat manual dulu, ya." }
        Unit
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (ok) listener.start() else startSystem() }
    val start = {
        vm.reset()
        when {
            !SpeechRecognizer.isRecognitionAvailable(context) -> startSystem()
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED -> listener.start()
            else -> permission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    VoiceContent(
        listening = listener.listening, partial = listener.partial, level = { listener.level }, vm = vm, onBack = onBack,
        onMic = { if (listener.listening) listener.stop() else start() },
        onSave = {
            vm.save { count, total ->
                if (cheerful) celebration.saved("$count transaksi tercatat", "Totalnya ${formatRupiah(total)}") else undo.run("$count transaksi tercatat") {}
                onBack()
            }
        },
    )
}

@Composable
internal fun VoiceContent(
    listening: Boolean,
    partial: String,
    level: () -> Float,
    vm: VoiceViewModel,
    onBack: () -> Unit,
    onMic: () -> Unit,
    onSave: () -> Unit,
) {
    val reviewing = vm.rows.isNotEmpty() && !listening
    Column(Modifier.fillMaxSize().background(HeroBg).statusBarsPadding()) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            CircleButton(Icons.AutoMirrored.Filled.ArrowBack, "Kembali", onBack)
            Spacer(Modifier.width(12.dp))
            Text("Catat suara", style = MaterialTheme.typography.headlineSmall, color = OnHero)
        }
        if (!reviewing) Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
        ) {
            Tupi(if (listening) TupiAct.LISTEN else if (vm.message != null) TupiAct.WORRY else TupiAct.IDLE, size = 220.dp, voice = level)
            Spacer(Modifier.height(16.dp))
            if (listening) Wave(level) else Spacer(Modifier.height(40.dp))
            Spacer(Modifier.height(16.dp))
            Text(
                if (listening) partial.ifEmpty { "Aku dengarkan" } else "Sebutkan transaksimu",
                style = MaterialTheme.typography.titleLarge, color = OnHero, textAlign = TextAlign.Center,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            Spacer(Modifier.height(4.dp))
            Text(
                vm.message?.takeIf { !listening } ?: "Contoh: bensin 50 ribu tunai, kopi 18 ribu pakai GoPay",
                style = MaterialTheme.typography.bodyMedium, color = OnHeroMuted, textAlign = TextAlign.Center,
            )
        } else Review(vm, Modifier.weight(1f))

        if (reviewing) Row(
            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).navigationBarsPadding().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilledTonalButton(onMic, Modifier.weight(1f).height(52.dp), shape = RoundedCornerShape(14.dp)) { Text("Ulangi") }
            Button(
                onSave, Modifier.weight(1.4f).height(52.dp), shape = RoundedCornerShape(14.dp),
                enabled = !vm.saving && vm.rows.all { it.categoryId != null && it.amount > 0 },
            ) { Text(if (vm.rows.size > 1) "Simpan semua" else "Simpan") }
        } else Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 32.dp), horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val source = remember { MutableInteractionSource() }
            val fill by animateColorAsState(if (listening) ExpenseRed else MaterialTheme.colorScheme.primary, label = "mic")
            val hint = if (listening) "Ketuk kalau sudah" else "Ketuk untuk bicara"
            Box(
                Modifier.size(80.dp).pressScale(source, 0.94f).clip(CircleShape).background(fill)
                    .clickable(source, LocalIndication.current, role = Role.Button, onClickLabel = hint, onClick = onMic),
                contentAlignment = Alignment.Center,
            ) {
                Icon(if (listening) Icons.Filled.Stop else Icons.Filled.Mic, hint, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(34.dp))
            }
            Spacer(Modifier.height(12.dp))
            Text(hint, style = MaterialTheme.typography.labelLarge, color = OnHero)
            Text("Suara diolah pengenal suara bawaan HP", style = MaterialTheme.typography.bodySmall, color = OnHeroMuted)
        }
    }
}

/** Gelombang yang tingginya mengikuti keras suara. */
@Composable
private fun Wave(level: () -> Float) {
    val color = MaterialTheme.colorScheme.primary
    val reduce = LocalReduceMotion.current
    Canvas(Modifier.size(width = 200.dp, height = 40.dp)) {
        val bars = 15
        val gap = size.width / bars
        val v = if (reduce) 0.3f else level()
        repeat(bars) { i ->
            // Tengah paling tinggi; pola ganjil-genap supaya tidak rata.
            val shape = (1f - kotlin.math.abs(i - bars / 2) / (bars / 2f + 1f)) * if (i % 2 == 0) 1f else 0.65f
            val h = (4.dp.toPx() + (size.height - 4.dp.toPx()) * v * shape)
            drawRoundRect(color, Offset(i * gap + gap * 0.28f, (size.height - h) / 2), Size(gap * 0.44f, h), CornerRadius(gap * 0.22f))
        }
    }
}

@Composable
private fun Review(vm: VoiceViewModel, modifier: Modifier) {
    val categories by vm.categories.collectAsStateWithLifecycle()
    val wallets by vm.wallets.collectAsStateWithLifecycle()
    var picking by remember { mutableStateOf<Int?>(null) }
    var editing by remember { mutableStateOf<VoiceRow?>(null) }
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)).background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Ada ${vm.rows.size} transaksi, cek dulu ya", style = MaterialTheme.typography.titleMedium)
        vm.message?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
        vm.rows.forEach { row ->
            val cat = categories.firstOrNull { it.id == row.categoryId }
            val open = picking == row.id || cat == null
            KopiCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    KeyBadge(cat?.icon ?: "more", MaterialTheme.colorScheme.primary, 44.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(row.note ?: cat?.name ?: "Tanpa catatan", style = MaterialTheme.typography.titleSmall)
                        Text(wallets.firstOrNull { it.id == row.walletId }?.name.orEmpty(), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        (if (row.type == TransactionType.INCOME) "+" else "-") + formatRupiah(row.amount), fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (row.type == TransactionType.INCOME) IncomeGreen else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClickLabel = "Ubah nominal") { editing = row }.padding(6.dp),
                    )
                    IconButton({ vm.remove(row) }) { Icon(Icons.Filled.Close, "Buang", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                ActionButton({ picking = if (picking == row.id) null else row.id }) {
                    Text(if (cat == null) "Pilih kategorinya dulu" else "Kategori: ${cat.name}")
                }
                Reveal(open) {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        categories.filter { it.type == row.type }.forEach { c ->
                            MorphChip(c.id == row.categoryId, { vm.update(row.copy(categoryId = c.id)); picking = null }, label = { Text(c.name) })
                        }
                    }
                }
            }
        }
    }
    editing?.let { row ->
        var expr by remember(row.id) { mutableStateOf(row.amount.toString()) }
        AppDialog(
            onDismissRequest = { editing = null },
            title = { Text(if (AmountExpr.isSum(expr)) AmountExpr.pretty(expr) else formatRupiah(AmountExpr.value(expr))) },
            text = { Keypad(expr, { expr = it }) },
            confirmButton = {
                ActionButton({ vm.update(row.copy(amount = AmountExpr.value(expr))); editing = null }, enabled = AmountExpr.value(expr) > 0) { Text("Pakai") }
            },
            dismissButton = { ActionButton({ editing = null }) { Text("Batal") } },
        )
    }
}
