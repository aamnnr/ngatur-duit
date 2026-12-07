package com.aamnnr.duitku.ui

import com.aamnnr.duitku.notif.Notifications
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aamnnr.duitku.ui.components.LocalHideBalance
import com.aamnnr.duitku.ui.components.AmbientBackground
import com.aamnnr.duitku.ui.components.EmphasizedEasing
import com.aamnnr.duitku.ui.components.pressScale
import com.aamnnr.duitku.ui.components.softSpring
import com.aamnnr.duitku.ui.theme.CardShadow
import com.aamnnr.duitku.ui.theme.LocalDarkTheme
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.navigation.NavBackStackEntry
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.aamnnr.duitku.domain.TransactionItem
import android.net.Uri
import com.aamnnr.duitku.data.remote.DraftPayload
import com.aamnnr.duitku.ui.screens.add.AddSheet
import com.aamnnr.duitku.ui.screens.assistant.AssistantScreen
import com.aamnnr.duitku.ui.screens.inbox.InboxScreen
import com.aamnnr.duitku.ui.screens.scan.ScanReceiptScreen
import com.aamnnr.duitku.ui.screens.transaction.FormPrefill
import java.time.LocalDate
import com.aamnnr.duitku.ui.screens.category.CategoriesScreen
import com.aamnnr.duitku.ui.screens.history.HistoryScreen
import com.aamnnr.duitku.ui.screens.home.HomeScreen
import com.aamnnr.duitku.ui.screens.insight.InsightScreen
import com.aamnnr.duitku.ui.screens.more.SettingsScreen
import com.aamnnr.duitku.ui.screens.plan.PlanScreen
import com.aamnnr.duitku.ui.screens.plan.RealityScreen
import com.aamnnr.duitku.ui.screens.transaction.FormMode
import com.aamnnr.duitku.ui.screens.transaction.TransactionFormScreen
import com.aamnnr.duitku.ui.screens.wallet.WalletsScreen
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import java.time.YearMonth

object Routes {
    const val HOME = "home"
    const val INSIGHT = "insight"
    const val PLAN = "plan"
    const val SETTINGS = "settings"
    const val REALITY = "reality"
    const val HISTORY = "history?walletId={walletId}&categoryId={categoryId}&month={month}"
    const val TRANSACTION =
        "transaction?id={id}&mode={mode}&walletId={walletId}&amount={amount}&categoryId={categoryId}&note={note}&date={date}&draftId={draftId}"
    const val WALLETS = "wallets"
    const val CATEGORIES = "categories"
    const val INBOX = "inbox"
    const val ASSISTANT = "assistant"
    const val SCAN = "scan?image={image}"

    fun scan(image: String? = null): String = withQuery("scan", "image" to image)

    fun history(walletId: String? = null, categoryId: String? = null, month: YearMonth? = null): String =
        withQuery("history", "walletId" to walletId, "categoryId" to categoryId, "month" to month?.toString())

    fun transaction(
        id: String? = null,
        mode: FormMode? = null,
        walletId: String? = null,
        amount: Long? = null,
        categoryId: String? = null,
        note: String? = null,
        date: String? = null,
        draftId: String? = null,
    ): String = withQuery(
        "transaction",
        "id" to id, "mode" to mode?.name, "walletId" to walletId, "amount" to amount?.toString(),
        "categoryId" to categoryId, "note" to note, "date" to date, "draftId" to draftId,
    )

    /** Form catat yang sudah terisi dari draf (bot, asisten, atau scan struk). */
    fun transactionFromDraft(d: DraftPayload, draftId: String? = null) = transaction(
        mode = if (d.type == "INCOME") FormMode.INCOME else FormMode.EXPENSE,
        walletId = d.walletId, amount = d.amount, categoryId = d.categoryId, note = d.note, date = d.date, draftId = draftId,
    )

    private fun withQuery(base: String, vararg params: Pair<String, String?>): String {
        val query = params.filter { it.second != null }.joinToString("&") { "${it.first}=${Uri.encode(it.second)}" }
        return if (query.isEmpty()) base else "$base?$query"
    }
}

/**
 * Menampilkan snackbar "Urungkan". Berjalan di scope tingkat aplikasi, jadi tetap bekerja
 * walau layar yang memicunya sudah ditutup (mis. hapus dari form lalu kembali).
 */
class UndoController(private val host: SnackbarHostState, private val scope: CoroutineScope) {
    /** Jalankan [action] (mis. hapus), lalu tawarkan [undo] lewat snackbar. */
    fun perform(message: String, action: suspend () -> Unit, undo: suspend () -> Unit) {
        scope.launch {
            action()
            host.currentSnackbarData?.dismiss()
            val result = host.showSnackbar(message, actionLabel = "Urungkan", duration = SnackbarDuration.Short)
            if (result == SnackbarResult.ActionPerformed) undo()
        }
    }

    /** Jalankan [action] di scope aplikasi lalu tampilkan [message] (tanpa tombol Urungkan). */
    fun run(message: String, action: suspend () -> Unit) {
        scope.launch {
            action()
            host.currentSnackbarData?.dismiss()
            host.showSnackbar(message)
        }
    }
}

val LocalUndo = staticCompositionLocalOf<UndoController> { error("UndoController belum disediakan") }

private data class Tab(val route: String, val label: String, val icon: ImageVector, val selectedIcon: ImageVector)

private val leftTabs = listOf(
    Tab(Routes.HOME, "Beranda", Icons.Outlined.Home, Icons.Filled.Home),
    Tab(Routes.WALLETS, "Dompet", Icons.Outlined.AccountBalanceWallet, Icons.Filled.AccountBalanceWallet),
)
private val rightTabs = listOf(
    Tab(Routes.INSIGHT, "Insight", Icons.Outlined.Insights, Icons.Filled.Insights),
    Tab(Routes.PLAN, "Rencana", Icons.Outlined.Flag, Icons.Filled.Flag),
)
private val tabRoutes = (leftTabs + rightTabs).map { it.route }.toSet()

@Composable
fun DuitkuNavHost(openTarget: String? = null, onTargetHandled: () -> Unit = {}) {
    val nav = rememberNavController()
    val snackbar = remember { SnackbarHostState() }
    val rootScope = rememberCoroutineScope()
    val undo = remember { UndoController(snackbar, rootScope) }
    val backStack by nav.currentBackStackEntryAsState()
    val current = backStack?.destination?.route
    var showAdd by rememberSaveable { mutableStateOf(false) }
    val openTx: (TransactionItem) -> Unit = { nav.navigate(Routes.transaction(id = it.id)) }
    val container = appContainer()
    val hideBalance by container.settings.hideBalance.collectAsStateWithLifecycle(initialValue = false)
    val context = androidx.compose.ui.platform.LocalContext.current

    // Tujuan dari notifikasi atau widget.
    androidx.compose.runtime.LaunchedEffect(openTarget) {
        // Gambar dari "Bagikan ke Duitku" langsung dibaca di Scan Struk.
        if (openTarget?.startsWith(Notifications.OPEN_SHARED_IMAGE) == true) {
            nav.navigate(Routes.scan(openTarget.removePrefix(Notifications.OPEN_SHARED_IMAGE)))
            onTargetHandled()
            return@LaunchedEffect
        }
        when (openTarget) {
            null -> return@LaunchedEffect
            "inbox" -> nav.navigate(Routes.INBOX)
            "add" -> showAdd = true
            "plan" -> nav.switchTab(Routes.PLAN)
            "insight" -> nav.switchTab(Routes.INSIGHT)
            "salary" -> nav.navigate(salaryRoute(container))
            "scan" -> nav.navigate(Routes.scan())
            else -> nav.switchTab(Routes.HOME)
        }
        onTargetHandled()
    }

    // Kalimat bebas (suara atau ketik cepat) → parser lokal → form terisi. Tanpa internet.
    val quickEntry: (String) -> Unit = { text ->
        val draft = com.aamnnr.duitku.domain.VoiceParser.parse(text)
        if (draft == null) {
            undo.run("Nominal tidak terbaca: \"$text\". Coba misalnya \"kopi 25 ribu\".") {}
        } else {
            rootScope.launch {
                val pid = container.profiles.activeProfileId.first()
                val cats = container.categories.observeAll(pid).first().filter { it.type == draft.type }
                val wallets = container.wallets.observeWithBalance(pid).first()
                val category = com.aamnnr.duitku.notif.NotificationParser.suggestCategory(text, cats.map { it.id to it.name })
                val wallet = wallets.firstOrNull { text.contains(it.name, ignoreCase = true) }
                nav.navigate(
                    Routes.transaction(
                        mode = if (draft.type == com.aamnnr.duitku.domain.TransactionType.INCOME) FormMode.INCOME else FormMode.EXPENSE,
                        amount = draft.amount, categoryId = category, note = draft.note, walletId = wallet?.id,
                    ),
                )
            }
        }
    }

    // Catat dengan suara: pengenal suara Android → [quickEntry].
    val voice = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        result.data?.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let(quickEntry)
    }
    val startVoice: () -> Unit = {
        val intent = android.content.Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
            .putExtra(android.speech.RecognizerIntent.EXTRA_PROMPT, "Sebutkan transaksi, mis. \"kopi 25 ribu\"")
        runCatching { voice.launch(intent) }.onFailure {
            undo.run("Pengenal suara tidak tersedia di HP ini.") {}
        }
    }

    val hazeState = remember { HazeState() }
    val showBar = current in tabRoutes

    CompositionLocalProvider(LocalUndo provides undo, LocalHideBalance provides hideBalance) {
        // Konten mengalir di belakang bilah navigasi kaca; tiap layar tab memberi ruang lewat bottomBarSpace().
        AmbientBackground {
            NavHost(
                nav,
                startDestination = Routes.HOME,
                modifier = Modifier.fillMaxSize().hazeSource(hazeState),
                enterTransition = {
                    if (isTabSwitch()) tabEnter() else slideIntoContainer(SlideDirection.Start, tween(PUSH_MS, easing = EmphasizedEasing)) + fadeIn(tween(PUSH_MS / 2))
                },
                exitTransition = {
                    if (isTabSwitch()) tabExit() else slideOutOfContainer(SlideDirection.Start, tween(PUSH_MS, easing = EmphasizedEasing)) { it / 4 } + fadeOut(tween(PUSH_MS), 0.4f)
                },
                popEnterTransition = {
                    if (isTabSwitch()) tabEnter() else slideIntoContainer(SlideDirection.End, tween(PUSH_MS, easing = EmphasizedEasing)) { it / 4 } + fadeIn(tween(PUSH_MS), 0.4f)
                },
                popExitTransition = {
                    if (isTabSwitch()) tabExit() else slideOutOfContainer(SlideDirection.End, tween(PUSH_MS, easing = EmphasizedEasing)) + fadeOut(tween(PUSH_MS / 2, PUSH_MS / 2))
                },
            ) {
                composable(Routes.HOME) {
                    HomeScreen(
                        onOpenTransaction = openTx,
                        onSeeAll = { nav.navigate(Routes.history()) },
                        onOpenWallet = {
                            container.walletSelection.value = it
                            nav.switchTab(Routes.WALLETS)
                        },
                        onOpenProfile = { nav.navigate(Routes.SETTINGS) },
                        onOpenInbox = { nav.navigate(Routes.INBOX) },
                        onTransfer = { nav.navigate(Routes.transaction(mode = FormMode.TRANSFER)) },
                        onScan = { nav.navigate(Routes.scan()) },
                        onBills = { nav.navigate(Routes.transaction(mode = FormMode.EXPENSE, note = "Tagihan")) },
                        onInsight = { nav.switchTab(Routes.INSIGHT) },
                        onPlan = { nav.switchTab(Routes.PLAN) },
                    )
                }
                composable(Routes.INSIGHT) {
                    InsightScreen(
                        onOpenCategory = { id, month -> nav.navigate(Routes.history(categoryId = id, month = month)) },
                        onOpenHistory = { month -> nav.navigate(Routes.history(month = month)) },
                    )
                }
                composable(Routes.PLAN) {
                    PlanScreen(
                        onRecordBill = { bill ->
                            nav.navigate(
                                Routes.transaction(
                                    mode = FormMode.EXPENSE, amount = bill.typicalAmount, categoryId = bill.categoryId, note = bill.name,
                                ),
                            )
                        },
                        onOpenCalculator = { nav.navigate(Routes.REALITY) },
                        onRecordSalary = { rootScope.launch { nav.navigate(salaryRoute(container)) } },
                        onOpenCategories = { nav.navigate(Routes.CATEGORIES) },
                    )
                }
                composable(Routes.REALITY) { RealityScreen(onBack = { nav.popBackStack() }) }
                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        onBack = { nav.popBackStack() },
                        onOpenInsight = { nav.switchTab(Routes.INSIGHT) },
                        onOpenWallets = { nav.switchTab(Routes.WALLETS) },
                        onOpenCategories = { nav.navigate(Routes.CATEGORIES) },
                    )
                }
                composable(
                    Routes.HISTORY,
                    arguments = listOf(
                        optionalArg("walletId"), optionalArg("categoryId"), optionalArg("month"),
                    ),
                ) { entry ->
                    val args = entry.arguments
                    HistoryScreen(
                        initialWalletId = args?.getString("walletId"),
                        initialCategoryId = args?.getString("categoryId"),
                        initialMonth = args?.getString("month")?.let(YearMonth::parse),
                        onOpenTransaction = openTx,
                        onBack = { nav.popBackStack() },
                    )
                }
                composable(
                    Routes.TRANSACTION,
                    arguments = listOf("id", "mode", "walletId", "amount", "categoryId", "note", "date", "draftId")
                        .map(::optionalArg),
                ) { entry ->
                    val args = entry.arguments
                    TransactionFormScreen(
                        editId = args?.getString("id"),
                        initialMode = args?.getString("mode")?.let(FormMode::valueOf),
                        initialWalletId = args?.getString("walletId"),
                        onDone = { nav.popBackStack() },
                        prefill = FormPrefill(
                            amount = args?.getString("amount")?.toLongOrNull(),
                            categoryId = args?.getString("categoryId"),
                            note = args?.getString("note"),
                            date = args?.getString("date")?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
                            draftId = args?.getString("draftId"),
                        ),
                    )
                }
                composable(Routes.WALLETS) {
                    WalletsScreen(
                        onOpenTransaction = openTx,
                        onTransfer = { nav.navigate(Routes.transaction(mode = FormMode.TRANSFER, walletId = it)) },
                        onHistory = { nav.navigate(Routes.history(walletId = it)) },
                    )
                }
                composable(Routes.CATEGORIES) { CategoriesScreen(onBack = { nav.popBackStack() }) }
                composable(Routes.INBOX) {
                    InboxScreen(
                        onBack = { nav.popBackStack() },
                        onEdit = { d -> nav.navigate(Routes.transactionFromDraft(d.parsed, draftId = d.id)) },
                    )
                }
                composable(Routes.ASSISTANT) {
                    AssistantScreen(
                        onBack = { nav.popBackStack() },
                        onEditDraft = { d -> nav.navigate(Routes.transactionFromDraft(d)) },
                    )
                }
                composable(Routes.SCAN, arguments = listOf(optionalArg("image"))) { entry ->
                    ScanReceiptScreen(
                        sharedImage = entry.arguments?.getString("image"),
                        onBack = { nav.popBackStack() },
                        onContinue = { amount, categoryId, note, date ->
                            val route = Routes.transaction(
                                mode = FormMode.EXPENSE, amount = amount, categoryId = categoryId, note = note, date = date,
                            )
                            nav.navigate(route) { popUpTo(Routes.SCAN) { inclusive = true } }
                        },
                    )
                }
            }

            AnimatedVisibility(
                visible = showBar,
                modifier = Modifier.align(Alignment.BottomCenter),
                enter = slideInVertically(softSpring()) { it } + fadeIn(),
                exit = slideOutVertically(tween(220)) { it } + fadeOut(tween(160)),
            ) {
                BottomBar(
                    current = current,
                    hazeState = hazeState,
                    addOpen = showAdd,
                    onTab = { nav.switchTab(it) },
                    onAdd = { showAdd = true },
                    onQuickExpense = { nav.navigate(Routes.transaction(mode = FormMode.EXPENSE)) },
                )
            }
            SnackbarHost(
                snackbar,
                Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = if (showBar) 92.dp else 8.dp),
            )
        }

        if (showAdd) {
            AddSheet(
                onDismiss = { showAdd = false },
                onPick = { mode ->
                    showAdd = false
                    nav.navigate(Routes.transaction(mode = mode))
                },
                onScan = {
                    showAdd = false
                    nav.navigate(Routes.scan())
                },
                onAssistant = {
                    showAdd = false
                    nav.navigate(Routes.ASSISTANT)
                },
                onVoice = {
                    showAdd = false
                    startVoice()
                },
                onQuickText = { text ->
                    showAdd = false
                    quickEntry(text)
                },
            )
        }
    }
}

/** Form pemasukan gaji: kategori gaji & dompet gaji terisi, nominal diisi sendiri. */
private suspend fun salaryRoute(container: com.aamnnr.duitku.AppContainer): String {
    val p = com.aamnnr.duitku.data.repository.salaryPrefill(container)
    return Routes.transaction(mode = FormMode.INCOME, categoryId = p.categoryId, note = p.note, walletId = p.walletId)
}

private fun optionalArg(name: String) = navArgument(name) {
    type = NavType.StringType
    nullable = true
    defaultValue = null
}

private fun NavHostController.switchTab(route: String) = navigate(route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

/** Durasi transisi dorong (buka layar baru / kembali). */
private const val PUSH_MS = 380

private fun AnimatedContentTransitionScope<NavBackStackEntry>.isTabSwitch() =
    initialState.destination.route in tabRoutes && targetState.destination.route in tabRoutes

private fun tabEnter() = fadeIn(tween(260, delayMillis = 60)) + scaleIn(tween(320, easing = EmphasizedEasing), initialScale = 0.97f)
private fun tabExit() = fadeOut(tween(140))

/** Ruang bawah untuk layar tab agar konten terakhir tidak tertutup bilah navigasi kaca. */
@Composable
fun bottomBarSpace(): Dp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 104.dp

private val navSlots = leftTabs.size + 1 + rightTabs.size

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BottomBar(
    current: String?,
    hazeState: HazeState,
    addOpen: Boolean,
    onTab: (String) -> Unit,
    onAdd: () -> Unit,
    onQuickExpense: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val dark = LocalDarkTheme.current
    val pill = RoundedCornerShape(50)
    val selectedSlot = (leftTabs.indexOfFirst { it.route == current }.takeIf { it >= 0 }
        ?: rightTabs.indexOfFirst { it.route == current }.takeIf { it >= 0 }?.plus(leftTabs.size + 1)) ?: 0
    Box(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp, top = 8.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        // Pill kaca buram (blur sungguhan di Android 12+, kaca pekat di versi lama).
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .shadow(18.dp, pill, ambientColor = Color.Black.copy(alpha = 0.10f), spotColor = Color.Black.copy(alpha = 0.16f))
                .clip(pill)
                .hazeEffect(
                    hazeState,
                    HazeStyle(
                        backgroundColor = MaterialTheme.colorScheme.background,
                        tint = HazeTint(if (dark) Color(0xFF1C1C1E).copy(alpha = 0.55f) else Color.White.copy(alpha = 0.55f)),
                        blurRadius = 24.dp,
                        noiseFactor = 0.04f,
                        fallbackTint = HazeTint(if (dark) Color(0xFF1C1C1E).copy(alpha = 0.92f) else Color.White.copy(alpha = 0.92f)),
                    ),
                )
                .border(
                    1.dp,
                    Brush.linearGradient(
                        if (dark) listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.05f))
                        else listOf(Color.White, Color.White.copy(alpha = 0.5f), Color(0x14000000)),
                    ),
                    pill,
                )
                .padding(horizontal = 6.dp, vertical = 6.dp),
        ) {
            // Kapsul penanda yang meluncur dengan pegas ke tab aktif.
            val slot = maxWidth / navSlots
            val x by animateDpAsState(slot * selectedSlot, softSpring(), label = "indicator")
            Box(
                Modifier
                    .offset(x = x)
                    .width(slot)
                    .height(52.dp)
                    .clip(pill)
                    .background(if (dark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.06f)),
            )
            Row(Modifier.fillMaxWidth().height(52.dp), verticalAlignment = Alignment.CenterVertically) {
                leftTabs.forEach { TabItem(it, current == it.route, Modifier.weight(1f)) { onTab(it.route) } }
                Spacer(Modifier.weight(1f))
                rightTabs.forEach { TabItem(it, current == it.route, Modifier.weight(1f)) { onTab(it.route) } }
            }
        }
        val source = remember { MutableInteractionSource() }
        val rotation by animateFloatAsState(if (addOpen) 45f else 0f, softSpring(), label = "plus")
        Box(
            Modifier
                .padding(bottom = 26.dp)
                .size(60.dp)
                .pressScale(source, 0.88f)
                .shadow(16.dp, CircleShape, ambientColor = CardShadow.copy(alpha = 0.3f), spotColor = CardShadow.copy(alpha = 0.35f))
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
                .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.35f), Color.Transparent)), CircleShape)
                .combinedClickable(
                    interactionSource = source,
                    indication = LocalIndication.current,
                    onClickLabel = "Catat transaksi",
                    onLongClickLabel = "Catat pengeluaran",
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onQuickExpense()
                    },
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onAdd()
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Filled.Add, "Catat transaksi", tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(30.dp).graphicsLayer { rotationZ = rotation },
            )
        }
    }
}

@Composable
private fun TabItem(tab: Tab, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val color by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        tween(220), label = "tabColor",
    )
    val scale by animateFloatAsState(if (selected) 1.08f else 1f, softSpring(), label = "tabScale")
    val haptic = LocalHapticFeedback.current
    Column(
        modifier
            .clip(RoundedCornerShape(50))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                if (!selected) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            if (selected) tab.selectedIcon else tab.icon, null, tint = color,
            modifier = Modifier.size(22.dp).graphicsLayer { scaleX = scale; scaleY = scale },
        )
        Text(tab.label, style = MaterialTheme.typography.labelSmall, color = color,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
    }
}
