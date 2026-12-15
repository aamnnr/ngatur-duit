package com.aamnnr.duitku.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * Submenu bersegmen yang terhubung ke [pager]: penanda kaca ikut bergeser mengikuti jari saat
 * halaman diusap, dan mengetuk label menggeser halaman dengan animasi.
 */
@Composable
fun SlidingTabs(labels: List<String>, pager: PagerState, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val reduce = LocalReduceMotion.current
    val outer = RoundedCornerShape(14.dp)
    val inner = RoundedCornerShape(10.dp)
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(44.dp)
            .glassSurface(outer, elevation = 2.dp)
            .padding(4.dp),
    ) {
        val slot = maxWidth / labels.size
        // Posisi kontinu: halaman aktif + pecahan geseran, jadi penanda bergerak bersama usapan.
        val position = (pager.currentPage + pager.currentPageOffsetFraction).coerceIn(0f, (labels.size - 1).toFloat())
        // Morph: penanda memanjang di tengah perpindahan, lalu kembali seukuran tabnya.
        val between = position - kotlin.math.floor(position)
        val stretch = if (LocalReduceMotion.current) 0f else 0.35f * (1f - kotlin.math.abs(between * 2f - 1f))
        Box(
            Modifier
                .offset(x = slot * (position - stretch / 2).coerceAtLeast(0f))
                .width(minOf(slot * (1f + stretch), maxWidth - slot * (position - stretch / 2).coerceAtLeast(0f)))
                .fillMaxHeight()
                .clip(inner)
                .background(MaterialTheme.colorScheme.primary)
        )
        Row(Modifier.fillMaxWidth().fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
            labels.forEachIndexed { i, label ->
                val selected = pager.targetPage == i
                val color by animateColorAsState(
                    if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    tween(200), label = "tab",
                )
                Text(
                    label,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = color,
                    modifier = Modifier
                        .weight(1f)
                        .clip(inner)
                        .clickable(remember { MutableInteractionSource() }, indication = null) {
                            if (pager.currentPage != i) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            scope.launch {
                                if (reduce) pager.scrollToPage(i)
                                else pager.animateScrollToPage(i, animationSpec = tween(380, easing = EmphasizedEasing))
                            }
                        },
                )
            }
        }
    }
}
