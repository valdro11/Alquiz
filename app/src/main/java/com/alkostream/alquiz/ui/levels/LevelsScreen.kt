package com.alkostream.alquiz.ui.levels

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alkostream.alquiz.ui.components.XpChip
import com.alkostream.alquiz.ui.components.parseColor
import com.alkostream.alquiz.ui.theme.*

@Composable
fun LevelsScreen(
    onBack: () -> Unit,
    onLevelClick: (categoryId: String, level: Int) -> Unit,
    vm: LevelsViewModel = viewModel()
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val category = state.category

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(BgTop, BgDeep)))
            .systemBarsPadding()
    ) {
        if (category == null) {
            CircularProgressIndicator(color = NeonPurple, modifier = Modifier.align(Alignment.Center))
            return@Box
        }

        val accent = parseColor(category.colorHex)
        val unlocked = state.progress?.unlockedLevel ?: 1
        val levels = category.levelNumbers

        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kthehu", tint = TextPrimary)
                }
                Text(
                    "${category.emoji} ${category.title}",
                    color = TextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                XpChip(state.progress?.xp ?: 0)
                Spacer(Modifier.width(12.dp))
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(levels, key = { _, level -> level }) { index, level ->
                    val bias = when (index % 4) { 0 -> 0f; 1 -> 0.55f; 2 -> 0f; else -> -0.55f }
                    val isCompleted = state.progress?.isLevelCompleted(level) == true
                    val isUnlocked = level <= unlocked

                    Box(Modifier.fillMaxWidth()) {
                        LevelNode(
                            level = level,
                            questionCount = category.questionsForLevel(level).size,
                            accent = accent,
                            isUnlocked = isUnlocked,
                            isCompleted = isCompleted,
                            isCurrent = isUnlocked && !isCompleted,
                            modifier = Modifier.align(BiasAlignment(bias, 0f)),
                            onClick = { onLevelClick(category.id, level) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LevelNode(
    level: Int,
    questionCount: Int,
    accent: Color,
    isUnlocked: Boolean,
    isCompleted: Boolean,
    isCurrent: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val pulse = rememberInfiniteTransition(label = "pulse")
    val pulseScale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 1.09f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "pulseScale"
    )
    val scale = if (isCurrent) pulseScale else 1f

    val fill = when {
        isCompleted -> Brush.linearGradient(listOf(CorrectGreen, CorrectGreen.copy(alpha = 0.7f)))
        isUnlocked -> Brush.linearGradient(listOf(accent, ElectricBlue))
        else -> Brush.linearGradient(listOf(BgLocked, BgLocked))
    }

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .scale(scale)
                .size(80.dp)
                .clip(CircleShape)
                .background(fill)
                .clickable(enabled = isUnlocked, onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            when {
                isCompleted -> Icon(Icons.Rounded.Check, null, tint = BgDeep, modifier = Modifier.size(38.dp))
                isUnlocked -> Text("$level", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
                else -> Icon(Icons.Rounded.Lock, null, tint = TextSecondary, modifier = Modifier.size(30.dp))
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "Niveli $level",
            color = if (isUnlocked) TextPrimary else TextSecondary,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp
        )
        Text("$questionCount pyetje", color = TextSecondary, fontSize = 12.sp)
        Spacer(Modifier.height(10.dp))
    }
}