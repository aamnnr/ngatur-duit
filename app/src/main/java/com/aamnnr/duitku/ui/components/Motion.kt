package com.aamnnr.duitku.ui.components

import kotlin.math.sin
import kotlin.math.PI
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.SizeTransform
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

// Sistem gerak Duitku. Semua animasi baru lewat sini supaya "Kurangi animasi" berlaku merata:
// gerak perpindahan, pegas, dan animasi berulang dimatikan; yang tersisa hanya pudar singkat.

/** True bila pengguna (Pengaturan › Tampilan) atau sistem Android meminta animasi dikurangi. */
val LocalReduceMotion = staticCompositionLocalOf { false }

/** True bila "Hapus animasi" (aksesibilitas) atau skala animator 0 aktif di Android. Ikut berubah langsung. */
@Composable
fun systemReduceMotion(): Boolean {
    val resolver = LocalContext.current.contentResolver
    fun read() = Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    var off by remember { mutableStateOf(read()) }
    DisposableEffect(resolver) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) { off = read() }
        }
        resolver.registerContentObserver(Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE), false, observer)
        onDispose { resolver.unregisterContentObserver(observer) }
    }
    return off
}

// ---- Pegas ----

/** Pegas tanpa pantulan untuk respons sentuhan; langsung ke tujuan bila animasi dikurangi. Hanya Tupi yang memantul. */
@Composable
@ReadOnlyComposable
fun <T> softSpring(
    damping: Float = 1f,
    stiffness: Float = Spring.StiffnessMediumLow,
): FiniteAnimationSpec<T> = if (LocalReduceMotion.current) snap() else spring(damping, stiffness)

/** Ukuran berubah mengikuti isi dengan pegas tanpa pantulan (layout animation). */
@Composable
fun Modifier.smoothSize(): Modifier =
    if (LocalReduceMotion.current) this
    else animateContentSize(spring(1f, Spring.StiffnessMediumLow, IntSize.VisibilityThreshold))

// ---- Muncul & hilang ----

@Composable
@ReadOnlyComposable
fun revealEnter(): EnterTransition = if (LocalReduceMotion.current) fadeIn(tween(REDUCED_FADE_MS)) else
    fadeIn(tween(220, delayMillis = 40)) + expandVertically(spring(1f, Spring.StiffnessMediumLow, IntSize.VisibilityThreshold))

@Composable
@ReadOnlyComposable
fun revealExit(): ExitTransition = if (LocalReduceMotion.current) fadeOut(tween(REDUCED_FADE_MS)) else
    fadeOut(tween(120)) + shrinkVertically(tween(240, easing = EmphasizedEasing))

/** Bagian yang membuka/menutup ke bawah, lengkap dengan animasi keluar. */
@Composable
fun Reveal(visible: Boolean, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    AnimatedVisibility(visible, modifier, revealEnter(), revealExit(), "reveal") { Column(content = content) }
}

/** Ikon yang berubah bentuk: yang lama mengecil dan memudar, yang baru menggantikannya. */
@Composable
fun MorphIcon(icon: ImageVector, contentDescription: String?, modifier: Modifier = Modifier, tint: Color = LocalContentColor.current) {
    val reduce = LocalReduceMotion.current
    val turn: FiniteAnimationSpec<Float> = softSpring()
    AnimatedContent(
        targetState = icon,
        transitionSpec = {
            if (reduce) fadeIn(tween(REDUCED_FADE_MS)) togetherWith fadeOut(tween(REDUCED_FADE_MS))
            else (fadeIn(tween(160)) + scaleIn(turn, initialScale = 0.8f)) togetherWith (fadeOut(tween(110)) + scaleOut(tween(140), targetScale = 0.8f))
        },
        contentAlignment = Alignment.Center,
        label = "morphIcon",
        // Deskripsi dipasang di satu tempat agar pembaca layar tidak membaca ikon lama dan baru sekaligus.
    ) { current -> Icon(current, if (current == icon) contentDescription else null, modifier, tint) }
}

/** Chip pilihan yang sudutnya berubah dari kotak lembut menjadi pil saat dipilih. */
@Composable
fun MorphChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    val corner by animateDpAsState(if (selected) 16.dp else 8.dp, softSpring(), label = "chip")
    FilterChip(
        selected, onClick, label, modifier.smoothSize(),
        trailingIcon = trailingIcon, shape = RoundedCornerShape(corner.coerceAtLeast(0.dp)),
    )
}

/** Dialog yang memudar dan membesar tipis saat muncul. Parameternya sama dengan AlertDialog Material. */
@Composable
fun AppDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
) {
    val reduce = LocalReduceMotion.current
    val shown = remember { Animatable(if (reduce) 1f else 0f) }
    LaunchedEffect(Unit) { shown.animateTo(1f, spring(1f, Spring.StiffnessMedium)) }
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = confirmButton,
        dismissButton = dismissButton,
        title = title,
        text = text,
        modifier = modifier.graphicsLayer {
            val p = shown.value
            alpha = (p * 1.6f).coerceIn(0f, 1f)
            scaleX = 0.96f + 0.04f * p
            scaleY = scaleX
            compositingStrategy = CompositingStrategy.ModulateAlpha
        },
    )
}

// ---- Stagger: kartu masuk berurutan ----

/** Mengatur giliran masuk kartu. Hanya berjalan sekali saat layar pertama dibuka, tidak saat digulir atau kembali. */
class StaggerState internal constructor(private val done: MutableState<Boolean>) {
    private var next = 0
    internal fun claim(): Int = if (Snapshot.withoutReadObservation { done.value }) -1 else next++
}

@Composable
fun rememberStagger(): StaggerState {
    val done = rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(STAGGER_WINDOW_MS)
        done.value = true
    }
    return remember { StaggerState(done) }
}

/** Masuk dari bawah sesuai urutan komposisi (atas ke bawah layar). */
@Composable
fun Modifier.staggerIn(state: StaggerState): Modifier {
    if (LocalReduceMotion.current) return this
    val order = remember(state) { state.claim() }
    if (order < 0) return this
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(order.coerceAtMost(STAGGER_MAX) * STAGGER_STEP_MS)
        p.animateTo(1f, spring(1f, Spring.StiffnessMediumLow))
    }
    return graphicsLayer {
        alpha = p.value.coerceIn(0f, 1f)
        translationY = (1f - p.value) * 12.dp.toPx()
        // Tanpa lapisan terpisah, supaya bayangan kartu tidak terpotong selama memudar.
        compositingStrategy = CompositingStrategy.ModulateAlpha
    }
}

/** `item` yang masuk berurutan dan bergeser halus bila posisinya berubah. */
fun LazyListScope.staggerItem(state: StaggerState, key: Any? = null, content: @Composable () -> Unit) {
    item(key) { Column(Modifier.then(if (key != null) motionItem() else Modifier).fillMaxWidth().staggerIn(state)) { content() } }
}

/** Baris daftar: muncul, berpindah tempat, dan keluar dengan animasi. Baris wajib punya `key`. */
@Composable
fun LazyItemScope.motionItem(): Modifier =
    if (LocalReduceMotion.current) Modifier.animateItem(tween(REDUCED_FADE_MS), null, tween(REDUCED_FADE_MS))
    else Modifier.animateItem(
        fadeInSpec = tween(240),
        placementSpec = spring(1f, Spring.StiffnessMediumLow, IntOffset.VisibilityThreshold),
        fadeOutSpec = tween(160),
    )

// ---- Progres ----

/** Pecahan 0–1 yang tumbuh dari nol saat pertama tampil, lalu bergerak ke nilai baru. Tidak mengulang saat digulir. */
@Composable
fun animatedFraction(target: Float): State<Float> {
    val goal = target.coerceIn(0f, 1f)
    if (LocalReduceMotion.current) return rememberUpdatedState(goal)
    val last = rememberSaveable { floatArrayOf(0f) }
    val value = remember { Animatable(last[0]) }
    LaunchedEffect(goal) {
        last[0] = goal
        value.animateTo(goal, spring(1f, 110f))
    }
    return value.asState()
}

/** Batang progres bersudut bulat. Hanya digambar ulang selama bergerak, jadi murah. */
@Composable
fun ProgressTrack(
    ratio: Float,
    color: Color,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
    track: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
) {
    val fraction = animatedFraction(ratio)
    val fill = animateColorAsState(color, tween(300), label = "progressColor")
    Spacer(
        modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(50)).background(track).drawBehind {
            val w = size.width * fraction.value.coerceIn(0f, 1f)
            if (w > 0f) drawRoundRect(fill.value, size = Size(w, size.height), cornerRadius = CornerRadius(size.height / 2))
        },
    )
}

// ---- Shared element ----

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedScope = compositionLocalOf<SharedTransitionScope?> { null }

/** Cakupan animasi layar navigasi yang sedang ditampilkan. */
val LocalScreenScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/** Rute layar tempat baris berada, agar transaksi yang sama di dua tab tidak saling terhubung. */
val LocalScreenRoute = compositionLocalOf { "" }

fun transactionKey(route: String, id: String) = "tx/$route/$id"
fun draftKey(id: String) = "draft/$id"
fun walletKey(id: String) = "wallet/$id"
const val AVATAR_KEY = "avatar"
const val REALITY_KEY = "reality"

@OptIn(ExperimentalSharedTransitionApi::class)
private val sharedBoundsTransform = BoundsTransform { _, _ -> spring(1f, 380f) }

/**
 * Menghubungkan elemen ini dengan elemen ber-[key] sama di layar lain.
 * [sameContent] = isinya identik (kartu dompet); bila tidak, wadahnya yang berubah bentuk dan isinya memudar silang.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedContainer(key: String?, shape: Shape = RoundedCornerShape(16.dp), sameContent: Boolean = false): Modifier {
    val shared = LocalSharedScope.current
    val screen = LocalScreenScope.current
    if (key == null || shared == null || screen == null || LocalReduceMotion.current) return this
    return with(shared) {
        val state = rememberSharedContentState(key)
        if (sameContent) {
            this@sharedContainer.sharedElement(
                state, screen, boundsTransform = sharedBoundsTransform, clipInOverlayDuringTransition = OverlayClip(shape),
            )
        } else {
            this@sharedContainer.sharedBounds(
                state, screen,
                // Yang masuk cepat pekat dan yang keluar menunggu dulu, supaya layar di belakang tidak tembus.
                enter = fadeIn(tween(110)),
                exit = fadeOut(tween(120, delayMillis = 90)),
                boundsTransform = sharedBoundsTransform,
                resizeMode = SharedTransitionScope.ResizeMode.ScaleToBounds(ContentScale.FillWidth, Alignment.TopCenter),
                clipInOverlayDuringTransition = OverlayClip(shape),
            )
        }
    }
}

/** Alas pekat selama layar membesar dari kartunya, lalu memudar ke latar aplikasi. Untuk layar tanpa latar sendiri. */
@OptIn(ExperimentalAnimationApi::class)
@Composable
fun Modifier.transitionBacking(): Modifier {
    val screen = LocalScreenScope.current
    if (screen == null || LocalReduceMotion.current) return this
    val color = MaterialTheme.colorScheme.background
    val alpha by screen.transition.animateFloat(
        transitionSpec = { if (targetState == EnterExitState.Visible) tween(220, delayMillis = 260) else tween(60) },
        label = "backing",
    ) { if (it == EnterExitState.Visible) 0f else 1f }
    return drawBehind { if (alpha > 0f) drawRect(color, alpha = alpha) }
}

const val REDUCED_FADE_MS = 120
private const val STAGGER_STEP_MS = 45L
private const val STAGGER_MAX = 6
private const val STAGGER_WINDOW_MS = 700L

// ---- Ganti isi ----

/** Isi lama bergeser keluar, isi baru masuk dari arah berlawanan (mis. ganti periode atau jenis transaksi). */
@Composable
fun <T> SwapContent(
    state: T,
    modifier: Modifier = Modifier,
    forward: Boolean = true,
    content: @Composable (T) -> Unit,
) {
    val reduce = LocalReduceMotion.current
    AnimatedContent(
        targetState = state,
        modifier = modifier,
        transitionSpec = {
            if (reduce) fadeIn(tween(REDUCED_FADE_MS)) togetherWith fadeOut(tween(REDUCED_FADE_MS))
            else {
                val dir = if (forward) 1 else -1
                val enter = fadeIn(tween(200, delayMillis = 60)) +
                    slideInHorizontally(spring(1f, Spring.StiffnessMediumLow, IntOffset.VisibilityThreshold)) { dir * it / 5 }
                val exit = fadeOut(tween(110)) + slideOutHorizontally(tween(200, easing = EmphasizedEasing)) { -dir * it / 5 }
                enter togetherWith exit using SizeTransform(clip = false) { _, _ ->
                    spring(1f, Spring.StiffnessMediumLow, IntSize.VisibilityThreshold)
                }
            }
        },
        label = "swap",
    ) { content(it) }
}

/** Seperti [Reveal], tetapi isi terakhir tetap tergambar selama animasi keluar. */
@Composable
fun <T : Any> RevealValue(value: T?, modifier: Modifier = Modifier, content: @Composable ColumnScope.(T) -> Unit) {
    val last = remember { arrayOfNulls<Any>(1) }
    if (value != null) last[0] = value
    @Suppress("UNCHECKED_CAST")
    Reveal(value != null, modifier) { (last[0] as T?)?.let { content(it) } }
}

/** Muncul membesar dari [origin] satu kali, untuk pesan atau kartu yang baru datang. */
@Composable
fun Modifier.popIn(origin: TransformOrigin = TransformOrigin.Center): Modifier {
    if (LocalReduceMotion.current) return this
    val played = rememberSaveable { booleanArrayOf(false) }
    val p = remember { Animatable(if (played[0]) 1f else 0f) }
    LaunchedEffect(Unit) {
        played[0] = true
        p.animateTo(1f, spring(1f, Spring.StiffnessMediumLow))
    }
    return graphicsLayer {
        alpha = (p.value * 1.5f).coerceIn(0f, 1f)
        scaleX = 0.96f + 0.04f * p.value
        scaleY = scaleX
        transformOrigin = origin
        compositingStrategy = CompositingStrategy.ModulateAlpha
    }
}

/** Tiga titik yang naik-turun bergantian selama menunggu jawaban. Diam bila animasi dikurangi. */
@Composable
fun BouncingDots(color: Color, modifier: Modifier = Modifier) {
    val phase = if (LocalReduceMotion.current) null else rememberInfiniteTransition(label = "dots")
        .animateFloat(0f, 1f, infiniteRepeatable(tween(1000, easing = LinearEasing)), label = "phase")
    Canvas(modifier.size(30.dp, 16.dp)) {
        val r = 3.dp.toPx()
        repeat(3) { i ->
            val wave = phase?.let { sin((it.value - i * 0.16f) * 2 * PI.toFloat()).coerceAtLeast(0f) } ?: 0f
            drawCircle(color.copy(alpha = 0.45f + 0.55f * wave), r,
                Offset(size.width / 2 + (i - 1) * r * 3.2f, size.height * 0.65f - wave * 5.dp.toPx()))
        }
    }
}
