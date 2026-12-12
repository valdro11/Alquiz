package com.alkostream.alquiz.ui.categories

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alkostream.alquiz.ui.components.XpChip
import com.alkostream.alquiz.ui.components.parseColor
import com.alkostream.alquiz.ui.theme.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.ui.res.stringResource
import com.alkostream.alquiz.R

@Composable
fun CategoriesScreen(
    onCategoryClick: (String) -> Unit,
    onLeaderboardClick: () -> Unit,
    vm: CategoriesViewModel = viewModel()
) {
    val items by vm.items.collectAsStateWithLifecycle()
    val totalXp = items.sumOf { it.progress?.xp ?: 0 }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(BgTop, BgDeep)))
            .systemBarsPadding()
    ) {
        Column(Modifier.fillMaxSize()) {

            // HEADER: ALQUIZ MAJTAS, TROFEU DHE XP DJATHTAS
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {

                // Emri i aplikacionit
                Text(
                    text = "Alquiz",
                    color = TextPrimary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                // Trofeu dhe XP
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onLeaderboardClick) {
                        Icon(
                            Icons.Rounded.EmojiEvents,
                            contentDescription = stringResource(R.string.leaderboard_open),
                            tint = GoldXp
                        )
                    }

                    XpChip(totalXp)
                }
            }

            // LISTA E KATEGORIVE
            if (items.isEmpty()) {
                Box(
                    Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = NeonPurple)
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        bottom = 24.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(items, key = { it.category.id }) { ui ->
                        CategoryCard(ui) {
                            onCategoryClick(ui.category.id)
                        }
                    }
                }
            }
        }
    }
}

// KARTA E KATEGORIVE
@Composable
private fun CategoryCard(
    ui: CategoryUi,
    onClick: () -> Unit
) {
    val accent = parseColor(ui.category.colorHex)

    val progress by animateFloatAsState(
        targetValue = ui.percent / 100f,
        animationSpec = tween(800),
        label = "progress"
    )

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = BgCard),
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
    ) {
        Column(Modifier.padding(18.dp)) {

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(60.dp)
                        .background(
                            accent.copy(alpha = 0.18f),
                            RoundedCornerShape(18.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        ui.category.emoji,
                        fontSize = 30.sp
                    )
                }

                Spacer(Modifier.width(14.dp))

                Column(Modifier.weight(1f)) {
                    Text(
                        ui.category.title,
                        color = TextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        ui.category.description,
                        color = TextSecondary,
                        fontSize = 13.sp,
                        maxLines = 2
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // PROGRESI I KATEGORISE
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(50)),
                color = accent,
                trackColor = BgLocked
            )

            Spacer(Modifier.height(10.dp))

            // PERQINDJA DHE XP
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${ui.percent}% e përfunduar",
                    color = TextSecondary,
                    fontSize = 13.sp
                )

                XpChip(ui.progress?.xp ?: 0)
            }
        }
    }
}