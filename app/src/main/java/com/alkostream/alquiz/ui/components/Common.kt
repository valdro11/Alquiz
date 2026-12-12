package com.alkostream.alquiz.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alkostream.alquiz.ui.theme.GoldXp

/** Kthen "#7C4DFF" në Color; nëse hex-i është gabim, kthen vjollcën. */
fun parseColor(hex: String): Color =
    runCatching { Color(android.graphics.Color.parseColor(hex)) }
        .getOrDefault(Color(0xFF7C4DFF))

/** Vula e artë me pikët XP. */
@Composable
fun XpChip(xp: Int, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .background(GoldXp.copy(alpha = 0.15f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(Icons.Rounded.Star, contentDescription = null, tint = GoldXp, modifier = Modifier.size(16.dp))
        Text("$xp XP", color = GoldXp, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}