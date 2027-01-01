package com.aamnnr.duitku.ui.components

import com.aamnnr.duitku.ui.theme.HeroBg
import com.aamnnr.duitku.ui.theme.LocalCheerful
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

// Placeholder skeleton yang meniru bentuk konten aslinya, ditampilkan selama data pertama dimuat.

@Composable
fun SkeletonLine(width: Float, height: Int = 14, modifier: Modifier = Modifier) {
    SkeletonBox(modifier.fillMaxWidth(width).height(height.dp), RoundedCornerShape(50))
}

/** Satu baris transaksi: ikon, dua baris teks, nominal. */
@Composable
fun SkeletonTransactionRow(modifier: Modifier = Modifier) {
    Row(
        modifier.padding(horizontal = 16.dp, vertical = 4.dp).fillMaxWidth()
            .then(if (LocalCheerful.current) Modifier.padding(horizontal = 4.dp, vertical = 8.dp) else Modifier.cardSurface(RoundedCornerShape(16.dp)).padding(16.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SkeletonBox(Modifier.size(48.dp), RoundedCornerShape(16.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SkeletonLine(0.6f)
            SkeletonLine(0.4f, 10)
        }
        SkeletonBox(Modifier.width(72.dp).height(16.dp), RoundedCornerShape(50))
    }
}

@Composable
fun SkeletonCard(height: Int, modifier: Modifier = Modifier, radius: Int = 16) {
    SkeletonBox(modifier.fillMaxWidth().height(height.dp), RoundedCornerShape(radius.dp))
}

/** Bentuk Beranda: kepala, pintasan, progres, riwayat. */
@Composable
fun HomeSkeleton(bottom: PaddingValues = PaddingValues()) {
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(bottom)) {
        // Di Ceria kepala layar langsung berwarna langit supaya tidak berkedip dari terang ke gelap.
        if (LocalCheerful.current) Box(Modifier.fillMaxWidth().height(356.dp).background(HeroBg))
        else Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            SkeletonBox(Modifier.size(48.dp), CircleShape)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SkeletonLine(0.35f, 12)
                SkeletonLine(0.5f)
            }
            SkeletonBox(Modifier.size(44.dp), CircleShape)
        }
        if (!LocalCheerful.current) Column(Modifier.padding(start = 20.dp, end = 16.dp, top = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SkeletonLine(0.4f, 12)
            SkeletonLine(0.65f, 30)
            SkeletonLine(0.5f, 10)
        }
        SkeletonCard(96, Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp))
        Spacer(Modifier.height(16.dp))
        repeat(3) { SkeletonTransactionRow() }
    }
}

/** Bentuk tab Dompet: judul, kartu, empat tombol bulat, arus kas, transaksi. */
@Composable
fun WalletsSkeleton() {
    Column(Modifier.fillMaxSize().then(if (LocalCheerful.current) Modifier else Modifier.statusBarsPadding())) {
        if (LocalCheerful.current) Box(Modifier.fillMaxWidth().height(236.dp).background(HeroBg))
        else Column(Modifier.padding(start = 20.dp, top = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SkeletonLine(0.4f, 22)
            SkeletonLine(0.3f, 10)
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 20.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            repeat(4) { SkeletonBox(Modifier.size(80.dp), RoundedCornerShape(20.dp)) }
        }
        SkeletonCard(110, Modifier.padding(horizontal = 16.dp))
        Spacer(Modifier.height(16.dp))
        repeat(3) { SkeletonTransactionRow() }
    }
}

/** Bentuk umum layar daftar (Insight, Rencana, Riwayat): judul lalu beberapa kartu. */
@Composable
fun ListSkeleton(cards: List<Int> = listOf(150, 220, 120), title: Boolean = true) {
    val sky = title && LocalCheerful.current
    Column(Modifier.fillMaxSize()) {
    if (sky) Box(Modifier.fillMaxWidth().height(220.dp).background(HeroBg))
    Column(
        Modifier.fillMaxWidth().then(if (title && !sky) Modifier.statusBarsPadding() else Modifier).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (title && !sky) SkeletonLine(0.35f, 24)
        cards.forEach { SkeletonCard(it) }
    }
    }
}
