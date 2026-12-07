package com.aamnnr.duitku.ui.components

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
        modifier.padding(horizontal = 16.dp, vertical = 5.dp).fillMaxWidth()
            .glassSurface(RoundedCornerShape(18.dp), elevation = 2.dp).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SkeletonBox(Modifier.size(44.dp), RoundedCornerShape(13.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SkeletonLine(0.6f)
            SkeletonLine(0.4f, 10)
        }
        SkeletonBox(Modifier.width(72.dp).height(14.dp), RoundedCornerShape(50))
    }
}

@Composable
fun SkeletonCard(height: Int, modifier: Modifier = Modifier, radius: Int = 20) {
    SkeletonBox(modifier.fillMaxWidth().height(height.dp), RoundedCornerShape(radius.dp))
}

/** Bentuk Beranda: header, saldo, kartu dompet, progres, aksi cepat, riwayat. */
@Composable
fun HomeSkeleton(bottom: PaddingValues = PaddingValues()) {
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(bottom)) {
        Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            SkeletonBox(Modifier.size(48.dp), CircleShape)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SkeletonLine(0.35f, 12)
                SkeletonLine(0.5f)
            }
            SkeletonBox(Modifier.size(44.dp), CircleShape)
        }
        Column(Modifier.padding(start = 20.dp, end = 16.dp, top = 26.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SkeletonLine(0.4f, 12)
            SkeletonLine(0.65f, 30)
            SkeletonLine(0.5f, 10)
        }
        SkeletonCard(196, Modifier.padding(start = 16.dp, end = 16.dp, top = 26.dp), radius = 26)
        SkeletonCard(96, Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp))
        Spacer(Modifier.height(18.dp))
        repeat(3) { SkeletonTransactionRow() }
    }
}

/** Bentuk tab Dompet: judul, kartu, empat tombol bulat, arus kas, transaksi. */
@Composable
fun WalletsSkeleton() {
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Column(Modifier.padding(start = 20.dp, top = 18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SkeletonLine(0.4f, 22)
            SkeletonLine(0.3f, 10)
        }
        SkeletonCard(196, Modifier.padding(start = 16.dp, end = 16.dp, top = 26.dp), radius = 26)
        Row(Modifier.fillMaxWidth().padding(vertical = 20.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            repeat(4) { SkeletonBox(Modifier.size(52.dp), CircleShape) }
        }
        SkeletonCard(110, Modifier.padding(horizontal = 16.dp))
        Spacer(Modifier.height(18.dp))
        repeat(3) { SkeletonTransactionRow() }
    }
}

/** Bentuk umum layar daftar (Insight, Rencana, Riwayat): judul lalu beberapa kartu. */
@Composable
fun ListSkeleton(cards: List<Int> = listOf(150, 220, 120), title: Boolean = true) {
    Column(
        Modifier.fillMaxSize().then(if (title) Modifier.statusBarsPadding() else Modifier).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (title) SkeletonLine(0.35f, 24)
        cards.forEach { SkeletonCard(it) }
    }
}
