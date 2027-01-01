package com.aamnnr.duitku.ui.components

import com.aamnnr.duitku.ui.theme.Tone
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.aamnnr.duitku.domain.StreakStatus
import com.aamnnr.duitku.ui.LocaleID
import com.aamnnr.duitku.ui.theme.LocalCheerful
import java.time.format.DateTimeFormatter

private val dayName = DateTimeFormatter.ofPattern("EEE", LocaleID)

/** Tujuh koin untuk tujuh hari terakhir. Hari tanpa catatan tampil sebagai lingkaran kosong. */
@Composable
fun StreakCard(s: StreakStatus, modifier: Modifier = Modifier) {
    val cheerful = LocalCheerful.current
    Column(modifier.fillMaxWidth().cardSurface(tone = Tone.LEMON).padding(16.dp)) {
        Text(
            when {
                s.days == 0 -> "Belum ada catatan hari ini"
                s.days >= STREAK_CAP -> "$STREAK_CAP hari lebih berturut-turut mencatat"
                s.days == 1 -> "1 hari mencatat"
                else -> "${s.days} hari berturut-turut mencatat"
            },
            style = MaterialTheme.typography.titleSmall,
        )
        if (!s.todayDone) {
            Text(
                if (s.days == 0) "Satu catatan sudah cukup untuk mulai." else "Catat satu hari ini supaya tidak putus.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            s.week.forEachIndexed { i, (date, done) ->
                val name = date.format(dayName)
                Column(
                    Modifier.semantics(mergeDescendants = true) { contentDescription = "$name, ${if (done) "ada catatan" else "belum ada catatan"}" },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    when {
                        !done -> Box(Modifier.size(36.dp).padding(2.dp).border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape))
                        cheerful -> KeyBadge("more", MaterialTheme.colorScheme.primary, 36.dp, if (i == s.week.lastIndex) Mood.WOW else Mood.HAPPY)
                        else -> Box(
                            Modifier.size(36.dp).padding(2.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondary),
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Filled.Check, null, tint = MaterialTheme.colorScheme.onSecondary, modifier = Modifier.size(18.dp)) }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(name, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/** Riwayat yang dibaca untuk streak; di atasnya cukup ditulis "lebih". */
const val STREAK_CAP = 120
