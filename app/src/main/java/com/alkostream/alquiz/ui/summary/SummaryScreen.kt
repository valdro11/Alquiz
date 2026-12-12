package com.alkostream.alquiz.ui.summary

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alkostream.alquiz.data.model.LevelResult
import com.alkostream.alquiz.ui.components.parseColor
import com.alkostream.alquiz.ui.theme.*
import kotlinx.coroutines.delay
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun SummaryScreen(
    onNextLevel: (categoryId: String, level: Int) -> Unit,
    onRetry: (categoryId: String, level: Int) -> Unit,
    onBackToLevels: () -> Unit,
    vm: SummaryViewModel = viewModel()
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val result = state.result

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(BgTop, BgDeep)))
            .systemBarsPadding()
    ) {
        when {
            state.loading -> CircularProgressIndicator(color = NeonPurple, modifier = Modifier.align(Alignment.Center))
            result == null -> Column(
                Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(state.error ?: "Gabim", color = TextPrimary)
                Spacer(Modifier.height(12.dp))
                Button(onClick = onBackToLevels) { Text("Kthehu") }
            }
            else -> SummaryContent(state, result, onNextLevel, onRetry, onBackToLevels)
        }
    }
}

@Composable
private fun SummaryContent(
    state: SummaryState,
    result: LevelResult,
    onNextLevel: (String, Int) -> Unit,
    onRetry: (String, Int) -> Unit,
    onBackToLevels: () -> Unit
) {
    val accent = parseColor(state.accentHex)
    var showReview by remember { mutableStateOf(false) }

    // Konfeti për 4 sekonda nëse kalon nivelin
    var showConfetti by remember { mutableStateOf(result.passed) }
    LaunchedEffect(Unit) { delay(4000); showConfetti = false }

    // Numëruesi i XP
    var xpTarget by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { delay(500); xpTarget = result.xpEarned }
    val xpShown by animateIntAsState(xpTarget, tween(1200), label = "xp")

    if (showConfetti) Confetti(Modifier.fillMaxSize())

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(if (result.passed) "🏆" else "💪", fontSize = 64.sp)
        Spacer(Modifier.height(8.dp))
        Text(
            if (result.passed) "Niveli u kalua!" else "Provo përsëri!",
            color = if (result.passed) CorrectGreen else WrongRed,
            fontSize = 28.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            "${state.categoryTitle} · Niveli ${result.level}",
            color = TextSecondary,
            fontSize = 14.sp
        )

        Spacer(Modifier.height(20.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            repeat(3) { i ->
                AnimatedStar(filled = i < state.stars, delayMs = 300L + i * 350L, big = i == 1)
            }
        }

        Spacer(Modifier.height(24.dp))

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatBox("✅", "${result.correctCount}/${result.totalQuestions}", "Të sakta", CorrectGreen, Modifier.weight(1f))
            StatBox("⭐", "+$xpShown", "XP", GoldXp, Modifier.weight(1f))
            StatBox("❤️", "${result.livesLeft}/3", "Zemra", WrongRed, Modifier.weight(1f))
        }

        Spacer(Modifier.height(16.dp))

        Text(
            when {
                result.passed && state.stars == 3 -> "Perfekt! Të gjitha përgjigjet ishin të sakta."
                result.passed -> "Bravo! Nivelin tjetër e ke të hapur."
                result.livesLeft <= 0 -> "Të mbaruan zemrat. Rishiko gabimet dhe provo përsëri."
                else -> "Të duhen të paktën 60% të sakta për ta kaluar nivelin."
            },
            color = TextSecondary,
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(24.dp))

        // ---- Butonat kryesorë ----
        if (result.passed && state.hasNextLevel) {
            PrimaryButton("Niveli tjetër", accent) { onNextLevel(result.categoryId, result.level + 1) }
            Spacer(Modifier.height(10.dp))
            SecondaryButton("Riprovo këtë nivel", accent) { onRetry(result.categoryId, result.level) }
        } else if (result.passed) {
            Text("🎉 I ke kaluar të gjitha nivelet e kësaj lëmie!", color = GoldXp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(10.dp))
            PrimaryButton("Kthehu te nivelet", accent, onBackToLevels)
            Spacer(Modifier.height(10.dp))
            SecondaryButton("Riprovo këtë nivel", accent) { onRetry(result.categoryId, result.level) }
        } else {
            PrimaryButton("Riprovo", accent) { onRetry(result.categoryId, result.level) }
        }

        if (state.review.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            SecondaryButton(
                if (showReview) "Fshih gabimet" else "Rishiko gabimet (${state.review.size})",
                ElectricBlue
            ) { showReview = !showReview }

            AnimatedVisibility(visible = showReview, enter = fadeIn() + expandVertically()) {
                Column(Modifier.padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    state.review.forEach { ReviewCard(it) }
                }
            }
        }

        if (!(result.passed && !state.hasNextLevel)) {
            Spacer(Modifier.height(6.dp))
            TextButton(onClick = onBackToLevels) {
                Text("Kthehu te nivelet", color = TextSecondary)
            }
        }
    }
}

@Composable
private fun AnimatedStar(filled: Boolean, delayMs: Long, big: Boolean) {
    val scale = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(delayMs)
        scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
    }
    Icon(
        Icons.Rounded.Star,
        contentDescription = null,
        tint = if (filled) GoldXp else BgLocked,
        modifier = Modifier
            .size(if (big) 76.dp else 60.dp)
            .scale(scale.value)
    )
}

@Composable
private fun StatBox(emoji: String, value: String, label: String, color: Color, modifier: Modifier) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = BgCard),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f)),
        modifier = modifier
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(emoji, fontSize = 22.sp)
            Spacer(Modifier.height(4.dp))
            Text(value, color = color, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            Text(label, color = TextSecondary, fontSize = 12.sp)
        }
    }
}

@Composable
private fun PrimaryButton(text: String, color: Color, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color),
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
    ) {
        Text(text, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Color.White)
    }
}

@Composable
private fun SecondaryButton(text: String, color: Color, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.5.dp, color),
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
    ) {
        Text(text, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
private fun ReviewCard(item: ReviewItem) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = BgCard),
        border = BorderStroke(1.dp, WrongRed.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(item.question, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(Modifier.height(8.dp))
            Text("✅ ${item.correctAnswer}", color = CorrectGreen, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Spacer(Modifier.height(8.dp))
            Text("💡 ${item.explanation}", color = TextSecondary, fontSize = 14.sp, lineHeight = 20.sp)
        }
    }
}

// ---------- Konfeti ----------

private data class Particle(
    val x: Float,
    val offset: Float,
    val speed: Float,
    val radius: Float,
    val color: Color
)

@Composable
private fun Confetti(modifier: Modifier = Modifier) {
    val colors = listOf(NeonPurple, ElectricBlue, CorrectGreen, GoldXp, WrongRed)
    val particles = remember {
        List(45) {
            Particle(
                x = Random.nextFloat(),
                offset = Random.nextFloat(),
                speed = listOf(1f, 2f).random(),   // numër i plotë, që unaza të jetë e vazhdueshme
                radius = 4f + Random.nextFloat() * 6f,
                color = colors.random()
            )
        }
    }
    val t by rememberInfiniteTransition(label = "confetti").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4000, easing = LinearEasing)),
        label = "t"
    )
    Canvas(modifier) {
        particles.forEach { p ->
            val y = ((p.offset + t * p.speed) % 1f) * size.height
            val x = p.x * size.width + sin(t * 12.566f + p.offset * 10f) * 16f
            drawCircle(p.color.copy(alpha = 0.85f), radius = p.radius * density, center = Offset(x, y))
        }
    }
}