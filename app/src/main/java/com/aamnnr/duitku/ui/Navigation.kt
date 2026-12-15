package com.aamnnr.duitku.ui

import com.aamnnr.duitku.ui.components.transactionKey
import com.aamnnr.duitku.ui.components.sharedContainer
import com.aamnnr.duitku.ui.components.draftKey
import com.aamnnr.duitku.ui.components.REDUCED_FADE_MS
import com.aamnnr.duitku.ui.components.REALITY_KEY
import com.aamnnr.duitku.ui.components.transitionBacking
import com.aamnnr.duitku.ui.components.MorphIcon
import com.aamnnr.duitku.ui.components.LocalSharedScope
import com.aamnnr.duitku.ui.components.LocalScreenScope
import com.aamnnr.duitku.ui.components.LocalScreenRoute
import com.aamnnr.duitku.ui.components.LocalReduceMotion
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavGraphBuilder
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.scaleOut
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.EnterTransition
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

@OptIn(ExperimentalSharedTransitionApi::class)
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
    val reduceMotion = LocalReduceMotion.current
    val showBar = current in tabRoutes

    CompositionLocalProvider(LocalUndo provides undo, LocalHideBalance provides hideBalance) {
        // Konten mengalir di belakang bilah navigasi kaca; tiap layar tab memberi ruang lewat bottomBarSpace().
        AmbientBackground {
            // Elemen yang sama di dua layar (baris transaksi → form, kartu dompet) bergerak di lapisan bersama ini.
            SharedTransitionLayout(Modifier.fillMaxSize().hazeSource(hazeState)) {
            CompositionLocalProvider(LocalSharedScope provides this) {
            NavHost(
                nav,
                startDestination = Routes.HOME,
                modifier = Modifier.fillMaxSize(),
                enterTransition = { openEnter(reduceMotion) },
                exitTransition = { openExit(reduceMotion) },
                popEnterTransition = { closeEnter(reduceMotion) },
                popExitTransition = { closeExit(reduceMotion) },
            ) {
                screen(Routes.HOME) {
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
                screen(Routes.INSIGHT) {
                    InsightScreen(
                        onOpenCategory = { id, month -> nav.navigate(Routes.history(categoryId = id, month = month)) },
                        onOpenHistory = { month -> nav.navigate(Routes.history(month = month)) },
                    )
                }
                screen(Routes.PLAN) {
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
                        onRecordExpense = { amount, note ->
                            nav.navigate(Routes.transaction(mode = FormMode.EXPENSE, amount = amount, note = note))
                        },
                    )
                }
                screen(Routes.REALITY) {
                    Box(Modifier.fillMaxSize().sharedContainer(REALITY_KEY).transitionBacking()) { RealityScreen(onBack = { nav.popBackStack() }) }
                }
                screen(Routes.SETTINGS) {
                    SettingsScreen(
                        onBack = { nav.popBackStack() },
                        onOpenInsight = { nav.switchTab(Routes.INSIGHT) },
                        onOpenWallets = { nav.switchTab(Routes.WALLETS) },
                        onOpenCategories = { nav.navigate(Routes.CATEGORIES) },
                    )
                }
                screen(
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
                screen(
                    Routes.TRANSACTION,
                    arguments = listOf("id", "mode", "walletId", "amount", "categoryId", "note", "date", "draftId")
                        .map(::optionalArg),
                ) { entry ->
                    val args = entry.arguments
                    // Asal dibaca sekali: setelah kembali, entri sebelumnya sudah bukan layar asal.
                    val origin = remember { nav.previousBackStackEntry?.destination?.route.orEmpty() }
                    val key = args?.getString("id")?.let { transactionKey(origin, it) } ?: args?.getString("draftId")?.let(::draftKey)
                    Box(Modifier.fillMaxSize().sharedContainer(key).background(MaterialTheme.colorScheme.background)) {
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
                }
                screen(Routes.WALLETS) {
                    WalletsScreen(
                        onOpenTransaction = openTx,
                        onTransfer = { nav.navigate(Routes.transaction(mode = FormMode.TRANSFER, walletId = it)) },
                        onHistory = { nav.navigate(Routes.history(walletId = it)) },
                    )
                }
                screen(Routes.CATEGORIES) { CategoriesScreen(onBack = { nav.popBackStack() }) }
                screen(Routes.INBOX) {
                    InboxScreen(
                        onBack = { nav.popBackStack() },
                        onEdit = { d -> nav.navigate(Routes.transactionFromDraft(d.parsed, draftId = d.id)) },
                    )
                }
                screen(Routes.ASSISTANT) {
                    AssistantScreen(
                        onBack = { nav.popBackStack() },
                        onEditDraft = { d -> nav.navigate(Routes.transactionFromDraft(d)) },
                    )
                }
                screen(Routes.SCAN, arguments = listOf(optionalArg("image"))) { entry ->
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
            }
            }

            AnimatedVisibility(
                visible = showBar,
                modifier = Modifier.align(Alignment.BottomCenter),
                enter = if (reduceMotion) fadeIn(tween(REDUCED_FADE_MS)) else slideInVertically(softSpring(0.75f)) { it } + fadeIn(),
                exit = if (reduceMotion) fadeOut(tween(REDUCED_FADE_MS)) else slideOutVertically(tween(220)) { it } + fadeOut(tween(160)),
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
                    nav.navigate(Routes.transaction(mode = mode))
                },
                onScan = {
                    nav.navigate(Routes.scan())
                },
                onAssistant = {
                    nav.navigate(Routes.ASSISTANT)
                },
                onVoice = {
                    startVoice()
                },
                onQuickText = { text ->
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

/** Durasi lembar naik dari bawah. */
private const val SHEET_MS = 420

/** Cara sebuah layar muncul di atas layar lain. */
private enum class ScreenMotion {
    /** Digeser dari kanan. */
    PUSH,
    /** Naik dari bawah seperti lembar: mencatat baru, asisten, scan. */
    SHEET,
    /** Wadah yang membesar dari kartu yang diketuk (shared element); layarnya sendiri hanya memudar. */
    CONTAINER,
}

private val NavBackStackEntry.motion: ScreenMotion
    get() = when (destination.route) {
        Routes.TRANSACTION ->
            if (arguments?.getString("id") != null || arguments?.getString("draftId") != null) ScreenMotion.CONTAINER else ScreenMotion.SHEET
        Routes.REALITY -> ScreenMotion.CONTAINER
        Routes.ASSISTANT, Routes.SCAN -> ScreenMotion.SHEET
        else -> ScreenMotion.PUSH
    }

private typealias NavMotionScope = AnimatedContentTransitionScope<NavBackStackEntry>

private val tabOrder = (leftTabs + rightTabs).map { it.route }

private fun NavMotionScope.isTabSwitch() =
    initialState.destination.route in tabRoutes && targetState.destination.route in tabRoutes

/** +1 bila tab tujuan ada di kanan tab asal, -1 bila di kiri. */
private fun NavMotionScope.tabDirection() =
    if (tabOrder.indexOf(targetState.destination.route) >= tabOrder.indexOf(initialState.destination.route)) 1 else -1

private val reducedEnter = fadeIn(tween(REDUCED_FADE_MS))
private val reducedExit = fadeOut(tween(REDUCED_FADE_MS))

private fun NavMotionScope.tabEnter(): EnterTransition {
    val dir = tabDirection()
    return fadeIn(tween(240, delayMillis = 50)) + slideInHorizontally(tween(340, easing = EmphasizedEasing)) { dir * it / 8 }
}

private fun NavMotionScope.tabExit(): ExitTransition {
    val dir = tabDirection()
    return fadeOut(tween(130)) + slideOutHorizontally(tween(220, easing = EmphasizedEasing)) { -dir * it / 12 }
}

private fun NavMotionScope.openEnter(reduce: Boolean): EnterTransition = when {
    reduce -> reducedEnter
    isTabSwitch() -> tabEnter()
    else -> when (targetState.motion) {
        ScreenMotion.CONTAINER -> fadeIn(tween(220))
        ScreenMotion.SHEET -> slideInVertically(tween(SHEET_MS, easing = EmphasizedEasing)) { it } + fadeIn(tween(120))
        ScreenMotion.PUSH -> slideIntoContainer(SlideDirection.Start, tween(PUSH_MS, easing = EmphasizedEasing)) + fadeIn(tween(PUSH_MS / 2))
    }
}

private fun NavMotionScope.openExit(reduce: Boolean): ExitTransition = when {
    reduce -> reducedExit
    isTabSwitch() -> tabExit()
    else -> when (targetState.motion) {
        ScreenMotion.CONTAINER -> fadeOut(tween(260))
        ScreenMotion.SHEET -> scaleOut(tween(SHEET_MS, easing = EmphasizedEasing), 0.94f) + fadeOut(tween(SHEET_MS), 0.4f)
        ScreenMotion.PUSH -> slideOutOfContainer(SlideDirection.Start, tween(PUSH_MS, easing = EmphasizedEasing)) { it / 4 } + fadeOut(tween(PUSH_MS), 0.4f)
    }
}

private fun NavMotionScope.closeEnter(reduce: Boolean): EnterTransition = when {
    reduce -> reducedEnter
    isTabSwitch() -> tabEnter()
    else -> when (initialState.motion) {
        ScreenMotion.CONTAINER -> fadeIn(tween(260))
        ScreenMotion.SHEET -> scaleIn(tween(SHEET_MS, easing = EmphasizedEasing), 0.94f) + fadeIn(tween(SHEET_MS), 0.4f)
        ScreenMotion.PUSH -> slideIntoContainer(SlideDirection.End, tween(PUSH_MS, easing = EmphasizedEasing)) { it / 4 } + fadeIn(tween(PUSH_MS), 0.4f)
    }
}

private fun NavMotionScope.closeExit(reduce: Boolean): ExitTransition = when {
    reduce -> reducedExit
    isTabSwitch() -> tabExit()
    else -> when (initialState.motion) {
        ScreenMotion.CONTAINER -> fadeOut(tween(220))
        ScreenMotion.SHEET -> slideOutVertically(tween(300, easing = EmphasizedEasing)) { it } + fadeOut(tween(140, 160))
        ScreenMotion.PUSH -> slideOutOfContainer(SlideDirection.End, tween(PUSH_MS, easing = EmphasizedEasing)) + fadeOut(tween(PUSH_MS / 2, PUSH_MS / 2))
    }
}

/** `composable` yang juga menyediakan cakupan animasi dan rute layar untuk shared element. */
private fun NavGraphBuilder.screen(
    route: String,
    arguments: List<NamedNavArgument> = emptyList(),
    content: @Composable (NavBackStackEntry) -> Unit,
) = composable(route, arguments) { entry ->
    CompositionLocalProvider(LocalScreenScope provides this, LocalScreenRoute provides route) { content(entry) }
}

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
            // Kapsul penanda yang meluncur dengan pegas ke tab aktif. Sisi depan bergerak lebih cepat dari sisi
            // belakang, jadi kapsul memanjang di perjalanan lalu kembali ke bentuknya (morph).
            val slot = maxWidth / navSlots
            val previous = remember { intArrayOf(selectedSlot, selectedSlot) } // [asal, tujuan]
            if (previous[1] != selectedSlot) { previous[0] = previous[1]; previous[1] = selectedSlot }
            val toRight = previous[1] >= previous[0]
            val fast: FiniteAnimationSpec<Dp> = softSpring(0.75f, 700f)
            val slow: FiniteAnimationSpec<Dp> = softSpring(0.75f, 220f)
            val left by animateDpAsState(slot * selectedSlot, if (toRight) slow else fast, label = "indicatorStart")
            val right by animateDpAsState(slot * (selectedSlot + 1), if (toRight) fast else slow, label = "indicatorEnd")
            Box(
                Modifier
                    .offset(x = left)
                    .width((right - left).coerceAtLeast(24.dp))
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
        // Tombol + berubah dari lingkaran menjadi kotak lembut dan ikonnya menjadi × selama lembar terbuka.
        val rotation by animateFloatAsState(if (addOpen) 135f else 0f, softSpring(), label = "plus")
        val corner by animateFloatAsState(if (addOpen) 32f else 50f, softSpring(), label = "addCorner")
        val addShape = RoundedCornerShape(corner.coerceIn(0f, 50f).toInt())
        Box(
            Modifier
                .padding(bottom = 26.dp)
                .size(60.dp)
                .pressScale(source, 0.88f)
                .shadow(16.dp, addShape, ambientColor = CardShadow.copy(alpha = 0.3f), spotColor = CardShadow.copy(alpha = 0.35f))
                .clip(addShape)
                .background(MaterialTheme.colorScheme.primary)
                .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.35f), Color.Transparent)), addShape)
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
        Box(Modifier.graphicsLayer { scaleX = scale; scaleY = scale }) {
            MorphIcon(if (selected) tab.selectedIcon else tab.icon, null, Modifier.size(22.dp), color)
        }
        Text(tab.label, style = MaterialTheme.typography.labelSmall, color = color,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
    }
}
