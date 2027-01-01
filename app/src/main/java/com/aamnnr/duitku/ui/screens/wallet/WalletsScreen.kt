package com.aamnnr.duitku.ui.screens.wallet

import com.aamnnr.duitku.ui.theme.Tone
import com.aamnnr.duitku.ui.components.walletKey
import com.aamnnr.duitku.ui.components.staggerItem
import com.aamnnr.duitku.ui.components.staggerIn
import com.aamnnr.duitku.ui.components.softSpring
import com.aamnnr.duitku.ui.components.sharedContainer
import com.aamnnr.duitku.ui.components.rememberStagger
import com.aamnnr.duitku.ui.components.motionItem
import com.aamnnr.duitku.ui.components.cardClickable
import com.aamnnr.duitku.ui.components.Reveal
import com.aamnnr.duitku.ui.components.AnimatedRupiah
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateDpAsState
import com.aamnnr.duitku.ui.components.MorphChip
import com.aamnnr.duitku.ui.components.AppDialog
import com.aamnnr.duitku.domain.transferPeers
import com.aamnnr.duitku.domain.AdminFee
import com.aamnnr.duitku.domain.InterestMode
import com.aamnnr.duitku.domain.InterestSetting
import com.aamnnr.duitku.domain.isInterestCategory
import com.aamnnr.duitku.domain.splitBalance
import com.aamnnr.duitku.data.repository.Interests
import com.aamnnr.duitku.data.repository.AdminFees
import androidx.compose.material3.Switch
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.runtime.mutableIntStateOf
import com.aamnnr.duitku.domain.isCashflow
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.foundation.layout.width
import com.aamnnr.duitku.ui.bottomBarSpace
import com.aamnnr.duitku.ui.components.LocalHideBalance
import com.aamnnr.duitku.ui.components.WalletsSkeleton
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.aamnnr.duitku.AppContainer
import com.aamnnr.duitku.domain.TransactionItem
import com.aamnnr.duitku.domain.TransactionType
import com.aamnnr.duitku.domain.WalletWithBalance
import com.aamnnr.duitku.ui.AppIcons
import com.aamnnr.duitku.ui.LocalUndo
import com.aamnnr.duitku.ui.appContainer
import com.aamnnr.duitku.ui.appViewModel
import com.aamnnr.duitku.ui.components.AmountField
import com.aamnnr.duitku.ui.components.ColorPicker
import com.aamnnr.duitku.ui.components.ConfirmDialog
import com.aamnnr.duitku.ui.components.EmptyState
import com.aamnnr.duitku.ui.components.IconPicker
import com.aamnnr.duitku.ui.components.CircleButton
import com.aamnnr.duitku.ui.components.StatusBarIcons
import com.aamnnr.duitku.ui.components.SwipeTransactionRow
import com.aamnnr.duitku.ui.components.WalletHeroCard
import com.aamnnr.duitku.ui.components.amountFieldValue
import com.aamnnr.duitku.ui.components.money
import com.aamnnr.duitku.ui.components.cardSurface
import com.aamnnr.duitku.ui.components.signedAmount
import com.aamnnr.duitku.ui.dayHeader
import com.aamnnr.duitku.ui.formatRupiah
import com.aamnnr.duitku.ui.label
import com.aamnnr.duitku.ui.millisRange
import com.aamnnr.duitku.ui.theme.ExpenseRed
import com.aamnnr.duitku.ui.theme.IncomeGreen
import com.aamnnr.duitku.ui.toLocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.YearMonth

data class WalletsState(
    val wallets: List<WalletWithBalance> = emptyList(),
    val ownerName: String = "",
    val monthItems: List<TransactionItem> = emptyList(),
    val adminFees: Map<String, AdminFee> = emptyMap(),
    val interest: Map<String, InterestSetting> = emptyMap(),
    /** Total bunga yang pernah diterima per dompet. */
    val interestTotals: Map<String, Long> = emptyMap(),
    val netWorth: com.aamnnr.duitku.domain.NetWorth? = null,
    /** Perubahan kekayaan bersih dibanding akhir bulan lalu. */
    val netWorthChange: Long? = null,
    val investmentWallets: Set<String> = emptySet(),
    val loading: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class WalletsViewModel(private val c: AppContainer) : ViewModel() {
    private val appContext = c.appContext

    val selection = c.walletSelection

    val state = c.profiles.activeProfileId.flatMapLatest { pid ->
        val (from, to) = YearMonth.now().millisRange()
        val name = combine(c.profiles.activeProfile, c.settings.displayName) { p, n -> n.ifBlank { p?.name.orEmpty() } }
        val interest = combine(c.settings.interestSettings(pid), c.transactions.observeInterestTotals(pid)) { settings, totals ->
            settings to totals.mapNotNull { t -> t.walletId?.let { it to t.total } }.toMap()
        }
        val today = java.time.LocalDate.now()
        val worth = combine(
            combine(c.settings.savingsWallets(pid), c.settings.investmentWallets(pid), c.settings.payCycle, ::Triple),
            c.debts.observeDebts(pid), c.debts.observePayments(pid), c.settings.netWorthHistory(pid),
        ) { (sav, inv, cycle), debts, payments, history ->
            val remaining = debts.sumOf { com.aamnnr.duitku.domain.debtProgress(it, payments, cycle.periodOf(today), today).remaining }
            NetInputs(sav, inv, remaining, com.aamnnr.duitku.domain.NetWorthHistory.decode(history))
        }.combine(c.claims.observeSummary(pid)) { inputs, claims -> inputs to claims }
        combine(c.wallets.observeWithBalance(pid), name, c.transactions.observeItems(pid, from, to), c.settings.adminFees(pid),
            combine(interest, worth, ::Pair)) { w, n, items, fees, (int, worthInputs) ->
            val (nw, claims) = worthInputs
            val (settings, totals) = int
            val net = com.aamnnr.duitku.domain.netWorth(w, nw.savings, nw.investments, nw.debts, claims)
            WalletsState(
                w, n, items, fees, settings, totals,
                netWorth = net,
                netWorthChange = com.aamnnr.duitku.domain.NetWorthHistory.change(nw.history, YearMonth.from(today), net.net),
                investmentWallets = nw.investments,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WalletsState(loading = true))

    fun select(id: String) {
        selection.value = id
    }

    fun save(id: String?, form: WalletForm, previousFee: AdminFee?, previousInterest: InterestSetting?) = viewModelScope.launch {
        val pid = c.profiles.activeProfileId.first()
        c.wallets.save(pid, id, form.name, form.icon, form.color, form.initialBalance, form.accountSuffix, form.institution)
        val walletId = id ?: c.wallets.observeWithBalance(pid).first().lastOrNull { it.name == form.name }?.id ?: return@launch
        c.settings.setInvestmentWallet(pid, walletId, form.investment)
        val fee = form.adminFee?.let { f ->
            // Nominal/tanggal sama → pertahankan tanggal mulai lama; berubah → berlaku mulai hari ini.
            if (previousFee != null && previousFee.amount == f.amount && previousFee.day == f.day) previousFee else f
        }
        c.settings.setAdminFee(pid, walletId, fee)
        // Ketentuan bunga sama → pertahankan tanggal mulai lama; berubah → berlaku mulai hari ini.
        val interest = form.interest?.let { if (it.sameTerms(previousInterest)) previousInterest else it }
        if (interest == null || interest != previousInterest) {
            c.settings.setInterest(pid, walletId, interest)
            // Mulai baru: hitungan harian dimulai dari tanggal mulai yang baru.
            if (interest != null && interest != previousInterest) c.settings.setText("interest_last_$walletId", interest.since.minusDays(1).toString())
        }
        AdminFees.applyDue(c, appContext)
        Interests.applyDue(c, appContext)
    }

    suspend fun adjust(id: String, actual: Long, note: String?): String? = c.wallets.adjustBalance(id, actual, note)

    suspend fun transactionCount(id: String) = c.wallets.transactionCount(id)

    fun delete(id: String) = viewModelScope.launch {
        c.wallets.delete(id)
        selection.value = null
    }
}

/** Dialog yang sedang terbuka di tab Dompet. */
internal sealed interface WalletDialog {
    data class Edit(val wallet: WalletWithBalance?) : WalletDialog
    data class Adjust(val wallet: WalletWithBalance) : WalletDialog
    data class Delete(val wallet: WalletWithBalance, val txCount: Int) : WalletDialog
}

data class WalletForm(
    val name: String,
    val icon: String,
    val color: Long,
    val initialBalance: Long,
    val accountSuffix: String?,
    val institution: String?,
    /** Potongan admin bulanan otomatis; null = tidak ada. */
    val adminFee: AdminFee? = null,
    /** Bunga dompet; null = tidak ada. */
    val interest: InterestSetting? = null,
    /** Dompet investasi (aset, bukan dana darurat). */
    val investment: Boolean = false,
)

@Composable
fun WalletsScreen(
    onOpenTransaction: (TransactionItem) -> Unit,
    onTransfer: (String) -> Unit,
    onHistory: (String) -> Unit,
) {
    val vm = appViewModel { WalletsViewModel(it) }
    val s by vm.state.collectAsStateWithLifecycle()
    val selectedId by vm.selection.collectAsStateWithLifecycle()
    var dialog by remember { mutableStateOf<WalletDialog?>(null) }
    val scope = rememberCoroutineScope()
    val undo = LocalUndo.current
    val container = appContainer()
    StatusBarIcons(lightIcons = false)

    val pager = rememberPagerState { s.wallets.size.coerceAtLeast(1) }
    // Pilihan dari Beranda → geser pager ke dompet itu; geser pager → ubah pilihan.
    LaunchedEffect(selectedId, s.wallets) {
        val index = s.wallets.indexOfFirst { it.id == selectedId }
        if (index >= 0 && index != pager.currentPage) pager.scrollToPage(index)
    }
    LaunchedEffect(pager, s.wallets) {
        snapshotFlow { pager.currentPage }.collect { page -> s.wallets.getOrNull(page)?.let { vm.select(it.id) } }
    }
    val current = s.wallets.getOrNull(pager.currentPage)
    val items = s.monthItems.filter { it.walletId == current?.id }
    // Transfer tetap tercatat di dompet asal & tujuan, dengan nama dompet lawannya ("ke OctoSav" / "dari GoPay").
    val peers = remember(s.monthItems) { transferPeers(s.monthItems) }
    val flow = items.filter { it.isCashflow }
    val moneyIn = flow.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
    val moneyOut = flow.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
    // Koreksi saldo bulan ini, ditampilkan terpisah (bukan pemasukan/pengeluaran).
    val corrections = items.filter { it.isAdjustment && it.claimId == null }
        .sumOf { if (it.type == TransactionType.INCOME) it.amount else -it.amount }
    val hidden = LocalHideBalance.current

    Crossfade(targetState = s.loading, animationSpec = tween(320), label = "wallets") { loading ->
    if (loading) {
        WalletsSkeleton()
        return@Crossfade
    }
    val stagger = rememberStagger()
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(bottom = bottomBarSpace()),
    ) {
        staggerItem(stagger) {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Dompet saya", style = MaterialTheme.typography.headlineSmall)
                    Text("${s.wallets.size} dompet · total ${money(s.wallets.sumOf { it.balance }, hideable = true)}",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                CircleButton(
                    if (hidden) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    if (hidden) "Tampilkan saldo" else "Sembunyikan saldo",
                    { scope.launch { container.settings.setHideBalance(!hidden) } },
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(12.dp))
                CircleButton(Icons.Outlined.Add, "Tambah dompet", { dialog = WalletDialog.Edit(null) })
            }
        }
        s.netWorth?.takeIf { s.wallets.isNotEmpty() }?.let { nw ->
            staggerItem(stagger) { NetWorthCard(nw, s.netWorthChange, Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp)) }
        }
        if (s.wallets.isNotEmpty()) {
            // Tidak ikut masuk berurutan: kartu ini tujuan shared element dari Beranda.
            item {
                HorizontalPager(
                    state = pager,
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    pageSpacing = 12.dp,
                    modifier = Modifier.padding(top = 16.dp),
                ) { page ->
                    WalletHeroCard(
                        s.wallets[page], s.ownerName,
                        Modifier.padding(vertical = 8.dp).sharedContainer(
                            if (page == pager.currentPage) walletKey(s.wallets[page].id) else null, RoundedCornerShape(20.dp), sameContent = true,
                        ),
                    )
                }
                if (s.wallets.size > 1) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        repeat(s.wallets.size) { i ->
                            val active = i == pager.currentPage
                            val dot by animateDpAsState(if (active) 20.dp else 6.dp, softSpring(), label = "dot")
                            Box(
                                Modifier.padding(horizontal = 4.dp).size(width = dot.coerceAtLeast(0.dp), height = 6.dp)
                                    .clip(CircleShape)
                                    .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                            )
                        }
                    }
                }
            }
        }
        current?.let { w ->
            staggerItem(stagger) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    WalletAction(Icons.Outlined.Tune, "Sesuaikan") { dialog = WalletDialog.Adjust(w) }
                    WalletAction(Icons.Outlined.Edit, "Ubah") { dialog = WalletDialog.Edit(w) }
                    WalletAction(Icons.AutoMirrored.Outlined.ReceiptLong, "Riwayat") { onHistory(w.id) }
                    WalletAction(Icons.AutoMirrored.Outlined.Send, "Transfer") { onTransfer(w.id) }
                }
            }
            staggerItem(stagger) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).cardSurface(tone = Tone.MINT).padding(16.dp)) {
                    Text("Arus ${YearMonth.now().label()}", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(12.dp))
                    Row {
                        FlowStat("Masuk", moneyIn, IncomeGreen, Modifier.weight(1f))
                        FlowStat("Keluar", moneyOut, ExpenseRed, Modifier.weight(1f))
                    }
                    val total = (moneyIn + moneyOut).coerceAtLeast(1)
                    val inShare by animateFloatAsState(moneyIn.toFloat() / total, softSpring(), label = "inShare")
                    val outShare by animateFloatAsState(moneyOut.toFloat() / total, softSpring(), label = "outShare")
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
                        if (inShare > 0.001f) Box(Modifier.weight(inShare).height(8.dp).background(IncomeGreen))
                        if (outShare > 0.001f) Box(Modifier.weight(outShare).height(8.dp).background(ExpenseRed))
                    }
                    val interestSetting = s.interest[w.id]
                    val interestTotal = s.interestTotals[w.id] ?: 0L
                    if (interestSetting != null || interestTotal > 0) {
                        val split = splitBalance(w.balance, interestTotal)
                        val thisMonth = items.filter { it.type == TransactionType.INCOME && isInterestCategory(it.categoryName) }.sumOf { it.amount }
                        Spacer(Modifier.height(12.dp))
                        Row {
                            Column(Modifier.weight(1f)) {
                                Text("Uang pokok", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(money(split.principal, hideable = true), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            }
                            Column(Modifier.weight(1f)) {
                                Text("Bunga terkumpul", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(money(split.interest, hideable = true), style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold, color = IncomeGreen)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            listOfNotNull(
                                "Bunga bulan ini ${money(thisMonth, "+")}",
                                interestSetting?.describe(),
                            ).joinToString(" · "),
                            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    s.adminFees[w.id]?.let { fee ->
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "Biaya admin ${formatRupiah(fee.amount)} otomatis tiap tanggal ${fee.day}",
                            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (corrections != 0L) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "Koreksi saldo ${money(kotlin.math.abs(corrections), if (corrections > 0) "+" else "-")} · tidak dihitung sebagai masuk/keluar",
                            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            staggerItem(stagger) {
                Text("Transaksi dompet ini", style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 20.dp, top = 24.dp, bottom = 8.dp))
            }
            if (items.isEmpty()) {
                staggerItem(stagger) { EmptyState("Belum ada transaksi", "Transaksi bulan ini di ${w.name} akan muncul di sini.") }
            }
            items.groupBy { it.date.toLocalDate() }.forEach { (date, list) ->
                item(key = "d-$date") {
                    Text(date.dayHeader(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = motionItem().padding(start = 20.dp, top = 8.dp, bottom = 4.dp))
                }
                items(list, key = { it.id }) { tx ->
                    SwipeTransactionRow(
                        tx,
                        peer = peers[tx.id],
                        onClick = { onOpenTransaction(tx) },
                        onDelete = {
                            undo.perform(
                                message = "Transaksi dihapus",
                                action = { container.transactions.delete(tx.id) },
                                undo = { container.transactions.restore(tx.id) },
                            )
                        },
                        modifier = motionItem().staggerIn(stagger),
                    )
                }
            }
            if (!w.isDefault) {
                staggerItem(stagger) {
                    TextButton(
                        onClick = { scope.launch { dialog = WalletDialog.Delete(w, vm.transactionCount(w.id)) } },
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    ) { Text("Hapus dompet ini", color = MaterialTheme.colorScheme.error) }
                }
            }
        }
    }
    }

    when (val d = dialog) {
        is WalletDialog.Edit -> WalletEditDialog(
            d.wallet, d.wallet?.let { s.adminFees[it.id] }, d.wallet?.let { s.interest[it.id] }, onDismiss = { dialog = null },
            investment = d.wallet?.id in s.investmentWallets,
        ) { form ->
            vm.save(d.wallet?.id, form, d.wallet?.let { s.adminFees[it.id] }, d.wallet?.let { s.interest[it.id] })
            dialog = null
        }
        is WalletDialog.Adjust -> AdjustDialog(d.wallet, onDismiss = { dialog = null }) { actual, note ->
            dialog = null
            var createdId: String? = null
            undo.perform(
                message = "Saldo ${d.wallet.name} disesuaikan",
                action = { createdId = vm.adjust(d.wallet.id, actual, note) },
                undo = { createdId?.let { container.transactions.delete(it) } },
            )
        }
        is WalletDialog.Delete -> ConfirmDialog(
            title = "Hapus ${d.wallet.name}?",
            message = if (d.txCount > 0) "${d.txCount} transaksi di dompet ini juga akan dihapus." else "Dompet ini belum punya transaksi.",
            confirmLabel = "Hapus",
            onConfirm = { vm.delete(d.wallet.id) },
            onDismiss = { dialog = null },
        )
        null -> Unit
    }
}

@Composable
private fun WalletAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clip(MaterialTheme.shapes.small).clickable(onClick = onClick).padding(4.dp),
    ) {
        CircleButton(icon, label, onClick, size = 52.dp)
        Spacer(Modifier.height(8.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun FlowStat(label: String, amount: Long, color: Color, modifier: Modifier) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        AnimatedRupiah(amount, MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color)
    }
}

@Composable
internal fun WalletEditDialog(
    wallet: WalletWithBalance?,
    fee: AdminFee?,
    interest: InterestSetting?,
    onDismiss: () -> Unit,
    investment: Boolean = false,
    onSave: (WalletForm) -> Unit,
) {
    var investOn by remember { mutableStateOf(investment) }
    var interestOn by remember { mutableStateOf(interest != null) }
    var rateText by remember { mutableStateOf(interest?.let { InterestSetting.formatRate(it.ratePercent) }.orEmpty()) }
    var interestMode by remember { mutableStateOf(interest?.mode ?: InterestMode.DAILY) }
    var interestDay by remember { mutableIntStateOf(interest?.day ?: 1) }
    var taxed by remember { mutableStateOf(interest?.taxed ?: true) }
    val rate = InterestSetting.parseRate(rateText)
    var feeOn by remember { mutableStateOf(fee != null) }
    var feeAmount by remember { mutableStateOf(amountFieldValue(fee?.amount ?: 0)) }
    var feeDay by remember { mutableIntStateOf(fee?.day ?: 1) }
    var name by remember { mutableStateOf(wallet?.name.orEmpty()) }
    var icon by remember { mutableStateOf(wallet?.icon ?: "wallet") }
    var color by remember { mutableStateOf(wallet?.color ?: 0xFF12355B) }
    var initial by remember { mutableStateOf(amountFieldValue(0)) }
    var suffix by remember { mutableStateOf(wallet?.accountSuffix.orEmpty()) }
    var institution by remember { mutableStateOf(wallet?.institution.orEmpty()) }
    AppDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (wallet == null) "Tambah dompet" else "Ubah dompet") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Nama (mis. BCA, GoPay, Tunai)") },
                    singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(institution, { institution = it.take(40) }, label = { Text("Bank/penyedia (opsional)") },
                    placeholder = { Text("BCA Digital") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    suffix, { suffix = it.filter(Char::isDigit).take(4) },
                    label = { Text("4 digit akhir rekening (opsional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (wallet == null) {
                    AmountField(initial, { initial = it }, label = "Saldo awal")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Potongan admin otomatis", style = MaterialTheme.typography.bodyMedium)
                        Text("Dicatat sebagai pengeluaran tiap bulan", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = feeOn, onCheckedChange = { feeOn = it })
                }
                if (feeOn) {
                    AmountField(feeAmount, { feeAmount = it }, label = "Biaya admin per bulan")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Tanggal potongan", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        IconButton(onClick = { feeDay = (feeDay - 1).coerceAtLeast(1) }) { Icon(Icons.Outlined.Remove, "Kurangi") }
                        Text("$feeDay", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        IconButton(onClick = { feeDay = (feeDay + 1).coerceAtMost(31) }) { Icon(Icons.Outlined.Add, "Tambah") }
                    }
                    Text("Bila bulan lebih pendek, dipotong di hari terakhir. Mulai berlaku dari potongan berikutnya.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Dompet investasi", style = MaterialTheme.typography.bodyMedium)
                        Text("Saham, reksa dana, emas: dihitung sebagai aset, bukan dana darurat", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = investOn, onCheckedChange = { investOn = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Bunga", style = MaterialTheme.typography.bodyMedium)
                        Text("Dicatat sebagai pemasukan, terpisah dari uang pokok", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = interestOn, onCheckedChange = { interestOn = it })
                }
                if (interestOn) {
                    OutlinedTextField(
                        rateText, { v -> rateText = v.filter { it.isDigit() || it == ',' || it == '.' }.take(6) },
                        label = { Text("Bunga per tahun (% p.a.)") }, placeholder = { Text("mis. 4,5") },
                        suffix = { Text("%") }, singleLine = true, isError = rateText.isNotEmpty() && rate == null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        InterestMode.entries.forEach { m ->
                            MorphChip(selected = interestMode == m, onClick = { interestMode = m }, label = { Text(m.label) })
                        }
                    }
                    if (interestMode == InterestMode.MONTHLY) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Tanggal bunga masuk", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            IconButton(onClick = { interestDay = (interestDay - 1).coerceAtLeast(1) }) { Icon(Icons.Outlined.Remove, "Kurangi") }
                            Text("$interestDay", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            IconButton(onClick = { interestDay = (interestDay + 1).coerceAtMost(31) }) { Icon(Icons.Outlined.Add, "Tambah") }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Potong pajak bunga 20%", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Switch(checked = taxed, onCheckedChange = { taxed = it })
                    }
                    Text(
                        if (interestMode == InterestMode.DAILY) {
                            "Dihitung tiap hari dari saldo akhir hari dan dicatat otomatis sebagai satu transaksi per bulan. " +
                                "Bila angka di bank berbeda, ubah nominal transaksinya; bunga berikutnya ditambahkan ke angka itu."
                        } else {
                            "Pada tanggal itu, perkiraan bunga sebulan masuk Inbox. Samakan dengan angka di bank, lalu simpan."
                        } + " Mulai dihitung hari ini.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text("Ikon", style = MaterialTheme.typography.labelLarge)
                IconPicker(AppIcons.walletKeys, icon, Color(color)) { icon = it }
                Text("Warna", style = MaterialTheme.typography.labelLarge)
                ColorPicker(color) { color = it }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        WalletForm(
                            name.trim(), icon, color, initial.signedAmount(),
                            suffix.takeIf { it.length == 4 }, institution.trim().ifEmpty { null },
                            adminFee = if (feeOn && feeAmount.signedAmount() > 0) {
                                AdminFee(feeAmount.signedAmount(), feeDay, java.time.LocalDate.now())
                            } else null,
                            interest = if (interestOn && rate != null) {
                                InterestSetting(rate, interestMode, interestDay, taxed, java.time.LocalDate.now())
                            } else null,
                            investment = investOn,
                        ),
                    )
                },
                enabled = name.isNotBlank() && (!interestOn || rate != null),
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
    )
}

/**
 * Penyesuaian saldo dua langkah: (1) isi saldo sebenarnya + alasan, lihat selisihnya;
 * (2) konfirmasi ulang sebelum disimpan. Koreksi tidak masuk laporan pemasukan/pengeluaran.
 */
@Composable
internal fun AdjustDialog(wallet: WalletWithBalance, onDismiss: () -> Unit, onSave: (Long, String?) -> Unit) {
    var actual by remember { mutableStateOf(amountFieldValue(wallet.balance)) }
    var note by remember { mutableStateOf("") }
    var confirming by remember { mutableStateOf(false) }
    val target = actual.signedAmount()
    val diff = target - wallet.balance
    val diffText = (if (diff > 0) "+" else "-") + formatRupiah(kotlin.math.abs(diff))
    // Selisih besar biasanya transaksi yang lupa dicatat, bukan salah ketik.
    val large = kotlin.math.abs(diff) >= 100_000 ||
        (wallet.balance != 0L && kotlin.math.abs(diff) * 10 > kotlin.math.abs(wallet.balance))

    if (!confirming) {
        AppDialog(
            onDismissRequest = onDismiss,
            title = { Text("Sesuaikan saldo ${wallet.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Saldo di Duitku ${formatRupiah(wallet.balance)}. Isi saldo yang benar-benar ada di rekening/dompet.",
                        style = MaterialTheme.typography.bodyMedium)
                    AmountField(actual, { actual = it }, label = "Saldo sebenarnya", allowNegative = true)
                    OutlinedTextField(
                        value = note, onValueChange = { note = it.take(60) },
                        label = { Text("Alasan (opsional)") }, placeholder = { Text("mis. salah ketik nominal") },
                        singleLine = true, modifier = Modifier.fillMaxWidth(),
                    )
                    if (diff != 0L) {
                        Text(
                            "Selisih $diffText",
                            style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
                            color = if (diff > 0) IncomeGreen else ExpenseRed,
                        )
                    }
                    if (large) {
                        Text("Selisihnya cukup besar. Pastikan bukan transaksi yang belum dicatat; kalau iya, catat sebagai pemasukan/pengeluaran saja.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { confirming = true }, enabled = diff != 0L) { Text("Lanjut") } },
            dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
        )
    } else {
        AppDialog(
            onDismissRequest = { confirming = false },
            title = { Text("Yakin ubah saldo?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${formatRupiah(wallet.balance)} → ${formatRupiah(target)}", style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold)
                    Text("Selisih $diffText dicatat sebagai koreksi saldo di ${wallet.name}. " +
                        "Koreksi tidak dihitung sebagai pemasukan atau pengeluaran, dan bisa diurungkan sesaat setelah disimpan.",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = { TextButton(onClick = { onSave(target, note) }) { Text("Ya, sesuaikan") } },
            dismissButton = { TextButton(onClick = { confirming = false }) { Text("Kembali") } },
        )
    }
}

private data class NetInputs(val savings: Set<String>, val investments: Set<String>, val debts: Long, val history: Map<YearMonth, Long>)

/** Kekayaan bersih: aset (harian, tabungan, investasi) dikurangi sisa utang. */
@Composable
private fun NetWorthCard(nw: com.aamnnr.duitku.domain.NetWorth, change: Long?, modifier: Modifier = Modifier) {
    var open by rememberSaveable { mutableStateOf(false) }
    Column(modifier.fillMaxWidth().cardClickable({ open = !open }, pressedScale = 0.985f).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Kekayaan bersih", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                AnimatedRupiah(nw.net, MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    if (nw.net < 0) ExpenseRed else MaterialTheme.colorScheme.onSurface, hideable = true)
            }
            change?.let { ch ->
                Text((if (ch >= 0) "▲ " else "▼ ") + money(kotlin.math.abs(ch), hideable = true) + "\nvs bulan lalu",
                    style = MaterialTheme.typography.labelSmall, color = if (ch >= 0) IncomeGreen else ExpenseRed,
                    textAlign = androidx.compose.ui.text.style.TextAlign.End)
            }
        }
        Text("Aset ${money(nw.assets, hideable = true)} − utang ${money(nw.debts, hideable = true)} · ${nw.level}",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Reveal(open) {
            Spacer(Modifier.height(8.dp))
            NetLine("Dompet harian", nw.everyday)
            NetLine("Tabungan", nw.savings)
            NetLine("Investasi", nw.investments)
            if (nw.receivables > 0) NetLine("Piutang", nw.receivables)
            if (nw.held > 0) NetLine("Titipan orang lain", -nw.held)
            NetLine("Sisa utang", -nw.debts)
            nw.debtToAssetPercent?.takeIf { nw.debts > 0 }?.let {
                Text("Utang $it% dari aset (sehat ≤ 50%). Dana darurat dihitung dari aset likuid ${money(nw.liquid, hideable = true)}, tanpa investasi.",
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp))
            }
            Text("Tandai dompet investasi lewat Ubah dompet. Tabungan diatur di Rencana.", style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

@Composable
private fun NetLine(label: String, value: Long) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Text(money(value, hideable = true), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold,
            color = if (value < 0) ExpenseRed else MaterialTheme.colorScheme.onSurface)
    }
}
